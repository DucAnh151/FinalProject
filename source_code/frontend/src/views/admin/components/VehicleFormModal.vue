<template>
  <BaseModal v-if="ready" title="Thêm Xe Mới" max-width="460px" @close="emit('close')">
    <form @submit.prevent="submitVehicleForm" class="modal-form">
      <!-- Nhà xe -->
      <div class="form-row">
        <label class="form-label">Nhà xe *</label>
        <select v-model="vehicleForm.operatorId" class="form-select" required id="veh-form-operator">
          <option value="">-- Chọn nhà xe --</option>
          <option v-for="o in operators" :key="o.id" :value="o.id">{{ o.name }}</option>
        </select>
      </div>
      <!-- Loại xe -->
      <div class="form-row">
        <label class="form-label">Loại xe *</label>
        <input
          v-model="vehicleForm.vehicleTypeName"
          type="text"
          class="form-input"
          required
          placeholder="VD: Limousine 16, Giường nằm 40..."
          id="veh-form-type"
        />
        <span style="font-size:0.75rem;color:var(--muted);margin-top:0.25rem">
          Nhập tên loại xe mới hoặc tên đã có. Hệ thống tự tạo nếu chưa tồn tại.
        </span>
      </div>

      <div class="form-row">
        <label class="form-label">Số ghế *</label>
        <input
          v-model.number="vehicleForm.totalSeats"
          type="number"
          min="1"
          max="60"
          class="form-input"
          required
          placeholder="VD: 16, 34, 40..."
          id="veh-form-seats"
        />
        <span style="font-size:0.75rem;color:var(--muted);margin-top:0.25rem">
          Số ghế sẽ được dùng để tạo sơ đồ chọn ghế cho khách hàng.
        </span>
      </div>
      <!-- Biển số -->
      <div class="form-row">
        <label class="form-label">Biển số xe *</label>
        <input v-model="vehicleForm.licensePlate" type="text" class="form-input" required
          placeholder="VD: 51B-123.45" id="veh-form-plate"
          style="text-transform:uppercase"/>
      </div>
      <!-- Tên xe -->
      <div class="form-row">
        <label class="form-label">Tên xe (tùy chọn)</label>
        <input v-model="vehicleForm.name" type="text" class="form-input"
          placeholder="VD: Giường nằm VIP" id="veh-form-name"/>
      </div>
      <p v-if="vehFormError" class="form-error">{{ vehFormError }}</p>
      <div class="modal-actions">
        <button type="button" class="btn-cancel" @click="emit('close')">Hủy</button>
        <button type="submit" class="btn-save" :disabled="savingVehicle" id="btn-save-vehicle">
          {{ savingVehicle ? 'Đang lưu...' : 'Thêm xe' }}
        </button>
      </div>
    </form>
  </BaseModal>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import * as adminApi from '@/domains/pam/admin'
import BaseModal from '@/components/BaseModal/BaseModal.vue'

// Modal thêm xe — dùng ở tab Nhà xe và trong form Thêm/Sửa chuyến.
// Mở modal sau khi tải xong danh sách loại xe (để so trùng tên loại xe khi lưu).
const props = defineProps({
  operators:  { type: Array, default: () => [] },
  operatorId: { type: [Number, String], default: '' },
})
const emit = defineEmits(['close', 'saved'])

const ready = ref(false)
const savingVehicle = ref(false)
const vehFormError = ref('')
const vehicleTypes = ref([])
const vehicleForm = ref({
  operatorId: props.operatorId || '', vehicleTypeId: '', vehicleTypeName: '', licensePlate: '', name: '', totalSeats: 16,
})

onMounted(async () => {
  try {
    const res = await adminApi.getVehicleTypes()
    vehicleTypes.value = res.data
  } catch { vehicleTypes.value = [] }
  ready.value = true
})

async function submitVehicleForm() {
  vehFormError.value = ''
  const f = vehicleForm.value
  if (!f.operatorId || !f.vehicleTypeName?.trim() || !f.licensePlate?.trim()) {
    vehFormError.value = 'Vui lòng điền đầy đủ thông tin bắt buộc'
    return
  }
  if (!f.totalSeats || f.totalSeats < 1 || f.totalSeats > 60) {
    vehFormError.value = 'Số ghế phải từ 1 đến 60'
    return
  }
  savingVehicle.value = true
  try {
    // Tìm hoặc tạo vehicle type theo tên
    let vehicleTypeId = null
    const existing = vehicleTypes.value.find(
      t => t.name.toLowerCase().trim() === f.vehicleTypeName.toLowerCase().trim()
    )
    if (existing && existing.totalSeats === f.totalSeats) {
      // Trùng tên VÀ trùng số ghế → dùng lại
      vehicleTypeId = existing.id
    } else if (existing && existing.totalSeats !== f.totalSeats) {
      // Trùng tên nhưng khác số ghế → tạo loại xe mới với tên khác một chút
      const vtRes = await adminApi.createVehicleType({
        name: `${f.vehicleTypeName.trim()} (${f.totalSeats} ghế)`,
        totalSeats: f.totalSeats,
        floors: f.totalSeats > 20 ? 2 : 1,
      })
      vehicleTypeId = vtRes.data.id
      vehicleTypes.value.push(vtRes.data)
    } else {
      // Tạo mới vehicle type
      const vtRes = await adminApi.createVehicleType({
        name: f.vehicleTypeName.trim(),
        totalSeats: f.totalSeats,
        floors: f.totalSeats > 20 ? 2 : 1,
      })
      vehicleTypeId = vtRes.data.id
      vehicleTypes.value.push(vtRes.data)
    }

    const res = await adminApi.createVehicle({
      operatorId:    Number(f.operatorId),
      vehicleTypeId: vehicleTypeId,
      licensePlate:  f.licensePlate.trim(),
      name:          f.name?.trim() || null,
    })
    emit('saved', res.data, Number(f.operatorId))
    emit('close')
  } catch (e) {
    vehFormError.value = e.response?.data?.error || 'Lỗi khi thêm xe'
  } finally {
    savingVehicle.value = false
  }
}
</script>
