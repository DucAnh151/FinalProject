<template>
  <div class="adm-tab">
    <div class="section-header">
      <span class="section-title">{{ ui.t.admin.trips }}</span>
      <button class="btn-add-trip" @click="openAddTrip()" id="btn-add-trip">
        {{ ui.t.admin.addTrip }}
      </button>
    </div>

    <div class="search-row">
      <input v-model.trim="tripQuery" type="search" class="search-input" placeholder="Mã chuyến, tuyến, nhà xe..." @keyup.enter="searchTrips" />
      <button type="button" class="btn-search" @click="searchTrips">🔍 {{ ui.t.admin.search }}</button>
    </div>

    <!-- FILTER ROW -->
    <div class="trip-filter-row">
      <div class="filter-group-inline">
        <span class="filter-label-inline">Trạng thái</span>
        <div class="filter-chips">
          <button v-for="s in ['', 'OPEN', 'CLOSED', 'CANCELLED', 'COMPLETED']" :key="s"
            :class="['chip', { active: tripFilter === s }]" @click="tripFilter = s">
            {{ s || 'Tất cả' }}
          </button>
        </div>
      </div>
      <div class="filter-group-inline">
        <span class="filter-label-inline">Nhà xe</span>
        <div class="filter-chips">
          <button :class="['chip', { active: tripOperatorFilter === '' }]" @click="tripOperatorFilter = ''">Tất cả</button>
          <button v-for="op in uniqueTripOperators" :key="op"
            :class="['chip', { active: tripOperatorFilter === op }]" @click="tripOperatorFilter = op">{{ op }}</button>
        </div>
      </div>
      <div class="filter-group-inline">
        <span class="filter-label-inline">Khung giờ</span>
        <div class="filter-chips">
          <button v-for="slot in timeSlots" :key="slot.value"
            :class="['chip', { active: tripTimeFilter === slot.value }]" @click="tripTimeFilter = slot.value">
            {{ slot.label }}
          </button>
        </div>
      </div>
      <div class="filter-result">
        <span class="result-count"><strong>{{ filteredTrips.length }}</strong> / {{ tripTotal }} chuyến</span>
        <button v-if="tripFilter || tripOperatorFilter || tripTimeFilter" class="btn-reset-filter"
          @click="tripFilter = ''; tripOperatorFilter = ''; tripTimeFilter = ''">✕ Xoá lọc</button>
      </div>
    </div>

    <div class="table-wrap">
      <table>
        <thead><tr>
          <th>{{ ui.t.admin.tableId }}</th>
          <th>{{ ui.t.admin.tableRoute }}</th>
          <th>{{ ui.t.admin.tableOp }}</th>
          <th>{{ ui.t.admin.tableDep }}</th>
          <th>{{ ui.t.admin.tablePrice }}</th>
          <th>{{ ui.t.admin.tableStatus }}</th>
          <th>Tài xế</th>
          <th style="width:108px">···</th>
        </tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="8" class="loading">{{ ui.t.admin.loading }}</td></tr>
          <tr v-else-if="!filteredTrips.length"><td colspan="8" class="loading">{{ ui.t.admin.noData }}</td></tr>
          <tr v-for="t in filteredTrips" :key="t.id">
            <td class="mono">#{{ t.id }}</td>
            <td><strong>{{ t.origin }}</strong> → {{ t.destination }}</td>
            <td>{{ t.operator }}</td>
            <td class="mono">{{ formatDateTime(t.departureTime) }}</td>
            <td class="mono">{{ formatPrice(t.price) }}</td>
            <td><span :class="['badge', `badge-${t.status.toLowerCase()}`]">{{ t.status }}</span></td>
            <td>
              <select :value="t.assignedDriverId || ''" @change="assignDriver(t.id, $event.target.value)"
                class="driver-select">
                <option value="">— Chưa gán —</option>
                <option v-for="d in drivers" :key="d.id" :value="d.id">{{ d.fullName }}</option>
              </select>
            </td>
            <td>
              <div class="action-btns">
                <button class="act-btn act-edit" :title="ui.t.admin.editTrip" @click="openEditTrip(t)">✏️</button>
                <button v-if="t.status === 'OPEN'" class="act-btn act-close"
                  :disabled="togglingId === t.id" @click="toggleTripStatus(t)">
                  {{ togglingId === t.id ? '…' : '🔒' }}
                </button>
                <button v-else-if="t.status === 'CLOSED'" class="act-btn act-open"
                  :disabled="togglingId === t.id" @click="toggleTripStatus(t)">
                  {{ togglingId === t.id ? '…' : '🔓' }}
                </button>
                <button class="act-btn act-delete" :title="ui.t.admin.deleteTrip" @click="deleteTrip(t)">🗑️</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pager :page="tripPage" :size="PAGE_SIZE" :total="tripTotal" @update:page="p => { tripPage = p; loadTrips() }" />

    <TripFormModal v-if="showTripModal" :trip="editingTrip" @close="showTripModal = false" @saved="onTripSaved" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import Pager from '@/components/Pager/Pager.vue'
