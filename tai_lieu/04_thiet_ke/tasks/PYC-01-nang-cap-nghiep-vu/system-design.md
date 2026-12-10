# System Design — PYC-01: Nâng cấp nghiệp vụ & bảo mật

| | |
|---|---|
| **Task ID** | PYC-01 |
| **Người viết** | Claude (BA + Leader), chốt với Chủ dự án ngày 2026-12-10 |
| **Ngày** | 2026-12-10 |
| **Trạng thái** | Xong code — chờ nghiệm thu (user chạy DDL 05–07, thử tay NT-01…NT-16 theo `05_kiem_thu/KE_HOACH_KIEM_THU.md` §4) |
| **Nguồn yêu cầu** | `PYC/pyc_01.md`; BRD §5 (BR-07, BR-11, BR-12); `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md` (L-05, L-06, L-08, L-09, L-10, L-12, L-13) |

---

## 1. Mục tiêu & phạm vi

Đưa hệ thống từ mức "demo chạy được" lên mức "khách hàng dùng thử được": admin không phải tạo chuyến bằng tay mỗi ngày, có kênh thông báo, có quy trình khiếu nại/hoàn tiền, và vá các lỗ hổng bảo mật đã biết.

**Trong phạm vi** (đánh số theo mục của PYC):

| Mục PYC | Hạng mục |
|---|---|
| 1 | Lịch chạy cố định → hệ thống tự sinh chuyến trước 60 ngày |
| 2, 3 | Thông báo: admin gửi tới tài xế/khách hàng; khách và tài xế có hộp thư thông báo |
| 3 | Quên mật khẩu (OTP) · điểm đánh giá nhà xe tính từ đánh giá thật · danh sách admin có phân trang + tìm kiếm |
| 4 | Hoàn tiền 2 nhánh: khách tự hủy → cộng ví ngay (giữ BR-04); 3 trường hợp đặc biệt → khiếu nại (lý do + ảnh) → admin duyệt. Trang **Quy định** (quy chế, khiếu nại, hoàn tiền) do admin soạn |
| 7 | Khoá tạm sau 5 lần sai (mật khẩu, PIN, OTP) · chờ giữa 2 lần gửi OTP · OTP lưu hash, dùng 1 lần · phiên đăng nhập bằng cookie HttpOnly, đăng xuất vô hiệu phiên · QR vé sinh tại trình duyệt |
| 8 | Ảnh lưu thành file, DB chỉ giữ đường dẫn · tách các view lớn thành component dùng chung |
| 9 | VIP: nạp tích lũy ≥ 10 triệu **HOẶC** ≥ 100 vé `CONFIRMED` · store riêng cho luồng đặt vé · cập nhật tài liệu |

**NGOÀI phạm vi** (PYC ghi "để sau"):

- Kênh gửi OTP thật (SMS/email/Zalo). **Trong lúc chưa có kênh**, OTP vẫn hiện trong response khi `OTP_EXPOSE_IN_RESPONSE=true` (chỉ dev). Đặt `false` thì response không còn OTP — đúng tiêu chí L-12 — nhưng người dùng không nhận được mã. Đây là giới hạn có chủ đích, chờ quyết định kênh gửi.
- Chatbot AI, ZaloPay sandbox, đăng nhập Google, cấu hình production/deploy/giám sát, test tự động.

---

## 2. Quyết định đã chốt (2026-12-10)

| # | Câu hỏi | Quyết định |
|---|---|---|
| D-1 | Kênh nhận OTP khi không trả trong response | **Để sau.** Giữ cờ `OTP_EXPOSE_IN_RESPONSE` cho dev |
| D-2 | Chính sách khoá sau 5 lần sai | **Khoá 15 phút, tự mở; admin mở sớm được.** Bộ đếm lưu DB |
| D-3 | Điều kiện VIP (BR-07) | **Nạp tích lũy ≥ 10.000.000 HOẶC ≥ 100 vé `CONFIRMED`.** Bỏ điều kiện "≥ 10 chuyến" (đóng CH-05, L-06) |
| D-4 | Trường hợp được khiếu nại | (a) Đã trả tiền nhưng vé vẫn `PENDING`; (b) Chuyến bị nhà xe hủy/hoãn; (c) Hủy vé `CONFIRMED` vì lý do bất khả kháng. Admin soạn quy chế ở trang Quy định; sẽ bổ sung trường hợp sau |

---

## 3. Thiết kế theo hạng mục

### 3.1 Bảo mật đăng nhập / PIN / OTP (PYC mục 7)

**Khoá tạm (D-2)** — cột mới ở `users`:

| Cột | Ý nghĩa |
|---|---|
| `failed_login_count`, `login_locked_until` | Sai mật khẩu đăng nhập |
| `failed_pin_count`, `pin_locked_until` | Sai PIN thanh toán |
| `token_version` | Tăng khi đăng xuất / đổi mật khẩu → mọi JWT cũ mất hiệu lực |

