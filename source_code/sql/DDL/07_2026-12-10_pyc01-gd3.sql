-- ============================================================
-- Pam Travel — DDL 07: PYC-01 giai đoạn 3
-- Database: pam_travel (MariaDB ≥ 10.6)
-- Thiết kế: tai_lieu/04_thiet_ke/tasks/PYC-01-nang-cap-nghiep-vu/system-design.md §3.8 (BR-20)
--   - complaints: khiếu nại hoàn tiền (3 trường hợp D-4), admin duyệt / từ chối
--   - refunds.payment_id cho phép NULL: khiếu nại PAID_BUT_PENDING có thể chưa có payment nào
--   - policies: nội dung trang Quy định (văn bản thuần) + seed 3 mục mặc định
-- Idempotent: CREATE TABLE IF NOT EXISTS / CREATE INDEX IF NOT EXISTS / FOREIGN KEY IF NOT EXISTS /
--   INSERT IGNORE (theo unique slug). Chạy lại an toàn.
-- Chạy SAU DDL/01 → 06. Phải chạy TRƯỚC khi khởi động backend bản mới.
-- ============================================================

-- ---------- Khiếu nại (BR-20) ----------
-- image_url tạm chứa data URL base64 (PNG/JPEG/WebP ≤ 2 MB); giai đoạn 4 chuyển sang đường dẫn file.
CREATE TABLE IF NOT EXISTS `complaints` (
    `id`             BIGINT NOT NULL AUTO_INCREMENT,
    `booking_id`     BIGINT NOT NULL,
    `user_id`        BIGINT NOT NULL,
    `type`           VARCHAR(30) NOT NULL,
    `reason`         TEXT NOT NULL,
    `image_url`      MEDIUMTEXT NULL,
    `claimed_amount` INT NULL,
    `status`         VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    `refund_amount`  INT NULL,
    `admin_note`     TEXT NULL,
    `handled_by`     BIGINT NULL,
    `created_at`     DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    `handled_at`     DATETIME(6) NULL,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `complaints` ADD CONSTRAINT `complaints_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
ALTER TABLE `complaints` ADD CONSTRAINT `complaints_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
ALTER TABLE `complaints` ADD CONSTRAINT `complaints_handled_by_fkey` FOREIGN KEY IF NOT EXISTS (`handled_by`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

CREATE INDEX IF NOT EXISTS `idx_complaints_booking_status` ON `complaints`(`booking_id`, `status`);
CREATE INDEX IF NOT EXISTS `idx_complaints_user_created` ON `complaints`(`user_id`, `created_at`);
CREATE INDEX IF NOT EXISTS `idx_complaints_status_created` ON `complaints`(`status`, `created_at`);

-- Hoàn tiền theo khiếu nại PAID_BUT_PENDING: khách chưa chắc có dòng payments
ALTER TABLE `refunds` MODIFY COLUMN `payment_id` BIGINT NULL;

-- ---------- Trang Quy định ----------
CREATE TABLE IF NOT EXISTS `policies` (
    `id`         BIGINT NOT NULL AUTO_INCREMENT,
    `slug`       VARCHAR(50) NOT NULL,
    `title`      VARCHAR(200) NOT NULL,
    `content`    TEXT NOT NULL,
    `updated_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    `updated_by` BIGINT NULL,

    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_policies_slug` (`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `policies` ADD CONSTRAINT `policies_updated_by_fkey` FOREIGN KEY IF NOT EXISTS (`updated_by`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

-- Nội dung mặc định (INSERT IGNORE: không ghi đè khi admin đã sửa). Admin chỉnh lại ở tab "Quy định".
INSERT IGNORE INTO `policies` (`slug`, `title`, `content`) VALUES
('quy-che', 'Quy chế hoạt động',
'1. Pam Travel là nền tảng đặt vé xe khách trực tuyến, kết nối hành khách với các nhà xe.
2. Ghế được giữ 5 phút kể từ khi bạn bắt đầu đặt; quá thời hạn mà chưa thanh toán, ghế tự động được nhả.
3. Mỗi lần đặt tối đa 5 ghế. Vé được đóng bán 60 phút trước giờ xe khởi hành.
4. Thanh toán bằng ví Pam Travel hoặc tiền mặt cho tài xế. Thanh toán bằng ví cần mã PIN và mã OTP.
5. Khách hàng thân thiết (VIP) được giảm 20% giá vé khi nạp tích lũy từ 10.000.000đ hoặc có từ 100 vé đã xác nhận.
6. Vui lòng có mặt tại điểm đón trước giờ khởi hành và xuất trình mã QR của vé cho tài xế.'),
('hoan-tien', 'Chính sách hủy vé và hoàn tiền',
'1. Hủy vé chưa thanh toán (đang chờ): miễn phí.
2. Hủy vé đã thanh toán và được xác nhận: phí hủy 10% giá vé, bạn được hoàn 90% vào ví Pam Travel ngay sau khi hủy.
3. Vé đã sử dụng hoặc chuyến đã hoàn thành không thể hủy.
4. Số tiền hoàn trả vào ví có thể dùng để thanh toán các lần đặt vé sau.
5. Trường hợp được hoàn tiền theo khiếu nại (không tính phí hủy): xem mục "Khiếu nại".'),
('khieu-nai', 'Quy định khiếu nại',
'Bạn có thể gửi khiếu nại từ trang "Vé của tôi" cho 3 trường hợp sau:
1. Đã thanh toán nhưng vé vẫn ở trạng thái chờ (PENDING): nhập số tiền bạn đã thanh toán và đính kèm ảnh chứng từ chuyển tiền.
2. Chuyến xe bị nhà xe hủy hoặc hoãn.
3. Cần hủy vé đã xác nhận vì lý do bất khả kháng (ốm đau, thiên tai, tai nạn...): nên đính kèm ảnh minh chứng.
Lưu ý:
- Mỗi vé chỉ có một khiếu nại đang chờ xử lý tại một thời điểm.
- Pam Travel xử lý khiếu nại trong vòng 3 ngày làm việc. Kết quả được gửi qua chuông thông báo.
- Nếu được chấp nhận, số tiền hoàn được cộng vào ví Pam Travel và vé được hủy.
- Khiếu nại không hợp lệ sẽ bị từ chối kèm lý do.');

-- ============================================================
-- ROLLBACK (chạy tay nếu cần quay lại; mất dữ liệu khiếu nại và nội dung quy định)
-- ALTER TABLE `policies` DROP FOREIGN KEY `policies_updated_by_fkey`;
-- DROP TABLE `policies`;
-- ALTER TABLE `complaints` DROP FOREIGN KEY `complaints_booking_id_fkey`;
-- ALTER TABLE `complaints` DROP FOREIGN KEY `complaints_user_id_fkey`;
-- ALTER TABLE `complaints` DROP FOREIGN KEY `complaints_handled_by_fkey`;
-- DROP TABLE `complaints`;
-- (refunds.payment_id: chỉ đặt lại NOT NULL được khi không còn dòng NULL)
-- ALTER TABLE `refunds` MODIFY COLUMN `payment_id` BIGINT NOT NULL;
-- ============================================================
