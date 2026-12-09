---
name: frontend-patterns
description: Pattern Vue 3 cho Pam Travel — Composition API với JavaScript thuần, alias @, service layer services/app + domains/pam, Pinia store (store/modules), polling và countdown cho sơ đồ ghế, form đặt vé nhiều bước, route guard theo role, i18n locales. Dùng khi build component hoặc view trong source_code/frontend.
---

# Vue 3 Frontend Patterns

Pattern cho `source_code/frontend` của Pam Travel. Đọc cùng [.claude/rules/vue-style.md](../../rules/vue-style.md) và [tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_FRONTEND.md](../../../tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_FRONTEND.md).

**JavaScript thuần — KHÔNG TypeScript. Không UI framework.** Không thêm `lang="ts"`, không thêm Tailwind/Ant/Element.

## Khi nào dùng

- Build hoặc sửa component / view trong `source_code/frontend/src/`.
- Thêm hàm gọi API, quản lý state qua Pinia.
- Làm việc với polling, countdown, form nhiều bước.
- Thêm trang mới có phân quyền.

## Bản đồ `src/`

```
views/<home|user|booking|admin|driver>/XxxView.vue
components/GlobalHeader/{PublicHeader,UserHeader}.vue · components/GlobalFooter/PublicFooter.vue
services/app/<domain>.js        → hàm gọi API (dùng http từ utils/http/axios.js)
domains/pam/<domain>/index.js   → export * from '@/services/app/<domain>'
store/modules/{auth,booking,ui}.js
router/index.js · router/routerGuards.js
constants/businessRules.js · locales/{vi,en}.js · style/global.css
```

## Khung một view

```vue
<template>
  <div class="trip-list">
    <p v-if="loading" class="loading">{{ ui.t.search.loading }}</p>
    <p v-else-if="error" class="error">{{ error }}</p>
    <p v-else-if="!trips.length" class="empty">{{ ui.t.search.empty }}</p>

    <article v-for="trip in trips" :key="trip.id" class="trip-card">
      <h3>{{ trip.operatorName }}</h3>
      <p>{{ formatTime(trip.departureTime) }} · {{ formatPrice(trip.price) }}</p>
      <button :disabled="!trip.availableSeats" @click="goToSeatMap(trip.id)">Chọn ghế</button>
    </article>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUiStore } from '@/store/modules/ui'
import * as tripApi from '@/domains/pam/trip'

const router  = useRouter()
const route   = useRoute()
const ui      = useUiStore()
const trips   = ref([])
const loading = ref(false)
const error   = ref('')

async function loadTrips() {
  loading.value = true
  error.value = ''
  try {
    const { originId, destinationId, departureDate } = route.query
    const res = await tripApi.searchTrips({ params: { originId, destinationId, departureDate } })
    trips.value = res.data.trips ?? []
  } catch (err) {
    error.value = err.response?.data?.error || 'Không tải được danh sách chuyến đi'
  } finally {
    loading.value = false
  }
}

function goToSeatMap(tripId) {
  router.push(`/trips/${tripId}/seats`)
}

onMounted(loadTrips)
</script>

<style scoped>
.trip-card { background: var(--panel); border: 1px solid var(--line); }
</style>
```

Bộ ba `loading` / `error` / dữ liệu là pattern chuẩn của mọi view gọi API. `finally` tắt `loading` — nếu không, lỗi làm spinner treo mãi. (Key `ui.t.search.*` minh hoạ — dùng key thật trong `locales/vi.js`, thêm mới thì thêm cả `en.js`.)

## Hàm gọi API

```js
// src/services/app/trip.js
import http from '@/utils/http/axios'

export const searchTrips = (config) => http.get('/trips/search', config)
export const getSeatMap = (tripId, config) => http.get(`/trips/${tripId}/seat-map`, config)
```

- Path tương đối, **không** `/api`, không host. Body là tham số `data`, query qua `config.params`.
- View/store import `* as xxxApi from '@/domains/pam/<domain>'`, không import `@/utils/http/axios`.
- Backend trả lỗi `{ error }` với 400/403/404/409; 401 đã được interceptor xử lý (về `/login`).

## Props & emit

```vue
<script setup>
const props = defineProps({
  trip:     { type: Object, required: true },
  seats:    { type: Array,  default: () => [] },
  maxSeats: { type: Number, default: MAX_SEATS_PER_BOOKING },   // BR-02
  disabled: { type: Boolean, default: false },
})

const emit = defineEmits(['select', 'cancel'])

function onPick(seat) {
  if (props.disabled) return
  emit('select', seat.seatId)
}
</script>
```

