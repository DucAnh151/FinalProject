import { defineStore } from 'pinia'

const STORAGE_KEY = 'pam_booking'

function loadFromStorage() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function saveToStorage(state) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  } catch {
    // quota exceeded — silent fail
  }
}

function clearStorage() {
  localStorage.removeItem(STORAGE_KEY)
}

const defaultState = () => ({
  // Step 0 — tìm chuyến (LandingView → SearchView)
  searchForm:    null,       // { originId, destinationId, departureDate }
  searchResults: null,       // response của GET /trips/search ({ trips: [...] })
  provinces:     [],         // danh sách tỉnh/thành để hiện tên tuyến

  // Step 1 — trip selected from SearchView
  selectedTrip: null,        // full trip object from API

  // Step 2 — seat map
  bookingId:    null,        // returned from POST /bookings
  expiresAt:    null,        // ISO string
  seats:        [],          // [{ seatId, seatName, floor, row, col }]

  // Step 3 — passenger details (BookingView)
  passengers:   [],          // [{ name, phone, isSelf }]
  pickupStopId: null,
  dropoffStopId:null,

  // Step 4 — payment
  totalPrice:   0,
})

export const useBookingStore = defineStore('booking', {
  state: () => {
    const saved = loadFromStorage()
    // remoteTick: tăng mỗi khi state bị tab khác ghi đè (không lưu vào localStorage)
    return { ...(saved ? { ...defaultState(), ...saved } : defaultState()), remoteTick: 0 }
  },

  getters: {
    hasActiveBooking: (state) => {
      if (!state.bookingId || !state.expiresAt) return false
      return new Date(state.expiresAt) > new Date()
    },

    timeLeftSeconds: (state) => {
      if (!state.expiresAt) return 0
      return Math.max(0, Math.floor((new Date(state.expiresAt) - Date.now()) / 1000))
    },

    seatCount: (state) => state.seats.length,
  },

  actions: {
    // ── Step 0: kết quả tìm chuyến từ LandingView ──
    setSearch({ form, results }) {
      this.searchForm    = form
      this.searchResults = results
      this._persist()
    },

    setProvinces(provinces) {
      this.provinces = provinces
      this._persist()
    },

    // ── Step 1: user picked a trip in SearchView ──
    setSelectedTrip(trip) {
      this.selectedTrip = trip
      this._persist()
    },

    // ── Step 2: booking created after seat selection ──
    setBookingResult({ bookingId, expiresAt, seats, trip, totalPrice }) {
      this.bookingId  = bookingId
      this.expiresAt  = expiresAt instanceof Date ? expiresAt.toISOString() : expiresAt
      this.seats      = seats        // [{ seatId, seatName }]
      if (trip) this.selectedTrip = trip
      this.totalPrice = totalPrice || 0
      // reset downstream steps
      this.passengers    = []
      this.pickupStopId  = null
      this.dropoffStopId = null
      this._persist()
    },

    // ── Step 3: passenger info saved in BookingView ──
    setPassengers({ passengers, pickupStopId, dropoffStopId }) {
      this.passengers    = passengers
      this.pickupStopId  = pickupStopId
      this.dropoffStopId = dropoffStopId
      this._persist()
    },

    setTotalPrice(price) {
      this.totalPrice = price
      this._persist()
    },

    // ── Thanh toán lại một đơn PENDING từ "Vé của tôi" (không qua chọn ghế/hành khách) ──
    setPaymentTarget({ bookingId, trip, seats, totalPrice, expiresAt }) {
      this.bookingId     = bookingId
      this.expiresAt     = expiresAt || null
      this.selectedTrip  = trip
      this.seats         = seats
      this.totalPrice    = totalPrice || 0
      this.passengers    = []
      this.pickupStopId  = null
      this.dropoffStopId = null
      this._persist()
    },

    // ── Bỏ đơn đang dở (đã huỷ để nhả ghế) nhưng giữ kết quả tìm kiếm + chuyến đã chọn ──
    clearBooking() {
      this.bookingId     = null
      this.expiresAt     = null
      this.seats         = []
      this.passengers    = []
      this.pickupStopId  = null
      this.dropoffStopId = null
      this.totalPrice    = 0
      this._persist()
    },

    // ── Clear everything after payment completes or on manual reset ──
    clear() {
      Object.assign(this, defaultState())
      clearStorage()
    },

    // ── Tab khác ghi đè localStorage → nạp lại state ở tab này (gọi từ listenCrossTabSync) ──
    applyRemote(saved) {
      Object.assign(this, saved ? { ...defaultState(), ...saved } : defaultState())
      this.remoteTick++
    },

    // ── Internal: write current state to localStorage ──
    _persist() {
      saveToStorage({
        searchForm:    this.searchForm,
        searchResults: this.searchResults,
        provinces:     this.provinces,
        selectedTrip:  this.selectedTrip,
        bookingId:     this.bookingId,
        expiresAt:     this.expiresAt,
        seats:         this.seats,
        passengers:    this.passengers,
        pickupStopId:  this.pickupStopId,
        dropoffStopId: this.dropoffStopId,
        totalPrice:    this.totalPrice,
      })
    },
  },
})

let crossTabBound = false

/** Đăng ký 1 lần: đồng bộ store khi tab khác đổi `pam_booking` (sự kiện `storage` chỉ bắn ở tab khác). */
export function listenCrossTabSync() {
  if (crossTabBound) return
  crossTabBound = true
  window.addEventListener('storage', (e) => {
    if (e.key !== STORAGE_KEY && e.key !== null) return
    useBookingStore().applyRemote(loadFromStorage())
  })
}
