# Kiến trúc Frontend — `source_code/frontend`

Vue 3.5 (Composition API, `<script setup>`) · Vite 8 · Pinia 3 · Vue Router 4 · Axios · `qrcode`.
**JavaScript thuần, không TypeScript, không UI framework** (vanilla CSS trong `<style scoped>`).
Tổ chức theo mẫu `tpbh_web` của PBH.

## 1. Thư mục `src/`

```
src/
├── main.js, App.vue
├── router/
│   ├── index.js              khai báo route, lazy import '@/views/...'
│   └── routerGuards.js       setupRouterGuards(router): requiresAuth / role / disallowRoles / guestOnly
├── views/                    1 thư mục / khu vực chức năng
│   ├── home/LandingView.vue
│   ├── user/{Login,Register,Settings,MyTickets}View.vue
│   ├── booking/{Search,SeatMap,Booking,Payment}View.vue
│   ├── admin/AdminView.vue
│   └── driver/DriverView.vue
├── components/
│   ├── GlobalHeader/{PublicHeader,UserHeader}.vue
│   └── GlobalFooter/PublicFooter.vue
├── services/app/<domain>.js  hàm gọi API theo domain (auth, trip, booking, payment, wallet, ticket, review, landing, driver, admin)
├── domains/pam/<domain>/     điểm import theo domain: export * from '@/services/app/<domain>'
├── store/
│   ├── index.js              tạo pinia
│   └── modules/{auth,booking,ui}.js
├── utils/http/axios.js       axios instance DUY NHẤT (baseURL, gắn Bearer, xử lý 401)
├── constants/businessRules.js  SEAT_LOCK_SECONDS (BR-01), MAX_SEATS_PER_BOOKING (BR-02), REFUND_RATE (BR-04)
├── locales/{vi,en}.js        chuỗi giao diện; uiStore chọn ngôn ngữ
└── style/global.css          biến màu, dark mode, style chung
```

Alias `@` → `src/` (khai báo trong `vite.config.js`).

## 2. Luồng gọi API

```
View  ──import──▶ '@/domains/pam/<domain>'  (= services/app/<domain>.js)
                     └─▶ http (utils/http/axios.js) ──▶ VITE_API_BASE_URL + path
Store (auth) dùng authApi; view đọc user qua useAuthStore(), không đọc sessionStorage trực tiếp.
```

- Đường dẫn trong service là **tương đối, không có `/api`** (baseURL đã có).
- Lỗi: view hiển thị `err.response?.data?.error || 'Có lỗi xảy ra, vui lòng thử lại'`.
- 401 → interceptor xoá phiên và về `/login` (trừ chính `/auth/login`, `/auth/register` để form hiện được lỗi).

## 3. State

| Store | Nội dung |
|---|---|
| `auth` | `user` (kèm `token`), getter `isLoggedIn/isAdmin/isDriver`, lưu `sessionStorage['pam_user']`. `setUser` giữ lại token khi API trả user không kèm token. |
| `booking` | Chuyến, ghế đã chọn, hành khách, điểm đón/trả của lượt đặt đang diễn ra. |
| `ui` | Dark mode, ngôn ngữ (nạp từ `locales/`). |

## 4. Phân quyền phía giao diện

`meta.requiresAuth`, `meta.role: 'ADMIN' | 'DRIVER'`, `meta.disallowRoles` (BR-13 — `['ADMIN','DRIVER']` hoặc `['ADMIN']` tuỳ trang, xem `router/index.js`),
`meta.guestOnly`. Đây chỉ là lớp trải nghiệm — **backend tự kiểm quyền bằng JWT**.

## 5. Biến môi trường

`source_code/frontend/.env` (không commit): `VITE_API_BASE_URL=http://localhost:3001/api`.

## 6. Điểm cần biết

- Ảnh QR vé đang lấy từ `api.qrserver.com` (PaymentView, MyTicketsView) → mã vé bị gửi ra dịch vụ ngoài.
  Repo đã có thư viện `qrcode`; nên chuyển sang sinh QR tại trình duyệt (xem `05_kiem_thu/NHAT_KY_LOI.md`).
