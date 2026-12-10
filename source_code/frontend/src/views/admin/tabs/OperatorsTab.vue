<template>
  <div class="adm-tab">
    <div class="section-header">
      <span class="section-title">{{ ui.t.admin.operatorsTitle }}</span>
      <button class="btn-add-trip" @click="openAddOperator" id="btn-add-operator">
        {{ ui.t.admin.addOperator }}
      </button>
    </div>

    <!-- Grid cards -->
    <div v-if="loadingOperators" class="loading">{{ ui.t.admin.loading }}</div>
    <div v-else-if="!operators.length" class="loading">{{ ui.t.admin.noData }}</div>
    <div v-else class="op-grid">
      <div v-for="op in operators" :key="op.id"
        :class="['op-card', { 'op-card-selected': selectedOperator?.id === op.id, 'op-inactive': !op.isActive }]"
        @click="selectOperator(op)" :id="`op-card-${op.id}`">
        <div class="op-card-header">
          <span class="op-name">{{ op.name }}</span>
          <span :class="['badge', op.isActive ? 'badge-open' : 'badge-cancelled']">
            {{ op.isActive ? 'Active' : 'Inactive' }}
          </span>
        </div>
        <div class="op-meta">
          <span class="op-meta-item">📞 {{ op.hotline || '—' }}</span>
          <span class="op-meta-item">⭐ {{ op.rating ?? '—' }}</span>
        </div>
        <div class="op-stats-row">
          <span class="op-stat">🚌 {{ op.tripCount }} chuyến</span>
          <span class="op-stat">🚐 {{ op.vehicleCount }} xe</span>
        </div>
      </div>
    </div>

    <!-- Detail panel -->
    <div v-if="selectedOperator" class="op-detail" id="op-detail-panel">
      <!-- Header -->
      <div class="op-detail-header">
        <div class="op-detail-title-row">
          <button class="btn-back-op" @click="selectedOperator = null" title="Đóng">✕</button>
          <span class="op-detail-name">{{ selectedOperator.name }}</span>
          <span :class="['badge', selectedOperator.isActive ? 'badge-open' : 'badge-cancelled']" style="margin-left:0.5rem">
            {{ selectedOperator.isActive ? 'Active' : 'Inactive' }}
          </span>
        </div>
        <div class="op-detail-actions">
          <button class="act-btn act-edit" :title="ui.t.admin.editOperator"
            @click="openEditOperator(selectedOperator)">✏️</button>
          <button :class="['act-btn', selectedOperator.isActive ? 'act-close' : 'act-open']"
            :title="selectedOperator.isActive ? ui.t.admin.deactivate : ui.t.admin.activate"
            @click="toggleOperatorStatus(selectedOperator)">
            {{ selectedOperator.isActive ? '🔒' : '🔓' }}
          </button>
        </div>
      </div>

      <!-- Mini-tab bar -->
      <div class="op-mini-tab-bar">
        <button v-for="mt in operatorMiniTabs" :key="mt.key"
          :class="['op-mini-tab', { active: operatorDetailTab === mt.key }]"
          @click="operatorDetailTab = mt.key">
          {{ mt.label }}
          <span v-if="mt.count !== undefined" class="mini-tab-count">({{ mt.count }})</span>
        </button>
      </div>

      <!-- Mini-tab: Thông tin -->
      <div v-if="operatorDetailTab === 'info'" class="op-detail-body">
        <div class="op-info-grid">
          <div class="op-info-item">
            <span class="op-info-label">Tên nhà xe</span>
            <span class="op-info-val">{{ selectedOperator.name }}</span>
          </div>
          <div class="op-info-item">
            <span class="op-info-label">Hotline</span>
            <span class="op-info-val">{{ selectedOperator.hotline || '—' }}</span>
          </div>
          <div class="op-info-item">
            <span class="op-info-label">Đánh giá</span>
            <span class="op-info-val">⭐ {{ selectedOperator.rating ?? '—' }}</span>
          </div>
          <div class="op-info-item">
            <span class="op-info-label">Số chuyến</span>
            <span class="op-info-val">{{ selectedOperator.tripCount }}</span>
          </div>
          <div class="op-info-item">
            <span class="op-info-label">Số xe</span>
            <span class="op-info-val">{{ selectedOperator.vehicleCount }}</span>
          </div>
          <div class="op-info-item full-span">
            <span class="op-info-label">Mô tả</span>
            <span class="op-info-val">{{ selectedOperator.description || '—' }}</span>
          </div>
        </div>
      </div>

      <!-- Mini-tab: Xe -->
      <div v-else-if="operatorDetailTab === 'vehicles'" class="op-detail-body">
        <div class="op-trips-toolbar" style="margin-bottom:0.75rem">
          <span class="result-count"><strong>{{ opDetailVehicles.length }}</strong> xe</span>
          <button class="btn-add-trip" style="font-size:0.78rem;padding:0.38rem 0.9rem"
            @click="openAddVehicle(selectedOperator)">
            + Thêm xe
          </button>
        </div>
        <div v-if="loadingOpDetail" class="loading">{{ ui.t.admin.loading }}</div>
        <div v-else-if="!opDetailVehicles.length" class="op-empty-vehicle">
          <span>🚐 Chưa có xe nào</span>
          <button class="btn-add-trip" style="font-size:0.78rem;padding:0.38rem 0.9rem"
            @click="openAddVehicle(selectedOperator)">+ Thêm xe ngay</button>
        </div>
        <div v-else class="table-wrap">
          <table>
            <thead><tr>
              <th>ID</th><th>Tên / Biển số</th><th>Loại xe</th><th>Tổng ghế</th><th style="width:52px">　</th>
            </tr></thead>
            <tbody>
              <tr v-for="v in opDetailVehicles" :key="v.id">
                <td class="mono">#{{ v.id }}</td>
                <td>
                  <strong>{{ v.name }}</strong><br>
                  <span class="mono" style="font-size:0.75rem;color:var(--muted)">{{ v.licensePlate }}</span>
                </td>
                <td>{{ v.vehicleType }}</td>
                <td class="mono">{{ v.totalSeats }} ghế</td>
                <td>
                  <button class="act-btn act-delete" title="Xóa xe"
                    @click="deleteVehicle(v, selectedOperator)">🗑️</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Mini-tab: Chuyến đi -->
      <div v-else-if="operatorDetailTab === 'trips'" class="op-detail-body">
        <div class="op-trips-toolbar">
          <span class="result-count">
            <strong>{{ opDetailTrips.length }}</strong> chuyến gần nhất
          </span>
          <button class="btn-add-trip" style="font-size:0.78rem;padding:0.38rem 0.9rem"
            @click="openAddTripForOperator(selectedOperator)">
            + Thêm chuyến
          </button>
        </div>
        <div v-if="loadingOpDetail" class="loading">{{ ui.t.admin.loading }}</div>
        <div v-else-if="!opDetailTrips.length" class="loading">Chưa có chuyến nào</div>
        <div v-else class="table-wrap">
          <table>
            <thead><tr>
              <th>ID</th><th>Tuyến</th><th>Khởi hành</th><th>Giá</th><th>Trạng thái</th><th>···</th>
            </tr></thead>
            <tbody>
              <tr v-for="t in opDetailTrips" :key="t.id">
                <td class="mono">#{{ t.id }}</td>
                <td>{{ t.origin }} → {{ t.destination }}</td>
                <td class="mono">{{ formatDateTime(t.departureTime) }}</td>
                <td class="mono">{{ formatPrice(t.price) }}</td>
                <td><span :class="['badge', `badge-${t.status.toLowerCase()}`]">{{ t.status }}</span></td>
                <td>
                  <div class="action-btns">
                    <button v-if="t.status === 'OPEN'" class="act-btn act-close"
                      :disabled="togglingId === t.id" @click="toggleTripStatusInDetail(t)">
                      {{ togglingId === t.id ? '…' : '🔒' }}
                    </button>
                    <button v-else-if="t.status === 'CLOSED'" class="act-btn act-open"
                      :disabled="togglingId === t.id" @click="toggleTripStatusInDetail(t)">
                      {{ togglingId === t.id ? '…' : '🔓' }}
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- MODAL: Thêm / Sửa Nhà xe -->
    <BaseModal v-if="showOperatorModal" :title="editingOperator ? ui.t.admin.editOperator : ui.t.admin.newOperator"
      @close="showOperatorModal = false">
      <form @submit.prevent="submitOperatorForm" class="modal-form">
        <div class="form-row">
          <label class="form-label">{{ ui.t.admin.opName }}</label>
          <input v-model="operatorForm.name" type="text" class="form-input" required
            placeholder="VD: Phương Trang" id="op-form-name"/>
        </div>
        <div class="form-row">
          <label class="form-label">{{ ui.t.admin.opHotline }}</label>
          <input v-model="operatorForm.hotline" type="text" class="form-input"
            placeholder="VD: 1900 6067" id="op-form-hotline"/>
        </div>
        <div class="form-row">
          <label class="form-label">{{ ui.t.admin.opDesc }}</label>
          <textarea v-model="operatorForm.description" class="form-input" rows="3"
            placeholder="Mô tả ngắn về nhà xe..." id="op-form-desc"
            style="resize:vertical;min-height:72px"></textarea>
        </div>
        <p v-if="opFormError" class="form-error">{{ opFormError }}</p>
        <div class="modal-actions">
          <button type="button" class="btn-cancel" @click="showOperatorModal = false">{{ ui.t.admin.cancel }}</button>
          <button type="submit" class="btn-save" :disabled="savingOperator" id="btn-save-operator">
            {{ savingOperator ? ui.t.admin.saving : ui.t.admin.saveOperator }}
          </button>
        </div>
      </form>
    </BaseModal>

    <VehicleFormModal v-if="showVehicleModal" :operators="operators" :operator-id="vehicleOperatorId"
      @close="showVehicleModal = false" @saved="onVehicleSaved" />
    <TripFormModal v-if="showTripModal" :operator-id="tripOperatorId"
      @close="showTripModal = false" @saved="onTripSaved" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import BaseModal from '@/components/BaseModal/BaseModal.vue'
