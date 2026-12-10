<template>
  <div class="content">
    <div class="page-header-row">
      <div>
        <div class="page-title">{{ ui.t.driver.myTripsTitle }}</div>
        <div class="page-sub">{{ ui.locale === 'vi' ? 'Các chuyến xe được phân công cho' : 'Trips assigned to' }} {{ auth.user?.fullName }}</div>
      </div>
      <button class="btn-reload" @click="loadMyTrips" :disabled="loadingTrips">
        {{ loadingTrips ? ui.t.driver.refreshing : ui.t.driver.refresh }}
      </button>
    </div>

    <!-- Loading / Empty -->
    <div v-if="loadingTrips" class="state-box">
      <div class="spinner"></div>
      <span>{{ ui.t.driver.loading }}</span>
    </div>

    <div v-else-if="!myTrips.length" class="state-box empty">
      <div class="empty-icon">🚌</div>
      <div class="empty-title">{{ ui.t.driver.noTrips }}</div>
      <div class="empty-sub">{{ ui.t.driver.noTripsSub }}</div>
    </div>

    <!-- Trip cards -->
    <div v-else class="trip-list">
      <div
        v-for="trip in myTrips"
        :key="trip.id"
        :class="['trip-card', { 'trip-active': isToday(trip.departureTime) }]"
      >
        <div class="trip-card-left">
          <div class="trip-date-badge" :class="getTripDateClass(trip.departureTime)">
            <span class="td-day">{{ getDay(trip.departureTime) }}</span>
            <span class="td-mon">{{ getMonthYear(trip.departureTime) }}</span>
          </div>
        </div>

        <div class="trip-card-body">
          <div class="trip-route">
            <span class="city">{{ trip.origin }}</span>
            <span class="arr">→</span>
            <span class="city">{{ trip.destination }}</span>
          </div>
          <div class="trip-meta-row">
            <span class="meta-item">🕐 {{ formatTime(trip.departureTime) }} — {{ formatTime(trip.arrivalTime) }}</span>
            <span class="meta-item">🚐 {{ trip.vehicleType }}</span>
            <span class="meta-item">🏢 {{ trip.operator }}</span>
          </div>
          <div class="trip-meta-row">
            <span :class="['status-badge', `s-${trip.status.toLowerCase()}`]">{{ trip.status }}</span>
            <span class="meta-item">👥 {{ trip.passengerCount }} {{ ui.t.driver.passengers }}</span>
          </div>
        </div>

        <div class="trip-card-right">
          <button
            class="btn-manifest"
            @click="openManifest(trip)"
            :disabled="trip.passengerCount === 0"
          >
            {{ ui.t.driver.viewPassengers }}
          </button>
          <button
            class="btn-scanner-trip"
            @click="goToScanner(trip)"
          >
            {{ ui.t.driver.scanTickets }}
          </button>

          <!-- NÚT HOÀN THÀNH CHUYẾN -->
          <button
            v-if="trip.status !== 'COMPLETED'"
            class="btn-complete-trip"
            :disabled="completingId === trip.id"
            @click="completeTrip(trip)"
          >
            {{ completingId === trip.id ? 'Đang xử lý...' : 'Hoàn thành chuyến' }}
          </button>

        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as driverApi from '@/domains/pam/driver'
import { useFormat } from '@/composables/useFormat'

// Danh sách chuyến được phân công cho tài xế: xem hành khách, soát vé theo chuyến, hoàn thành chuyến.
const emit = defineEmits(['manifest', 'scan'])

const auth = useAuthStore()
const ui   = useUiStore()
const { formatTime } = useFormat()

const myTrips      = ref([])
const loadingTrips = ref(false)
const completingId = ref(null)   // ID chuyến đang hoàn thành

onMounted(loadMyTrips)

function openManifest(trip) { emit('manifest', trip) }
function goToScanner(trip)  { emit('scan', trip) }

// ── Load driver's trips ──
async function loadMyTrips() {
  loadingTrips.value = true
  try {
    const res = await driverApi.getDriverTrips({ params: { driverId: auth.user.id } })
    myTrips.value = res.data
  } catch (e){
    console.error(e)
    myTrips.value = []
  } finally {
    loadingTrips.value = false
  }
}

