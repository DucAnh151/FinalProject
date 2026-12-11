<template>
  <div class="modal-overlay" @click.self="emit('close')">
    <div class="modal">
      <button class="modal-close" @click="emit('close')">✕</button>

      <div class="modal-header">
        <div class="modal-route">
          {{ booking.origin }} → {{ booking.destination }}
        </div>
        <div class="modal-time">{{ formatDateTime(booking.departure) }}</div>
        <TicketStatusBadge :status="booking.status" />
      </div>

      <div class="modal-body">
        <!-- QR codes -->
        <div v-if="booking.status === 'CONFIRMED'" class="qr-section">
          <div class="section-label">{{ ui.t.tickets.ticketLabel }}</div>
          <div class="qr-list">
            <div
              v-for="ticket in booking.tickets"
              :key="ticket.id"
              class="qr-item"
            >
              <div class="qr-seat">{{ ui.t.payment.seats }} {{ seatNameForTicket(ticket) }}</div>
              <div class="qr-box">
                <TicketQr :value="ticket.qrCode" class="qr-img" />
              </div>
              <div class="qr-code-text">{{ ticket.qrCode }}</div>
            </div>
          </div>
        </div>

        <div v-else-if="booking.status === 'CASH_PENDING'" class="cash-pending-box">
          <div class="cash-pending-icon">⏳</div>
          <div class="cash-pending-title">
            {{ ui.locale === 'vi' ? 'Chờ xác nhận tiền mặt' : 'Awaiting Cash Confirmation' }}
          </div>
          <div class="cash-pending-text">{{ ui.t.tickets.cashPendingNote }}</div>
          <button class="btn-check-status" @click="emit('reload')">
            {{ ui.locale === 'vi' ? '⟳ Kiểm tra trạng thái' : '⟳ Check Status' }}
          </button>
        </div>

        <!-- Thông tin chuyến -->
        <div class="info-section">
          <div class="section-label">{{ ui.t.tickets.tripInfo }}</div>
          <div class="info-row">
            <span class="info-key">{{ ui.t.tickets.bookingId }}</span>
            <span class="info-val mono">#{{ booking.id }}</span>
          </div>
          <div class="info-row">
            <span class="info-key">{{ ui.t.tickets.seatsLabel }}</span>
            <span class="info-val">{{ booking.seats.join(', ') }}</span>
          </div>
          <div v-for="sd in booking.seatDetails" :key="sd.seatId" class="info-row">
            <span class="info-key">{{ sd.seatName }}</span>
            <span class="info-val">{{ sd.passengerName || ui.t.tickets.passengerUnknown }}</span>
          </div>
          <div class="info-row">
            <span class="info-key">{{ ui.t.tickets.bookedAt }}</span>
            <span class="info-val">{{ formatDateTime(booking.createdAt) }}</span>
          </div>
          <div class="info-row">
            <span class="info-key">{{ ui.t.tickets.totalAmount }}</span>
            <span class="info-val price-highlight">{{ formatPrice(booking.totalAmount) }}</span>
          </div>
        </div>

        <!-- Nút hành động cho vé -->
        <div v-if="['CONFIRMED','PENDING','CASH_PENDING','COMPLETED','CANCELLED'].includes(booking.status)" class="action-section">
          <!-- 1. PENDING: Thanh toán ngay / Hủy đơn -->
          <div v-if="booking.status === 'PENDING'" class="pending-actions">
            <button
              class="btn-pay-now"
              @click="payBooking(booking)"
            >
              {{ ui.t.tickets.payNow }} ({{ formatPrice(booking.totalAmount) }})
            </button>
            <button
              class="btn-cancel-pending"
              :disabled="cancelling"
              @click="cancelBooking(booking)"
            >
              {{ cancelling ? ui.t.tickets.cancellingFree : ui.t.tickets.cancelFree }}
            </button>
          </div>

          <!-- 2.CASH_PENDING: Hủy đơn -->
          <div v-else-if="booking.status === 'CASH_PENDING'" class="pending-actions">
            <button
              class="btn-cancel-pending"
              :disabled="cancelling"
              @click="cancelBooking(booking)"
            >
              {{ cancelling ? ui.t.tickets.cancellingFree : ui.t.tickets.cancelFree }}
            </button>
          </div>

          <!-- 3. CONFIRMED: chuyến chưa hoàn thành -> Hủy vé & Hoàn tiền -->
          <div v-else-if="booking.status === 'CONFIRMED' && booking.tripStatus !== 'COMPLETED'" class="confirmed-actions">
            <div class="refund-note">
              {{ ui.t.tickets.refundNote }} <strong>{{ ui.t.tickets.refundRate }}</strong> ({{ formatPrice(Math.floor(booking.totalAmount * REFUND_RATE)) }}) {{ ui.t.tickets.refundSuffix }}
            </div>
            <button
              class="btn-cancel-ticket"
              :disabled="cancelling"
              @click="cancelBooking(booking)"
            >
              {{ cancelling ? ui.t.tickets.cancelling : ui.t.tickets.cancelBtn }}
            </button>
          </div>

          <!-- 4. CONFIRMED: chuyến đã hoàn thành -> xác nhận hoàn thành booking -->
          <div v-else-if="booking.status === 'CONFIRMED' && booking.tripStatus === 'COMPLETED'" class="confirmed-actions">
            <div class="trip-done-note">
              {{ ui.locale === 'vi' ? 'Chuyến xe đã hoàn thành. Xác nhận để đánh giá chuyến đi.' : 'This trip has finished. Confirm to leave a review.' }}
            </div>
            <button
              class="btn-pay-now"
              :disabled="completing"
              @click="completeBooking(booking)"
            >
              {{ completing ? (ui.locale === 'vi' ? 'Đang xác nhận...' : 'Confirming...') : (ui.locale === 'vi' ? 'Xác nhận hoàn thành chuyến' : 'Confirm trip completed') }}
            </button>
            <div v-if="completeError" class="alert-error">{{ completeError }}</div>
          </div>

          <!-- 5. COMPLETED: chưa đánh giá -> form review -->
          <div v-else-if="booking.status === 'COMPLETED' && !booking.hasReview" class="review-section">
            <div class="review-title">{{ ui.locale === 'vi' ? 'Đánh giá chuyến đi' : 'Rate this trip' }}</div>
            <div class="star-row">
              <span
                v-for="n in 5" :key="n"
                class="star"
                :class="{ filled: n <= reviewRating }"
                @click="reviewRating = n"
              >★</span>
            </div>
            <textarea
              v-model="reviewComment"
              class="review-textarea"
              rows="3"
              :placeholder="ui.locale === 'vi' ? 'Cảm nhận của bạn (không bắt buộc)...' : 'Your feedback (optional)...'"
            ></textarea>
            <div v-if="reviewError" class="alert-error">{{ reviewError }}</div>
            <div v-if="reviewSuccess" class="toast-success-inline">{{ reviewSuccess }}</div>
            <button
              class="btn-pay-now"
              :disabled="submittingReview"
              @click="submitReview(booking)"
            >
              {{ submittingReview ? (ui.locale === 'vi' ? 'Đang gửi...' : 'Submitting...') : (ui.locale === 'vi' ? 'Gửi đánh giá' : 'Submit review') }}
            </button>
          </div>

          <!-- 6. COMPLETED: đã đánh giá -->
          <div v-else-if="booking.status === 'COMPLETED' && booking.hasReview" class="review-done-note">
            <div class="star-row" style="cursor:default;margin-bottom:0.4rem">
              <span v-for="n in 5" :key="n" class="star" :class="{ filled: n <= booking.review?.rating }">★</span>
            </div>
            <div v-if="booking.review?.comment">{{ booking.review.comment }}</div>
            <div v-else style="font-size:0.8rem;opacity:0.8">{{ ui.locale === 'vi' ? 'Không có nhận xét' : 'No comment' }}</div>
          </div>

          <!-- BR-20: khiếu nại hoàn tiền cho vé đủ điều kiện -->
          <button v-if="complaintTypesFor(booking).length" class="btn-complaint" @click="showComplaint = true">
            {{ ui.t.complaint.button }}
          </button>

          <div v-if="cancelError" class="alert-error">{{ cancelError }}</div>
        </div>
      </div>
    </div>
  </div>
  <ComplaintForm
    v-if="showComplaint"
    :booking="booking"
    :types="complaintTypesFor(booking)"
    @close="showComplaint = false"
    @submitted="onComplaintSubmitted"
  />
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import TicketQr from '@/components/TicketQr/TicketQr.vue'
import ComplaintForm from '@/components/ComplaintForm/ComplaintForm.vue'
import TicketStatusBadge from './TicketStatusBadge.vue'
import { useAuthStore } from '@/store/modules/auth'
import { useBookingStore } from '@/store/modules/booking'
import { useUiStore } from '@/store/modules/ui'
import { REFUND_RATE } from '@/constants/businessRules'
import { useFormat } from '@/composables/useFormat'
import * as bookingApi from '@/domains/pam/booking'
import * as reviewApi from '@/domains/pam/review'