import VehicleFormModal from '../components/VehicleFormModal.vue'
import TripFormModal from '../components/TripFormModal.vue'
import './adminTab.css'

// Tab Nhà xe: danh sách + chi tiết (thông tin / xe / chuyến) + CRUD nhà xe, thêm xe, thêm chuyến.
const props = defineProps({
  // Tab Chuyến xe vừa thêm/sửa/xoá chuyến → { key, source }; tải lại số chuyến + chi tiết nhà xe đang mở
  sync: { type: Object, default: () => ({ key: 0, source: '' }) },
})
const emit = defineEmits(['count', 'trips-changed'])

const ui = useUiStore()
const { formatPrice, formatDateTime } = useFormat()

const operators          = ref([])
const selectedOperator   = ref(null)
const operatorDetailTab  = ref('info')
const opDetailVehicles   = ref([])
const opDetailTrips      = ref([])
const loadingOperators   = ref(false)
const loadingOpDetail    = ref(false)
const togglingId         = ref(null)

// Modal nhà xe
const showOperatorModal  = ref(false)
const editingOperator    = ref(null)
const savingOperator     = ref(false)
const opFormError        = ref('')
const operatorForm       = ref({ name: '', hotline: '', description: '' })

// Modal xe / chuyến (component riêng)
const showVehicleModal   = ref(false)
const vehicleOperatorId  = ref('')
const showTripModal      = ref(false)
const tripOperatorId     = ref('')

