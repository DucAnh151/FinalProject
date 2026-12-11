-- ============================================================
-- Pam Travel — DDL 08: PYC-02 vá lỗi sau PYC-01
-- Task      : PYC/pyc_02.md §1, §5
-- Database  : pam_travel (MariaDB ≥ 10.6, InnoDB, utf8mb4)
-- Nội dung  :
--   1. booking_seats.passenger_name / passenger_phone cho phép NULL
--      (backend tạo đơn lưu ghế ngay, khai hành khách ở bước sau)
--   2. UNIQUE booking_seats(booking_id, seat_id), UNIQUE tickets(booking_seat_id)
--   3. Index cho job nền / danh sách thường dùng
--   4. CHECK cơ bản: số dư ví ≥ 0, tiền ≥ 0, sao đánh giá 1..5
-- Idempotent: MODIFY / CREATE [UNIQUE] INDEX IF NOT EXISTS / DROP CONSTRAINT IF EXISTS + ADD CONSTRAINT — chạy lại an toàn.
-- Chạy      : 1 lần trên mỗi môi trường, SAU DDL/01 → 07 và TRƯỚC khi khởi động backend bản mới.
-- Rollback  : xem cuối file
-- ============================================================

-- ============================================================
-- BƯỚC 0 — KIỂM DỮ LIỆU TRƯỚC KHI CHẠY (chỉ đọc, chạy từng câu; mong đợi: 0 dòng)
-- Dòng nào trả kết quả thì phải xử lý trước, nếu không UNIQUE / CHECK bên dưới sẽ báo lỗi.
-- ============================================================
--
-- (a) Ghế trùng trong cùng một đơn → vi phạm UNIQUE booking_seats(booking_id, seat_id)
-- SELECT booking_id, seat_id, COUNT(*) AS so_dong
--   FROM booking_seats GROUP BY booking_id, seat_id HAVING COUNT(*) > 1;
--
-- (b) Một booking_seat có nhiều vé → vi phạm UNIQUE tickets(booking_seat_id)
-- SELECT booking_seat_id, COUNT(*) AS so_ve
--   FROM tickets GROUP BY booking_seat_id HAVING COUNT(*) > 1;
--
-- (c) Số dư ví âm → vi phạm CHECK users.wallet_balance >= 0
-- SELECT id, full_name, wallet_balance FROM users WHERE wallet_balance < 0;
--
-- (d) Tiền âm → vi phạm CHECK tiền >= 0
-- SELECT 'bookings' AS bang, id, total_amount AS gia_tri FROM bookings WHERE total_amount < 0
-- UNION ALL SELECT 'payments', id, amount FROM payments WHERE amount < 0
-- UNION ALL SELECT 'refunds', id, amount FROM refunds WHERE amount < 0;
--
-- (e) Số sao ngoài 1..5 → vi phạm CHECK reviews.rating
-- SELECT id, booking_id, rating FROM reviews WHERE rating < 1 OR rating > 5;
--
-- Cách xử lý gợi ý (MỌI câu UPDATE/DELETE phải có WHERE — DataGrip chặn câu không WHERE).
-- Chỉ chạy sau khi đã xem kết quả SELECT ở trên và chắc chắn:
--   (a) xoá bản ghi trùng, giữ id nhỏ nhất:
--       DELETE bs FROM booking_seats bs
--         JOIN booking_seats keep ON keep.booking_id = bs.booking_id AND keep.seat_id = bs.seat_id AND keep.id < bs.id
--        WHERE bs.id > 0;   -- lưu ý: nếu bản ghi trùng đã có vé thì xử lý tay, không xoá
--   (c) UPDATE users SET wallet_balance = 0 WHERE wallet_balance < 0;
--   (e) UPDATE reviews SET rating = LEAST(5, GREATEST(1, rating)) WHERE rating < 1 OR rating > 5;
-- ============================================================

-- ---------- 1. Hành khách khai sau khi tạo đơn ----------
ALTER TABLE `booking_seats` MODIFY COLUMN `passenger_name` VARCHAR(200) NULL;
ALTER TABLE `booking_seats` MODIFY COLUMN `passenger_phone` VARCHAR(15) NULL;

-- ---------- 2. Unique: chặn trùng ghế trong đơn, trùng vé cho một ghế ----------
CREATE UNIQUE INDEX IF NOT EXISTS `booking_seats_booking_id_seat_id_key` ON `booking_seats`(`booking_id`, `seat_id`);
CREATE UNIQUE INDEX IF NOT EXISTS `tickets_booking_seat_id_key` ON `tickets`(`booking_seat_id`);