- Sai lần thứ 5 → `*_locked_until = now + 15 phút`, đặt lại bộ đếm. Đang khoá → từ chối **trước khi** kiểm mật khẩu/PIN (không lộ đúng/sai), HTTP **429** + "Tài khoản tạm khóa do nhập sai quá 5 lần. Thử lại sau HH:mm".
- Đúng → đặt lại bộ đếm về 0.
- Admin: `POST /api/admin/users/{id}/unlock` xoá mọi khoá + bộ đếm.
- Bộ đếm ghi bằng transaction riêng (`REQUIRES_NEW`) để không bị rollback cùng lỗi "sai mật khẩu".

**OTP (L-09, L-12)** — bảng mới `otp_codes` (tách khỏi `notifications`, để `notifications` chỉ còn thông báo thật):

| Cột | Ý nghĩa |
|---|---|
| `user_id`, `purpose` | `PAYMENT` / `TOPUP` / `RESET_PASSWORD` |
| `code_hash` | bcrypt của OTP — DB không còn OTP nguyên văn |
| `payload` | JSON dữ liệu đi kèm (paymentId, amount…) |
| `expires_at`, `used_at`, `attempt_count`, `created_at` | |

- Hiệu lực 5 phút (BR-12). Dùng xong ghi `used_at` → không xác thực được lần 2.
- Sai 5 lần trên cùng một mã → mã bị huỷ, phải xin mã mới.
- **Chờ 60 giây** giữa hai lần xin OTP cùng mục đích → 429 "Vui lòng đợi N giây trước khi yêu cầu OTP mới".
- Xin OTP mới → mọi mã cũ chưa dùng cùng mục đích bị huỷ.

**Phiên bằng cookie (L-10):**

- Đăng nhập/đăng ký → backend đặt cookie `pam_token` (JWT): `HttpOnly`, `Secure` (env `COOKIE_SECURE`, mặc định `true`; trình duyệt chấp nhận `Secure` trên `http://localhost`), `SameSite=Strict`, `Path=/api`. Body **không** còn `token`.
- JWT mang claim `ver` = `users.token_version`; filter từ chối khi lệch.
- `POST /api/auth/logout` → tăng `token_version` + xoá cookie. Đổi mật khẩu / quên mật khẩu → tăng `token_version` (phiên khác bị đăng xuất), cấp lại cookie cho phiên hiện tại.
- Frontend: axios `withCredentials: true`, bỏ gắn `Authorization`; store auth chỉ giữ user trong bộ nhớ, mở app gọi `GET /api/auth/me` để khôi phục phiên. **Không** còn gì trong `sessionStorage/localStorage` liên quan phiên.
- CSRF: cookie `SameSite=Strict` + CORS chỉ cho origin cấu hình → request từ site khác không mang cookie.

**QR (L-05):** sinh ảnh QR bằng thư viện `qrcode` (đã có trong `package.json`) ngay tại trình duyệt; bỏ `api.qrserver.com`.

### 3.2 VIP (PYC mục 9, D-3)

`BusinessRule.VIP_TICKET_THRESHOLD = 100`. `LoyaltyServiceImpl` chỉ xét `total_tickets` (vé `CONFIRMED`) và tổng nạp. Cột `users.total_trips` giữ lại (còn hiển thị) nhưng không còn ảnh hưởng VIP.

### 3.3 Lịch chạy cố định (PYC mục 1)

Bảng `trip_schedules`: `route_id`, `vehicle_id`, `operator_id`, `departure_time` (giờ VN, `TIME`), `days_of_week` (vd `1,2,3,4,5,6,7`), `price_override`, `assigned_driver_id`, `is_active`, `valid_from`, `valid_to`.

- Job `TripGeneratorScheduler`: chạy khi khởi động app và 00:05 hằng ngày (giờ VN) → với mỗi lịch đang bật, tạo chuyến cho các ngày từ hôm nay đến **+60 ngày** còn thiếu. Chống trùng bằng unique `(schedule_id, departure_time)` trên `trips` (cột mới `trips.schedule_id`).
- Admin: CRUD lịch chạy + nút "Sinh chuyến ngay". Tắt lịch không xoá chuyến đã sinh.
- Chuyến sinh ra là chuyến bình thường (sửa/đóng/xoá được như cũ).

### 3.4 Thông báo (PYC mục 2, 3)

Dùng lại bảng `notifications` (OTP đã chuyển sang `otp_codes`), thêm cột `title`, `sender_id`.

