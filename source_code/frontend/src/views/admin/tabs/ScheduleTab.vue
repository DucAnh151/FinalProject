<template>
  <div>
    <div class="tab-head">
      <span class="tab-title">{{ t.title }}</span>
      <button type="button" class="btn-primary" @click="openCreate">{{ t.add }}</button>
    </div>
    <p class="tab-note">{{ t.note }}</p>

    <div v-if="message" :class="['alert', messageError ? 'alert-error' : 'alert-ok']">{{ message }}</div>

    <div class="table-wrap">
      <table>
        <thead><tr>
          <th>{{ t.route }}</th>
          <th>{{ t.operator }} / {{ t.vehicle }}</th>
          <th>{{ t.time }}</th>
          <th>{{ t.days }}</th>
          <th>{{ t.price }}</th>
          <th>{{ t.driver }}</th>
          <th>{{ t.valid }}</th>
          <th>{{ t.status }}</th>
          <th style="width:150px">···</th>
        </tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="9" class="empty">{{ t.loading }}</td></tr>
          <tr v-else-if="!schedules.length"><td colspan="9" class="empty">{{ t.empty }}</td></tr>
          <tr v-for="s in schedules" :key="s.id">
            <td><strong>{{ s.route }}</strong></td>
            <td>{{ s.operator }}<div class="sub">{{ s.vehicle }}</div></td>
            <td class="mono">{{ s.departureTime }}</td>
            <td>{{ dayLabels(s.daysOfWeek) }}</td>
            <td class="mono">{{ s.priceOverride != null ? s.priceOverride.toLocaleString('vi-VN') + 'đ' : t.basePrice }}</td>
            <td>{{ driverName(s.assignedDriverId) }}</td>
            <td class="mono sub">{{ s.validFrom || '…' }} → {{ s.validTo || '…' }}</td>
            <td>
              <span :class="['badge', s.isActive ? 'badge-on' : 'badge-off']">{{ s.isActive ? t.on : t.off }}</span>
            </td>
            <td>
              <div class="actions">
                <button type="button" class="act" :title="t.edit" @click="openEdit(s)">✏️</button>
                <button type="button" class="act" :title="t.generate" :disabled="!s.isActive || busyId === s.id"
                  @click="generate(s)">{{ busyId === s.id ? '…' : '⚙️' }}</button>
                <button type="button" class="act" :title="s.isActive ? t.turnOff : t.turnOn" @click="toggleActive(s)">
                  {{ s.isActive ? '🔒' : '🔓' }}
                </button>
                <button type="button" class="act" :title="t.remove" @click="remove(s)">🗑️</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Form tạo / sửa -->
    <Teleport to="body">
      <div v-if="showModal" class="modal-overlay" @click.self="showModal = false">
        <div class="modal-box" role="dialog">
          <div class="modal-header">
            <h2 class="modal-title">{{ editing ? t.editTitle : t.addTitle }}</h2>
            <button type="button" class="modal-close" @click="showModal = false">✕</button>
          </div>
          <form class="modal-body" @submit.prevent="save">
            <div v-if="formError" class="alert alert-error">{{ formError }}</div>

            <label>{{ t.route }} *
              <select v-model="form.routeId" required>
                <option value="">—</option>
                <option v-for="r in routes" :key="r.id" :value="r.id">{{ r.origin }} → {{ r.destination }}</option>
              </select>
            </label>
            <label>{{ t.operator }} *
              <select v-model="form.operatorId" required @change="form.vehicleId = ''">
                <option value="">—</option>
                <option v-for="o in operators" :key="o.id" :value="o.id">{{ o.name }}</option>
              </select>
            </label>
            <label>{{ t.vehicle }} *
              <select v-model="form.vehicleId" required>
                <option value="">—</option>
                <option v-for="v in vehiclesOfOperator" :key="v.id" :value="v.id">{{ v.name }} ({{ v.licensePlate }})</option>
              </select>
            </label>
            <label>{{ t.time }} *
              <input v-model="form.departureTime" type="time" required />
            </label>

            <div class="field-group">
              <span class="field-label">{{ t.days }} *</span>
              <div class="day-row">
                <label v-for="d in DAYS" :key="d.value" class="day-chip">
                  <input v-model="form.daysOfWeek" type="checkbox" :value="d.value" /> {{ d.label }}
                </label>
              </div>
            </div>

            <label>{{ t.price }}
              <input v-model="form.priceOverride" type="number" min="0" step="1000" :placeholder="t.basePrice" />
            </label>
            <label>{{ t.driver }}
              <select v-model="form.assignedDriverId">
                <option value="">{{ t.noDriver }}</option>
                <option v-for="d in drivers" :key="d.id" :value="d.id">{{ d.fullName }}</option>
              </select>
            </label>
            <div class="two-col">
              <label>{{ t.validFrom }}<input v-model="form.validFrom" type="date" /></label>
              <label>{{ t.validTo }}<input v-model="form.validTo" type="date" /></label>
            </div>
            <label class="check-row"><input v-model="form.isActive" type="checkbox" /> {{ t.active }}</label>

            <div class="modal-actions">
              <button type="button" class="btn-ghost" @click="showModal = false">{{ t.cancel }}</button>
              <button type="submit" class="btn-primary" :disabled="saving">{{ saving ? t.saving : t.save }}</button>
            </div>
          </form>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'

