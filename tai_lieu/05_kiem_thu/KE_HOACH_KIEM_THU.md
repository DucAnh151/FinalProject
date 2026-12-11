# Kế hoạch kiểm thử

Dự án **chưa có test tự động**. Kiểm thử thủ công trên DB dev (đã chạy `sql/DDL` + `sql/DML`), backend + frontend chạy local
(xem [../06_ban_giao/HUONG_DAN_CAI_DAT.md](../06_ban_giao/HUONG_DAN_CAI_DAT.md)). Kết quả ghi cột “KQ” (✅/❌), lỗi ghi vào
[NHAT_KY_LOI.md](NHAT_KY_LOI.md).

Tài khoản cần chuẩn bị: 1 ADMIN, 1 DRIVER (được phân công ít nhất 1 chuyến), 2 CUSTOMER (A, B — dùng 2 trình duyệt / 1 cửa sổ ẩn danh).

## 1. Kiểm tra kỹ thuật (đã thực hiện khi bàn giao)

| # | Kiểm tra | Cách làm | KQ |
|---|---|---|---|
| K-01 | Backend biên dịch | `mvn -B -DskipTests package` (JDK 21) | ✅ |
| K-02 | Backend khởi động, nạp đủ bean | Chạy jar với DB giả → log `Started PamApplication` | ✅ |
| K-03 | API bảo vệ trả 401 JSON | `GET /api/bookings/my` không cookie phiên → `{ "error": ... }` 401 | ✅ |
| K-04 | Swagger liệt kê đủ endpoint | `/v3/api-docs` | ✅ |
| K-05 | Frontend build | `npm run build` trong `source_code/frontend` | ✅ |
| K-06 | Backend với **DB thật** | Chạy với `.env` thật, mở Landing, tìm chuyến | ⬜ |

## 2. Kịch bản nghiệp vụ (theo AC của BRD)

| # | AC / BR | Bước | Kết quả mong đợi | KQ |
|---|---|---|---|---|
| T-01 | AC-01 | Mở `http://localhost:5173` chưa đăng nhập | Landing hiện tuyến phổ biến, nhà xe, banner, thống kê | ⬜ |
| T-02 | — | Đăng ký tài khoản mới | Thành công, tự đăng nhập (bản cũ lỗi 500) | ⬜ |
| T-03 | AC-02 | Tìm chuyến theo tuyến + ngày có dữ liệu seed | Chỉ chuyến **đúng ngày** đó; không có chuyến còn < 60 phút (BR-06) | ⬜ |
| T-04 | BR-02 | Chọn ghế thứ 6 | UI chặn; gọi thẳng API 6 ghế → 400 | ⬜ |
| T-05 | AC-03, AC-19 | A giữ ghế X; B chọn ghế X | B thấy ghế đã giữ / API trả 409 | ⬜ |
| T-06 | AC-04 | A giữ ghế, chờ > 5 phút không thanh toán | Ghế về AVAILABLE trong ≤ 1 phút sau hạn, booking CANCELLED | ⬜ |
| T-07 | — | Đặt vé, điền hành khách, chọn điểm đón/trả | Lưu thành công | ⬜ |
| T-08 | BR-05 | Màn thanh toán | Hiện cảnh báo hủy mất 10 % | ⬜ |
| T-09 | BR-11, BR-12, AC-05 | Thanh toán ví: PIN đúng + OTP đúng | Trừ đúng tiền, có dòng `wallet_transactions` PAYMENT, vé QR | ⬜ |
| T-10 | — | Nhập sai PIN / sai OTP | Báo lỗi 400, **không bị đăng xuất** | ⬜ |
| T-11 | BR-09 | Thanh toán ví khi số dư không đủ | Báo lỗi, số dư không âm | ⬜ |
| T-12 | BR-15, AC-13 | Thanh toán tiền mặt | Hiện mã đặt chỗ (booking ID) ngay | ⬜ |
| T-13 | BR-10 | Tài xế **không** được phân công xác nhận tiền mặt | 403 | ⬜ |
| T-14 | BR-10 | Tài xế được phân công xác nhận tiền mặt | Booking CONFIRMED, vé phát hành | ⬜ |
| T-15 | AC-07 | Tài xế quét QR hợp lệ / quét lại lần 2 | Lần 1 hợp lệ (USED); lần 2 báo đã dùng | ⬜ |
| T-16 | BR-04, AC-06 | Hủy vé đã thanh toán giá P | Ví +FLOOR(P × 0,9); ghế về AVAILABLE | ⬜ |
| T-17 | BR-07, AC-10 | Nạp ví tích lũy ≥ 10.000.000 (hoặc có ≥ 100 vé CONFIRMED — xem NT-09) | Hạng thành VIP_CUSTOMER | ⬜ |
| T-18 | BR-08, AC-11 | VIP đặt 2 ghế giá G | Tổng = ROUND(2G × 0,8) | ⬜ |
| T-19 | AC-12 | Admin nâng VIP thủ công | Khách thấy VIP sau khi tải lại | ⬜ |
| T-20 | AC-16, BR-16, AC-15 | Tài xế hoàn thành chuyến → khách đánh giá | Đánh giá được; đánh giá lần 2 cùng booking bị chặn | ⬜ |
| T-21 | BR-13 | ADMIN vào trang đặt vé / gọi `POST /api/bookings` | Router chặn; API 403 | ⬜ |
| T-22 | BR-14, AC-09 | Admin sửa / xoá / đổi role một tài khoản ADMIN khác | 403 | ⬜ |
| T-23 | AC-08 | Admin tạo / sửa / đóng / mở / xoá chuyến | Thành công; giờ đến ≤ giờ đi → 400 | ⬜ |
| T-24 | BR-17, AC-17 | DRIVER vào Settings / gọi `POST /api/payments/set-pin` | Không có mục PIN; API 403 | ⬜ |
| T-25 | BR-18, AC-18 | Đổi avatar ở mọi vai trò | Avatar hiện cạnh tên trên header | ⬜ |
| T-26 | AC-20 | Đổi mật khẩu (sai mật khẩu cũ / đúng) | Sai → 400 không đăng xuất; đúng → đăng nhập lại bằng mật khẩu mới | ⬜ |
| T-27 | AC-14 | Chatbot nhập từ khoá trong `faqs` | Trả đúng câu trả lời | ⬜ |