const operatorMiniTabs = computed(() => [
  { key: 'info',     label: ui.t.admin.opInfo },
  { key: 'vehicles', label: ui.t.admin.opVehicles, count: opDetailVehicles.value.length },
  { key: 'trips',    label: ui.t.admin.opTrips,    count: opDetailTrips.value.length },
])

onMounted(loadOperators)
watch(() => operators.value.length, n => emit('count', n), { immediate: true })
watch(() => props.sync.key, () => { if (props.sync.source !== 'operators') refreshAfterTripChange() })

async function loadOperators() {
  loadingOperators.value = true
  try { const res = await adminApi.getOperators(); operators.value = res.data }
  catch { operators.value = [] }
  finally { loadingOperators.value = false }
}

// Cập nhật âm thầm (không bật spinner) số chuyến/xe và chi tiết nhà xe đang mở
async function refreshAfterTripChange() {
  try {
    const res = await adminApi.getOperators()
    operators.value = res.data
    if (selectedOperator.value) {
      const fresh = res.data.find(o => o.id === selectedOperator.value.id)
      if (fresh) selectedOperator.value = fresh
      const detail = await adminApi.getOperatorDetail(selectedOperator.value.id)
      opDetailVehicles.value = detail.data.vehicles
      opDetailTrips.value    = detail.data.trips
    }
  } catch { /* giữ dữ liệu cũ nếu tải lại lỗi */ }
}

