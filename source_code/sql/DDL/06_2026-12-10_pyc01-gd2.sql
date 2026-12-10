-- ============================================================
-- Pam Travel — DDL 06: PYC-01 giai đoạn 2
-- Database: pam_travel (MariaDB ≥ 10.6)
-- Thiết kế: tai_lieu/04_thiet_ke/tasks/PYC-01-nang-cap-nghiep-vu/system-design.md §3.3, §3.4, §3.6
--   - trip_schedules + trips.schedule_id: lịch chạy cố định, tự sinh chuyến trước 60 ngày (BR-21)
--   - notifications: thêm title, sender_id (thông báo admin / hệ thống)
--   - operators: review_count; rating cho phép NULL (chưa có đánh giá), tính lại từ reviews
-- Idempotent: ADD COLUMN IF NOT EXISTS / CREATE TABLE IF NOT EXISTS / CREATE INDEX IF NOT EXISTS /
--   FOREIGN KEY IF NOT EXISTS; phần backfill chạy lại cho cùng kết quả. Chạy lại an toàn.
-- Chạy SAU DDL/01 → 05. Phải chạy TRƯỚC khi khởi động backend bản mới.
-- ============================================================

-- ---------- §3.3 Lịch chạy cố định (BR-21) ----------
-- departure_time là giờ VN (TIME, không đổi múi giờ); days_of_week: 1 = Thứ hai ... 7 = Chủ nhật.
CREATE TABLE IF NOT EXISTS `trip_schedules` (
    `id`                 BIGINT NOT NULL AUTO_INCREMENT,
    `route_id`           INT NOT NULL,
    `vehicle_id`         INT NOT NULL,
    `operator_id`        INT NOT NULL,
    `departure_time`     TIME NOT NULL,
    `days_of_week`       VARCHAR(20) NOT NULL,
    `price_override`     INT NULL,
    `assigned_driver_id` BIGINT NULL,
    `is_active`          BOOLEAN NOT NULL DEFAULT TRUE,
    `valid_from`         DATE NULL,
    `valid_to`           DATE NULL,
    `created_at`         DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `trip_schedules` ADD CONSTRAINT `trip_schedules_route_id_fkey` FOREIGN KEY IF NOT EXISTS (`route_id`) REFERENCES `routes` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
ALTER TABLE `trip_schedules` ADD CONSTRAINT `trip_schedules_vehicle_id_fkey` FOREIGN KEY IF NOT EXISTS (`vehicle_id`) REFERENCES `vehicles` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
ALTER TABLE `trip_schedules` ADD CONSTRAINT `trip_schedules_operator_id_fkey` FOREIGN KEY IF NOT EXISTS (`operator_id`) REFERENCES `operators` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
ALTER TABLE `trip_schedules` ADD CONSTRAINT `trip_schedules_assigned_driver_id_fkey` FOREIGN KEY IF NOT EXISTS (`assigned_driver_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trips` ADD COLUMN IF NOT EXISTS `schedule_id` BIGINT NULL;
ALTER TABLE `trips` ADD CONSTRAINT `trips_schedule_id_fkey` FOREIGN KEY IF NOT EXISTS (`schedule_id`) REFERENCES `trip_schedules` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
-- Chống sinh trùng chuyến của cùng một lịch (chuyến tạo tay có schedule_id NULL nên không bị ràng buộc)
CREATE UNIQUE INDEX IF NOT EXISTS `uq_trips_schedule_departure` ON `trips`(`schedule_id`, `departure_time`);

-- ---------- §3.4 Thông báo ----------
ALTER TABLE `notifications`
    ADD COLUMN IF NOT EXISTS `title`     VARCHAR(200) NULL,
    ADD COLUMN IF NOT EXISTS `sender_id` BIGINT NULL;

ALTER TABLE `notifications` ADD CONSTRAINT `notifications_sender_id_fkey` FOREIGN KEY IF NOT EXISTS (`sender_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
CREATE INDEX IF NOT EXISTS `idx_notifications_user_read` ON `notifications`(`user_id`, `is_read`, `created_at`);

-- ---------- §3.6 Điểm đánh giá nhà xe ----------
ALTER TABLE `operators` ADD COLUMN IF NOT EXISTS `review_count` INT NOT NULL DEFAULT 0;
-- NULL = chưa có đánh giá (bỏ mặc định 5.0 giả)
ALTER TABLE `operators` MODIFY COLUMN `rating` DECIMAL(2,1) NULL DEFAULT NULL;

-- Tính lại từ reviews hiện có: nhà xe chưa có đánh giá → rating NULL, review_count 0
UPDATE `operators` o
   SET o.`review_count` = (SELECT COUNT(*) FROM `reviews` rv JOIN `trips` t ON t.`id` = rv.`trip_id` WHERE t.`operator_id` = o.`id`),
       o.`rating`       = (SELECT ROUND(AVG(rv.`rating`), 1) FROM `reviews` rv JOIN `trips` t ON t.`id` = rv.`trip_id` WHERE t.`operator_id` = o.`id`)
 WHERE o.`id` > 0; -- cố ý cập nhật mọi nhà xe; WHERE để DataGrip/safe-update mode không chặn

-- ============================================================
-- ROLLBACK (chạy tay nếu cần quay lại; mất dữ liệu lịch chạy / thông báo gửi bởi admin)
-- ALTER TABLE `trips` DROP FOREIGN KEY `trips_schedule_id_fkey`;
-- DROP INDEX `uq_trips_schedule_departure` ON `trips`;
-- ALTER TABLE `trips` DROP COLUMN `schedule_id`;
-- DROP TABLE `trip_schedules`;
-- ALTER TABLE `notifications` DROP FOREIGN KEY `notifications_sender_id_fkey`;
-- DROP INDEX `idx_notifications_user_read` ON `notifications`;
-- ALTER TABLE `notifications` DROP COLUMN `title`, DROP COLUMN `sender_id`;
-- ALTER TABLE `operators` DROP COLUMN `review_count`;
-- ALTER TABLE `operators` MODIFY COLUMN `rating` DECIMAL(2,1) DEFAULT 5.0;
-- ============================================================