// ── Hoàn thành chuyến ──
async function completeTrip(trip) {
  if (!confirm(`Xác nhận chuyến ${trip.origin} → ${trip.destination} đã hoàn thành?`)) return

  completingId.value = trip.id
  try {
    await driverApi.completeTrip(trip.id, {
      driverId: auth.user.id
    })
    alert('✅ Đã xác nhận hoàn thành chuyến!')
    await loadMyTrips()   // refresh
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi hoàn thành chuyến. Vui lòng thử lại.')
  } finally {
    completingId.value = null
  }
}

function isToday(dt) {
  const d = new Date(dt)
  const t = new Date()
  return d.getDate() === t.getDate() && d.getMonth() === t.getMonth() && d.getFullYear() === t.getFullYear()
}

function getTripDateClass(dt) {
  const d = new Date(dt)
  const now = new Date()
  if (d < now) return 'past'
  if (isToday(dt)) return 'today'
  return 'future'
}

function getDay(dt) { return new Date(dt).getDate() }
function getMonthYear(dt) {
  return new Date(dt).toLocaleDateString(ui.locale === 'vi' ? 'vi-VN' : 'en-US', { month: 'short', year: '2-digit' })
}
</script>

<style scoped>
.trip-list { display: flex; flex-direction: column; gap: 0.75rem; }
.trip-card {
  background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px;
  display: flex; align-items: center; gap: 1.25rem; padding: 1rem 1.25rem;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.trip-card:hover { border-color: var(--accent); box-shadow: 0 4px 16px rgba(232,93,47,0.08); }
.trip-card.trip-active { border-color: #2d7a4f; background: rgba(45, 122, 79, 0.04); }
.trip-card-left { flex-shrink: 0; }
.trip-date-badge {
  width: 52px; text-align: center;
  background: var(--tag-bg); border-radius: 8px; padding: 0.4rem;
  display: flex; flex-direction: column; gap: 0;
}
.trip-date-badge.today { background: var(--accent); color: #fff; }
.trip-date-badge.past { background: var(--tag-bg); color: var(--muted); }
.trip-date-badge.future { background: var(--tag-bg); color: var(--text); }
.td-day { font-family: 'Bebas Neue', sans-serif; font-size: 1.6rem; line-height: 1; }
.td-mon { font-size: 0.65rem; font-weight: 600; text-transform: uppercase; }
.trip-card-body { flex: 1; }
.trip-route { display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.4rem; }
.city { font-size: 1rem; font-weight: 600; }
.arr { color: var(--accent); font-weight: 600; }
.trip-meta-row { display: flex; align-items: center; gap: 1rem; flex-wrap: wrap; }
.meta-item { font-size: 0.8rem; color: var(--muted); }
.status-badge { font-size: 0.7rem; font-weight: 600; padding: 0.15rem 0.55rem; border-radius: 20px; }
.s-open { background: rgba(45, 122, 79, 0.15); color: #2d7a4f; }
.s-completed { background: var(--tag-bg); color: var(--muted); }
.s-cancelled { background: rgba(192, 57, 43, 0.15); color: #c0392b; }
.s-closed { background: rgba(13, 110, 253, 0.15); color: #0d6efd; }
.trip-card-right { display: flex; flex-direction: column; gap: 0.4rem; flex-shrink: 0; }
.btn-manifest {
  background: var(--accent); color: #fff; border: none;
  padding: 0.5rem 1rem; border-radius: 8px; font-size: 0.82rem;
  font-weight: 600; cursor: pointer; white-space: nowrap;
  transition: background 0.15s;
}
.btn-manifest:hover:not(:disabled) { background: var(--accent-hover); }
.btn-manifest:disabled { background: var(--line); color: var(--muted); cursor: not-allowed; }
.btn-scanner-trip {
  background: var(--text); color: var(--page-bg); border: none;
  padding: 0.45rem 1rem; border-radius: 8px; font-size: 0.8rem;
  cursor: pointer; transition: background 0.15s;
}
.btn-scanner-trip:hover { background: var(--accent); color: #fff; }
.btn-complete-trip {
  background: #2d7a4f;
  color: white;
  border: none;
  border-radius: 8px;
  padding: 0.5rem 1rem;
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  margin-top: 0.4rem;
  transition: all 0.15s;
  white-space: nowrap;
}
.btn-complete-trip:hover:not(:disabled) {
  background: #1f5a3a;
  transform: translateY(-1px);
}
.btn-complete-trip:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
