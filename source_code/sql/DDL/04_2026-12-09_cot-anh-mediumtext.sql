-- ============================================================
-- Pam Travel — DDL 04: nới cột ảnh từ TEXT (64 KB) lên MEDIUMTEXT (16 MB)
-- Database: pam_travel (MariaDB ≥ 10.6)
-- Lý do: ảnh đại diện / logo / banner được lưu dạng data URL base64 (SettingsView,
-- AdminView). TEXT của MariaDB tối đa 64 KB → upload ảnh thường lỗi "Data too long".
-- Chỉ cần chạy nếu đã tạo bảng bằng DDL/01 trước ngày 2026-12-09 bản có MEDIUMTEXT.
-- Idempotent: MODIFY COLUMN về cùng kiểu chạy lại không đổi dữ liệu.
-- ============================================================

ALTER TABLE `users`          MODIFY COLUMN `avatar_url` MEDIUMTEXT NULL;
ALTER TABLE `operators`      MODIFY COLUMN `logo_url`   MEDIUMTEXT NULL;
ALTER TABLE `operators`      MODIFY COLUMN `banner_url` MEDIUMTEXT NULL;
ALTER TABLE `banners`        MODIFY COLUMN `image_url`  MEDIUMTEXT NULL;
ALTER TABLE `popular_routes` MODIFY COLUMN `image_url`  MEDIUMTEXT NULL;