async function selectOperator(op) {
  if (selectedOperator.value?.id === op.id) { selectedOperator.value = null; return }
  selectedOperator.value = op
  operatorDetailTab.value = 'info'
  opDetailVehicles.value = []
  opDetailTrips.value = []
  loadOpDetail(op.id)
}

async function loadOpDetail(id) {
  loadingOpDetail.value = true
  try {
    const res = await adminApi.getOperatorDetail(id)
    opDetailVehicles.value = res.data.vehicles
    opDetailTrips.value    = res.data.trips
  } catch { /* giữ danh sách rỗng, UI hiện "chưa có" */ }
  finally { loadingOpDetail.value = false }
}

function openAddOperator() {
  editingOperator.value = null
  opFormError.value = ''
  operatorForm.value = { name: '', hotline: '', description: '' }
  showOperatorModal.value = true
}

function openEditOperator(op) {
  editingOperator.value = op
  opFormError.value = ''
  operatorForm.value = { name: op.name, hotline: op.hotline || '', description: op.description || '' }
  showOperatorModal.value = true
}

async function submitOperatorForm() {
  opFormError.value = ''
  if (!operatorForm.value.name?.trim()) { opFormError.value = 'Tên nhà xe là bắt buộc'; return }
  savingOperator.value = true
  try {
    if (editingOperator.value) {
      const res = await adminApi.updateOperator(editingOperator.value.id, operatorForm.value)
      const idx = operators.value.findIndex(o => o.id === editingOperator.value.id)
      if (idx !== -1) {
        operators.value[idx] = { ...operators.value[idx], ...res.data }
        if (selectedOperator.value?.id === editingOperator.value.id)
          selectedOperator.value = { ...selectedOperator.value, ...res.data }
      }
    } else {
      const res = await adminApi.createOperator(operatorForm.value)
      operators.value.unshift(res.data)
    }
    showOperatorModal.value = false
  } catch (e) {
    opFormError.value = e.response?.data?.error || 'Lỗi khi lưu nhà xe'
  } finally {
    savingOperator.value = false
  }
}

async function toggleOperatorStatus(op) {
  const newActive = !op.isActive
  try {
    await adminApi.updateOperator(op.id, { isActive: newActive })
    op.isActive = newActive
    if (selectedOperator.value?.id === op.id) selectedOperator.value.isActive = newActive
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi thay đổi trạng thái nhà xe')
  }
}

// ── Xe ──
function openAddVehicle(op) {
  vehicleOperatorId.value = op?.id || ''
  showVehicleModal.value = true
}

function onVehicleSaved(vehicle, operatorId) {
  if (selectedOperator.value?.id !== operatorId) return
  opDetailVehicles.value.push(vehicle)
  const op = operators.value.find(o => o.id === operatorId)
  if (op) op.vehicleCount++
}

async function deleteVehicle(vehicle, op) {
  if (!confirm(`Xóa xe ${vehicle.name || vehicle.licensePlate}? Hành động này không thể hoàn tác.`)) return
  try {
    await adminApi.deleteVehicle(vehicle.id)
    opDetailVehicles.value = opDetailVehicles.value.filter(v => v.id !== vehicle.id)
    if (op) {
      const o = operators.value.find(x => x.id === op.id)
      if (o) o.vehicleCount = Math.max(0, o.vehicleCount - 1)
    }
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi xóa xe')
  }
}

// ── Chuyến ──
function openAddTripForOperator(op) {
  tripOperatorId.value = op?.id || ''
  showTripModal.value = true
}

function onTripSaved(trip) {
  // Chuyến mới của nhà xe đang xem → hiện ngay trong chi tiết
  if (selectedOperator.value && trip.operatorId === selectedOperator.value.id) {
    opDetailTrips.value.unshift(trip)
    const op = operators.value.find(o => o.id === selectedOperator.value.id)
    if (op) op.tripCount++
  }
  emit('trips-changed', 'operators')
}

