<template>
  <BaseModal :title="trip ? ui.t.admin.editTrip : ui.t.admin.newTrip" @close="emit('close')">
    <div v-if="loadingFormData" class="modal-loading">{{ ui.t.admin.loadingForm }}</div>
    <form v-else @submit.prevent="submitTripForm" class="modal-form">
      <div class="form-row">
        <label class="form-label">{{ ui.t.admin.formRoute }}</label>
        <select v-model="tripForm.routeId" class="form-select" required id="trip-form-route">
          <option value="">{{ ui.t.admin.chooseRoute }}</option>
          <option v-for="r in formRoutes" :key="r.id" :value="r.id">
            {{ r.origin }} → {{ r.destination }} ({{ formatPrice(r.basePrice) }})
          </option>
        </select>
      </div>
      <div class="form-row">
        <label class="form-label">{{ ui.t.admin.formOperator }}</label>
        <select v-model="tripForm.operatorId" class="form-select" required id="trip-form-operator"
          @change="tripForm.vehicleId = ''">
          <option value="">{{ ui.t.admin.chooseOperator }}</option>
          <option v-for="o in formOperators" :key="o.id" :value="o.id">{{ o.name }}</option>
        </select>
      </div>
      <div class="form-row">
        <label class="form-label">{{ ui.t.admin.formVehicle }}</label>
        <select v-model="tripForm.vehicleId" class="form-select" required id="trip-form-vehicle">
          <option value="">{{ ui.t.admin.chooseVehicle }}</option>
          <option v-for="v in filteredFormVehicles" :key="v.id" :value="v.id">
            {{ v.name }} — {{ v.vehicleType }} ({{ v.totalSeats }} ghế)
          </option>
        </select>
        <!-- Thông báo khi nhà xe đã chọn nhưng chưa có xe -->
        <div v-if="tripForm.operatorId && filteredFormVehicles.length === 0"
          class="vehicle-empty-hint">
          ⚠️ Nhà xe này chưa có xe nào.
          <button type="button" class="link-btn"
            @click="openAddVehicleFromTrip()">
            + Thêm xe ngay
          </button>
        </div>
      </div>
      <div class="form-row-2">
        <div class="form-col">
          <label class="form-label">{{ ui.t.admin.formDeparture }}</label>
          <input v-model="tripForm.departureTime" type="datetime-local" class="form-input" required id="trip-form-departure"/>
        </div>
        <div class="form-col">
          <label class="form-label">{{ ui.t.admin.formArrival }}</label>
          <input v-model="tripForm.arrivalTime" type="datetime-local" class="form-input" required id="trip-form-arrival"/>
        </div>
      </div>
      <div class="form-row">
        <label class="form-label">{{ ui.t.admin.formPrice }}</label>
        <input v-model="tripForm.priceOverride" type="number" min="0" step="1000"
          class="form-input" :placeholder="ui.t.admin.formPricePlaceholder" id="trip-form-price"/>
      </div>
      <p v-if="formError" class="form-error">{{ formError }}</p>
      <div class="modal-actions">
        <button type="button" class="btn-cancel" @click="emit('close')">{{ ui.t.admin.cancel }}</button>
        <button type="submit" class="btn-save" :disabled="savingTrip" id="btn-save-trip">
          {{ savingTrip ? ui.t.admin.saving : ui.t.admin.saveTrip }}
        </button>
      </div>
    </form>
    <VehicleFormModal v-if="showVehicleModal" :operators="formOperators" :operator-id="tripForm.operatorId"
      @close="showVehicleModal = false" @saved="onVehicleSaved" />
  </BaseModal>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import BaseModal from '@/components/BaseModal/BaseModal.vue'
import VehicleFormModal from './VehicleFormModal.vue'

// Modal thêm / sửa chuyến — dùng ở tab Chuyến xe (thêm + sửa) và tab Nhà xe (thêm chuyến cho nhà xe đang chọn).
const props = defineProps({
  trip:       { type: Object, default: null },            // chuyến đang sửa; null = thêm mới
  operatorId: { type: [Number, String], default: '' },    // nhà xe điền sẵn khi thêm mới
})
const emit = defineEmits(['close', 'saved'])