// Chi tiết 1 vé: QR, thông tin chuyến, thanh toán / huỷ (BR-04) / xác nhận hoàn thành / đánh giá (BR-16) / khiếu nại (BR-20).
// Danh sách vé do view cha giữ: modal báo 'reload' (tải lại + chọn lại vé) hoặc 'cancelled' (đóng + tải lại).
const props = defineProps({
  booking: { type: Object, required: true },
})
const emit = defineEmits(['close', 'reload', 'cancelled'])

const router = useRouter()
const auth   = useAuthStore()
const ui     = useUiStore()
const { formatPrice, formatDateTime } = useFormat()

const cancelling      = ref(false)
const cancelError     = ref('')
const completing      = ref(false)
const completeError   = ref('')
const reviewRating    = ref(5)
const reviewComment   = ref('')
const submittingReview = ref(false)
const reviewError     = ref('')
const reviewSuccess   = ref('')
const showComplaint   = ref(false)

// BR-20: loại khiếu nại khả dụng cho đơn (backend kiểm lại)
// D-10: canComplain do backend tính (false → ẩn nút); undefined → giữ logic cũ
function complaintTypesFor(b) {
  if (b.canComplain === false) return []
  if (b.status === 'PENDING') return ['PAID_BUT_PENDING']
  if (b.status === 'CANCELLED') return b.canComplain ? ['PAID_BUT_PENDING'] : []  // D-10: huỷ do hết hạn nhưng đã có thanh toán
  if (b.status !== 'CONFIRMED' || b.tripStatus === 'COMPLETED') return []
  return b.tripStatus === 'CANCELLED' ? ['TRIP_CANCELLED_BY_OPERATOR', 'FORCE_MAJEURE'] : ['FORCE_MAJEURE']
}

