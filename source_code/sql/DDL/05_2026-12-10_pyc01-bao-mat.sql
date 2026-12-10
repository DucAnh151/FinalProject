-- ============================================================
-- Pam Travel — DDL 05: PYC-01 giai đoạn 1 — bảo mật đăng nhập / PIN / OTP
-- Database: pam_travel (MariaDB ≥ 10.6)
-- Thiết kế: tai_lieu/04_thiet_ke/tasks/PYC-01-nang-cap-nghiep-vu/system-design.md §3.1
--   - users: bộ đếm sai + thời điểm hết khoá (BR-19), token_version (đăng xuất vô hiệu phiên)
--   - otp_codes: OTP lưu hash, dùng 1 lần, đếm số lần nhập sai (BR-12 mới)
-- Idempotent: ADD COLUMN IF NOT EXISTS / CREATE TABLE IF NOT EXISTS.
-- Chạy SAU DDL/01 → 04. Phải chạy TRƯỚC khi khởi động backend bản mới.
-- ============================================================

ALTER TABLE `users`
    ADD COLUMN IF NOT EXISTS `failed_login_count` INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS `login_locked_until` DATETIME(6) NULL,
    ADD COLUMN IF NOT EXISTS `failed_pin_count`   INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS `pin_locked_until`   DATETIME(6) NULL,
    ADD COLUMN IF NOT EXISTS `token_version`      INT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS `otp_codes` (
    `id`            BIGINT NOT NULL AUTO_INCREMENT,
    `user_id`       BIGINT NOT NULL,
    `purpose`       VARCHAR(30) NOT NULL,
    `code_hash`     VARCHAR(100) NOT NULL,
    `payload`       TEXT NULL,
    `attempt_count` INT NOT NULL DEFAULT 0,
    `expires_at`    DATETIME(6) NOT NULL,
    `used_at`       DATETIME(6) NULL,
    `created_at`    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX IF NOT EXISTS `idx_otp_codes_user_purpose` ON `otp_codes`(`user_id`, `purpose`, `created_at`);

ALTER TABLE `otp_codes` ADD CONSTRAINT `otp_codes_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

-- OTP cũ lưu nguyên văn trong notifications (type OTP_PAYMENT / OTP_TOPUP) không còn được dùng → xoá.
DELETE FROM `notifications` WHERE `type` IN ('OTP_PAYMENT', 'OTP_TOPUP');