async function toggleTripStatusInDetail(trip) {
  const newStatus = trip.status === 'OPEN' ? 'CLOSED' : 'OPEN'
  togglingId.value = trip.id
  try {
    await adminApi.updateTrip(trip.id, { status: newStatus })
    trip.status = newStatus
    emit('trips-changed', 'operators')  // đồng bộ danh sách ở tab Chuyến xe
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi thay đổi trạng thái')
  } finally { togglingId.value = null }
}
</script>

<style scoped>
.op-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 1rem;
  margin-bottom: 1.5rem;
}
.op-card {
  background: var(--panel);
  border: 1.5px solid var(--line);
  border-radius: 12px;
  padding: 1.1rem 1.25rem;
  cursor: pointer;
  transition: all 0.18s;
}
.op-card:hover {
  border-color: var(--accent);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(232,93,47,0.15);
}
.op-card-selected {
  border-color: var(--accent);
  background: rgba(232,93,47,0.06);
  box-shadow: 0 0 0 3px rgba(232,93,47,0.15);
}
.op-inactive { opacity: 0.55; }
.op-card-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 0.6rem;
}
.op-name {
  font-weight: 700; font-size: 0.95rem; color: var(--text);
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.op-meta {
  display: flex; gap: 0.75rem; margin-bottom: 0.6rem;
}
.op-meta-item { font-size: 0.78rem; color: var(--muted); }
.op-stats-row {
  display: flex; gap: 0.75rem;
  padding-top: 0.6rem;
  border-top: 1px solid var(--line);
}
.op-stat { font-size: 0.78rem; color: var(--muted); }
.op-detail {
  background: var(--panel);
  border: 1.5px solid var(--accent);
  border-radius: 12px;
  overflow: hidden;
  margin-top: 0.5rem;
  animation: slideDown 0.22s ease;
}
@keyframes slideDown {
  from { opacity: 0; transform: translateY(-10px); }
  to   { opacity: 1; transform: none; }
}
.op-detail-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 1rem 1.25rem;
  border-bottom: 1px solid var(--line);
  background: rgba(232,93,47,0.04);
}
.op-detail-title-row {
  display: flex; align-items: center; gap: 0.6rem;
}
.op-detail-name {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 1.2rem; letter-spacing: 1px; color: var(--text);
}
.btn-back-op {
  background: none; border: 1.5px solid var(--line); color: var(--muted);
  border-radius: 6px; width: 28px; height: 28px;
  cursor: pointer; font-size: 0.8rem;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.15s;
}
.btn-back-op:hover { border-color: #c0392b; color: #c0392b; }
.op-detail-actions { display: flex; gap: 0.4rem; }
.op-mini-tab-bar {
  display: flex; gap: 0; border-bottom: 1px solid var(--line);
  padding: 0 1.25rem;
}
.op-mini-tab {
  background: none; border: none; border-bottom: 2.5px solid transparent;
  color: var(--muted); font-size: 0.83rem; font-weight: 600;
  padding: 0.7rem 1rem; cursor: pointer; font-family: inherit;
  transition: all 0.15s;
}
.op-mini-tab:hover { color: var(--text); }
.op-mini-tab.active { color: var(--accent); border-bottom-color: var(--accent); }
.mini-tab-count { font-size: 0.72rem; opacity: 0.7; margin-left: 0.25rem; }
.op-detail-body { padding: 1.25rem; }
.op-info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 1rem;
}
.op-info-item {
  display: flex; flex-direction: column; gap: 0.25rem;
}
.op-info-item.full-span { grid-column: 1 / -1; }
.op-info-label { font-size: 0.7rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.7px; color: var(--muted); }
.op-info-val { font-size: 0.9rem; color: var(--text); }
.op-trips-toolbar {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 0.75rem;
}
.op-empty-vehicle {
  display: flex; align-items: center; justify-content: center;
  gap: 1rem; padding: 2rem;
  background: rgba(255,255,255,0.02);
  border: 1.5px dashed var(--line);
  border-radius: 8px;
  color: var(--muted); font-size: 0.88rem;
}
</style>
