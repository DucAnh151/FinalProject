# Thiết kế CSDL — MariaDB `pam_travel`

Sinh từ `source_code/sql/DDL/*.sql` (nguồn chuẩn là script, file này chỉ mô tả).
MariaDB ≥ 10.6, InnoDB, `utf8mb4_unicode_ci` (chuyển từ PostgreSQL ngày 2026-12-09, QĐ-11). Quy ước kiểu:
`AUTO_INCREMENT` thay `SERIAL`/`BIGSERIAL`; `DATETIME(6)` **luôn lưu giờ UTC** (↔ `Instant`, mặc định `UTC_TIMESTAMP(6)`);
`JSON` thay `JSONB`. Cột `row_number` của `seats` trùng từ khoá → bọc backtick trong SQL. Ý nghĩa nghiệp vụ từng bảng:
[../00_dau_vao/kien_truc/KIEN_TRUC_CSDL.md](../00_dau_vao/kien_truc/KIEN_TRUC_CSDL.md), [../00_dau_vao/TONG_QUAN_DU_LIEU.md](../00_dau_vao/TONG_QUAN_DU_LIEU.md).

## 1. Đối tượng phụ trợ (views / hàm)

| Đối tượng | Loại | Script |
|---|---|---|
| `v_trip_seat_summary` | view | `sql/views/01_v_trip_seat_summary.sql` |
| `v_booking_detail` | view | `sql/views/02_v_booking_detail.sql` |
| `v_revenue_by_day` | view | `sql/views/03_v_revenue_by_day.sql` |
| `v_operator_rating` | view | `sql/views/04_v_operator_rating.sql` |
| `fn_trip_price`, `fn_booking_total` | hàm (BR-08) | `sql/congthuctinhtoan/01_fn_gia_ve.sql` |
| `fn_refund_amount`, `fn_cancel_fee` | hàm (BR-04) | `sql/congthuctinhtoan/02_fn_hoan_tien.sql` |
| `v_vip_eligibility` | view (BR-07) | `sql/congthuctinhtoan/03_vip_eligibility.sql` |

## 2. Chi tiết bảng

### `provinces`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `name` | VARCHAR(100) |  |  |  |
| `slug` | VARCHAR(100) |  |  |  |

Index: `UNIQUE (slug)`

### `operators`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `name` | VARCHAR(150) |  |  |  |
| `hotline` | VARCHAR(20) | ✔ |  |  |
| `logo_url` | TEXT | ✔ |  |  |
| `is_active` | BOOLEAN |  | `true` |  |
| `banner_url` | TEXT | ✔ |  |  |
| `description` | TEXT | ✔ |  |  |
| `rating` | DECIMAL(2,1) | ✔ | `NULL` |  |
| `review_count` | INT |  | `0` |  |

`rating` = trung bình `reviews.rating` của mọi chuyến thuộc nhà xe (làm tròn 1 chữ số), do backend tính lại khi có đánh giá mới (DDL/06, PYC-01 §3.6); `NULL` = chưa có đánh giá.

### `vehicle_types`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `name` | VARCHAR(100) |  |  |  |
| `seat_layout_json` | JSON |  |  |  |
| `total_seats` | INTEGER |  |  |  |
| `floors` | INTEGER |  | `1` |  |

### `users`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `phone_number` | VARCHAR(15) | ✔ |  |  |
| `email` | VARCHAR(255) | ✔ |  |  |
| `full_name` | VARCHAR(200) | ✔ |  |  |
| `password_hash` | VARCHAR(255) | ✔ |  |  |
| `role` | VARCHAR(10) |  | `'CUSTOMER'` |  |
| `avatar_url` | TEXT | ✔ |  |  |
| `is_active` | BOOLEAN |  | `true` |  |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |
| `payment_pin` | VARCHAR(255) | ✔ |  |  |
| `loyalty_tier` | VARCHAR(20) | ✔ | `'STANDARD'` |  |
| `total_tickets` | INTEGER | ✔ | `0` |  |
| `total_trips` | INTEGER | ✔ | `0` |  |
| `wallet_balance` | BIGINT | ✔ | `0` |  |
| `failed_login_count` | INT |  | `0` | Số lần sai mật khẩu liên tiếp (DDL/05, BR-19) |
| `login_locked_until` | DATETIME(6) (UTC) | ✔ |  | Khoá đăng nhập đến thời điểm này (DDL/05) |
| `failed_pin_count` | INT |  | `0` | Số lần sai PIN liên tiếp (DDL/05, BR-19) |
| `pin_locked_until` | DATETIME(6) (UTC) | ✔ |  | Khoá PIN đến thời điểm này (DDL/05) |
| `token_version` | INT |  | `0` | Tăng khi đăng xuất / đổi mật khẩu → JWT cũ mất hiệu lực (DDL/05) |