const ui = useUiStore()
const { formatPrice } = useFormat()

const savingTrip      = ref(false)
const loadingFormData = ref(false)
const formError       = ref('')
const formRoutes      = ref([])
const formVehicles    = ref([])
const formOperators   = ref([])
const showVehicleModal = ref(false)

const tripForm = ref(initialForm())

const filteredFormVehicles = computed(() => {
  if (!tripForm.value.operatorId) return formVehicles.value
  return formVehicles.value.filter(v => v.operatorId == tripForm.value.operatorId)
})

function toLocal(dt) {
  if (!dt) return ''
  const d = new Date(dt)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function initialForm() {
  const trip = props.trip
  if (!trip) {
    return {
      routeId: '', operatorId: props.operatorId || '', vehicleId: '',
      departureTime: '', arrivalTime: '', priceOverride: '',
    }
  }
  return {
    routeId:       trip.routeId    || '',
    operatorId:    trip.operatorId || '',
    vehicleId:     trip.vehicleId  || '',
    departureTime: toLocal(trip.departureTime),
    arrivalTime:   toLocal(trip.arrivalTime),
    priceOverride: trip.priceOverride ?? '',
  }
}

onMounted(loadFormData)

async function loadFormData() {
  loadingFormData.value = true
  try {
    const [rRes, vRes, oRes] = await Promise.all([
      adminApi.getRoutes(),
      adminApi.getVehicles(),
      adminApi.getOperators(),
    ])
    formRoutes.value    = rRes.data
    formVehicles.value  = vRes.data
    formOperators.value = oRes.data
  } catch (e) {
    formError.value = 'Không tải được dữ liệu form'
  } finally {
    loadingFormData.value = false
  }
}

// Xe vừa thêm từ form chuyến → đưa vào danh sách và chọn luôn
function onVehicleSaved(vehicle) {
  formVehicles.value.push(vehicle)
  tripForm.value.vehicleId = vehicle.id
}

function openAddVehicleFromTrip() {
  showVehicleModal.value = true
}

async function submitTripForm() {
  formError.value = ''
  const f = tripForm.value
  if (!f.routeId || !f.operatorId || !f.vehicleId || !f.departureTime || !f.arrivalTime) {
    formError.value = ui.t.admin.errRequired; return
  }
  if (new Date(f.arrivalTime) <= new Date(f.departureTime)) {
    formError.value = ui.t.admin.errArrival; return
  }
  savingTrip.value = true
  try {
    const payload = {
      routeId:       Number(f.routeId),
      operatorId:    Number(f.operatorId),
      vehicleId:     Number(f.vehicleId),
      departureTime: new Date(f.departureTime).toISOString(),
      arrivalTime:   new Date(f.arrivalTime).toISOString(),
      priceOverride: f.priceOverride !== '' && f.priceOverride !== null ? Number(f.priceOverride) : null,
    }
    const res = props.trip
      ? await adminApi.updateTrip(props.trip.id, payload)
      : await adminApi.createTrip(payload)
    emit('saved', res.data, !props.trip)
    emit('close')
  } catch (e) {
    formError.value = e.response?.data?.error || 'Lỗi khi lưu chuyến'
  } finally {
    savingTrip.value = false
  }
}
</script>

<style scoped>
.vehicle-empty-hint {
  display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;
  font-size: 0.8rem; color: var(--muted);
  background: rgba(240,165,0,0.08);
  border: 1px solid rgba(240,165,0,0.25);
  border-radius: 7px;
  padding: 0.5rem 0.85rem;
  margin-top: 0.35rem;
}
.link-btn {
  background: none; border: none; color: var(--accent);
  font-size: 0.82rem; font-weight: 700; cursor: pointer;
  padding: 0; text-decoration: underline; font-family: inherit;
}
.link-btn:hover { color: var(--accent-hover, #c94d24); }
</style>