// BR-21: quản lý lịch chạy cố định; backend tự sinh chuyến trước 60 ngày (khi khởi động + 00:05 hằng ngày).
const props = defineProps({
  drivers: { type: Array, default: () => [] },
})

const ui = useUiStore()
const t = computed(() => ui.t.scheduleTab)

const DAYS = computed(() => t.value.dayNames.map((label, i) => ({ value: i + 1, label })))

const schedules  = ref([])
const routes     = ref([])
const operators  = ref([])
const vehicles   = ref([])
const loading    = ref(false)
const busyId     = ref(null)
const message    = ref('')
const messageError = ref(false)

const showModal = ref(false)
const editing   = ref(null)
const saving    = ref(false)
const formError = ref('')
const form = ref(emptyForm())

const vehiclesOfOperator = computed(() =>
  vehicles.value.filter(v => String(v.operatorId) === String(form.value.operatorId)))

function emptyForm() {
  return {
    routeId: '', operatorId: '', vehicleId: '', departureTime: '08:00',
    daysOfWeek: [1, 2, 3, 4, 5, 6, 7], priceOverride: '', assignedDriverId: '',
    validFrom: '', validTo: '', isActive: true,
  }
}

function notify(text, isError = false) {
  message.value = text
  messageError.value = isError
}

function dayLabels(days) {
  if (days.length === 7) return t.value.everyDay
  return days.map(d => t.value.dayNames[d - 1]).join(', ')
}

function driverName(id) {
  if (!id) return '—'
  return props.drivers.find(d => d.id === id)?.fullName || `#${id}`
}

async function loadSchedules() {
  loading.value = true
  try {
    schedules.value = (await adminApi.getSchedules()).data
  } catch (e) {
    schedules.value = []
    notify(e.response?.data?.error || t.value.loadFailed, true)
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  try {
    const [r, o, v] = await Promise.all([adminApi.getRoutes(), adminApi.getOperators(), adminApi.getVehicles()])
    routes.value = r.data
    operators.value = o.data
    vehicles.value = v.data
  } catch (e) {
    notify(e.response?.data?.error || t.value.loadFailed, true)
  }
}

function openCreate() {
  editing.value = null
  formError.value = ''
  form.value = emptyForm()
  showModal.value = true
}

function openEdit(s) {
  editing.value = s
  formError.value = ''
  form.value = {
    routeId: s.routeId, operatorId: s.operatorId, vehicleId: s.vehicleId, departureTime: s.departureTime,
    daysOfWeek: [...s.daysOfWeek], priceOverride: s.priceOverride ?? '', assignedDriverId: s.assignedDriverId ?? '',
    validFrom: s.validFrom || '', validTo: s.validTo || '', isActive: s.isActive,
  }
  showModal.value = true
}

function toPayload(f) {
  return {
    routeId: Number(f.routeId),
    operatorId: Number(f.operatorId),
    vehicleId: Number(f.vehicleId),
    departureTime: f.departureTime,
    daysOfWeek: [...f.daysOfWeek].sort((a, b) => a - b),
    priceOverride: f.priceOverride !== '' && f.priceOverride !== null ? Number(f.priceOverride) : null,
    assignedDriverId: f.assignedDriverId ? Number(f.assignedDriverId) : null,
    isActive: f.isActive,
    validFrom: f.validFrom || null,
    validTo: f.validTo || null,
  }
}

async function save() {
  formError.value = ''
  if (!form.value.daysOfWeek.length) { formError.value = t.value.errDays; return }
  saving.value = true
  try {
    const payload = toPayload(form.value)
    if (editing.value) await adminApi.updateSchedule(editing.value.id, payload)
    else await adminApi.createSchedule(payload)
    showModal.value = false
    notify(editing.value ? t.value.saved : t.value.created)
    await loadSchedules()
  } catch (e) {
    formError.value = e.response?.data?.error || t.value.saveFailed
  } finally {
    saving.value = false
  }
}

async function toggleActive(s) {
  try {
    await adminApi.updateSchedule(s.id, { ...toPayload({ ...s, assignedDriverId: s.assignedDriverId ?? '', priceOverride: s.priceOverride ?? '' }), isActive: !s.isActive })
    await loadSchedules()
  } catch (e) {
    notify(e.response?.data?.error || t.value.saveFailed, true)
  }
}

async function generate(s) {
  busyId.value = s.id
  try {
    const res = await adminApi.generateScheduleTrips(s.id)
    notify(t.value.generated.replace('#N', res.data.generated))
  } catch (e) {
    notify(e.response?.data?.error || t.value.generateFailed, true)
  } finally {
    busyId.value = null
  }
}

async function remove(s) {
  if (!confirm(t.value.confirmDelete)) return
  try {
    await adminApi.deleteSchedule(s.id)
    notify(t.value.deleted)
    await loadSchedules()
  } catch (e) {
    notify(e.response?.data?.error || t.value.deleteFailed, true)
  }
}

onMounted(() => {
  loadSchedules()
  loadOptions()
})
</script>

<style scoped>
.tab-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.5rem; }
.tab-title { font-weight: 700; font-size: 1.05rem; color: var(--text); }
.tab-note { font-size: 0.8rem; color: var(--muted); margin: 0 0 1rem; }
.sub { font-size: 0.72rem; color: var(--muted); }
.mono { font-family: monospace; font-size: 0.8rem; }
.empty { text-align: center; padding: 1.5rem; color: var(--muted); }