- Admin gửi: tới **tất cả khách hàng**, **tất cả tài xế**, **tất cả** hoặc **một tài khoản** → mỗi người nhận một dòng.
- Hệ thống tự gửi: xác nhận vé, hoàn tiền, kết quả khiếu nại.
- Khách/tài xế: chuông ở header (số chưa đọc), trang danh sách, đánh dấu đã đọc / đọc tất cả.

### 3.5 Quên mật khẩu (PYC mục 3)

`POST /api/auth/forgot-password {identifier}` → tạo OTP `RESET_PASSWORD` (chờ 60 giây, khoá theo D-2). Luôn trả cùng một thông báo dù tài khoản có tồn tại hay không (chống dò tài khoản).
`POST /api/auth/reset-password {identifier, otp, newPassword}` → đổi mật khẩu, tăng `token_version`, xoá khoá đăng nhập.
Kênh nhận OTP: xem D-1.

### 3.6 Điểm đánh giá nhà xe (PYC mục 3)

`operators.rating` = trung bình `reviews.rating` của mọi chuyến thuộc nhà xe (làm tròn 1 chữ số), cập nhật ngay khi có đánh giá mới; thêm `operators.review_count`. Chưa có đánh giá → `rating = NULL`, giao diện hiện "Chưa có đánh giá" (bỏ số giả `4.8`). Admin không sửa tay rating nữa.

### 3.7 Danh sách admin (PYC mục 3)

Booking, payment, trip, user, khiếu nại: `?page=&size=&q=&status=` → `{ items, total, page, size }`, mặc định 20/trang, tối đa 100. Bỏ giới hạn cứng 100/200.

### 3.8 Khiếu nại & hoàn tiền (PYC mục 4, D-4)

- Khách tự hủy: giữ nguyên BR-04 (PENDING miễn phí; CONFIRMED hoàn 90% vào ví ngay).
- Bảng `complaints`: `booking_id`, `user_id`, `type` (`PAID_BUT_PENDING` / `TRIP_CANCELLED_BY_OPERATOR` / `FORCE_MAJEURE`), `reason`, `image_url`, `status` (`PENDING` / `APPROVED` / `REJECTED`), `refund_amount`, `admin_note`, `handled_by`, `created_at`, `handled_at`.
- Mỗi booking chỉ một khiếu nại đang `PENDING`.
- Admin duyệt → nhập số tiền hoàn (≤ số đã thanh toán, với `PAID_BUT_PENDING` là số khách khai đã trả) → cộng ví (`wallet_transactions` type `REFUND`), ghi `refunds` status `COMPLETED`; booking chuyển `CANCELLED` nếu còn hiệu lực. Từ chối → ghi `admin_note`. Kết quả gửi thông báo cho khách.
- Trang **Quy định** (`/quy-dinh`): bảng `policies` (`slug`, `title`, `content`, `updated_at`) — 3 mục mặc định: quy chế, khiếu nại, hoàn tiền; admin sửa nội dung (văn bản thuần, hiển thị giữ xuống dòng, không render HTML).

### 3.9 Ảnh lưu thành file (PYC mục 8)

- `POST /api/files/images` (multipart, đã đăng nhập) → lưu `UPLOAD_DIR/<yyyy>/<MM>/<uuid>.<ext>`, trả `{ url: "/uploads/..." }`. Chỉ nhận PNG/JPEG/WebP ≤ 2 MB, kiểm cả magic bytes.
- Backend phục vụ `/uploads/**` tĩnh. Cột ảnh chỉ còn chứa đường dẫn.
- Dữ liệu cũ dạng `data:image/...;base64` → chuyển một lần lúc khởi động (job idempotent: chỉ xử lý dòng còn bắt đầu bằng `data:`).

### 3.10 Frontend: store đặt vé & tách component (PYC mục 8, 9; L-13)

- `store/modules/booking.js` là nguồn duy nhất cho luồng tìm chuyến → chọn ghế → hành khách → thanh toán; bỏ mọi `sessionStorage` (`selected_trip`, `current_booking`, `payment_data`, `search_*`).
- Tách `AdminView` theo tab (`views/admin/tabs/*.vue`), và các khối dùng chung (bảng phân trang, ô QR, modal xác nhận, hộp thư thông báo) vào `components/`.

---

## 4. Business Rules thay đổi

| Mã | Trước | Sau |
|---|---|---|
| BR-07 | Nạp ≥ 10 tr **hoặc** ≥ 10 vé (code còn xét ≥ 10 chuyến) | Nạp ≥ 10 tr **hoặc** ≥ 100 vé `CONFIRMED` |
| BR-12 | OTP 6 số, 5 phút, lưu ở `notifications` | OTP 6 số, 5 phút, **lưu hash** ở `otp_codes`, dùng 1 lần, sai 5 lần huỷ mã, chờ 60 giây giữa 2 lần gửi |
| BR-19 (mới) | — | Sai mật khẩu / PIN 5 lần liên tiếp → khoá tạm 15 phút; admin mở sớm được |
| BR-20 (mới) | — | Khiếu nại hoàn tiền cho 3 trường hợp D-4, admin duyệt và quyết định số tiền |
| BR-21 (mới) | — | Lịch chạy cố định sinh chuyến trước 60 ngày |