Index: `UNIQUE (phone_number)` · `UNIQUE (email)`

### `vehicles`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `operator_id` | INTEGER |  |  | FK → operators.id |
| `vehicle_type_id` | INTEGER |  |  | FK → vehicle_types.id |
| `license_plate` | VARCHAR(20) |  |  |  |
| `name` | VARCHAR(100) | ✔ |  |  |

Index: `UNIQUE (license_plate)`

### `seats`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `vehicle_id` | INTEGER |  |  | FK → vehicles.id |
| `seat_name` | VARCHAR(10) |  |  |  |
| `floor_number` | INTEGER |  | `1` |  |
| `row_number` | INTEGER |  |  |  |
| `col_number` | INTEGER |  |  |  |

Index: `UNIQUE (vehicle_id, seat_name)`

### `routes`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `origin_province_id` | INTEGER |  |  | FK → provinces.id |
| `destination_province_id` | INTEGER |  |  | FK → provinces.id |
| `base_price` | INTEGER |  |  |  |
| `duration_minutes` | INTEGER |  |  |  |

### `route_stops`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `route_id` | INTEGER |  |  | FK → routes.id |
| `province_id` | INTEGER |  |  | FK → provinces.id |
| `stop_order` | INTEGER |  |  |  |
| `stop_name` | VARCHAR(200) |  |  |  |
| `offset_minutes` | INTEGER |  | `0` |  |
| `stop_type` | VARCHAR(10) |  |  |  |

Index: `UNIQUE (route_id, stop_order)`

### `trips`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `route_id` | INTEGER |  |  | FK → routes.id |
| `vehicle_id` | INTEGER |  |  | FK → vehicles.id |
| `operator_id` | INTEGER |  |  | FK → operators.id |
| `departure_time` | DATETIME(6) (UTC) |  |  |  |
| `arrival_time` | DATETIME(6) (UTC) |  |  |  |
| `price_override` | INTEGER | ✔ |  |  |
| `status` | VARCHAR(20) |  | `'OPEN'` |  |
| `assigned_driver_id` | BIGINT | ✔ |  | FK → users.id |
| `schedule_id` | BIGINT | ✔ |  | FK → trip_schedules.id (chuyến do lịch chạy sinh ra; DDL/06) |

Index: `(route_id, departure_time)`, `UNIQUE (schedule_id, departure_time)` (chống sinh trùng, BR-21)

### `trip_schedules` (DDL/06, BR-21)

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `route_id` | INT |  |  | FK → routes.id |
| `vehicle_id` | INT |  |  | FK → vehicles.id |
| `operator_id` | INT |  |  | FK → operators.id |
| `departure_time` | TIME |  |  | giờ khởi hành theo giờ VN |
| `days_of_week` | VARCHAR(20) |  |  | `1,2,...,7` (1 = Thứ hai) |
| `price_override` | INT | ✔ |  |  |
| `assigned_driver_id` | BIGINT | ✔ |  | FK → users.id |
| `is_active` | BOOLEAN |  | `true` |  |
| `valid_from` | DATE | ✔ |  | ngày VN |
| `valid_to` | DATE | ✔ |  | ngày VN |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |

### `trip_seat_status`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `trip_id` | BIGINT |  |  | FK → trips.id |
| `seat_id` | BIGINT |  |  | FK → seats.id |
| `status` | VARCHAR(15) |  | `'AVAILABLE'` |  |
| `locked_until` | DATETIME(6) (UTC) | ✔ |  |  |
| `locked_by_user_id` | BIGINT | ✔ |  | FK → users.id |

