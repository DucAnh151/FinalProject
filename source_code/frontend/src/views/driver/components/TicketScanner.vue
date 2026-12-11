<template>
  <div class="content">
    <div class="page-header-row">
      <div>
        <div class="page-title">{{ ui.t.driver.scanTitle }}</div>
        <div class="page-sub" v-if="trip">
          {{ ui.locale === 'vi' ? 'Chuyến' : 'Trip' }} #{{ trip.id }}: {{ trip.origin }} → {{ trip.destination }}
          · {{ formatTime(trip.departureTime) }}
        </div>
        <div class="page-sub" v-else>{{ ui.t.driver.scanSub }}</div>
      </div>
      <button v-if="trip" class="btn-clear-trip" @click="emit('clear-trip')">
        {{ ui.t.driver.clearTrip }}
      </button>
    </div>

    <div class="layout">
      <!-- LEFT: scanner + input -->
      <div class="scanner-panel">

        <!-- Camera scanner -->
        <div class="camera-section">
          <div class="section-label">{{ ui.t.driver.cameraTitle }}</div>

          <div v-if="!cameraActive" class="camera-placeholder">
            <div class="cam-icon">📷</div>
            <div class="cam-note">{{ ui.t.driver.cameraNote }}</div>
            <button class="btn-camera" @click="startCamera">{{ ui.t.driver.startCamera }}</button>
          </div>

          <div class="camera-wrap" v-else>
            <video ref="videoEl" class="camera-video" autoplay playsinline></video>
            <div class="scan-overlay">
              <div class="scan-frame"></div>
            </div>
            <button class="btn-stop-camera" @click="stopCamera">{{ ui.t.driver.stopCamera }}</button>
          </div>
        </div>

        <div class="divider-row">
          <span class="divider-line"></span>
          <span class="divider-text">{{ ui.t.driver.orLabel }}</span>
          <span class="divider-line"></span>
        </div>

        <!-- Manual input -->
        <div class="manual-section">
          <div class="section-label">{{ ui.t.driver.manualTitle }}</div>
          <div class="input-row">
            <input
              v-model="manualQr"
              type="text"
              :placeholder="ui.t.driver.manualPlaceholder"
              class="qr-input"
              @keyup.enter="checkIn(manualQr)"
            />
            <button
              class="btn-checkin"
              :disabled="!manualQr.trim() || checking"
              @click="checkIn(manualQr)"
            >
              {{ checking ? ui.t.driver.checking : ui.t.driver.checkBtn }}
            </button>
          </div>
        </div>
      </div>

      <!-- RIGHT: kết quả -->
      <div class="result-panel">
        <div class="section-label">{{ ui.t.driver.resultTitle }}</div>

        <div v-if="!result && !checking" class="result-waiting">
          <div class="wait-icon">🎫</div>
          <div class="wait-text">{{ ui.t.driver.waiting }}</div>
        </div>

        <div v-if="checking" class="result-checking">
          <div class="spinner"></div>
          <span>{{ ui.t.driver.checkingMsg }}</span>
        </div>

        <div v-if="result && result.valid" class="result-valid">
          <div class="result-icon valid-icon">✓</div>
          <div class="result-title">{{ ui.t.driver.validTitle }}</div>
          <div class="result-sub">{{ ui.t.driver.validSub }}</div>
          <div class="ticket-info">
            <div class="info-row"><span class="info-key">{{ ui.t.driver.infoPassenger }}</span><span class="info-val">{{ result.passengerName || ui.t.tickets.passengerUnknown }}</span></div>
            <div class="info-row"><span class="info-key">{{ ui.t.driver.infoPhone }}</span><span class="info-val">{{ result.passengerPhone }}</span></div>
            <div class="info-row"><span class="info-key">{{ ui.t.driver.infoSeat }}</span><span class="info-val">{{ result.seatName }}</span></div>
            <div class="info-row"><span class="info-key">{{ ui.t.driver.infoRoute }}</span><span class="info-val">{{ result.origin }} → {{ result.destination }}</span></div>
            <div class="info-row"><span class="info-key">{{ ui.t.driver.infoDep }}</span><span class="info-val">{{ formatDatetime(result.departureTime) }}</span></div>
            <div class="info-row"><span class="info-key">{{ ui.t.driver.infoQr }}</span><span class="info-val mono">{{ result.qrCode }}</span></div>
          </div>
          <button class="btn-reset" @click="reset">{{ ui.t.driver.nextScan }}</button>
        </div>

        <div v-if="result && !result.valid" class="result-invalid">
          <div class="result-icon invalid-icon">✕</div>
          <div class="result-title">{{ ui.t.driver.invalidTitle }}</div>
          <div class="result-sub">{{ result.reason }}</div>
          <button class="btn-reset" @click="reset">{{ ui.t.driver.retry }}</button>
        </div>
      </div>
    </div>

    <!-- Check-in history -->
    <div v-if="history.length > 0" class="history-section">
      <div class="section-label">{{ ui.t.driver.historyTitle }} ({{ history.length }} {{ ui.t.driver.tickets }})</div>
      <div class="history-list">
        <div
          v-for="(h, idx) in history" :key="idx"
          :class="['history-item', h.valid ? 'h-valid' : 'h-invalid']"
        >
          <span class="h-icon">{{ h.valid ? '✓' : '✕' }}</span>
          <span class="h-qr mono">{{ h.qrCode }}</span>
          <span class="h-name">{{ h.valid ? (h.passengerName || ui.t.tickets.passengerUnknown) : h.reason }}</span>
          <span class="h-time">{{ formatTime(h.checkedAt) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onUnmounted } from 'vue'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as ticketApi from '@/domains/pam/ticket'
import { useFormat } from '@/composables/useFormat'

// Soát vé: quét QR bằng camera (BarcodeDetector) hoặc nhập tay, hiện kết quả + lịch sử check-in.
const props = defineProps({
  trip:   { type: Object, default: null },   // chuyến đang soát (chọn từ danh sách chuyến)
  active: { type: Boolean, default: true },  // false khi rời tab Soát vé → tắt camera (giữ lịch sử)
})
const emit = defineEmits(['clear-trip'])

const auth = useAuthStore()
const ui   = useUiStore()
const { formatTime } = useFormat()

const manualQr     = ref('')
const checking     = ref(false)
const result       = ref(null)
const history      = ref([])
const cameraActive = ref(false)
const videoEl      = ref(null)
let stream         = null
let barcodeInterval = null

watch(() => props.active, (isActive) => {
  if (!isActive) stopCamera()
})

onUnmounted(() => {
  stopCamera()
  if (barcodeInterval) clearInterval(barcodeInterval)
})

// ── Check-in ──
async function checkIn(qrCode) {
  if (!qrCode?.trim()) return
  checking.value = true
  result.value   = null

  try {
    const res = await ticketApi.checkInTicket({
      qrCode:   qrCode.trim(),
      driverId: auth.user.id,
    })
    result.value = { valid: true, ...res.data, qrCode: qrCode.trim(), checkedAt: new Date() }
    history.value.unshift(result.value)
    manualQr.value = ''
  } catch (e) {
    const reason = e.response?.data?.error || (ui.locale === 'vi' ? 'Mã QR không hợp lệ' : 'Invalid QR code')
    result.value  = { valid: false, reason, qrCode: qrCode.trim(), checkedAt: new Date() }
    history.value.unshift(result.value)
    manualQr.value = ''
  } finally {
    checking.value = false
  }
}

function reset() { result.value = null; manualQr.value = '' }

// ── Camera ──
async function startCamera() {
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } })
    cameraActive.value = true
    setTimeout(() => { if (videoEl.value) videoEl.value.srcObject = stream }, 100)
    if ('BarcodeDetector' in window) startBarcodeDetection()
  } catch {
    alert(ui.locale === 'vi' ? 'Không thể truy cập camera. Vui lòng dùng nhập thủ công.' : 'Could not access camera. Please use manual entry.')
  }
}