import TripFormModal from '../components/TripFormModal.vue'
import './adminTab.css'

// Tab Chuyến xe: danh sách phân trang + lọc + gán tài xế + thêm/sửa/đóng-mở/xoá chuyến.
const props = defineProps({
  drivers: { type: Array, default: () => [] },
  // Tab Nhà xe vừa thêm/đổi trạng thái chuyến → { key, source }
  sync:    { type: Object, default: () => ({ key: 0, source: '' }) },
})
const emit = defineEmits(['total', 'trips-changed'])

const ui = useUiStore()
const { formatPrice, formatDateTime } = useFormat()

// ── Phân trang + tìm kiếm phía server (PYC-01 §3.7): page đếm từ 1 ──
const PAGE_SIZE = 20
const trips      = ref([])
const tripPage   = ref(1)
const tripTotal  = ref(0)
const tripQuery  = ref('')
const loading    = ref(false)
const togglingId = ref(null)

const showTripModal = ref(false)
const editingTrip   = ref(null)

const tripFilter         = ref('')
const tripOperatorFilter = ref('')
const tripTimeFilter     = ref('')

const timeSlots = [
  { value: '',          label: 'Tất cả' },
  { value: 'morning',   label: '🌅 Sáng (00–12h)' },
  { value: 'afternoon', label: '☀️ Chiều (12–18h)' },
  { value: 'evening',   label: '🌙 Tối (18–24h)' },
]

const uniqueTripOperators = computed(() => [...new Set(trips.value.map(t => t.operator))])

const filteredTrips = computed(() => {
  let list = trips.value
  if (tripFilter.value)         list = list.filter(t => t.status === tripFilter.value)
  if (tripOperatorFilter.value) list = list.filter(t => t.operator === tripOperatorFilter.value)
  if (tripTimeFilter.value) {
    list = list.filter(t => {
      const h = new Date(t.departureTime).getHours()
      if (tripTimeFilter.value === 'morning')   return h >= 0  && h < 12
      if (tripTimeFilter.value === 'afternoon') return h >= 12 && h < 18
      if (tripTimeFilter.value === 'evening')   return h >= 18 && h < 24
      return true
    })
  }
  return list
})

onMounted(loadTrips)
watch(tripTotal, n => emit('total', n), { immediate: true })
// Đổi bộ lọc trạng thái → về trang 1 và tải lại từ server
watch(tripFilter, () => { tripPage.value = 1; loadTrips() })
watch(() => props.sync.key, () => { if (props.sync.source !== 'trips') loadTrips() })

function searchTrips() { tripPage.value = 1; loadTrips() }
function lastPage(total) { return Math.max(1, Math.ceil(total / PAGE_SIZE)) }

async function loadTrips() {
  loading.value = true
  try {
    const res = await adminApi.getTrips({
      page: tripPage.value, size: PAGE_SIZE, q: tripQuery.value || undefined, status: tripFilter.value || undefined,
    })
    trips.value = res.data.items
    tripTotal.value = res.data.total
    // Xoá bản ghi cuối của trang cuối → lùi về trang trước
    if (!trips.value.length && tripPage.value > 1) { tripPage.value = lastPage(tripTotal.value); return loadTrips() }
  }
  catch { trips.value = [] }
  finally { loading.value = false }
}

function openAddTrip() {
  editingTrip.value = null
  showTripModal.value = true
}

function openEditTrip(trip) {
  editingTrip.value = trip
  showTripModal.value = true
}

function onTripSaved(trip, isNew) {
  if (isNew) {
    loadTrips()
  } else {
    const idx = trips.value.findIndex(t => t.id === trip.id)
    if (idx !== -1) trips.value.splice(idx, 1, trip)
  }
  emit('trips-changed', 'trips')  // tab Nhà xe cập nhật số chuyến / chi tiết
}

async function assignDriver(tripId, driverId) {
  try {
    await adminApi.updateTrip(tripId, { assignedDriverId: driverId ? Number(driverId) : null })
    const trip = trips.value.find(t => t.id === tripId)
    if (trip) {
      trip.assignedDriverId = driverId ? Number(driverId) : null
      const driver = props.drivers.find(d => d.id == driverId)
      trip.assignedDriverName = driver?.fullName || null
    }
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi phân công tài xế')
  }
}

async function toggleTripStatus(trip) {
  const newStatus = trip.status === 'OPEN' ? 'CLOSED' : 'OPEN'
  togglingId.value = trip.id
  try {
    await adminApi.updateTrip(trip.id, { status: newStatus })
    trip.status = newStatus
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi thay đổi trạng thái')
  } finally { togglingId.value = null }
}

async function deleteTrip(trip) {
  const confirmMsg = ui.t.admin.confirmDelete.replace('#ID', `#${trip.id}`)
  if (!confirm(confirmMsg)) return
  try {
    await adminApi.deleteTrip(trip.id)
    loadTrips()
    emit('trips-changed', 'trips')
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi xóa chuyến')
  }
}
</script>