function onComplaintSubmitted() {
  showComplaint.value = false
  router.push('/complaints')
}

function payBooking(booking) {
  // BR-01: đơn đã hết hạn giữ ghế thì không cho thanh toán
  if (booking.expiresAt && new Date(booking.expiresAt) <= new Date()) {
    cancelError.value = ui.t.payment.errHoldExpired
    return
  }
  // Đưa đơn vào store để PaymentView/BookingView đọc (cùng cấu trúc với luồng đặt vé)
  useBookingStore().setPaymentTarget({
    bookingId: booking.id,
    expiresAt: booking.expiresAt,
    trip: {
      id: booking.tripId,
      origin: booking.origin,
      destination: booking.destination,
      departureTime: booking.departure,
      price: booking.trip?.price,
    },
    seats: booking.seatDetails.map(sd => ({
      seatId: sd.seatId,
      seatName: sd.seatName
    })),
    totalPrice: booking.totalAmount
  })
  // Đơn chưa khai hành khách → đi bước nhập hành khách/điểm đón trả trước
  const needPassengers = booking.seatDetails.some(sd => !sd.passengerName)
  router.push(needPassengers ? '/booking' : '/payment')
}

async function cancelBooking(booking) {
  if (!confirm(ui.t.tickets?.confirmCancel || 'Bạn có chắc muốn hủy?')) return

  cancelling.value = true
  cancelError.value = ''
  try {
    const res = await bookingApi.cancelBooking(booking.id, { userId: auth.user.id })
    if (res.data.success) {
      alert(ui.t.tickets?.cancelSuccess || 'Hủy vé thành công')

      // Update local wallet balance using backend-returned refundAmount
      if (booking.status === 'CONFIRMED' && res.data.refundAmount) {
        const updatedUser = { ...auth.user }
        updatedUser.walletBalance = (updatedUser.walletBalance || 0) + res.data.refundAmount
        auth.setUser(updatedUser)
      }

      emit('cancelled')
    }
  } catch (e) {
    cancelError.value = e.response?.data?.error || ui.t.tickets.errCancel
  } finally {
    cancelling.value = false
  }
}

