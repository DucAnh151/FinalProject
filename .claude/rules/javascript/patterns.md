---
paths:
  - "source_code/frontend/**/*.js"
  - "source_code/frontend/**/*.mjs"
  - "source_code/frontend/**/*.vue"
---
# JavaScript / Vue — Pattern (chỉ frontend)

> Mở rộng từ [common/patterns.md](../common/patterns.md). Pattern backend (transaction, khoá ghế, hằng số BR phía server): [java-spring-style.md](../java-spring-style.md), skill `spring-boot-patterns`.

## Response API mà frontend nhận

Backend giữ hợp đồng của bản Express cũ:

```js
// Thành công: success + payload đặt tên theo domain, hoặc object/array trực tiếp
{ success: true, user: {...} }
{ success: true, bookingId: 12, status: 'PENDING', expiresAt: '2026-...Z' }
[ { id: 1, ... } ]

// Lỗi: luôn là key `error`
{ error: 'Ghế đang được người khác giữ' }   // 409
```

View đọc `res.data.<field>` đúng tên camelCase trong `XxxSdo` của backend; lỗi đọc `err.response?.data?.error`. Danh sách đầy đủ: `tai_lieu/04_thiet_ke/TKCT.md`.

## Service layer: `services/app` + `domains/pam`

Mọi endpoint có một hàm trong `src/services/app/<domain>.js`; `src/domains/pam/<domain>/index.js` re-export để view/store import theo domain:

```js
// src/services/app/trip.js
import http from '@/utils/http/axios'

export const searchTrips = (config) => http.get('/trips/search', config)
export const getSeatMap = (tripId, config) => http.get(`/trips/${tripId}/seat-map`, config)
```

```js
// src/domains/pam/trip/index.js
export * from '@/services/app/trip'
```

```js
// trong view
import * as tripApi from '@/domains/pam/trip'
const res = await tripApi.searchTrips({ params: { originId, destinationId, departureDate } })
```

- Hàm service chỉ ánh xạ method + path; nhận `data` (body) và/hoặc `config` (axios config, có `params`).
- Đổi endpoint → sửa 1 chỗ trong `services/app`. `api-route-keeper` quét thư mục này để đối chiếu controller backend.
- Domain mới → tạo cả `services/app/<domain>.js` **và** `domains/pam/<domain>/index.js`.

## Composable (custom hook)

Chưa có thư mục `src/composables/` — tạo khi logic timer/polling cần dùng ở ≥ 2 view. Tên `useXxx.js`, luôn cleanup trong `onUnmounted`:

```js
import { onUnmounted } from 'vue'

export function usePolling(fn, intervalMs) {
  let timer = null

  function start() {
    stop()
    fn()
    timer = setInterval(fn, intervalMs)
  }

  function stop() {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
  }

  onUnmounted(stop)
  return { start, stop }
}
```

Hiện `SeatMapView` polling sơ đồ ghế 5 giây và `BookingView` đếm ngược giữ ghế (BR-01, `SEAT_LOCK_SECONDS`) tự quản timer — **bắt buộc** clear interval trong `onUnmounted`, nếu không rời trang vẫn gọi API.

## Pinia store

```js
import { defineStore } from 'pinia'
import * as authApi from '@/domains/pam/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null,   // chỉ giữ trong bộ nhớ; phiên là cookie HttpOnly, khôi phục bằng restore() → GET /auth/me
  }),

  getters: {
    isLoggedIn: (state) => !!state.user,
    isAdmin:    (state) => state.user?.role === 'ADMIN',
  },

  actions: {
    async updateProfile(payload) {
      const res = await authApi.updateProfile({ userId: this.user.id, ...payload })
      this.setUser(res.data.user)
      return res.data
    },
  },
})
```

- Option syntax (khớp store hiện có trong `src/store/modules/`).
- Không lưu token/phiên vào `sessionStorage`/`localStorage` (JWT ở cookie HttpOnly).
- Getter cho dữ liệu dẫn xuất (đừng tính lại trong nhiều view).
- Action throw tiếp lỗi để view hiện message; store chỉ lo state.
- `useBookingStore` là **nguồn duy nhất** của luồng tìm chuyến → ghế → hành khách → thanh toán, lưu `localStorage['pam_booking']` — gọi action `clear()` khi xong/hủy/đăng xuất để state cũ không rò sang lần đặt sau. View không tự đọc/ghi `sessionStorage` cho luồng này.

## Concurrency là việc của backend

Frontend **không** tự chống double booking hay tự kiểm số dư: backend giữ ghế bằng upsert có điều kiện (BR-03) và khoá bản ghi ví (BR-09). UI chỉ:

- Chặn sớm cho UX (không cho chọn ghế thứ 6 — `MAX_SEATS_PER_BOOKING`, BR-02).
- Hiện đúng lỗi server khi nhận **409** (ghế vừa bị người khác giữ) và tải lại sơ đồ ghế.

## Hằng số nghiệp vụ

Số đến từ BR → `src/constants/businessRules.js`, phải khớp `BusinessRule.java`:

```js
/** BR-01: thời gian giữ ghế (giây) */
export const SEAT_LOCK_SECONDS = 5 * 60
/** BR-02: tối đa số ghế mỗi lần đặt */
export const MAX_SEATS_PER_BOOKING = 5
/** BR-04: tỉ lệ hoàn tiền khi hủy vé đã thanh toán */
export const REFUND_RATE = 0.9
```

Cần thêm hằng (vd. BR-06 60 phút để hiển thị) → thêm vào file này kèm mã BR, đừng rải magic number trong view.

## Chuỗi giao diện

Text hiển thị đặt trong `src/locales/vi.js` + `en.js`, đọc qua `useUiStore().t`. Thêm key → thêm ở **cả hai** file.
