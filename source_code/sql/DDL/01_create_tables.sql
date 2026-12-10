-- ============================================================
-- Pam Travel — DDL 01: tạo 21 bảng
-- Database: pam_travel (MariaDB ≥ 10.6, InnoDB, utf8mb4)
-- Chuyển từ bản PostgreSQL (QĐ-11). Quy ước kiểu:
--   SERIAL/BIGSERIAL → INT/BIGINT AUTO_INCREMENT, JSONB → JSON,
--   TIMESTAMPTZ      → DATETIME(6) LUÔN LƯU GIỜ UTC (backend map Instant ↔ UTC,
--                      xem hibernate.jdbc.time_zone). Muốn xem giờ VN:
--                      CONVERT_TZ(cột, '+00:00', '+07:00').
-- Cột ảnh (*_url) là MEDIUMTEXT (16 MB): frontend lưu ảnh dạng data URL base64,
-- TEXT của MariaDB chỉ 64 KB → ảnh thường bị "Data too long".
-- Idempotent: chạy lại nhiều lần không lỗi, không mất dữ liệu.
-- Thứ tự chạy: DDL/01 → 02 → 03 → DML/01 → views → congthuctinhtoan
-- ============================================================

CREATE TABLE IF NOT EXISTS `provinces` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `slug` VARCHAR(100) NOT NULL,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `operators` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(150) NOT NULL,
    `hotline` VARCHAR(20),
    `logo_url` MEDIUMTEXT,
    `is_active` BOOLEAN NOT NULL DEFAULT TRUE,
    `banner_url` MEDIUMTEXT,
    `description` TEXT,
    `rating` DECIMAL(2,1) DEFAULT 5.0,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `vehicle_types` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `seat_layout_json` JSON NOT NULL,
    `total_seats` INT NOT NULL,
    `floors` INT NOT NULL DEFAULT 1,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `phone_number` VARCHAR(15),
    `email` VARCHAR(255),
    `full_name` VARCHAR(200),
    `password_hash` VARCHAR(255),
    `role` VARCHAR(10) NOT NULL DEFAULT 'CUSTOMER',
    `avatar_url` MEDIUMTEXT,
    `is_active` BOOLEAN NOT NULL DEFAULT TRUE,
    `created_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    `payment_pin` VARCHAR(255),
    `loyalty_tier` VARCHAR(20) DEFAULT 'STANDARD',
    `total_tickets` INT DEFAULT 0,
    `total_trips` INT DEFAULT 0,
    `wallet_balance` BIGINT DEFAULT 0,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `vehicles` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `operator_id` INT NOT NULL,
    `vehicle_type_id` INT NOT NULL,
    `license_plate` VARCHAR(20) NOT NULL,
    `name` VARCHAR(100),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `seats` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `vehicle_id` INT NOT NULL,
    `seat_name` VARCHAR(10) NOT NULL,
    `floor_number` INT NOT NULL DEFAULT 1,
    `row_number` INT NOT NULL,
    `col_number` INT NOT NULL,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `routes` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `origin_province_id` INT NOT NULL,
    `destination_province_id` INT NOT NULL,
    `base_price` INT NOT NULL,
    `duration_minutes` INT NOT NULL,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `route_stops` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `route_id` INT NOT NULL,
    `province_id` INT NOT NULL,
    `stop_order` INT NOT NULL,
    `stop_name` VARCHAR(200) NOT NULL,
    `offset_minutes` INT NOT NULL DEFAULT 0,
    `stop_type` VARCHAR(10) NOT NULL,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `trips` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `route_id` INT NOT NULL,
    `vehicle_id` INT NOT NULL,
    `operator_id` INT NOT NULL,
    `departure_time` DATETIME(6) NOT NULL,
    `arrival_time` DATETIME(6) NOT NULL,
    `price_override` INT,
    `status` VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    `assigned_driver_id` BIGINT,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `trip_seat_status` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `trip_id` BIGINT NOT NULL,
    `seat_id` BIGINT NOT NULL,
    `status` VARCHAR(15) NOT NULL DEFAULT 'AVAILABLE',
    `locked_until` DATETIME(6),
    `locked_by_user_id` BIGINT,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bookings` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `trip_id` BIGINT NOT NULL,
    `pickup_stop_id` INT NOT NULL,
    `dropoff_stop_id` INT NOT NULL,
    `total_amount` INT NOT NULL,
    `status` VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    `expires_at` DATETIME(6),
    `created_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    `payment_method` VARCHAR(20) DEFAULT 'ONLINE',

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `booking_seats` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `booking_id` BIGINT NOT NULL,
    `seat_id` BIGINT NOT NULL,
    `passenger_name` VARCHAR(200) NOT NULL,
    `passenger_phone` VARCHAR(15) NOT NULL,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `payments` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `booking_id` BIGINT NOT NULL,
    `gateway` VARCHAR(20) NOT NULL,
    `gateway_txn_id` VARCHAR(100),
    `amount` INT NOT NULL,
    `status` VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    `paid_at` DATETIME(6),
    `gateway_raw_response` TEXT,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `refunds` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `booking_id` BIGINT NOT NULL,
    `payment_id` BIGINT NOT NULL,
    `amount` INT NOT NULL,
    `refund_rate` DECIMAL(3,2) NOT NULL,
    `status` VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    `requested_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    `processed_at` DATETIME(6),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `tickets` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `booking_id` BIGINT NOT NULL,
    `booking_seat_id` BIGINT NOT NULL,
    `qr_code` VARCHAR(255) NOT NULL,
    `status` VARCHAR(15) NOT NULL DEFAULT 'ISSUED',
    `checked_in_at` DATETIME(6),
    `checked_in_by` BIGINT,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `reviews` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `trip_id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `booking_id` BIGINT NOT NULL,
    `rating` INT NOT NULL,
    `comment` TEXT,
    `created_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `notifications` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `type` VARCHAR(30) NOT NULL,
    `content` TEXT NOT NULL,
    `is_read` BOOLEAN NOT NULL DEFAULT FALSE,
    `created_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `wallet_transactions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `type` VARCHAR(20) NOT NULL,
    `amount` BIGINT NOT NULL,
    `balance_after` BIGINT NOT NULL,
    `description` TEXT,
    `booking_id` BIGINT,
    `created_at` DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `banners` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `title` VARCHAR(200),
    `image_url` MEDIUMTEXT,
    `link_url` TEXT,
    `operator_id` INT,
    `is_active` BOOLEAN NOT NULL DEFAULT TRUE,
    `display_order` INT DEFAULT 0,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `popular_routes` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `route_id` INT NOT NULL,
    `image_url` MEDIUMTEXT,
    `description` VARCHAR(300),
    `display_order` INT DEFAULT 0,
    `is_active` BOOLEAN NOT NULL DEFAULT TRUE,

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `faqs` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `keywords` TEXT NOT NULL,
    `question` VARCHAR(500),
    `answer` TEXT NOT NULL,
    `category` VARCHAR(50),

    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