async function completeBooking(booking) {
  completeError.value = ''
  completing.value = true
  try {
    const res = await bookingApi.completeBooking(booking.id, { userId: auth.user.id })
    if (res.data.success) emit('reload')
  } catch (e) {
    completeError.value = e.response?.data?.error || ui.t.tickets.errComplete
  } finally {
    completing.value = false
  }
}

async function submitReview(booking) {
  reviewError.value = ''
  reviewSuccess.value = ''
  if (!reviewRating.value) { reviewError.value = ui.t.tickets.errRating; return }

  submittingReview.value = true
  try {
    await reviewApi.createReview({
      tripId:    booking.tripId,
      userId:    auth.user.id,
      bookingId: booking.id,
      rating:    reviewRating.value,
      comment:   reviewComment.value || null,
    })
    reviewSuccess.value = ui.locale === 'vi' ? 'Đã gửi đánh giá. Cảm ơn bạn!' : 'Review submitted. Thank you!'
    reviewRating.value  = 5
    reviewComment.value = ''
    emit('reload')
  } catch (e) {
    reviewError.value = e.response?.data?.error || ui.t.tickets.errReview
  } finally {
    submittingReview.value = false
  }
}

// Map ticket → seat name from seatDetails
function seatNameForTicket(ticket) {
  const parts = ticket.qrCode?.split('-')
  if (parts?.length >= 3) {
    const seatId = parts[2]
    const sd = props.booking.seatDetails?.find(s => String(s.seatId) === seatId)
    if (sd?.seatName) return sd.seatName
  }
  const idx = props.booking.tickets?.indexOf(ticket) ?? -1
  return props.booking.seats?.[idx] || '?'
}
</script>