- Object syntax có `type` + `required`/`default` — không dùng mảng string.
- `default` của Array/Object phải là **factory** (`() => []`).
- **Không mutate `props`** — emit lên cha, cha sửa state.

## Pinia store

Store hiện có dùng option syntax trong `src/store/modules/`:

```js
// src/store/modules/auth.js (rút gọn)
import { defineStore } from 'pinia'
import * as authApi from '@/domains/pam/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: JSON.parse(sessionStorage.getItem('pam_user') || 'null'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.user,
    isAdmin:    (state) => state.user?.role === 'ADMIN',
    isDriver:   (state) => state.user?.role === 'DRIVER',
  },

  actions: {
    async updateAvatar(avatarUrl) {
      const res = await authApi.updateAvatar({ userId: this.user.id, avatarUrl })
      this.setUser(res.data.user)
      return res.data
    },

    // Các API hồ sơ/ví không trả token → giữ lại JWT đang có của phiên
    setUser(user) {
      this.user = { ...user, token: user?.token ?? this.user?.token }
      sessionStorage.setItem('pam_user', JSON.stringify(this.user))
    },
  },
})
```

- **Option syntax** (`{ state, getters, actions }`) — đừng trộn setup syntax.
- Getter cho dữ liệu dẫn xuất — đừng tính lại ở từng view.
- Action **throw tiếp** lỗi để view hiện message; store chỉ lo state.
- `useBookingStore` giữ luồng đặt vé (chuyến, ghế, `bookingId`, `expiresAt`, hành khách, điểm đón/trả) và lưu `localStorage['pam_booking']`; gọi `clear()` khi hoàn tất/hủy để state cũ không rò sang lần đặt sau.
- State dùng chung nhiều view → store. State riêng 1 view → `ref` trong component.

## Session & auth — chỉ qua `useAuthStore`

```js
import { useAuthStore } from '@/store/modules/auth'
const auth = useAuthStore()

auth.isLoggedIn   // boolean
auth.isAdmin      // role === 'ADMIN'
auth.user.id      // gửi kèm userId — backend kiểm khớp token, khác → 403
await auth.login(identifier, password)
```

**Không** `sessionStorage.getItem('pam_user')` trong component — key đó là chi tiết nội bộ của `store/modules/auth.js` và `utils/http/axios.js` (JWT nằm trong đó).

## Polling + countdown (SeatMapView / BookingView — chỗ dễ sai nhất)

`SeatMapView` polling sơ đồ ghế mỗi 5 giây; `BookingView` đếm ngược thời gian giữ ghế từ `expiresAt` (BR-01, `SEAT_LOCK_SECONDS`). **Mọi timer phải được clear khi rời trang**, nếu không UI đã unmount vẫn gọi API mãi.

```vue
<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as tripApi from '@/domains/pam/trip'

const POLL_MS = 5000

const seatData = ref(null)
let pollInterval = null

async function loadSeatMap() {
  try {
    const res = await tripApi.getSeatMap(tripId)
    seatData.value = res.data
  } catch {
    // Lỗi polling: giữ dữ liệu cũ, không làm trống UI / không toast mỗi 5 giây
  }
}

onMounted(async () => {
  await loadSeatMap()
  pollInterval = setInterval(loadSeatMap, POLL_MS)
})

onUnmounted(() => {
  if (pollInterval) clearInterval(pollInterval)
})
</script>
```

Countdown tính từ `expiresAt` server trả (không tự đặt 5 phút từ lúc mở trang):

```js
const remaining = Math.floor((new Date(booking.value.expiresAt) - Date.now()) / 1000)
timeLeft.value = Math.max(0, remaining)
countdown = setInterval(() => {
  if (timeLeft.value > 0) timeLeft.value--
  else clearInterval(countdown)
}, 1000)
// và clearInterval(countdown) trong onUnmounted
```

Quy tắc:
- Mỗi `setInterval`/`setTimeout` có một `clear` tương ứng trong `onUnmounted`.
- Gán timer vào biến thường (`let`), không cần `ref` — không dùng để render.
- Lỗi trong polling: **nuốt có chủ đích** (giữ dữ liệu cũ), ghi comment lý do.
- Countdown hết → dừng timer **trước** khi điều hướng.
- Ghế đang chọn mà poll thấy không còn `AVAILABLE` → bỏ chọn (đã làm trong `SeatMapView.loadSeatMap`).

## Composable

Chưa có `src/composables/`. Khi logic timer cần dùng ở ≥ 2 view, tạo `src/composables/useCountdown.js`:

```js
import { ref, onUnmounted } from 'vue'

export function useCountdown(seconds, onExpire) {
  const remaining = ref(seconds)
  let timer = null

  function start() {
    stop()
    timer = setInterval(() => {
      remaining.value -= 1
      if (remaining.value <= 0) {
        stop()
        onExpire?.()
      }
    }, 1000)
  }

  function stop() {
    if (timer) { clearInterval(timer); timer = null }
  }

  onUnmounted(stop)
  return { remaining, start, stop }
}
```

- Tên `useXxx`, **luôn** cleanup trong `onUnmounted` ngay trong composable.
- Trả về object có `ref` + function điều khiển.

## Form nhiều bước (SeatMap → Booking → Payment)

Dữ liệu đi qua nhiều trang → đặt ở `useBookingStore`, **không** truyền qua query param (lộ dữ liệu trên URL).

```js
// SeatMapView: sau khi POST /bookings thành công
bookStore.setBookingResult({ bookingId, expiresAt, seats, trip, totalPrice })
router.push('/booking')

// BookingView / PaymentView: thiếu tiền đề thì quay lại
onMounted(() => {
  if (!bookStore.bookingId) router.replace('/search')
})
```

- Mỗi trang trong luồng tự kiểm tiền đề và `router.replace` về bước trước nếu thiếu — user có thể vào thẳng bằng URL.
- Một số view còn đọc `sessionStorage` key `selected_trip` / `current_booking` / `payment_data` (code cũ, giữ tương thích). Code mới dùng store, đừng thêm key kiểu đó.
- Validate form ở client cho UX, **backend vẫn validate lại** (vd. `pickupStopId`/`dropoffStopId` phải thuộc tuyến → 400; xem nợ L-07 về giá trị mặc định 1/2 trong `SeatMapView`).

## Route mới có phân quyền

```js
// src/router/index.js
{
  path: '/refunds',
  component: () => import('@/views/user/RefundView.vue'),
  meta: { requiresAuth: true, disallowRoles: ['ADMIN'] }   // BR-13
}
```

- `component: () => import('@/views/...')` — lazy load.
- `meta`: `requiresAuth` · `role: 'ADMIN'|'DRIVER'` · `disallowRoles: [...]` · `guestOnly`; logic ở `router/routerGuards.js`.
- Guard là **UX, không phải bảo mật** — backend kiểm bằng JWT + `SecurityConfig`.

## Hiển thị dữ liệu

```js
function formatPrice(amount) {
  return `${Number(amount ?? 0).toLocaleString('vi-VN')}đ`
}

function formatTime(iso) {
  return new Date(iso).toLocaleString('vi-VN', {
    hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit',
    timeZone: 'Asia/Ho_Chi_Minh',
  })
}
```

- Các view hiện tự định nghĩa `formatPrice` riêng. Cần dùng ở view mới → cân nhắc tạo `src/utils/format.js` và dùng dần, đừng copy thêm bản thứ N.
- Chuỗi UI qua `ui.t` (`locales/vi.js` + `en.js`); hằng số BR qua `@/constants/businessRules`.

## Performance

- `computed` cho dữ liệu dẫn xuất; **không** gọi function lọc danh sách trong template.
- `[...arr].sort()` — `sort()` mutate mảng gốc.
- Route lazy load đã chia bundle; đừng import tĩnh view vào `router/index.js`.
- Ảnh trong `source_code/frontend/public/images/` tham chiếu bằng path (`/images/operators/x.png`), không `import` vào JS.
- View đã > 800 dòng (`AdminView`, `DriverView`, `LandingView`, `MyTicketsView`) → tính năng mới tách thành component con.

## Những điều KHÔNG làm

- **Không** `fetch()` hay `axios` trực tiếp — chỉ hàm trong `services/app` qua `@/domains/pam/<domain>`.
- **Không** để `/api` trong path (baseURL đã có) → `/api/api/...`.
- **Không** xử lý lại 401 ở view — interceptor đã xoá session và điều hướng.
- **Không** top-level `await` trong module (đã gây lỗi ở `LandingView`, git `d3c7029`) — gói vào function, gọi trong `onMounted`.
- **Không** `v-html` với dữ liệu từ user/API khi chưa sanitize.
- **Không** gửi mã vé ra dịch vụ QR ngoài — dùng `qrcode`.
- **Không** `||` cho giá trị số có thể bằng `0` (số dư, số ghế trống) — dùng `??`.
- **Không** để `console.log` sót lại.