.table-wrap { overflow-x: auto; border: 1.5px solid var(--line); border-radius: 10px; background: var(--panel); }
table { width: 100%; border-collapse: collapse; font-size: 0.85rem; }
th, td { padding: 0.65rem 0.85rem; text-align: left; border-bottom: 1px solid var(--line); color: var(--text); }
th { font-size: 0.72rem; text-transform: uppercase; letter-spacing: 0.5px; color: var(--muted); }

.badge { padding: 0.15rem 0.55rem; border-radius: 10px; font-size: 0.72rem; font-weight: 600; }
.badge-on { background: rgba(45, 122, 79, 0.15); color: #2d7a4f; }
.badge-off { background: rgba(192, 57, 43, 0.12); color: #c0392b; }
.actions { display: flex; gap: 0.3rem; }
.act { border: 1px solid var(--line); background: var(--panel); border-radius: 6px; cursor: pointer; padding: 0.25rem 0.45rem; }
.act:disabled { opacity: 0.4; cursor: not-allowed; }

.btn-primary {
  background: var(--accent); color: #fff; border: none; border-radius: 8px;
  padding: 0.5rem 1.1rem; font-size: 0.85rem; font-weight: 700; cursor: pointer; font-family: inherit;
}
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-ghost {
  background: transparent; color: var(--text); border: 1.5px solid var(--line); border-radius: 8px;
  padding: 0.5rem 1.1rem; font-size: 0.85rem; cursor: pointer; font-family: inherit;
}

.alert { padding: 0.65rem 0.9rem; border-radius: 8px; font-size: 0.83rem; margin-bottom: 1rem; }
.alert-ok { background: #edf7f1; color: #2d7a4f; border: 1px solid #b8dfc8; }
.alert-error { background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }

.modal-overlay {
  position: fixed; inset: 0; background: rgba(0, 0, 0, 0.55); display: flex;
  align-items: center; justify-content: center; z-index: 300; padding: 1rem;
}
.modal-box {
  background: var(--panel); color: var(--text); border-radius: 12px; width: 100%; max-width: 520px;
  max-height: 90vh; overflow-y: auto; box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}
.modal-header { display: flex; align-items: center; justify-content: space-between; padding: 1rem 1.25rem; border-bottom: 1px solid var(--line); }
.modal-title { margin: 0; font-size: 1.05rem; }
.modal-close { background: none; border: none; font-size: 1rem; cursor: pointer; color: var(--muted); }
.modal-body { display: flex; flex-direction: column; gap: 0.85rem; padding: 1.25rem; }
.modal-body label { display: flex; flex-direction: column; gap: 0.3rem; font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.modal-body input, .modal-body select {
  border: 1.5px solid var(--line); border-radius: 7px; padding: 0.5rem 0.75rem; font-size: 0.88rem;
  background: var(--input-bg); color: var(--text); font-family: inherit;
}
.field-group { display: flex; flex-direction: column; gap: 0.3rem; }
.field-label { font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.day-row { display: flex; flex-wrap: wrap; gap: 0.4rem; }
.modal-body .day-chip { flex-direction: row; align-items: center; gap: 0.3rem; font-weight: 500; color: var(--text); }
.modal-body .day-chip input { padding: 0; }
.modal-body .check-row { flex-direction: row; align-items: center; gap: 0.5rem; color: var(--text); font-weight: 500; }
.modal-body .check-row input { padding: 0; }
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 0.75rem; }
.modal-actions { display: flex; justify-content: flex-end; gap: 0.6rem; margin-top: 0.5rem; }
</style>