---

## 5. Thay đổi CSDL (user tự chạy, file `source_code/sql/DDL/05…`)

`users` (+5 cột) · `otp_codes` (mới) · `notifications` (+`title`, `sender_id`) · `trip_schedules` (mới) · `trips` (+`schedule_id`, unique) · `operators` (+`review_count`) · `complaints` (mới) · `policies` (mới).

---

## 6. Tiêu chí nghiệm thu (lấy từ PYC)

| Mã | Tiêu chí |
|---|---|
| NT-01 | Nhập sai mật khẩu/PIN quá 5 lần → bị từ chối, kể cả khi gọi API trực tiếp |
| NT-02 | Hết 15 phút khoá → đăng nhập lại bình thường; admin mở khoá → dùng được ngay |
| NT-03 | DB không chứa OTP nguyên văn; với `OTP_EXPOSE_IN_RESPONSE=false` response không chứa OTP |
| NT-04 | OTP hết hạn hoặc đã dùng → không xác thực được |
| NT-05 | Xin OTP 2 lần trong 60 giây → lần 2 bị từ chối |
| NT-06 | Không còn token trong `localStorage`/`sessionStorage`; cookie có `HttpOnly`, `Secure`, `SameSite` |
| NT-07 | Đăng xuất → cookie cũ (copy lại) gọi API bị 401 |
| NT-08 | Ảnh QR vé không gọi ra domain ngoài (tab Network) |
| NT-09 | Khách có 100 vé `CONFIRMED` → lên VIP; 99 vé → chưa |
| NT-10 | Tạo lịch chạy → có chuyến cho 60 ngày tới; chạy lại không sinh trùng |
| NT-11 | Admin gửi thông báo → đúng nhóm người nhận thấy, đếm chưa đọc đúng |
| NT-12 | Quên mật khẩu → đổi được mật khẩu, phiên cũ bị đăng xuất |
| NT-13 | Đánh giá mới → điểm nhà xe đổi theo |
| NT-14 | Danh sách admin phân trang, tìm kiếm; thấy được bản ghi cũ hơn 200 dòng |
| NT-15 | Khiếu nại có lý do + ảnh → admin duyệt → ví khách tăng đúng số tiền, khách nhận thông báo |
| NT-16 | Upload ảnh → DB lưu đường dẫn, ảnh base64 cũ được chuyển thành file |

---

## 7. Rủi ro

- Chuyển sang cookie thay đổi toàn bộ cách frontend xác thực → phải thử lại mọi màn sau giai đoạn 1.
- Tắt `OTP_EXPOSE_IN_RESPONSE` khi chưa có kênh gửi = khoá luôn thanh toán ví / nạp ví / quên mật khẩu.
- Khoá 15 phút có thể bị lợi dụng để làm phiền người khác (biết SĐT là khoá được 15 phút); chấp nhận vì không khoá vĩnh viễn.

---

## 8. Ghi chú cho Dev

- Mọi SQL idempotent, user tự chạy (skill `db-change`). Không tự chạy lệnh ghi DB.
- Endpoint mới → cập nhật `tai_lieu/04_thiet_ke/TKCT.md` + `SecurityConfig`.

---

## 9. Giai đoạn triển khai & tiến độ

| GĐ | Nội dung | Trạng thái |
|---|---|---|
| 1 | §3.1 bảo mật (khoá tạm, OTP hash + chờ, cookie + đăng xuất, QR nội bộ) + §3.2 VIP | Xong code (2026-12-10) — chờ user chạy DDL 05 + thử tay |
| 2 | §3.3 lịch chạy · §3.4 thông báo · §3.5 quên mật khẩu · §3.6 rating · §3.7 phân trang | Xong code (2026-12-10) — chờ user chạy DDL 06 + thử tay |
| 3 | §3.8 khiếu nại + trang Quy định | Xong code (2026-12-10) — chờ user chạy DDL 07 + thử tay |
| 4a | §3.9 ảnh thành file · §3.10 store đặt vé (L-13) | Xong code (4a + 4b, 2026-12-10) — không cần DDL; chờ user thử tay |
| 4b | §3.10 tách `AdminView` thành component | Xong code (4a + 4b, 2026-12-10) — cũng tách Driver/Landing/MyTickets + BaseModal + utils/format; chờ user thử tay |
| 5 | Cập nhật BRD/SRS/TKCT/TKCSDL/hướng dẫn theo thay đổi | Xong (2026-12-10) |