Index: `UNIQUE (trip_id, seat_id)`

### `bookings`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `user_id` | BIGINT |  |  | FK → users.id |
| `trip_id` | BIGINT |  |  | FK → trips.id |
| `pickup_stop_id` | INTEGER |  |  | FK → route_stops.id |
| `dropoff_stop_id` | INTEGER |  |  | FK → route_stops.id |
| `total_amount` | INTEGER |  |  |  |
| `status` | VARCHAR(15) |  | `'PENDING'` |  |
| `expires_at` | DATETIME(6) (UTC) | ✔ |  |  |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |
| `payment_method` | VARCHAR(20) | ✔ | `'ONLINE'` |  |

Index: `(trip_id)` · `(user_id)`

### `booking_seats`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `booking_id` | BIGINT |  |  | FK → bookings.id |
| `seat_id` | BIGINT |  |  | FK → seats.id |
| `passenger_name` | VARCHAR(200) | ✔ |  | NULL đến khi khai hành khách (DDL 08) |
| `passenger_phone` | VARCHAR(15) | ✔ |  | NULL đến khi khai hành khách (DDL 08) |

Index: UNIQUE `(booking_id, seat_id)` (DDL 08). `tickets`: UNIQUE `(booking_seat_id)` (DDL 08).

### `payments`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `booking_id` | BIGINT |  |  | FK → bookings.id |
| `gateway` | VARCHAR(20) |  |  |  |
| `gateway_txn_id` | VARCHAR(100) | ✔ |  |  |
| `amount` | INTEGER |  |  |  |
| `status` | VARCHAR(15) |  | `'PENDING'` |  |
| `paid_at` | DATETIME(6) (UTC) | ✔ |  |  |
| `gateway_raw_response` | TEXT | ✔ |  |  |

Index: `UNIQUE (gateway_txn_id)`