function stopCamera() {
  if (stream) { stream.getTracks().forEach(t => t.stop()); stream = null }
  cameraActive.value = false
  if (barcodeInterval) { clearInterval(barcodeInterval); barcodeInterval = null }
}

async function startBarcodeDetection() {
  const detector = new window.BarcodeDetector({ formats: ['qr_code'] })
  barcodeInterval = setInterval(async () => {
    if (!videoEl.value || !cameraActive.value) return
    try {
      const codes = await detector.detect(videoEl.value)
      if (codes.length > 0) { stopCamera(); await checkIn(codes[0].rawValue) }
    } catch {}
  }, 500)
}

function formatDatetime(dt) {
  if (!dt) return ''
  return new Date(dt).toLocaleString(ui.locale === 'vi' ? 'vi-VN' : 'en-US', {
    day: '2-digit', month: '2-digit', year: 'numeric',
    hour: '2-digit', minute: '2-digit'
  })
}
</script>

<style scoped>
.layout { display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; margin-bottom: 1.5rem; }
.scanner-panel { background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px; padding: 1.5rem; }
.camera-placeholder { background: #0d0d0d; border-radius: 10px; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 3rem; gap: 0.75rem; }
.cam-icon { font-size: 2.5rem; }
.cam-note { font-size: 0.82rem; color: #666; }
.btn-camera { background: var(--accent); color: #fff; border: none; padding: 0.6rem 1.5rem; border-radius: 8px; font-size: 0.85rem; font-weight: 600; cursor: pointer; margin-top: 0.5rem; }
.btn-camera:hover { background: var(--accent-hover); }
.camera-wrap { position: relative; border-radius: 10px; overflow: hidden; }
.camera-video { width: 100%; border-radius: 10px; display: block; }
.scan-overlay { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; }
.scan-frame { width: 180px; height: 180px; border: 2px solid var(--accent); border-radius: 12px; box-shadow: 0 0 0 9999px rgba(0,0,0,0.4); }
.btn-stop-camera { position: absolute; bottom: 0.75rem; right: 0.75rem; background: rgba(0,0,0,0.6); color: #fff; border: none; padding: 0.4rem 0.85rem; border-radius: 6px; font-size: 0.78rem; cursor: pointer; }
.divider-row { display: flex; align-items: center; gap: 0.75rem; margin: 1.25rem 0; }
.divider-line { flex: 1; height: 1px; background: var(--line); }
.divider-text { font-size: 0.75rem; color: var(--muted); }
.input-row { display: flex; gap: 0.5rem; }
.qr-input { flex: 1; border: 1.5px solid var(--line); border-radius: 8px; padding: 0.65rem 0.9rem; font-size: 0.88rem; color: var(--text); background: var(--input-bg); outline: none; font-family: var(--font-mono, monospace); transition: border-color 0.15s; }
.qr-input:focus { border-color: var(--accent); background: var(--input-focus-bg); }
.btn-checkin { background: var(--text); color: var(--page-bg); border: none; border-radius: 8px; padding: 0.65rem 1.1rem; font-size: 0.82rem; font-weight: 600; cursor: pointer; white-space: nowrap; transition: background 0.15s; }
.btn-checkin:hover:not(:disabled) { background: var(--accent); color: #fff; }
.btn-checkin:disabled { background: var(--line); color: var(--muted); cursor: not-allowed; }
.result-panel { background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px; padding: 1.5rem; min-height: 320px; }
.result-waiting { display: flex; flex-direction: column; align-items: center; justify-content: center; height: 240px; gap: 0.75rem; }
.wait-icon { font-size: 2.5rem; }
.wait-text { font-size: 0.85rem; color: var(--muted); }
.result-checking { display: flex; align-items: center; justify-content: center; height: 240px; gap: 0.75rem; color: var(--muted); }
.result-valid, .result-invalid { display: flex; flex-direction: column; align-items: center; text-align: center; }
.result-icon { width: 72px; height: 72px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 2rem; margin-bottom: 0.75rem; }
.valid-icon { background: #2d7a4f; color: #fff; }
.invalid-icon { background: #c0392b; color: #fff; }
.result-title { font-family: 'Bebas Neue', sans-serif; font-size: 1.6rem; letter-spacing: 1px; }
.result-valid .result-title { color: #2d7a4f; }
.result-invalid .result-title { color: #c0392b; }
.result-sub { font-size: 0.82rem; color: var(--muted); margin: 0.25rem 0 1rem; }
.ticket-info { width: 100%; text-align: left; border: 1px solid var(--line); border-radius: 8px; overflow: hidden; margin-bottom: 1rem; }
.info-row { display: flex; justify-content: space-between; padding: 0.55rem 0.9rem; font-size: 0.82rem; border-bottom: 1px solid var(--line); }
.info-row:last-child { border-bottom: none; }
.info-key { color: var(--muted); }
.info-val { font-weight: 500; text-align: right; }
.btn-reset { background: var(--text); color: var(--page-bg); border: none; border-radius: 8px; padding: 0.7rem 1.5rem; font-size: 0.88rem; font-weight: 600; cursor: pointer; transition: background 0.15s; }
.btn-reset:hover { background: var(--accent); color: #fff; }
.history-section { background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px; padding: 1.25rem 1.5rem; }
.history-list { display: flex; flex-direction: column; gap: 0.4rem; }
.history-item { display: flex; align-items: center; gap: 0.75rem; padding: 0.55rem 0.75rem; border-radius: 8px; font-size: 0.82rem; }
.h-valid { background: rgba(45, 122, 79, 0.1); }
.h-invalid { background: rgba(192, 57, 43, 0.1); }
.h-icon { font-size: 0.85rem; font-weight: 700; width: 16px; text-align: center; }
.h-valid .h-icon { color: #2d7a4f; }
.h-invalid .h-icon { color: #c0392b; }
.h-qr { font-family: var(--font-mono, monospace); font-size: 0.75rem; color: var(--muted); min-width: 120px; }
.h-name { flex: 1; color: var(--text); }
.h-time { font-size: 0.72rem; color: var(--muted); white-space: nowrap; }
</style>
