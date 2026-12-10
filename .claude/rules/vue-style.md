# Quy tắc Vue 3 (riêng cho dự án)

Áp dụng cho `source_code/frontend/src/`. Dự án dùng **JavaScript thuần, KHÔNG TypeScript** — đừng thêm `lang="ts"`, `.ts`, hay type annotation. Kiến trúc: [tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_FRONTEND.md](../../tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_FRONTEND.md).

## Cấu trúc `src/`

| Đặt gì | Ở đâu |
|---|---|
| Trang | `views/<khu-vuc>/XxxView.vue` — `home`, `user`, `booking`, `admin`, `driver` |
| Header/footer dùng chung | `components/GlobalHeader/`, `components/GlobalFooter/` |
| Hàm gọi API theo domain | `services/app/<domain>.js` |
| Điểm import cho view/store | `domains/pam/<domain>/index.js` (`export * from '@/services/app/<domain>'`) |
| Store Pinia | `store/modules/{auth,booking,ui}.js` (pinia tạo ở `store/index.js`) |
| axios instance | `utils/http/axios.js` |
| Router + guard | `router/index.js`, `router/routerGuards.js` |
| Hằng số BR phía UI | `constants/businessRules.js` (khớp `BusinessRule.java`) |
| Chuỗi giao diện | `locales/{vi,en}.js` (đọc qua `useUiStore().t`) |
| CSS chung / biến màu | `style/global.css` |

Format tiền/ngày: `utils/format.js` (qua `composables/useFormat.js` để theo ngôn ngữ). Modal: `components/BaseModal`. Composable mới chỉ tạo khi có ≥ 2 nơi dùng chung.

## Single File Component

- Component mới: `<script setup>` + Composition API.
- KHÔNG import compiler macro (`defineProps`, `defineEmits`, `defineExpose`) — đã global trong `<script setup>`.
- Thứ tự block: `<template>` → `<script setup>` → `<style scoped>` (theo các view hiện có).
- Props/emit khai báo tường minh:
  ```js
  const props = defineProps({
    trip: { type: Object, required: true },
    seats: { type: Array, default: () => [] },
  })
  const emit = defineEmits(['select', 'cancel'])
  ```
  Không dùng dạng mảng string (`defineProps(['trip'])`) cho component mới — mất validation.

## Style

- `<style scoped>` + vanilla CSS. **Không có** UI framework và không thêm mới (không Tailwind/Ant/Element) — giữ bundle và look & feel nhất quán.
- Biến màu/spacing dùng chung (`--accent`, `--panel`, `--line`...) đặt ở [style/global.css](../../source_code/frontend/src/style/global.css), có sẵn biến cho dark mode (`.dark`). Đừng rải lại hex màu ở từng view.
- Cần xuyên scoped → `:deep(<selector>)`, không dùng `::v-deep` (deprecated).

## Gọi API

- **Mọi** request đi qua hàm trong `services/app/<domain>.js`, các hàm này dùng axios instance [utils/http/axios.js](../../source_code/frontend/src/utils/http/axios.js):
  ```js
  // services/app/booking.js
  import http from '@/utils/http/axios'
  export const cancelBooking = (bookingId, data) => http.post(`/bookings/${bookingId}/cancel`, data)
  ```
  ```js
  // trong view
  import * as bookingApi from '@/domains/pam/booking'
  const res = await bookingApi.cancelBooking(id, { userId: auth.user.id })
  ```
- View/store import từ `@/domains/pam/<domain>`, **không** import thẳng `utils/http/axios` và không tự ghép path.
- Path trong service là **tương đối, không có `/api`** (baseURL đã chứa `/api`) và **không có host**. Không `fetch()`, không `axios.create` thêm instance.
- Query string qua `{ params }`, không nối input user vào URL (id số trong path như `/bookings/${id}` thì được).
- Xử lý lỗi ở view, hiện message tiếng Việt từ `err.response?.data?.error`:
  ```js
  catch (err) {
    error.value = err.response?.data?.error || 'Có lỗi xảy ra, vui lòng thử lại'
  }
  ```
  401 đã được interceptor xử lý (xoá session + về `/login`, trừ `/auth/login`, `/auth/register`) — không xử lý lại ở view.
