<template>
  <div class="tickets-page">
    <!-- NAV -->
    <UserHeader />

    <div class="content">
      <!-- HEADER -->
      <div class="page-header">
        <div>
          <div class="page-title">{{ ui.t.tickets.title }}</div>
          <div class="page-sub">{{ ui.t.tickets.sub }}</div>
        </div>
        <!-- Filter + Refresh -->
        <div class="filter-bar">
          <button
            v-for="f in filters"
            :key="f.value"
            :class="['filter-btn', { active: activeFilter === f.value }]"
            @click="activeFilter = f.value"
          >
            {{ f.label }}
          </button>
          <button class="btn-refresh" @click="loadBookings" :disabled="loading" :title="ui.locale === 'vi' ? 'Làm mới' : 'Refresh'">
            {{ loading ? '...' : '↺' }}
          </button>
        </div>
      </div>

      <!-- Loading -->
      <div v-if="loading" class="loading-state">
        <div class="spinner"></div>
        <span>{{ ui.t.tickets.loading }}</span>
      </div>

      <!-- Empty -->
      <div v-else-if="filteredBookings.length === 0" class="empty-state">
        <div class="empty-icon">🎫</div>
        <div class="empty-title">{{ ui.t.tickets.emptyTitle }}</div>
        <div class="empty-sub">{{ ui.t.tickets.emptySub }}</div>
        <button class="btn-book-now" @click="$router.push('/')">{{ ui.t.tickets.bookNow }}</button>
      </div>

      <!-- Danh sách vé -->
      <div v-else class="booking-list">
        <div
          v-for="b in filteredBookings"
          :key="b.id"
          class="booking-card"
          @click="openDetail(b)"
        >
          <!-- Status bar bên trái -->
          <div :class="['status-bar', `status-${b.status.toLowerCase()}`]"></div>

          <div class="card-body">
            <!-- Route + time -->
            <div class="card-main">
              <div class="route-info">
                <span class="city">{{ b.origin }}</span>
                <span class="route-arrow">→</span>
                <span class="city">{{ b.destination }}</span>
              </div>
              <div class="departure">{{ formatDateTime(b.departure) }}</div>
            </div>

            <!-- Seats -->
            <div class="card-seats">
              <span v-for="seat in b.seats" :key="seat" class="seat-tag">{{ seat }}</span>
            </div>

            <!-- Meta -->
            <div class="card-meta">
              <span class="booking-id">#{{ b.id }}</span>
              <TicketStatusBadge :status="b.status" />
            </div>
          </div>

          <!-- Price -->
          <div class="card-price">
            <div class="price-num">{{ formatPrice(b.totalAmount) }}</div>
            <div class="price-label">{{ ui.t.tickets.totalLabel }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- MODAL CHI TIẾT VÉ -->
    <TicketDetailModal v-if="selectedBooking" :booking="selectedBooking"
      @close="selectedBooking = null" @reload="reloadSelected" @cancelled="onCancelled" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import { useFormat } from '@/composables/useFormat'
import UserHeader from '@/components/GlobalHeader/UserHeader.vue'
import TicketDetailModal from './components/TicketDetailModal.vue'
import TicketStatusBadge from './components/TicketStatusBadge.vue'
import * as bookingApi from '@/domains/pam/booking'

const auth   = useAuthStore()
const ui     = useUiStore()
const { formatPrice, formatDateTime } = useFormat()

const bookings        = ref([])
const loading         = ref(true)
const activeFilter    = ref('ALL')
const selectedBooking = ref(null)

// Polling để tự động refresh khi CASH_PENDING đang mở
let cashPollInterval = null

const filters = computed(() => [
  { value: 'ALL',          label: ui.t.tickets.filterAll },
  { value: 'CONFIRMED',    label: ui.t.tickets.filterConf },
  { value: 'PENDING',      label: ui.t.tickets.filterPend },
  { value: 'CASH_PENDING', label: ui.t.tickets.filterCash },
  { value: 'CANCELLED',    label: ui.t.tickets.filterCanc },
])

const filteredBookings = computed(() => {
  if (activeFilter.value === 'ALL') return bookings.value
  return bookings.value.filter(b => b.status === activeFilter.value)
})

// Tự động poll 15s khi đang xem booking CASH_PENDING
watch(selectedBooking, (booking) => {
  if (cashPollInterval) { clearInterval(cashPollInterval); cashPollInterval = null }
  if (booking?.status === 'CASH_PENDING') {
    cashPollInterval = setInterval(async () => {
      await loadBookings()
      // Cập nhật selectedBooking từ danh sách mới
      const refreshed = bookings.value.find(b => b.id === booking.id)
      if (refreshed) {
        selectedBooking.value = refreshed
        // Nếu đã chuyển sang CONFIRMED → dừng polling
        if (refreshed.status === 'CONFIRMED') {
          clearInterval(cashPollInterval)
          cashPollInterval = null
        }
      }
    }, 15000)
  }
})

onMounted(async () => {
  await loadBookings()
})

onUnmounted(() => {
  if (cashPollInterval) { clearInterval(cashPollInterval); cashPollInterval = null }
})

async function loadBookings() {
  loading.value = true
  try {
    const res = await bookingApi.getMyBookings({ params: { userId: auth.user.id } })
    bookings.value = res.data
  } catch (e) {
    console.error('Load bookings error:', e)
  } finally {
    loading.value = false
  }
}

function openDetail(booking) {
  selectedBooking.value = booking
}

// Modal báo đã đổi trạng thái (xác nhận hoàn thành / gửi đánh giá / kiểm tra tiền mặt) → tải lại và chọn lại đúng vé
async function reloadSelected() {
  const id = selectedBooking.value?.id
  await loadBookings()
  const refreshed = bookings.value.find(b => b.id === id)
  if (refreshed) selectedBooking.value = refreshed
}

// Huỷ vé xong → đóng modal, tải lại danh sách
async function onCancelled() {
  selectedBooking.value = null
  await loadBookings()
}
</script>

<style scoped>
.tickets-page { min-height: 100vh; background: var(--page-bg); color: var(--text); font-family: 'DM Sans', sans-serif; }
.content { padding: 1.75rem 2.5rem; max-width: 900px; }
.page-header {
  display: flex; align-items: flex-end; justify-content: space-between;
  margin-bottom: 1.5rem;
}
.page-title {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 2rem; letter-spacing: 2px;
}
.page-sub { font-size: 0.82rem; color: var(--muted); margin-top: 0.2rem; }
.filter-bar { display: flex; gap: 0.4rem; align-items: center; flex-wrap: wrap; }
.filter-btn {
  background: var(--panel); border: 1.5px solid var(--line);
  border-radius: 20px; padding: 0.4rem 1rem;
  font-size: 0.8rem; cursor: pointer; transition: all 0.15s; color: var(--muted);
}
.filter-btn:hover { border-color: var(--text); color: var(--text); }
.filter-btn.active { background: var(--text); border-color: var(--text); color: var(--page-bg); }
.btn-refresh {
  background: none;
  border: 1.5px solid var(--line);
  border-radius: 20px;
  padding: 0.4rem 0.85rem;
  font-size: 1rem;
  color: var(--muted);
  cursor: pointer;
  transition: all 0.15s;
  line-height: 1;
}
.btn-refresh:hover:not(:disabled) { border-color: var(--accent); color: var(--accent); }
.btn-refresh:disabled { opacity: 0.5; cursor: not-allowed; }
.loading-state {
  display: flex; align-items: center; gap: 0.75rem;
  padding: 3rem; color: var(--muted);
}
.spinner {
  width: 20px; height: 20px;
  border: 2px solid var(--line); border-top-color: var(--accent);
  border-radius: 50%; animation: spin 0.7s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
.empty-state {
  text-align: center; padding: 4rem 2rem;
  background: var(--panel); border: 1px solid var(--line); border-radius: 12px;
}
.empty-icon { font-size: 2.5rem; margin-bottom: 0.75rem; }
.empty-title { font-size: 1rem; font-weight: 600; margin-bottom: 0.4rem; }
.empty-sub { font-size: 0.85rem; color: var(--muted); margin-bottom: 1.5rem; }
.btn-book-now {
  background: var(--accent); color: #fff; border: none;
  padding: 0.65rem 1.75rem; border-radius: 8px;
  font-size: 0.88rem; font-weight: 600; cursor: pointer;
}
.booking-list { display: flex; flex-direction: column; gap: 0.75rem; }
.booking-card {
  background: var(--panel); border: 1.5px solid var(--line);
  border-radius: 12px; overflow: hidden;
  display: flex; cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.booking-card:hover {
  border-color: var(--accent);
  box-shadow: 0 4px 16px rgba(232,93,47,0.08);
}
.status-bar { width: 4px; flex-shrink: 0; }
.status-confirmed { background: #2d7a4f; }
.status-pending { background: #f0a500; }
.status-cash_pending { background: #0d6efd; }
.status-cancelled { background: #c0392b; }
.status-completed { background: var(--muted); }
.card-body { flex: 1; padding: 1.1rem 1.25rem; }
.card-main { margin-bottom: 0.6rem; }
.route-info { display: flex; align-items: center; gap: 0.5rem; }
.city { font-size: 1rem; font-weight: 600; }
.route-arrow { color: var(--accent); font-weight: 600; }
.departure { font-size: 0.78rem; color: var(--muted); margin-top: 0.2rem; }
.card-seats { display: flex; flex-wrap: wrap; gap: 0.35rem; margin-bottom: 0.6rem; }
.seat-tag {
  background: var(--tag-bg); color: var(--text);
  padding: 0.15rem 0.55rem; border-radius: 20px;
  font-size: 0.72rem; font-weight: 600;
}
.card-meta { display: flex; align-items: center; gap: 0.75rem; }
.booking-id { font-size: 0.72rem; color: var(--muted); font-family: var(--font-mono, monospace); }
.card-price {
  padding: 1.1rem 1.5rem;
  display: flex; flex-direction: column;
  align-items: flex-end; justify-content: center;
  border-left: 1px solid var(--line);
  min-width: 130px;
}
.price-num {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 1.4rem; color: var(--accent); line-height: 1;
}
.price-label { font-size: 0.7rem; color: var(--muted); margin-top: 0.2rem; }
</style>
