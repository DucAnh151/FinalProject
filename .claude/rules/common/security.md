# Hướng dẫn bảo mật

## Checklist bắt buộc trước khi merge

- [ ] Không có secret hard-code (API key, password, token, `JWT_SECRET`).
- [ ] Toàn bộ input từ user đã validate ở backend (service), không chỉ ở UI.
- [ ] Phòng SQL injection (JPQL/native query tham số hoá, không nối chuỗi).
- [ ] Phòng XSS (không `v-html` dữ liệu chưa sanitize).
- [ ] API nhận `userId` đã qua `CurrentUser.assertSelf/assertSelfOrAdmin`; bản ghi được kiểm thuộc người gọi; BR theo role kiểm bằng `role` đọc từ DB.
- [ ] Path mới cần giới hạn role đã có quy tắc trong `SecurityConfig`.
- [ ] Thông báo lỗi không lộ thông tin nhạy cảm (500 → `"Lỗi server"`).

## Quản lý secret

- KHÔNG hard-code secret trong source.
- Backend đọc từ `source_code/backend/.env` qua `application.yml` (`${JWT_SECRET:}`...). Frontend chỉ có `VITE_API_BASE_URL`.
- Secret bắt buộc phải được kiểm ngay khi khởi động: `JwtTokenProvider` dừng app nếu `JWT_SECRET` < 32 byte — giữ hành vi này.
- Nếu secret bị lộ → rotate ngay.

## Phản ứng khi phát hiện vấn đề bảo mật

1. DỪNG ngay.
2. Ưu tiên xử lý CRITICAL trước.
3. Rotate mọi secret đã bị lộ.
4. Quét lại codebase tìm vấn đề tương tự.
5. Document lại (`tai_lieu/05_kiem_thu/NHAT_KY_LOI.md`) để tránh lặp lại.

## Nhật ký (logging)

- Không log password, PIN, OTP, token, hash, PII (CMND, số thẻ, email đầy đủ tuỳ ngữ cảnh).
- Log đủ context để truy vết: module (`[Payment]`), user id, booking id.
- Stack trace chỉ ở server log (`GlobalExceptionHandler` đã làm), không trả về client.

## Trạng thái bảo mật của Pam Travel

**Đã có** (bản Java): JWT thật trong cookie HttpOnly `pam_token` (`JwtAuthenticationFilter` nạp lại user mỗi request, `token_version` huỷ phiên khi đăng xuất / đổi mật khẩu), khoá 15 phút sau 5 lần sai mật khẩu/PIN (BR-19, `AttemptLimiter`), OTP bcrypt-hash ở `otp_codes` dùng 1 lần (BR-12), QR vé sinh tại trình duyệt, upload ảnh kiểm magic bytes ≤ 2 MB, phân quyền theo role ở `SecurityConfig`, chống IDOR bằng `CurrentUser.assertSelf`, CORS giới hạn theo `CORS_ALLOWED_ORIGINS`, route `POST /query` chạy SQL thô **đã bị bỏ**, lỗi 500 không lộ `e.getMessage()`. Đừng mô tả lại những thứ này như lỗ hổng hiện hành.

**Nợ còn lại** — ghi ở đây để không ai "phát hiện lại" rồi tưởng là bug mới (mã lỗi theo `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md`):

| Vấn đề | Hiện trạng | Khi nào phải nhắc user |
|---|---|---|
| Rate limiting chưa đầy đủ (L-08) | Đã khoá theo tài khoản (5 lần sai → 15 phút) và huỷ OTP sau 5 lần sai; **chưa** giới hạn theo IP / spam endpoint. Khoá 15 phút có thể bị lợi dụng làm phiền người biết SĐT | Khi sửa luồng auth, thanh toán, ví |
| `OTP_EXPOSE_IN_RESPONSE` (L-12) | Mặc định `true` trong `application.yml` (dev, chưa có kênh gửi SMS/email — D-1). Production `false` thì người dùng chưa nhận được OTP | Khi bàn chuyện deploy — production phải `false`, cần quyết định kênh gửi |
| Cookie phiên khi dev qua http | `COOKIE_SECURE` mặc định `true`; truy cập http không phải `localhost` thì đặt `false`. Cookie `SameSite=Strict` → frontend/backend cùng host | Khi cấu hình môi trường / deploy |
| Thư mục `UPLOAD_DIR` | Ảnh là file ngoài DB — phải sao lưu cùng DB, không commit, không serve thư mục khác | Khi sửa upload / deploy |

Đã sửa trong PYC-01 (đừng mô tả lại như nợ): OTP plaintext (L-09), JWT ở `sessionStorage` (L-10), QR qua `api.qrserver.com` (L-05).

Không tự ý sửa những mục này trong một task khác — chúng là thay đổi kiến trúc, phải hỏi user. Nhưng **phải nêu** khi làm việc trong phạm vi liên quan.

Chi tiết: backend [java-spring-style.md](../java-spring-style.md) (mục "Kiểm quyền"), frontend [javascript/security.md](../javascript/security.md), checklist đầy đủ: skill `security-review`.