### `refunds`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `booking_id` | BIGINT |  |  | FK → bookings.id |
| `payment_id` | BIGINT | ✔ |  | FK → payments.id (NULL khi hoàn theo khiếu nại PAID_BUT_PENDING chưa có payment; DDL/07) |
| `amount` | INTEGER |  |  |  |
| `refund_rate` | DECIMAL(3,2) |  |  |  |
| `status` | VARCHAR(15) |  | `'PENDING'` |  |
| `requested_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |
| `processed_at` | DATETIME(6) (UTC) | ✔ |  |  |

### `tickets`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `booking_id` | BIGINT |  |  | FK → bookings.id |
| `booking_seat_id` | BIGINT |  |  | FK → booking_seats.id |
| `qr_code` | VARCHAR(255) |  |  |  |
| `status` | VARCHAR(15) |  | `'ISSUED'` |  |
| `checked_in_at` | DATETIME(6) (UTC) | ✔ |  |  |
| `checked_in_by` | BIGINT | ✔ |  | FK → users.id |

Index: `UNIQUE (qr_code)`

### `reviews`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `trip_id` | BIGINT |  |  | FK → trips.id |
| `user_id` | BIGINT |  |  | FK → users.id |
| `booking_id` | BIGINT |  |  | FK → bookings.id |
| `rating` | INTEGER |  |  |  |
| `comment` | TEXT | ✔ |  |  |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |

Index: `UNIQUE (booking_id, user_id)`

### `notifications`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `user_id` | BIGINT |  |  | FK → users.id |
| `type` | VARCHAR(30) |  |  | `ADMIN_MESSAGE` / `BOOKING_CONFIRMED` / `REFUND` |
| `title` | VARCHAR(200) | ✔ |  | DDL/06 |
| `content` | TEXT |  |  |  |
| `sender_id` | BIGINT | ✔ |  | FK → users.id (admin gửi; NULL = hệ thống) — DDL/06 |
| `is_read` | BOOLEAN |  | `false` |  |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |

### `otp_codes` (DDL/05, BR-12)

OTP thanh toán / nạp ví / quên mật khẩu — tách khỏi `notifications`; **không** lưu OTP nguyên văn.

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `user_id` | BIGINT |  |  | FK → users.id |
| `purpose` | VARCHAR(30) |  |  | `PAYMENT` / `TOPUP` / `RESET_PASSWORD` |
| `code_hash` | VARCHAR(100) |  |  | bcrypt của OTP |
| `payload` | TEXT | ✔ |  | JSON dữ liệu đi kèm (paymentId, amount…) |
| `attempt_count` | INT |  | `0` | Sai 5 lần → huỷ mã |
| `expires_at` | DATETIME(6) (UTC) |  |  | `created_at` + 5 phút |
| `used_at` | DATETIME(6) (UTC) | ✔ |  | Đã dùng (1 lần) |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |

Index: `(user_id, purpose, created_at)`

### `wallet_transactions`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `user_id` | BIGINT |  |  | FK → users.id |
| `type` | VARCHAR(20) |  |  |  |
| `amount` | BIGINT |  |  |  |
| `balance_after` | BIGINT |  |  |  |
| `description` | TEXT | ✔ |  |  |
| `booking_id` | BIGINT | ✔ |  | FK → bookings.id |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |

### `banners`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `title` | VARCHAR(200) | ✔ |  |  |
| `image_url` | TEXT | ✔ |  |  |
| `link_url` | TEXT | ✔ |  |  |
| `operator_id` | INTEGER | ✔ |  | FK → operators.id |
| `is_active` | BOOLEAN |  | `true` |  |
| `display_order` | INTEGER | ✔ | `0` |  |

### `popular_routes`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `route_id` | INTEGER |  |  | FK → routes.id |
| `image_url` | TEXT | ✔ |  |  |
| `description` | VARCHAR(300) | ✔ |  |  |
| `display_order` | INTEGER | ✔ | `0` |  |
| `is_active` | BOOLEAN |  | `true` |  |

### `faqs`

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | INT AUTO_INCREMENT |  |  | PK |
| `keywords` | TEXT |  |  |  |
| `question` | VARCHAR(500) | ✔ |  |  |
| `answer` | TEXT |  |  |  |
| `category` | VARCHAR(50) | ✔ |  |  |

### `complaints` (DDL/07, BR-20)

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `booking_id` | BIGINT |  |  | FK → bookings.id |
| `user_id` | BIGINT |  |  | FK → users.id (người khiếu nại) |
| `type` | VARCHAR(30) |  |  | `PAID_BUT_PENDING` / `TRIP_CANCELLED_BY_OPERATOR` / `FORCE_MAJEURE` |
| `reason` | TEXT |  |  |  |
| `image_url` | MEDIUMTEXT | ✔ |  | data URL base64 (tạm), GĐ4 chuyển thành đường dẫn file |
| `claimed_amount` | INT | ✔ |  | Số khách khai đã trả (PAID_BUT_PENDING) |
| `status` | VARCHAR(15) |  | `'PENDING'` | `PENDING` / `APPROVED` / `REJECTED` |
| `refund_amount` | INT | ✔ |  | Số tiền admin hoàn |
| `admin_note` | TEXT | ✔ |  |  |
| `handled_by` | BIGINT | ✔ |  | FK → users.id (admin) |
| `created_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |
| `handled_at` | DATETIME(6) (UTC) | ✔ |  |  |

Index: `(booking_id, status)`, `(user_id, created_at)`, `(status, created_at)`.

### `policies` (DDL/07)

| Cột | Kiểu | Null | Mặc định | Khoá |
|---|---|:-:|---|---|
| `id` | BIGINT AUTO_INCREMENT |  |  | PK |
| `slug` | VARCHAR(50) |  |  | UNIQUE (`quy-che`, `hoan-tien`, `khieu-nai`) |
| `title` | VARCHAR(200) |  |  |  |
| `content` | TEXT |  |  | Văn bản thuần |
| `updated_at` | DATETIME(6) (UTC) |  | `UTC_TIMESTAMP(6)` |  |
| `updated_by` | BIGINT | ✔ |  | FK → users.id |
