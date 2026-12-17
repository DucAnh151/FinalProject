<template>
  <Teleport to="body">
    <div class="cf-overlay" @click.self="emit('close')">
      <div class="cf-box" role="dialog" aria-modal="true">
        <div class="cf-header">
          <h2 class="cf-title">{{ t.formTitle }} — {{ t.booking }} #{{ booking.bookingId || booking.id }}</h2>
          <button type="button" class="cf-close" @click="emit('close')">✕</button>
        </div>

        <form class="cf-body" @submit.prevent="submit">
          <div v-if="error" class="cf-alert">{{ error }}</div>

          <label>{{ t.type }}
            <select v-model="form.type" required>
              <option v-for="ty in types" :key="ty" :value="ty">{{ t.types[ty] }}</option>
            </select>
          </label>

          <label v-if="isPaidButPending">{{ t.claimedAmount }} *
            <input v-model.number="form.claimedAmount" type="number" min="1" :max="booking.totalAmount" step="1" required />
          </label>

          <label>{{ t.reason }} *
            <textarea v-model.trim="form.reason" rows="4" :maxlength="COMPLAINT_REASON_MAX"
              :placeholder="t.reasonHint" required></textarea>
          </label>

          <div class="cf-field">
            <span class="cf-label">{{ t.image }} {{ isPaidButPending ? t.imageRequired : t.imageOptional }}</span>
            <input ref="fileInput" type="file" accept="image/png,image/jpeg,image/webp" @change="onPickImage" />
            <div v-if="imagePreview" class="cf-preview">
              <img :src="imagePreview" alt="" />
              <button type="button" class="cf-link" @click="clearImage">{{ t.removeImage }}</button>
            </div>
          </div>

          <p class="cf-note">
            {{ t.policyNote }} <RouterLink to="/quy-dinh" target="_blank">{{ t.policyLink }}</RouterLink>.
          </p>

          <div class="cf-actions">
            <button type="button" class="cf-btn-ghost" @click="emit('close')">{{ t.cancel }}</button>
            <button type="submit" class="cf-btn-primary" :disabled="submitting">
              {{ submitting ? t.submitting : t.submit }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, computed, onUnmounted } from 'vue'
import { RouterLink } from 'vue-router'
import { useUiStore } from '@/store/modules/ui'
import { COMPLAINT_REASON_MAX, COMPLAINT_IMAGE_MAX_BYTES } from '@/constants/businessRules'
import * as complaintApi from '@/domains/pam/complaint'
import * as fileApi from '@/domains/pam/file'

// BR-20: khách gửi khiếu nại hoàn tiền cho vé của mình. Các loại cho phép do cha tính (types).
const props = defineProps({
  booking: { type: Object, required: true },
  types:   { type: Array, required: true },
})
const emit = defineEmits(['close', 'submitted'])

const ui = useUiStore()
const t = computed(() => ui.t.complaint)

const IMAGE_TYPES = ['image/png', 'image/jpeg', 'image/webp']

const form = ref({
  type: props.types[0],
  reason: '',
  claimedAmount: props.booking.totalAmount,
})
const fileInput = ref(null)
const imageFile = ref(null)      // file đã chọn, chỉ upload khi gửi khiếu nại
const imagePreview = ref('')     // blob: URL xem trước, phải revoke sau khi dùng
const submitting = ref(false)
const error = ref('')

const isPaidButPending = computed(() => form.value.type === 'PAID_BUT_PENDING')

// Chỉ xem trước tại chỗ; chưa gửi lên server để bỏ form giữa chừng không để lại file thừa trong UPLOAD_DIR
function onPickImage(e) {
  const file = e.target.files?.[0]
  if (!file) return
  error.value = ''
  if (!IMAGE_TYPES.includes(file.type)) {
    error.value = t.value.imageBadType
    clearImage()
    return
  }
  if (file.size > COMPLAINT_IMAGE_MAX_BYTES) {
    error.value = t.value.imageTooBig
    clearImage()
    return
  }
  if (imagePreview.value) URL.revokeObjectURL(imagePreview.value)
  imageFile.value = file
  imagePreview.value = URL.createObjectURL(file)
}

function clearImage() {
  if (imagePreview.value) URL.revokeObjectURL(imagePreview.value)
  imagePreview.value = ''
  imageFile.value = null
  if (fileInput.value) fileInput.value.value = ''
}

onUnmounted(() => {
  if (imagePreview.value) URL.revokeObjectURL(imagePreview.value)
})

async function submit() {
  error.value = ''
  if (isPaidButPending.value && !imageFile.value) {
    error.value = t.value.needImage
    return
  }
  submitting.value = true
  try {
    let imageUrl = null
    if (imageFile.value) {
      const res = await fileApi.uploadImage(imageFile.value)
      imageUrl = res.data.url
    }
    await complaintApi.createComplaint({
      bookingId: props.booking.bookingId || props.booking.id,
      type: form.value.type,
      reason: form.value.reason,
      imageUrl,
      claimedAmount: isPaidButPending.value ? form.value.claimedAmount : null,
    })
    emit('submitted')
  } catch (e) {
    error.value = e.response?.data?.error || t.value.sendFailed
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.cf-overlay {
  position: fixed; inset: 0; background: rgba(0, 0, 0, 0.55); display: flex;
  align-items: center; justify-content: center; z-index: 400; padding: 1rem;
}
.cf-box {
  background: var(--panel); color: var(--text); border-radius: 12px; width: 100%; max-width: 520px;
  max-height: 90vh; overflow-y: auto; box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}
.cf-header { display: flex; align-items: center; justify-content: space-between; padding: 1rem 1.25rem; border-bottom: 1px solid var(--line); }
.cf-title { margin: 0; font-size: 1rem; }
.cf-close { background: none; border: none; font-size: 1rem; cursor: pointer; color: var(--muted); }
.cf-body { display: flex; flex-direction: column; gap: 0.85rem; padding: 1.25rem; }
.cf-body label, .cf-field { display: flex; flex-direction: column; gap: 0.3rem; font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.cf-label { font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.cf-body input:not([type='file']), .cf-body select, .cf-body textarea {
  border: 1.5px solid var(--line); border-radius: 7px; padding: 0.5rem 0.75rem; font-size: 0.88rem;
  background: var(--input-bg); color: var(--text); font-family: inherit;
}
.cf-preview { display: flex; align-items: flex-end; gap: 0.75rem; }
.cf-preview img { max-width: 160px; max-height: 120px; border-radius: 6px; border: 1px solid var(--line); }
.cf-link { background: none; border: none; color: var(--accent); cursor: pointer; font-size: 0.8rem; }
.cf-note { margin: 0; font-size: 0.78rem; color: var(--muted); }
.cf-actions { display: flex; justify-content: flex-end; gap: 0.6rem; }
.cf-btn-primary {
  background: var(--accent); color: #fff; border: none; border-radius: 8px;
  padding: 0.55rem 1.2rem; font-size: 0.85rem; font-weight: 700; cursor: pointer; font-family: inherit;
}
.cf-btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.cf-btn-ghost {
  background: transparent; color: var(--text); border: 1.5px solid var(--line); border-radius: 8px;
  padding: 0.55rem 1.1rem; font-size: 0.85rem; cursor: pointer; font-family: inherit;
}
.cf-alert { padding: 0.65rem 0.9rem; border-radius: 8px; font-size: 0.83rem; background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }
</style>
