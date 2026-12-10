# Kiến trúc CSDL — MariaDB `pam_travel`

MariaDB ≥ 10.6, InnoDB, `utf8mb4` / `utf8mb4_unicode_ci`, cổng mặc định 3306. Chuyển từ PostgreSQL ngày 2026-12-09
(QĐ-11 — [../../NHAT_KY_QUYET_DINH.md](../../NHAT_KY_QUYET_DINH.md)).

Script: [source_code/sql](../../../source_code/sql/README.md). Mô tả dữ liệu nghiệp vụ chi tiết:
[../TONG_QUAN_DU_LIEU.md](../TONG_QUAN_DU_LIEU.md). Bảng cột chi tiết: [../../04_thiet_ke/TKCSDL.md](../../04_thiet_ke/TKCSDL.md).

## 1. 25 bảng theo nhóm (21 bảng gốc + 4 bảng PYC-01: `otp_codes`, `trip_schedules`, `complaints`, `policies`)

| Nhóm | Bảng | Ghi chú |
|---|---|---|
| Danh mục | `provinces`, `operators`, `vehicle_types` | `vehicle_types.seat_layout_json` (JSON) mô tả sơ đồ ghế |
| Xe & ghế | `vehicles`, `seats` | Ghế đặt tên `"{tầng}-{A|B}{hàng}"`, unique `(vehicle_id, seat_name)` |
| Tuyến | `routes`, `route_stops` | `route_stops.stop_type` PICKUP/DROPOFF, unique `(route_id, stop_order)` |
| Chuyến | `trips`, `trip_seat_status`, `trip_schedules` | Giá = `price_override` ?? `routes.base_price`; `assigned_driver_id` → users; `trips.schedule_id` + unique `(schedule_id, departure_time)` chống sinh trùng (BR-21) |
| Người dùng | `users`, `otp_codes` | role, `loyalty_tier` (STANDARD/VIP_CUSTOMER), `wallet_balance`, `payment_pin` (bcrypt); bộ đếm sai + thời điểm khoá (`failed_*_count`, `*_locked_until`, BR-19), `token_version` (vô hiệu phiên). `otp_codes`: OTP bcrypt-hash, dùng 1 lần (BR-12) |
| Đặt vé | `bookings`, `booking_seats` | `payment_method` ONLINE/CASH; `expires_at` cho BR-01 |
| Thanh toán | `payments`, `refunds`, `tickets` | `tickets.qr_code` unique; check-in ghi `checked_in_at/by`; `refunds.payment_id` cho NULL (hoàn theo khiếu nại) |
| Khiếu nại | `complaints` | Khiếu nại hoàn tiền (BR-20): `type`, `reason`, `image_url`, `status`, `refund_amount` |
| Ví | `wallet_transactions` | TOPUP / PAYMENT / REFUND, có `balance_after` |
| Tương tác | `reviews`, `notifications` | review unique `(booking_id, user_id)`; `notifications` chỉ còn thông báo thật (có `title`, `sender_id`) — OTP đã chuyển sang `otp_codes` |
| Landing | `banners`, `popular_routes`, `faqs`, `policies` | `policies`: trang Quy định (`slug`, `title`, `content` văn bản thuần) do admin soạn |

## 2. Ràng buộc then chốt

- **Chống double booking (BR-03):** unique `(trip_id, seat_id)` trên `trip_seat_status` + `INSERT IGNORE` rồi `UPDATE` có điều kiện trong backend (`TripSeatStatusRepo.tryLockSeat`).
- **Index truy vấn nóng:** `idx_trips_route_departure (route_id, departure_time)`, `idx_bookings_trip`, `idx_bookings_user`.
- **Ảnh:** các cột ảnh (`users.avatar_url`, `operators.logo_url/banner_url`, `complaints.image_url`, …) chỉ chứa **đường dẫn** (`/uploads/yyyy/MM/uuid.ext` hoặc `/images/...`); file thật nằm ở thư mục `UPLOAD_DIR` của backend → phải sao lưu cùng DB. Dữ liệu base64 cũ được `ImageMigrator` chuyển thành file khi khởi động.
- Khoá ngoại `ON DELETE NO ACTION` toàn bộ → xoá dữ liệu cha phải xoá con trước (backend xử lý trong transaction khi admin xoá user/chuyến).

## 3. Trạng thái (giá trị chuỗi, khai báo trong `AppStatus.java`)

| Bảng.cột | Giá trị |
|---|---|
| `trips.status` | OPEN, CLOSED, COMPLETED, CANCELLED (nhà xe hủy/hoãn — admin đặt tay) |
| `trip_seat_status.status` | AVAILABLE, LOCKED, CONFIRMED |
| `bookings.status` | PENDING, CONFIRMED, CANCELLED, COMPLETED |
| `payments.status` | PENDING, SUCCESS, FAILED |
| `payments.gateway` | CASH, WALLET (và giá trị cổng online giả lập) |
| `tickets.status` | ISSUED, USED, CANCELLED |
| `wallet_transactions.type` | TOPUP, PAYMENT, REFUND |
| `notifications.type` | ADMIN_MESSAGE, BOOKING_CONFIRMED, REFUND, COMPLAINT |
| `otp_codes.purpose` | PAYMENT, TOPUP, RESET_PASSWORD |
| `complaints.status` | PENDING, APPROVED, REJECTED |
| `complaints.type` | PAID_BUT_PENDING, TRIP_CANCELLED_BY_OPERATOR, FORCE_MAJEURE |
| `refunds.status` | COMPLETED |

“CASH_PENDING” (BR-10, BR-15) không phải một giá trị cột: là booking `PENDING` + `payment_method = 'CASH'`.

## 4. Quy ước

- Thời gian luôn `DATETIME(6)` **lưu giờ UTC** (backend `Instant`); tính “ngày” VN bằng `CONVERT_TZ(col, '+00:00', '+07:00')` (offset cố định, không cần bảng time zone); so với hiện tại dùng `UTC_TIMESTAMP(6)`, không `now()`.
- Khoá chính `INT`/`BIGINT AUTO_INCREMENT`; tên bảng/cột bọc backtick trong SQL (bắt buộc với cột `row_number` của `seats` — trùng từ khoá).
- Tên bảng/cột `snake_case`; API trả `camelCase` (mapper backend chịu trách nhiệm đổi tên).
- Không để ứng dụng tự đổi schema. Thay đổi → file idempotent mới trong `source_code/sql/DDL`.
