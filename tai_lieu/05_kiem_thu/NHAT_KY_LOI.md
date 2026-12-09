# Nhật ký lỗi & tồn đọng

Thêm dòng mới ở cuối. Trạng thái: Mở · Đang sửa · Đã sửa · Không sửa (ghi lý do).

| Mã | Ngày | Mức | Mô tả | Vị trí | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| L-01 | 2026-12-09 | Cao | Đăng ký luôn lỗi 500 — dùng biến `user` trước khi khai báo | Express `js/routes/auth.js` | Đã sửa | Viết lại trong `AuthServiceImpl` |
| L-02 | 2026-12-09 | Trung bình | Tìm chuyến trả kết quả 2 ngày (mốc cuối bị `setDate(+1)` sau khi đã là 23:59:59) | Express `js/routes/trips.js` | Đã sửa | `TripServiceImpl`: [đầu ngày VN, +1 ngày) |
| L-03 | 2026-12-09 | Nghiêm trọng | Backend không verify token → IDOR trên mọi API | Express toàn bộ | Đã sửa | JWT + `CurrentUser.assertSelf` |
| L-04 | 2026-12-09 | Nghiêm trọng | `POST /query` chạy SQL thô từ client | Express `js/server.js` | Đã sửa | Không port, đã xoá |
| L-05 | 2026-12-09 | Trung bình | Ảnh QR vé sinh qua `api.qrserver.com` → mã vé gửi ra bên thứ ba | `views/booking/PaymentView.vue`, `views/user/MyTicketsView.vue` | Mở | Dùng thư viện `qrcode` đã có (CH-06) |
| L-06 | 2026-12-09 | Thấp | Lệch BRD: VIP còn xét theo `total_trips ≥ 10`, BRD chỉ ghi nạp ≥ 10 tr hoặc ≥ 10 vé | `LoyaltyServiceImpl.evaluateByTrips` | Mở | Chờ CH-05 |
| L-07 | 2026-12-09 | Trung bình | SeatMapView gửi điểm đón/trả mặc định id 1/2 khi tuyến không có điểm dừng → backend mới trả 400 | `views/booking/SeatMapView.vue` | Mở | Hệ quả của thay đổi hành vi #8 |
| L-08 | 2026-12-09 | Trung bình | Chưa có rate limit cho đăng nhập / OTP / PIN | Backend | Mở | Đề xuất bucket4j hoặc filter đếm theo IP + user |
| L-09 | 2026-12-09 | Thấp | OTP lưu plaintext trong `notifications.content` (JSON) | `OtpServiceImpl` | Mở | Theo BR-12 hiện hành; có thể lưu hash |
| L-10 | 2026-12-09 | Thấp | Phiên lưu ở `sessionStorage` → XSS đọc được token | `store/modules/auth.js` | Mở | Cân nhắc cookie HttpOnly khi triển khai thật |
| L-11 | 2026-12-09 | Thấp | `sql/DDL` không có CHECK constraint cho cột trạng thái (Prisma bỏ khi sinh), trong khi DB thật có thể có. Trước khi thêm giá trị trạng thái mới, chạy `SELECT TABLE_NAME, CONSTRAINT_NAME, CHECK_CLAUSE FROM information_schema.CHECK_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = 'pam_travel';` để kiểm | `source_code/sql/DDL` | Mở | |
| L-12 | 2026-12-09 | Thấp | `OTP_EXPOSE_IN_RESPONSE` mặc định `true` trong `application.yml` (fallback trong `OtpServiceImpl` là `false`) → quên đặt biến khi triển khai thật sẽ lộ OTP | `application.yml` | Mở | Đặt `false` trong `.env` production |
| L-13 | 2026-12-09 | Thấp | SeatMapView / BookingView / PaymentView đọc-ghi `sessionStorage` trực tiếp (`selected_trip`, `current_booking`, `payment_data`) thay vì qua `bookingStore` | `views/booking/*` | Mở | |
