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
│   ├── home/{Landing,Policy}View.vue          PolicyView = trang Quy định `/quy-dinh` (công khai)
│   ├── user/{Login,Register,Settings,MyTickets,MyComplaints}View.vue
│   ├── booking/{Search,SeatMap,Booking,Payment}View.vue
│   ├── admin/AdminView.vue                    khung + điều hướng tab
│   ├── admin/tabs/*.vue                       mỗi tab một component (Schedule, Notification, Complaint, Policy, ...)
│   └── driver/DriverView.vue
├── components/
│   ├── GlobalHeader/{PublicHeader,UserHeader}.vue
│   ├── GlobalFooter/PublicFooter.vue
│   └── dùng chung: Pager (phân trang), TicketQr (QR vé), NotificationBell (chuông + số chưa đọc), ComplaintForm, BaseModal
├── services/app/<domain>.js  hàm gọi API theo domain (auth, trip, booking, payment, wallet, ticket, review, landing, driver, admin, notification, complaint, policy, file)
├── domains/pam/<domain>/     điểm import theo domain: export * from '@/services/app/<domain>'
├── store/
│   ├── index.js              tạo pinia
│   └── modules/{auth,booking,ui}.js
├── utils/http/axios.js       axios instance DUY NHẤT (baseURL, `withCredentials: true` gửi cookie phiên, xử lý 401)
├── utils/imageUrl.js         resolveImageUrl: ghép origin backend (bỏ `/api` khỏi VITE_API_BASE_URL) cho ảnh `/uploads/...`
├── constants/businessRules.js  SEAT_LOCK_SECONDS (BR-01), MAX_SEATS_PER_BOOKING (BR-02), REFUND_RATE (BR-04), ngưỡng VIP (BR-07)
├── locales/{vi,en}.js        chuỗi giao diện; uiStore chọn ngôn ngữ
└── style/global.css          biến màu, dark mode, style chung
```

Alias `@` → `src/` (khai báo trong `vite.config.js`).

## 2. Luồng gọi API

```
View  ──import──▶ '@/domains/pam/<domain>'  (= services/app/<domain>.js)
                     └─▶ http (utils/http/axios.js) ──▶ VITE_API_BASE_URL + path
Store (auth) dùng authApi; view đọc user qua useAuthStore(). Phiên là cookie HttpOnly — JS không đọc được token, không có gì về phiên trong `sessionStorage`/`localStorage`.
```

- Đường dẫn trong service là **tương đối, không có `/api`** (baseURL đã có).
- Lỗi: view hiển thị `err.response?.data?.error || 'Có lỗi xảy ra, vui lòng thử lại'`.
- 401 → interceptor xoá user trong store và về `/login` (trừ chính `/auth/login`, `/auth/register` để form hiện được lỗi).

## 3. State

| Store | Nội dung |
|---|---|
| `auth` | `user` chỉ giữ **trong bộ nhớ** (không token, không storage), getter `isLoggedIn/isAdmin/isDriver/isCustomer`. Mở/tải lại app → `restore()` gọi `GET /auth/me` (cookie) để khôi phục phiên; `logout()` gọi `POST /auth/logout` rồi xoá luồng đặt vé dở. |
| `booking` | **Nguồn duy nhất** của luồng tìm chuyến → chọn ghế → hành khách → thanh toán (form tìm, kết quả, chuyến, ghế, hành khách, điểm đón/trả, booking/payment đang xử lý); lưu `localStorage['pam_booking']`, xoá khi đăng xuất. View booking không còn đọc/ghi `sessionStorage` (L-13); chỉ còn `sessionStorage['pam_login_notice']` là thông báo tạm ở trang login. |
| `ui` | Dark mode, ngôn ngữ (nạp từ `locales/`). |

## 4. Phân quyền phía giao diện

`meta.requiresAuth`, `meta.role: 'ADMIN' | 'DRIVER'`, `meta.disallowRoles` (BR-13 — `['ADMIN','DRIVER']` hoặc `['ADMIN']` tuỳ trang, xem `router/index.js`),
`meta.guestOnly`. Đây chỉ là lớp trải nghiệm — **backend tự kiểm quyền bằng JWT (cookie)**.

## 5. Biến môi trường

`source_code/frontend/.env` (không commit): `VITE_API_BASE_URL=http://localhost:3001/api`.

## 6. Điểm cần biết

- Ảnh QR vé sinh tại trình duyệt bằng thư viện `qrcode` (component `components/TicketQr`) — mã vé **không** gửi ra dịch vụ ngoài (L-05 đã sửa).
- Ảnh người dùng/nhà xe là đường dẫn `/uploads/...` do backend phục vụ; hiển thị qua `resolveImageUrl`. Upload: `services/app/file.js` → `POST /files/images`.
- Dev qua `http`: backend cần `COOKIE_SECURE=false` nếu truy cập bằng host khác `localhost`; frontend và backend phải cùng *site* (cùng host) vì cookie `SameSite=Strict`.
- `AdminView.vue` đã tách theo tab vào `views/admin/tabs/`; nếu còn view > 800 dòng (`DriverView`, `LandingView`, `MyTicketsView`...) thì tách tiếp thành component.