## 3. Kiểm thử bảo mật (thay đổi so với bản Express)

| # | Bước | Mong đợi | KQ |
|---|---|---|---|
| S-01 | Gọi `GET /api/wallet/{id của B}` bằng token của A | 403 | ⬜ |
| S-02 | `POST /api/bookings/{id booking của B}/cancel` bằng token của A | 403 | ⬜ |
| S-03 | CUSTOMER gọi `GET /api/admin/users` | 403 | ⬜ |
| S-04 | Sửa tay 1 ký tự trong cookie `pam_token` (DevTools → Application → Cookies) | 401 | ⬜ |
| S-05 | Admin khoá tài khoản A khi A đang đăng nhập → A gọi API | 401/403 ngay, không đợi token hết hạn | ⬜ |
| S-06 | `OTP_EXPOSE_IN_RESPONSE=false` → initiate thanh toán ví | Response không chứa OTP (người dùng cũng không nhận được mã — chưa có kênh gửi, D-1) | ⬜ |

## 4. Nghiệm thu PYC-01 (NT-01 … NT-16)

Điều kiện chung: đã chạy `sql/DDL/05 → 07` (xem [HUONG_DAN_CAI_DAT.md](../06_ban_giao/HUONG_DAN_CAI_DAT.md)), backend + frontend đã khởi động lại, tài khoản ADMIN / DRIVER / CUSTOMER A, B như đầu file.
Dev qua `http`: đặt `COOKIE_SECURE=false` trong `.env` nếu cookie không được lưu (xem hướng dẫn cài đặt). Tiêu chí lấy từ
[system-design PYC-01 §6](../04_thiet_ke/tasks/PYC-01-nang-cap-nghiep-vu/system-design.md).

