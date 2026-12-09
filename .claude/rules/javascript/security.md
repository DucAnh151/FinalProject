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

- Phiên lưu `sessionStorage['pam_user']` gồm cả `token` (JWT). `utils/http/axios.js` tự gắn `Authorization: Bearer`. JS đọc được `sessionStorage` → **XSS là lộ token** (nợ L-10). Đây là lý do phải nghiêm với XSS bên dưới.
- Chỉ truy cập phiên qua `useAuthStore` — không đọc/ghi `pam_user` rải rác. Cập nhật user bằng `setUser(...)` để không làm rơi `token`.
- 401 → interceptor xoá phiên, về `/login`. Đừng bắt 401 ở view để "thử lại".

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

- Không gửi mã vé, SĐT, email tới dịch vụ bên thứ ba. Ảnh QR hiện lấy từ `api.qrserver.com` (nợ L-05) — code mới phải sinh QR tại trình duyệt bằng `qrcode` (đã có trong `package.json`).
- Mọi request đi qua `utils/http/axios.js` → chỉ tới `VITE_API_BASE_URL`.

## Validate input

Validate ở form cho UX (độ dài mật khẩu, PIN 6 số — BR-11, tối đa 5 ghế — BR-02), nhưng backend luôn validate lại. Hiện đúng message `error` server trả về thay vì message tự đoán.

## PIN, OTP, mật khẩu

- Không lưu PIN/OTP/mật khẩu vào store, `localStorage`, `sessionStorage`, hay query string. Giữ trong `ref` cục bộ, xoá sau khi gửi.
- Sai PIN/OTP/mật khẩu hiện tại → backend trả **400** (không phải 401) để không bị đăng xuất; hiện message và cho nhập lại.
- Không `console.log` giá trị nhạy cảm.