- Backend có thể trả **403** (sai role / `userId` không phải của mình / BR-13, BR-14, BR-17) và **409** (ghế đã bị giữ) — hiện `error` từ server, đừng nuốt.

## State — Pinia

- 3 store hiện có: `useAuthStore` (user trong bộ nhớ; phiên là cookie HttpOnly), `useBookingStore` (luồng đặt vé đang diễn ra, lưu `localStorage['pam_booking']`), `useUiStore` (dark mode, ngôn ngữ).
- State **dùng chung nhiều view** → store. State chỉ của 1 view → `ref`/`reactive` trong component.
- Thông tin user và phiên: **chỉ đọc/ghi qua `useAuthStore`**. Token nằm ở cookie HttpOnly (JS không thấy); không lưu phiên vào `sessionStorage`/`localStorage`. Mở app → `restore()` gọi `GET /auth/me`.
- Store dùng **option syntax** (`defineStore('auth', { state, getters, actions })`) theo code hiện có — đừng trộn setup syntax.
- Action đổi dữ liệu user phải gọi `this.setUser(...)` (cập nhật `this.user`) — xem `updateProfile`, `updateAvatar`.

## Router & phân quyền

- Thêm trang → thêm route trong [router/index.js](../../source_code/frontend/src/router/index.js) với `component: () => import('@/views/<khu-vuc>/XxxView.vue')` và `meta` phù hợp:
  - `requiresAuth: true` — phải đăng nhập.
  - `role: 'ADMIN' | 'DRIVER'` — chỉ đúng role đó.
  - `disallowRoles: [...]` — chặn role khỏi luồng (BR-13: luồng đặt vé có `['ADMIN']`, `/search` có `['ADMIN', 'DRIVER']`).
  - `guestOnly: true` — chỉ cho khách chưa đăng nhập (login/register).
- Logic guard nằm ở `router/routerGuards.js` (`setupRouterGuards`). Thêm loại `meta` mới → sửa ở đó.
- Guard ở router là lớp UX, **không phải** bảo mật — backend tự kiểm quyền bằng JWT (cookie) + `SecurityConfig`.

## Hiển thị dữ liệu

- Chuỗi UI mới → thêm key vào **cả** `locales/vi.js` và `locales/en.js`, đọc qua `ui.t.<nhóm>.<key>`.
- Tiền: format VNĐ (`toLocaleString('vi-VN')`), không hiện số thô.
- Ngày/giờ: hiển thị theo giờ VN; gửi lên API dạng `YYYY-MM-DD`.
- Hằng số BR (giữ ghế, số ghế tối đa, tỉ lệ hoàn) lấy từ `@/constants/businessRules`, không viết số trực tiếp.
- `v-for` luôn có `:key` ổn định (id từ server), không dùng index khi danh sách có thể đổi thứ tự.

## An toàn

- Không `v-html` với dữ liệu từ user/API khi chưa sanitize.
- Không hard-code token, URL môi trường (dùng `import.meta.env.VITE_*`), không commit `source_code/frontend/.env`.
- Chỉ biến prefix `VITE_` được expose ra client — không đặt secret vào đó.
- Không gửi mã vé / dữ liệu người dùng ra dịch vụ ngoài. QR vé dùng component `components/TicketQr` (thư viện `qrcode`, L-05 đã sửa) — không thêm dịch vụ QR ngoài.
- Xoá `console.log` trước khi báo xong.

## Import

- Dùng alias `@` → `src/` (đã cấu hình trong [vite.config.js](../../source_code/frontend/vite.config.js)): `@/store/modules/auth`, `@/domains/pam/trip`, `@/components/GlobalHeader/UserHeader.vue`.
- Đường dẫn tương đối chỉ cho file cùng thư mục (`./routerGuards`, `./store` trong `main.js`).
- Xoá import không dùng — import path không tồn tại sẽ làm Vite dep-scan fail (xem skill `fix-vite-deps`).

## Verify

```powershell
cd source_code\frontend
npm run build
```

Build sạch = compile được, **không** phải đã test UI. Liệt kê bước user tự bấm thử.