| # | BR / mục | Bước | Kết quả mong đợi | KQ |
|---|---|---|---|---|
| NT-01 | BR-19 | (1) Đăng nhập sai mật khẩu 5 lần liên tiếp cùng một tài khoản; (2) lần 6 nhập **đúng** mật khẩu. (3) Lặp lại với PIN: thanh toán ví / nạp ví nhập sai PIN 5 lần. (4) Gọi thẳng `POST /api/auth/login` (Swagger) khi đang khoá | Lần 5 sai → khoá; lần 6 (đúng) vẫn bị từ chối HTTP 429 "Tài khoản tạm khóa do nhập sai quá 5 lần. Thử lại sau HH:mm"; PIN tương tự; gọi API trực tiếp cũng 429 | ⬜ |
| NT-02 | BR-19 | (1) Sau khi bị khoá chờ hết 15 phút (hoặc sửa `login_locked_until` về quá khứ — tự làm trên DB dev) rồi đăng nhập; (2) với tài khoản khác đang bị khoá: ADMIN vào tab Người dùng bấm **Mở khoá** → đăng nhập ngay | Cả hai đăng nhập được; bộ đếm về 0 | ⬜ |
| NT-03 | BR-12, L-09 | (1) `SELECT code_hash, payload FROM otp_codes ORDER BY id DESC LIMIT 3;` sau khi xin OTP (đồng thời `SELECT content FROM notifications` không còn OTP); (2) đặt `OTP_EXPOSE_IN_RESPONSE=false`, restart, xin OTP | (1) Chỉ thấy `code_hash` dạng `$2...`, không có 6 số nguyên văn; (2) response không có trường `otp` | ⬜ |
| NT-04 | BR-12 | Xin OTP, chờ > 5 phút rồi nhập; xin OTP, xác nhận đúng 1 lần rồi xác nhận lại bằng cùng mã; nhập sai OTP 5 lần | OTP hết hạn / đã dùng → 400 không xác thực được; sai 5 lần → mã bị huỷ, phải xin mã mới | ⬜ |
| NT-05 | BR-12 | Xin OTP (thanh toán ví / quên mật khẩu) 2 lần trong 60 giây | Lần 2 bị từ chối 429 "Vui lòng đợi N giây trước khi yêu cầu OTP mới" | ⬜ |
| NT-06 | L-10 | Đăng nhập, mở DevTools → Application | `localStorage`/`sessionStorage` không có token (chỉ có `pam_dark`, `pam_locale`, `pam_booking`); cookie `pam_token` có `HttpOnly`, `SameSite=Strict`, `Secure` (khi `COOKIE_SECURE=true`); response login không có `token` | ⬜ |
| NT-07 | L-10 | Đăng nhập, copy giá trị cookie `pam_token`, bấm Đăng xuất, đặt lại cookie đã copy (hoặc gọi API kèm cookie đó) rồi gọi `GET /api/auth/me` | 401 (token cũ mất hiệu lực do `token_version` tăng) | ⬜ |
| NT-08 | L-05 | Mở vé có QR (Vé của tôi, màn thanh toán xong) với tab Network | QR hiển thị; không có request nào tới domain ngoài (`api.qrserver.com`) | ⬜ |
| NT-09 | BR-07 | Khách có 99 vé `CONFIRMED` (dùng `users.total_tickets`/dữ liệu dev) rồi xác nhận thêm 1 vé; so sánh với 99 vé | 100 vé → `loyalty_tier = VIP_CUSTOMER`; 99 vé (và < 10 triệu nạp) → chưa VIP; số chuyến không ảnh hưởng | ⬜ |
| NT-10 | BR-21 | Admin tab **Lịch chạy** → tạo lịch (tuyến, xe, giờ, các thứ, đang bật) → xem tab Chuyến xe; bấm **Sinh chuyến ngay** lần nữa; restart backend | Có chuyến cho các ngày hợp lệ trong 60 ngày tới; sinh lại / restart **không** tạo chuyến trùng; tắt lịch không xoá chuyến đã sinh | ⬜ |
| NT-11 | Thông báo | Admin tab **Thông báo** gửi tới: tất cả khách; tất cả tài xế; một tài khoản. Đăng nhập khách / tài xế / người khác kiểm tra | Đúng nhóm nhận thấy thông báo ở chuông; số chưa đọc đúng; đánh dấu đã đọc / đọc tất cả giảm số | ⬜ |
| NT-12 | Quên mật khẩu | Ở `/login` chọn "Quên mật khẩu" với SĐT/email → nhập OTP + mật khẩu mới; trong lúc đó một phiên khác của cùng tài khoản đang mở | Đổi thành công, đăng nhập bằng mật khẩu mới; phiên cũ gọi API bị 401; tài khoản không tồn tại vẫn nhận cùng thông báo | ⬜ |
| NT-13 | Rating nhà xe | Khách đánh giá chuyến COMPLETED (BR-16) → xem Landing / tab Nhà xe; nhà xe chưa có đánh giá | Điểm nhà xe = trung bình đánh giá thật (1 chữ số), `review_count` tăng; chưa có → "Chưa có đánh giá" | ⬜ |
| NT-14 | Phân trang | Admin các tab Đặt vé / Thanh toán / Chuyến xe / Người dùng / Khiếu nại: đổi trang, nhập từ khoá `q`, lọc trạng thái | Phân trang `{items,total,page,size}` đúng; tìm kiếm hoạt động; thấy được bản ghi cũ hơn 200 dòng | ⬜ |
| NT-15 | BR-20 | Khách mở "Vé của tôi" → Khiếu nại (lý do + ảnh) một trong 3 trường hợp; Admin tab **Khiếu nại** → duyệt với số tiền hoàn ≤ số đã thanh toán; thử từ chối một khiếu nại khác | Duyệt: ví khách tăng đúng số tiền (`wallet_transactions` REFUND), `refunds` COMPLETED, đơn CANCELLED + nhả ghế, khách nhận thông báo; từ chối bắt buộc ghi chú; vượt số tiền → 400; mỗi đơn chỉ 1 khiếu nại PENDING | ⬜ |
| NT-16 | Ảnh | Upload avatar / ảnh khiếu nại; kiểm DB + thư mục `UPLOAD_DIR`; (nếu có dữ liệu base64 cũ) restart backend; thử upload file `.exe` đổi đuôi `.png` hoặc > 2 MB | Cột ảnh chỉ chứa `/uploads/yyyy/MM/uuid.ext`, file có trong `UPLOAD_DIR`; ảnh base64 cũ được chuyển thành file khi khởi động (log `[ImageMigrator]`); file giả / quá lớn bị từ chối 400 | ⬜ |

