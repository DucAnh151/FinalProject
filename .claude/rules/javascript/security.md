---
paths:
  - "source_code/frontend/**/*.js"
  - "source_code/frontend/**/*.mjs"
  - "source_code/frontend/**/*.vue"
---
# JavaScript / Vue — Bảo mật (chỉ frontend)

> Mở rộng từ [common/security.md](../common/security.md). Bảo mật backend (JWT, `SecurityConfig`, `CurrentUser`, SQL tham số hoá, PIN/OTP): [java-spring-style.md](../java-spring-style.md) và skill `security-review`.

## Frontend không phải lớp bảo mật

Backend đã verify JWT, phân quyền theo role và kiểm `userId` khớp người trong token. Vì vậy:

- Route guard (`meta.role`, `disallowRoles`) chỉ là UX — **không** dựa vào nó để "bảo vệ" dữ liệu. Mọi quyết định quyền phải có ở backend.
- Ẩn nút/menu theo role cho đúng trải nghiệm (vd. SettingsView ẩn mục PIN với DRIVER — BR-17), nhưng backend vẫn trả 403 nếu bị gọi thẳng.
- `userId` gửi lên (body/query) phải là `auth.user.id` — gửi id khác sẽ bị backend trả 403.

## Token & phiên

- Phiên là **cookie HttpOnly `pam_token`** do backend ghi (SameSite=Strict, Secure theo `COOKIE_SECURE`); `utils/http/axios.js` dùng `withCredentials: true`. JS **không đọc được** token (L-10 đã sửa) — đừng thêm lại token vào `sessionStorage`/`localStorage`/header `Authorization`, đừng đặt token vào query string.
- `useAuthStore` chỉ giữ `user` trong bộ nhớ; mở app gọi `restore()` (`GET /auth/me`). Đăng xuất qua `logout()` (backend tăng `token_version`). Cập nhật user bằng `setUser(...)`.
- 401 → interceptor xoá user, về `/login`. Đừng bắt 401 ở view để "thử lại". Vẫn nghiêm với XSS bên dưới (XSS vẫn gọi được API bằng cookie của người dùng).

## Quản lý secret

```js
// SAI
const apiKey = 'sk-...'

// ĐÚNG
const baseURL = import.meta.env.VITE_API_BASE_URL
```

- Chỉ biến prefix `VITE_` được expose ra client — và **mọi thứ trong bundle đều công khai**. Không bao giờ đặt `JWT_SECRET`, password DB, key dịch vụ vào biến `VITE_*`.
- `source_code/frontend/.env` không commit (`.gitignore` gốc đã chặn `.env`). Thêm biến mới → cập nhật `source_code/frontend/.env.example`.

## XSS

- Vue escape mặc định khi dùng `{{ }}` — an toàn.
- `v-html` chỉ dùng với nội dung tự sinh, **không** với dữ liệu từ user/API (tên, đánh giá, mô tả nhà xe...). Cần render HTML → sanitize trước (vd. `dompurify`), và hỏi user trước khi thêm dependency.
- Không `innerHTML = ...`, không dựng URL `javascript:` từ dữ liệu user.
- `:src`/`:href` từ dữ liệu user (avatar URL — BR-18) chỉ chấp nhận `http(s)`.

## Dữ liệu gửi ra ngoài

- Không gửi mã vé, SĐT, email tới dịch vụ bên thứ ba. QR vé sinh tại trình duyệt bằng `qrcode` (`components/TicketQr`, L-05 đã sửa) — không thêm dịch vụ QR/ảnh bên ngoài.
- Mọi request đi qua `utils/http/axios.js` → chỉ tới `VITE_API_BASE_URL`.

## Validate input

Validate ở form cho UX (độ dài mật khẩu, PIN 6 số — BR-11, tối đa 5 ghế — BR-02), nhưng backend luôn validate lại. Hiện đúng message `error` server trả về thay vì message tự đoán.

## PIN, OTP, mật khẩu

- Không lưu PIN/OTP/mật khẩu vào store, `localStorage`, `sessionStorage`, hay query string. Giữ trong `ref` cục bộ, xoá sau khi gửi.
- Sai PIN/OTP/mật khẩu hiện tại → backend trả **400** (không phải 401) để không bị đăng xuất; hiện message và cho nhập lại.
- Không `console.log` giá trị nhạy cảm.
