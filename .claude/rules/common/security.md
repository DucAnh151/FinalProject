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

**Đã có** (bản Java): JWT thật (`JwtAuthenticationFilter` nạp lại user mỗi request), phân quyền theo role ở `SecurityConfig`, chống IDOR bằng `CurrentUser.assertSelf`, CORS giới hạn theo `CORS_ALLOWED_ORIGINS`, route `POST /query` chạy SQL thô **đã bị bỏ**, lỗi 500 không lộ `e.getMessage()`. Đừng mô tả lại những thứ này như lỗ hổng hiện hành.

**Nợ còn lại** — ghi ở đây để không ai "phát hiện lại" rồi tưởng là bug mới (mã lỗi theo `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md`):

| Vấn đề | Hiện trạng | Khi nào phải nhắc user |
|---|---|---|
| Không rate limiting (L-08) | Login / OTP / PIN brute-force được | Khi sửa luồng auth, thanh toán, ví |
| OTP plaintext (L-09) | OTP lưu nguyên văn trong `notifications.content` (JSON) | Khi sửa `OtpServiceImpl` hoặc luồng OTP |
| `OTP_EXPOSE_IN_RESPONSE` | Mặc định `true` trong `application.yml` (dev, chưa có SMS) | Khi bàn chuyện deploy — production phải `false` |
| Session ở `sessionStorage` (L-10) | JWT nằm trong `pam_user` → XSS đọc được token | Khi bàn nâng cấp auth / thêm chỗ render HTML |
| QR qua dịch vụ ngoài (L-05) | `api.qrserver.com` nhận mã vé | Khi sửa PaymentView / MyTicketsView |

Không tự ý sửa những mục này trong một task khác — chúng là thay đổi kiến trúc, phải hỏi user. Nhưng **phải nêu** khi làm việc trong phạm vi liên quan.

Chi tiết: backend [java-spring-style.md](../java-spring-style.md) (mục "Kiểm quyền"), frontend [javascript/security.md](../javascript/security.md), checklist đầy đủ: skill `security-review`.