Kiểm tra thêm: trang **Quy định** `/quy-dinh` hiển thị 3 mục không cần đăng nhập, admin sửa nội dung ở tab Quy định → tải lại thấy nội dung mới, ký tự `<script>` hiện nguyên văn (không render HTML).

## 4b. Nghiệm thu PYC-02 (sau khi chạy DDL 08)

| Mã | Chủ đề | Thao tác | Mong đợi |
|---|---|---|---|
| NT-17 | Ghế & đơn (L-16) | Khách tạo đơn 2 ghế rồi `PUT /bookings/{id}/passengers` với 1 ghế, ghế trùng, ghế lạ | 400; chỉ tập ghế đúng bằng của đơn mới được lưu. Xem DB: `booking_seats` có đủ 2 dòng ngay sau khi tạo đơn |
| NT-18 | Nhả ghế | Đặt ghế → đợi hết 5 phút (hoặc huỷ) trong khi tài khoản khác đặt lại ghế đó | Ghế của người đặt sau không bị nhả |
| NT-19 | Cổng thanh toán (L-17) | `POST /payments/initiate` với `gateway=ABC`; với `VNPAY` khi `PAYMENT_SIMULATED_ENABLED=false`; `POST /payments/recharge` | 400 / 400 / 404-405 (endpoint đã bỏ) |
| NT-20 | Thanh toán (L-20) | Thanh toán khi chưa khai đủ hành khách; sau khi ghế bị nhả; chuyến đã đóng/hủy | 400 với thông báo tiếng Việt |
| NT-21 | Huỷ vé (L-21) | Huỷ vé đã thanh toán của chuyến chưa khởi hành; huỷ vé chuyến COMPLETED/CANCELLED/đã khởi hành | Hoàn 90% vào ví, có dòng `refunds` COMPLETED, `total_tickets` giảm; trường hợp sau → 400 |
| NT-22 | Báo cáo | Admin xem tổng doanh thu + biểu đồ 30 ngày sau khi có vé bị huỷ | Doanh thu đã trừ khoản hoàn |
| NT-23 | Tài xế | Tài xế bấm hoàn thành chuyến trước giờ khởi hành; xác nhận tiền mặt khi chuyến COMPLETED | 400 |
| NT-24 | Admin (L-22) | Xoá khách có khiếu nại; PUT chuyến với `status=XYZ`; đổi xe/tuyến của chuyến đã có đơn | 200; 400; 409 |
| NT-25 | OTP (L-19) | Gửi 2 request `confirm` song song cùng OTP | Chỉ 1 thành công |
| NT-26 | Seed (L-23) | Chạy `DML/01`, đăng nhập khach1/khach2/khach3, mở Vé của tôi | Mỗi khách thấy đơn của mình; khach3 VIP đơn 280.000đ |

