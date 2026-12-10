<template>
  <img v-if="dataUrl" :src="dataUrl" :width="size" :height="size" alt="QR Vé" />
</template>

<script setup>
// L-05: sinh ảnh QR ngay tại trình duyệt bằng thư viện qrcode — mã vé không gửi ra dịch vụ bên ngoài
import { ref, watch } from 'vue'
import QRCode from 'qrcode'

const props = defineProps({
  value: { type: String, required: true },
  size: { type: Number, default: 150 },
})

const dataUrl = ref('')

watch(() => [props.value, props.size], async ([value, size]) => {
  try {
    dataUrl.value = value ? await QRCode.toDataURL(value, { width: size, margin: 1 }) : ''
  } catch (err) {
    console.error('[TicketQr] Không tạo được QR:', err)
    dataUrl.value = ''
  }
}, { immediate: true })
</script>
