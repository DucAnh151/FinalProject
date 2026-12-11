<template>
  <div class="modal-overlay" @click.self="emit('close')">
    <div class="modal">
      <div class="modal-header">
        <div class="modal-title">{{ ui.t.driver.manifestTitle }}</div>
        <div class="modal-sub">
          {{ trip?.origin }} → {{ trip?.destination }}
          · {{ formatTime(trip?.departureTime) }}
          · {{ formatDate(trip?.departureTime) }}
        </div>
        <button class="modal-close" @click="emit('close')">✕</button>
      </div>

      <div class="modal-body">
        <!-- Toast thông báo -->
        <div v-if="cashConfirmToast" class="toast-success">✓ {{ cashConfirmToast }}</div>
        <div v-if="cashConfirmError" class="toast-error">✕ {{ cashConfirmError }}</div>
        <div v-if="loadingManifest" class="state-box">
          <div class="spinner"></div>
          <span>{{ ui.locale === 'vi' ? 'Đang tải danh sách hành khách...' : 'Loading passenger list...' }}</span>
        </div>

        <div v-else-if="!manifest.length" class="state-box empty" style="padding:2rem">
          <div>{{ ui.locale === 'vi' ? 'Chưa có hành khách nào trong chuyến này' : 'No passengers on this trip yet' }}</div>
        </div>

        <template v-else>
          <div v-if="cashPendingBookings.length" class="cash-pending-section">
            <div class="section-label">{{ ui.t.driver.confirmCash }}</div>
            <div
              v-for="cb in cashPendingBookings"
              :key="cb.bookingId"
              class="cash-pending-row"
            >
              <span>#{{ cb.bookingId }} · {{ cb.seatCount }} {{ ui.t.driver.passengers }} · {{ formatPrice(cb.totalAmount) }}</span>
              <button
                class="btn-confirm-cash"
                :disabled="confirmingCash === cb.bookingId"
                @click="confirmCashPayment(cb.bookingId)"
              >
                {{ confirmingCash === cb.bookingId ? ui.t.driver.confirmingCash : ui.t.driver.confirmCash }}
              </button>
            </div>
          </div>

          <div class="manifest-summary">
            <span>{{ ui.t.driver.manifestTotal }} <strong>{{ manifest.length }} {{ ui.t.driver.passengers }}</strong></span>
            <span>{{ ui.t.driver.manifestCI }} <strong class="ci-count">{{ checkedInCount }} / {{ manifest.length }}</strong></span>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>{{ ui.t.driver.tblNum }}</th>
                  <th>{{ ui.t.driver.tblPassenger }}</th>
                  <th>{{ ui.t.driver.tblSeat }}</th>
                  <th>{{ ui.t.driver.tblPickup }}</th>
                  <th>{{ ui.t.driver.tblDropoff }}</th>
                  <th>{{ ui.t.driver.tblQr }}</th>
                  <th>{{ ui.t.driver.tblStatus }}</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(p, idx) in manifest"
                  :key="idx"
                  :class="{ 'row-checkedin': p.ticketStatus === 'USED' }"
                >
                  <td class="mono">{{ idx + 1 }}</td>
                  <td>
                    <div style="font-weight:500">{{ p.passengerName || ui.t.tickets.passengerUnknown }}</div>
                    <div class="mono" style="font-size:0.72rem;color:var(--muted)">{{ p.passengerPhone }}</div>
                  </td>
                  <td style="white-space:nowrap">
                    <div class="seat-cell">
                      <span :class="['seat-chip', p.floor === 2 ? 'seat-chip-f2' : 'seat-chip-f1']">
                        {{ p.seatName }}
                      </span>
                      <span class="floor-badge">{{ ui.locale === 'vi' ? 'T' : 'F' }}{{ p.floor }}</span>
                    </div>
                  </td>
                  <td style="font-size:0.8rem">{{ p.pickupStop }}</td>
                  <td style="font-size:0.8rem">{{ p.dropoffStop }}</td>
                  <td class="mono" style="font-size:0.7rem">{{ p.qrCode || '—' }}</td>
                  <td>
                    <span :class="['ticket-badge', `tb-${(p.ticketStatus || 'none').toLowerCase()}`]">
                      {{ ticketLabel(p.ticketStatus) }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as driverApi from '@/domains/pam/driver'
import { useFormat } from '@/composables/useFormat'

// Danh sách hành khách của 1 chuyến + xác nhận thu tiền mặt (BR-10: chỉ tài xế được phân công).
const props = defineProps({
  trip: { type: Object, required: true },
})
const emit = defineEmits(['close'])

const auth = useAuthStore()
const ui   = useUiStore()
const { formatTime, formatPrice } = useFormat()

const manifest        = ref([])
const cashPendingBookings = ref([])
const loadingManifest = ref(false)
const confirmingCash  = ref(null)
const cashConfirmToast = ref('')
const cashConfirmError = ref('')

const checkedInCount = computed(() =>
  manifest.value.filter(p => p.ticketStatus === 'USED').length
)

onMounted(loadManifest)

async function loadManifest() {
  loadingManifest.value = true
  manifest.value = []
  cashPendingBookings.value = []
  try {
    const res = await driverApi.getManifest(props.trip.id)
    manifest.value = res.data.manifest
    cashPendingBookings.value = res.data.cashPendingBookings || []
  } catch {
    manifest.value = []
  } finally {
    loadingManifest.value = false
  }
}

async function confirmCashPayment(bookingId) {
  confirmingCash.value = bookingId
  try {
    await driverApi.confirmCash(bookingId, {
      driverId: auth.user.id,
    })
    // Reload manifest để hiển thị QR mới phát hành
    await loadManifest()
    // Toast thành công
    cashConfirmToast.value = ui.t.driver.cashConfirmed
    setTimeout(() => { cashConfirmToast.value = '' }, 4000)
  } catch (e) {
    cashConfirmError.value = e.response?.data?.error || 'Confirm failed'
    setTimeout(() => { cashConfirmError.value = '' }, 4000)
  } finally {
    confirmingCash.value = null
  }
}

function formatDate(dt) {
  if (!dt) return ''
  return new Date(dt).toLocaleDateString(ui.locale === 'vi' ? 'vi-VN' : 'en-US', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

function ticketLabel(status) {
  return {
    ISSUED: ui.t.driver.ticketIssued,
    USED: ui.t.driver.ticketUsed,
    CANCELLED: ui.t.driver.ticketCancelled
  }[status] || '—'
}
</script>

<style scoped>
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.5); display: flex; align-items: center; justify-content: center; z-index: 200; padding: 1rem; }
.modal { background: var(--panel); border-radius: 16px; width: 100%; max-width: 800px; max-height: 88vh; overflow-y: auto; border: 1px solid var(--line); }
.modal-header { background: #0d0d0d; padding: 1.5rem; border-radius: 16px 16px 0 0; position: relative; }
.modal-title { font-family: 'Bebas Neue', sans-serif; font-size: 1.4rem; color: #fff; letter-spacing: 1px; }
.modal-sub { font-size: 0.82rem; color: #888; margin-top: 0.3rem; }
.modal-close { position: absolute; top: 1rem; right: 1rem; background: none; border: none; color: #888; font-size: 1rem; cursor: pointer; }
.modal-close:hover { color: #fff; }
.modal-body { padding: 1.5rem; }
.manifest-summary { display: flex; gap: 1.5rem; margin-bottom: 1rem; font-size: 0.85rem; color: var(--muted); }
.manifest-summary strong { color: var(--text); }
.ci-count { color: #2d7a4f; }
.table-wrap { background: var(--panel); border: 1px solid var(--line); border-radius: 10px; overflow: hidden; }
table { width: 100%; border-collapse: collapse; }
thead { background: #0d0d0d; }
thead th { padding: 0.75rem 1rem; text-align: left; font-size: 0.7rem; font-weight: 600; text-transform: uppercase; letter-spacing: 0.8px; color: #888; }
tbody tr { border-bottom: 1px solid var(--line); transition: background 0.1s; }
tbody tr:last-child { border-bottom: none; }
tbody tr:hover { background: rgba(255, 255, 255, 0.02); }
tbody tr.row-checkedin { background: rgba(45, 122, 79, 0.1); }
tbody td { padding: 0.8rem 1rem; font-size: 0.875rem; vertical-align: middle; }
.seat-cell {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
  white-space: nowrap;
}
.seat-chip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  padding: 0.28rem 0.6rem;
  border-radius: 8px;
  font-size: 0.75rem;
  font-weight: 700;
  letter-spacing: 0.3px;
  font-family: var(--font-mono, monospace);
  white-space: nowrap;
}
.seat-chip-f1 {
  background: var(--accent);
  color: #fff;
}
.seat-chip-f2 {
  background: #6c3de8;
  color: #fff;
}
.floor-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  font-size: 0.62rem;
  font-weight: 700;
  background: var(--tag-bg);
  color: var(--muted);
  border: 1px solid var(--line);
}
.ticket-badge { display: inline-block; padding: 0.15rem 0.55rem; border-radius: 20px; font-size: 0.68rem; font-weight: 600; }
.tb-issued { background: rgba(13, 110, 253, 0.15); color: #0d6efd; }
.tb-used { background: rgba(45, 122, 79, 0.15); color: #2d7a4f; }
.tb-cancelled { background: rgba(192, 57, 43, 0.15); color: #c0392b; }
.tb-none { background: var(--tag-bg); color: var(--muted); }
.cash-pending-section {
  margin-bottom: 1rem;
  padding: 1rem;
  background: rgba(13, 110, 253, 0.08);
  border: 1px solid rgba(13, 110, 253, 0.25);
  border-radius: 8px;
}
.cash-pending-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0.5rem 0;
  font-size: 0.85rem;
}
.btn-confirm-cash {
  background: #0d6efd;
  color: #fff;
  border: none;
  padding: 0.45rem 0.85rem;
  border-radius: 6px;
  font-size: 0.78rem;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}
.btn-confirm-cash:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-confirm-cash:hover:not(:disabled) { background: #0b5ed7; }
.toast-success {
  background: rgba(45, 122, 79, 0.12);
  border: 1px solid rgba(45, 122, 79, 0.35);
  color: #2d7a4f;
  border-radius: 8px;
  padding: 0.75rem 1rem;
  font-size: 0.85rem;
  font-weight: 600;
  margin-bottom: 1rem;
  animation: fadeIn 0.3s ease;
}
.toast-error {
  background: rgba(192, 57, 43, 0.1);
  border: 1px solid rgba(192, 57, 43, 0.3);
  color: #c0392b;
  border-radius: 8px;
  padding: 0.75rem 1rem;
  font-size: 0.85rem;
  font-weight: 600;
  margin-bottom: 1rem;
  animation: fadeIn 0.3s ease;
}
@keyframes fadeIn { from { opacity: 0; transform: translateY(-8px); } to { opacity: 1; transform: translateY(0); } }
</style>