## 4c. Nghiệm thu PYC-03 — phần backend (chạy lại file `sql/views/03_v_revenue_by_day.sql`)

| Mã | Chủ đề | Thao tác | Mong đợi |
|---|---|---|---|
| NT-27 | Tiền mặt (D-9) | Khách tạo 2 đơn cùng chuyến, đăng ký CASH cả hai | Đơn 2 → 409 tiếng Việt; gọi lại CASH cho đơn 1 vẫn thành công |
| NT-28 | Tự huỷ tiền mặt (D-9) | Tài xế `PUT /driver/trips/{id}/complete` (hoặc admin đặt chuyến COMPLETED/CANCELLED) khi còn đơn CASH chưa thu | Đơn → CANCELLED, ghế AVAILABLE, khách có thông báo; job dọn dự phòng log `[CashPendingCleaner]` |
| NT-29 | Khiếu nại (D-10) | Đơn online PENDING hết hạn bị job huỷ (khách đã khởi tạo thanh toán VNPAY/MOMO/CARD) → `GET /bookings/my` | `canComplain=true`; gửi PAID_BUT_PENDING + ảnh → admin duyệt: ví được cộng, ghế không bị nhả lần nữa; sau đó `canComplain=false` |
| NT-30 | Thanh toán (D-13) | Khởi tạo thanh toán online 2 lần cho cùng đơn | Payment PENDING cũ chuyển FAILED; OTP cũ không còn dùng được |
| NT-31 | Giới hạn (D-12) | Khách >100 đơn gọi `/bookings/my`; tài xế có chuyến cũ hơn 30 ngày | 100 đơn mới nhất; chuyến cũ không còn trong danh sách |
| NT-32 | Soát vé | Quét cùng 1 QR 2 lần đồng thời; quét vé chuyến khởi hành cách hôm nay > 12 giờ | 1 lần thành công; còn lại "Vé đã được sử dụng" / 400 |
| NT-33 | Đổi vai trò | Admin đổi CUSTOMER có PIN → DRIVER; đổi DRIVER có chuyến OPEN → CUSTOMER | PIN bị xoá; chuyến OPEN/CLOSED mất tài xế phân công |
| NT-34 | Đăng nhập | Đăng nhập SĐT không tồn tại và SĐT đúng + mật khẩu sai | Cùng thông báo, cùng 401; sai 5 lần vẫn khoá 15 phút (429) |
| NT-35 | Tổng quan | Admin `GET /api/admin/overview` | `{operatorCount, tripCount, bookingCount, revenue}`; revenue = tổng doanh thu ở `/admin/stats`; CUSTOMER → 403 |

## 5. Đối soát SQL (sau khi chạy `sql/views` + `sql/congthuctinhtoan`)

```sql
SELECT * FROM v_trip_seat_summary ORDER BY departure_time LIMIT 20;
SELECT * FROM v_vip_eligibility WHERE is_eligible AND loyalty_tier IS DISTINCT FROM 'VIP_CUSTOMER'; -- mong đợi: 0 dòng
SELECT fn_booking_total(250000, 2, true);   -- 400000
SELECT fn_refund_amount(333333);            -- 299999
```