<style scoped>
.modal-overlay {
  position: fixed; inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex; align-items: center; justify-content: center;
  z-index: 200; padding: 1rem;
}
.modal {
  background: var(--panel); border-radius: 16px;
  width: 100%; max-width: 560px;
  max-height: 90vh; overflow-y: auto;
  position: relative;
  border: 1px solid var(--line);
}
.modal-close {
  position: absolute; top: 1rem; right: 1rem;
  background: none; border: none; font-size: 1rem;
  color: var(--muted); cursor: pointer; padding: 0.25rem 0.5rem;
}
.modal-close:hover { color: var(--text); }
.modal-header {
  background: #0d0d0d; padding: 1.5rem;
  border-radius: 16px 16px 0 0;
}
.modal-route {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 1.5rem; color: #fff; letter-spacing: 1px;
}
.modal-time {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 1.2rem; color: var(--accent); margin: 0.2rem 0 0.5rem;
}
.modal-body { padding: 1.5rem; }
.qr-section { margin-bottom: 1.5rem; }
.section-label {
  font-size: 0.7rem; font-weight: 600;
  text-transform: uppercase; letter-spacing: 1px;
  color: var(--muted); margin-bottom: 1rem;
}
.qr-list { display: flex; flex-wrap: wrap; gap: 1rem; }
.qr-item {
  display: flex; flex-direction: column; align-items: center;
  gap: 0.4rem;
}
.qr-seat {
  font-size: 0.78rem; font-weight: 600;
  background: var(--accent); color: #fff;
  padding: 0.2rem 0.7rem; border-radius: 20px;
}
.qr-box {
  background: #fff;
  padding: 0.5rem;
  border-radius: 8px;
  border: 1px solid var(--line);
  display: inline-block;
  margin: 0.25rem 0;
}
.qr-img {
  width: 140px;
  height: 140px;
  display: block;
}
.qr-code-text {
  font-size: 0.62rem; color: var(--muted);
  font-family: var(--font-mono, monospace);
  max-width: 160px; text-align: center; word-break: break-all;
}
.cash-pending-box {
  background: rgba(13, 110, 253, 0.07);
  border: 1px solid rgba(13, 110, 253, 0.25);
  border-radius: 12px;
  padding: 1.5rem;
  text-align: center;
  margin-bottom: 1.5rem;
}
.cash-pending-icon { font-size: 2rem; margin-bottom: 0.5rem; }
.cash-pending-title {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 1.1rem; letter-spacing: 1px;
  color: #0d6efd; margin-bottom: 0.5rem;
}
.cash-pending-text {
  font-size: 0.82rem;
  color: var(--muted);
  line-height: 1.5;
  margin-bottom: 1rem;
}
.btn-check-status {
  background: #0d6efd;
  color: #fff;
  border: none;
  border-radius: 8px;
  padding: 0.55rem 1.25rem;
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s;
}
.btn-check-status:hover { background: #0b5ed7; }
.info-section {
  margin-bottom: 1.5rem;
}
.info-row {
  display: flex; justify-content: space-between;
  padding: 0.6rem 0; border-bottom: 1px solid var(--line);
  font-size: 0.85rem;
}
.info-row:last-child { border-bottom: none; }
.info-key { color: var(--muted); }
.info-val { font-weight: 500; }
.mono { font-family: var(--font-mono, monospace); font-size: 0.8rem; }
.price-highlight { color: var(--accent); font-family: 'Bebas Neue', sans-serif; font-size: 1.1rem; }
.action-section {
  border-top: 1px dashed var(--line);
  padding-top: 1.25rem;
  margin-top: 1.25rem;
}
.pending-actions {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}
.btn-pay-now {
  width: 100%;
  background: var(--accent);
  color: #fff;
  border: none;
  border-radius: 8px;
  padding: 0.85rem;
  font-size: 0.9rem;
  font-weight: 700;
  cursor: pointer;
  transition: background 0.15s;
}
.btn-pay-now:hover {
  background: var(--accent-hover);
}
.btn-cancel-pending {
  width: 100%;
  background: var(--tag-bg);
  color: var(--muted);
  border: 1px solid var(--line);
  border-radius: 8px;
  padding: 0.75rem;
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}
.btn-cancel-pending:hover:not(:disabled) {
  background: var(--line);
  color: var(--text);
}
.btn-cancel-pending:disabled {
  background: var(--tag-bg);
  color: var(--muted);
  opacity: 0.5;
  cursor: not-allowed;
}
.trip-done-note {
  background: rgba(13, 110, 253, 0.08);
  color: #0d6efd;
  border: 1px solid rgba(13, 110, 253, 0.25);
  border-radius: 8px;
  padding: 0.75rem 1rem;
  font-size: 0.82rem;
  margin-bottom: 1rem;
}
.review-section { display: flex; flex-direction: column; gap: 0.75rem; }
.review-title { font-size: 0.85rem; font-weight: 600; color: var(--text); }
.star-row { display: flex; gap: 0.3rem; font-size: 1.6rem; cursor: pointer; }
.star { color: var(--line); transition: color 0.15s; }
.star.filled { color: #f0a500; }
.review-textarea {
  border: 1.5px solid var(--line); border-radius: 8px;
  padding: 0.65rem 0.9rem; font-size: 0.85rem;
  background: var(--input-bg); color: var(--text);
  font-family: inherit; resize: vertical; outline: none;
}
.review-textarea:focus { border-color: var(--accent); }
.review-done-note {
  background: rgba(45, 122, 79, 0.1);
  color: #2d7a4f;
  border-radius: 8px;
  padding: 0.75rem 1rem;
  font-size: 0.85rem;
  text-align: center;
}
.toast-success-inline { color: #2d7a4f; font-size: 0.8rem; }
.refund-note {
  background: rgba(192, 57, 43, 0.1);
  color: #c0392b;
  border: 1px solid rgba(192, 57, 43, 0.3);
  border-radius: 8px;
  padding: 0.75rem 1rem;
  font-size: 0.82rem;
  margin-bottom: 1rem;
  line-height: 1.5;
}
.refund-note.refund-loyal {
  background: rgba(45, 122, 79, 0.1);
  color: #2d7a4f;
  border-color: rgba(45, 122, 79, 0.3);
}
.btn-cancel-ticket {
  width: 100%;
  background: #c0392b;
  color: #fff;
  border: none;
  border-radius: 8px;
  padding: 0.85rem;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s;
}
.btn-cancel-ticket:hover:not(:disabled) {
  background: #a93226;
}
.btn-cancel-ticket:disabled {
  background: var(--line);
  color: var(--muted);
  cursor: not-allowed;
}
.btn-complaint {
  width: 100%;
  margin-top: 0.6rem;
  background: transparent;
  color: var(--text);
  border: 1.5px solid var(--line);
  border-radius: 8px;
  padding: 0.7rem;
  font-size: 0.85rem;
  font-weight: 600;
  cursor: pointer;
}
.alert-error {
  background: rgba(192, 57, 43, 0.1);
  color: #c0392b;
  border: 1px solid rgba(192, 57, 43, 0.3);
  border-radius: 8px;
  padding: 0.75rem 1rem;
  font-size: 0.82rem;
  margin-top: 0.75rem;
}
</style>