-- ---------- 3. Index cho job nền (SeatUnlocker, TripCloser) và danh sách ----------
CREATE INDEX IF NOT EXISTS `idx_bookings_status_expires` ON `bookings`(`status`, `expires_at`);
CREATE INDEX IF NOT EXISTS `idx_trip_seat_status_status_locked_until` ON `trip_seat_status`(`status`, `locked_until`);
CREATE INDEX IF NOT EXISTS `idx_trips_status_departure` ON `trips`(`status`, `departure_time`);
CREATE INDEX IF NOT EXISTS `idx_notifications_user_created` ON `notifications`(`user_id`, `created_at`);
CREATE INDEX IF NOT EXISTS `idx_bookings_user_created` ON `bookings`(`user_id`, `created_at`);

-- ---------- 4. CHECK cơ bản ----------
-- wallet_balance cho phép NULL (DEFAULT 0) → NULL luôn qua CHECK
-- MariaDB không hỗ trợ `ADD CONSTRAINT IF NOT EXISTS ... CHECK` → idempotent bằng DROP IF EXISTS rồi ADD.
-- Mỗi câu viết trên 1 dòng để DataGrip không tách sai câu lệnh.
ALTER TABLE `users` DROP CONSTRAINT IF EXISTS `chk_users_wallet_balance_nonneg`;
ALTER TABLE `users` ADD CONSTRAINT `chk_users_wallet_balance_nonneg` CHECK (`wallet_balance` >= 0);
ALTER TABLE `bookings` DROP CONSTRAINT IF EXISTS `chk_bookings_total_amount_nonneg`;
ALTER TABLE `bookings` ADD CONSTRAINT `chk_bookings_total_amount_nonneg` CHECK (`total_amount` >= 0);
ALTER TABLE `payments` DROP CONSTRAINT IF EXISTS `chk_payments_amount_nonneg`;
ALTER TABLE `payments` ADD CONSTRAINT `chk_payments_amount_nonneg` CHECK (`amount` >= 0);
ALTER TABLE `refunds` DROP CONSTRAINT IF EXISTS `chk_refunds_amount_nonneg`;
ALTER TABLE `refunds` ADD CONSTRAINT `chk_refunds_amount_nonneg` CHECK (`amount` >= 0);
ALTER TABLE `reviews` DROP CONSTRAINT IF EXISTS `chk_reviews_rating_range`;
ALTER TABLE `reviews` ADD CONSTRAINT `chk_reviews_rating_range` CHECK (`rating` BETWEEN 1 AND 5);

-- ============================================================
-- ROLLBACK (chạy thủ công nếu cần quay lại)
-- ALTER TABLE `reviews` DROP CONSTRAINT IF EXISTS `chk_reviews_rating_range`;
-- ALTER TABLE `refunds` DROP CONSTRAINT IF EXISTS `chk_refunds_amount_nonneg`;
-- ALTER TABLE `payments` DROP CONSTRAINT IF EXISTS `chk_payments_amount_nonneg`;
-- ALTER TABLE `bookings` DROP CONSTRAINT IF EXISTS `chk_bookings_total_amount_nonneg`;
-- ALTER TABLE `users` DROP CONSTRAINT IF EXISTS `chk_users_wallet_balance_nonneg`;
-- DROP INDEX IF EXISTS `idx_bookings_user_created` ON `bookings`;
-- DROP INDEX IF EXISTS `idx_notifications_user_created` ON `notifications`;
-- DROP INDEX IF EXISTS `idx_trips_status_departure` ON `trips`;
-- DROP INDEX IF EXISTS `idx_trip_seat_status_status_locked_until` ON `trip_seat_status`;
-- DROP INDEX IF EXISTS `idx_bookings_status_expires` ON `bookings`;
-- DROP INDEX IF EXISTS `tickets_booking_seat_id_key` ON `tickets`;
-- DROP INDEX IF EXISTS `booking_seats_booking_id_seat_id_key` ON `booking_seats`;
-- (passenger_name / passenger_phone NOT NULL lại chỉ làm được khi không còn dòng NULL:
--  UPDATE booking_seats SET passenger_name = '' WHERE passenger_name IS NULL; ... rồi MODIFY ... NOT NULL)
-- ============================================================
