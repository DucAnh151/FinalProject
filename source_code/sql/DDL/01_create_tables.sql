-- ============================================================
-- Pam Travel — DDL 01: tạo 21 bảng
-- Database: pam_travel, schema public (PostgreSQL)
-- Sinh từ schema chuẩn (Prisma schema cũ, đã đối chiếu entity JPA).
-- Idempotent: chạy lại nhiều lần không lỗi, không mất dữ liệu.
-- Thứ tự chạy: DDL/01 → 02 → 03 → DML/01 → views → congthuctinhtoan
-- ============================================================

SET search_path TO public;

CREATE TABLE IF NOT EXISTS "provinces" (
    "id" SERIAL NOT NULL,
    "name" VARCHAR(100) NOT NULL,
    "slug" VARCHAR(100) NOT NULL,

    CONSTRAINT "provinces_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "operators" (
    "id" SERIAL NOT NULL,
    "name" VARCHAR(150) NOT NULL,
    "hotline" VARCHAR(20),
    "logo_url" TEXT,
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "banner_url" TEXT,
    "description" TEXT,
    "rating" DECIMAL(2,1) DEFAULT 5.0,

    CONSTRAINT "operators_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "vehicle_types" (
    "id" SERIAL NOT NULL,
    "name" VARCHAR(100) NOT NULL,
    "seat_layout_json" JSONB NOT NULL,
    "total_seats" INTEGER NOT NULL,
    "floors" INTEGER NOT NULL DEFAULT 1,

    CONSTRAINT "vehicle_types_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "users" (
    "id" BIGSERIAL NOT NULL,
    "phone_number" VARCHAR(15),
    "email" VARCHAR(255),
    "full_name" VARCHAR(200),
    "password_hash" VARCHAR(255),
    "role" VARCHAR(10) NOT NULL DEFAULT 'CUSTOMER',
    "avatar_url" TEXT,
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "payment_pin" VARCHAR(255),
    "loyalty_tier" VARCHAR(20) DEFAULT 'STANDARD',
    "total_tickets" INTEGER DEFAULT 0,
    "total_trips" INTEGER DEFAULT 0,
    "wallet_balance" BIGINT DEFAULT 0,

    CONSTRAINT "users_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "vehicles" (
    "id" SERIAL NOT NULL,
    "operator_id" INTEGER NOT NULL,
    "vehicle_type_id" INTEGER NOT NULL,
    "license_plate" VARCHAR(20) NOT NULL,
    "name" VARCHAR(100),

    CONSTRAINT "vehicles_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "seats" (
    "id" BIGSERIAL NOT NULL,
    "vehicle_id" INTEGER NOT NULL,
    "seat_name" VARCHAR(10) NOT NULL,
    "floor_number" INTEGER NOT NULL DEFAULT 1,
    "row_number" INTEGER NOT NULL,
    "col_number" INTEGER NOT NULL,

    CONSTRAINT "seats_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "routes" (
    "id" SERIAL NOT NULL,
    "origin_province_id" INTEGER NOT NULL,
    "destination_province_id" INTEGER NOT NULL,
    "base_price" INTEGER NOT NULL,
    "duration_minutes" INTEGER NOT NULL,

    CONSTRAINT "routes_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "route_stops" (
    "id" SERIAL NOT NULL,
    "route_id" INTEGER NOT NULL,
    "province_id" INTEGER NOT NULL,
    "stop_order" INTEGER NOT NULL,
    "stop_name" VARCHAR(200) NOT NULL,
    "offset_minutes" INTEGER NOT NULL DEFAULT 0,
    "stop_type" VARCHAR(10) NOT NULL,

    CONSTRAINT "route_stops_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "trips" (
    "id" BIGSERIAL NOT NULL,
    "route_id" INTEGER NOT NULL,
    "vehicle_id" INTEGER NOT NULL,
    "operator_id" INTEGER NOT NULL,
    "departure_time" TIMESTAMPTZ(6) NOT NULL,
    "arrival_time" TIMESTAMPTZ(6) NOT NULL,
    "price_override" INTEGER,
    "status" VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    "assigned_driver_id" BIGINT,

    CONSTRAINT "trips_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "trip_seat_status" (
    "id" BIGSERIAL NOT NULL,
    "trip_id" BIGINT NOT NULL,
    "seat_id" BIGINT NOT NULL,
    "status" VARCHAR(15) NOT NULL DEFAULT 'AVAILABLE',
    "locked_until" TIMESTAMPTZ(6),
    "locked_by_user_id" BIGINT,

    CONSTRAINT "trip_seat_status_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "bookings" (
    "id" BIGSERIAL NOT NULL,
    "user_id" BIGINT NOT NULL,
    "trip_id" BIGINT NOT NULL,
    "pickup_stop_id" INTEGER NOT NULL,
    "dropoff_stop_id" INTEGER NOT NULL,
    "total_amount" INTEGER NOT NULL,
    "status" VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    "expires_at" TIMESTAMPTZ(6),
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "payment_method" VARCHAR(20) DEFAULT 'ONLINE',

    CONSTRAINT "bookings_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "booking_seats" (
    "id" BIGSERIAL NOT NULL,
    "booking_id" BIGINT NOT NULL,
    "seat_id" BIGINT NOT NULL,
    "passenger_name" VARCHAR(200) NOT NULL,
    "passenger_phone" VARCHAR(15) NOT NULL,

    CONSTRAINT "booking_seats_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "payments" (
    "id" BIGSERIAL NOT NULL,
    "booking_id" BIGINT NOT NULL,
    "gateway" VARCHAR(20) NOT NULL,
    "gateway_txn_id" VARCHAR(100),
    "amount" INTEGER NOT NULL,
    "status" VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    "paid_at" TIMESTAMPTZ(6),
    "gateway_raw_response" TEXT,

    CONSTRAINT "payments_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "refunds" (
    "id" BIGSERIAL NOT NULL,
    "booking_id" BIGINT NOT NULL,
    "payment_id" BIGINT NOT NULL,
    "amount" INTEGER NOT NULL,
    "refund_rate" DECIMAL(3,2) NOT NULL,
    "status" VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    "requested_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "processed_at" TIMESTAMPTZ(6),

    CONSTRAINT "refunds_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "tickets" (
    "id" BIGSERIAL NOT NULL,
    "booking_id" BIGINT NOT NULL,
    "booking_seat_id" BIGINT NOT NULL,
    "qr_code" VARCHAR(255) NOT NULL,
    "status" VARCHAR(15) NOT NULL DEFAULT 'ISSUED',
    "checked_in_at" TIMESTAMPTZ(6),
    "checked_in_by" BIGINT,

    CONSTRAINT "tickets_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "reviews" (
    "id" BIGSERIAL NOT NULL,
    "trip_id" BIGINT NOT NULL,
    "user_id" BIGINT NOT NULL,
    "booking_id" BIGINT NOT NULL,
    "rating" INTEGER NOT NULL,
    "comment" TEXT,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "reviews_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "notifications" (
    "id" BIGSERIAL NOT NULL,
    "user_id" BIGINT NOT NULL,
    "type" VARCHAR(30) NOT NULL,
    "content" TEXT NOT NULL,
    "is_read" BOOLEAN NOT NULL DEFAULT false,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "notifications_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "wallet_transactions" (
    "id" BIGSERIAL NOT NULL,
    "user_id" BIGINT NOT NULL,
    "type" VARCHAR(20) NOT NULL,
    "amount" BIGINT NOT NULL,
    "balance_after" BIGINT NOT NULL,
    "description" TEXT,
    "booking_id" BIGINT,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "wallet_transactions_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "banners" (
    "id" SERIAL NOT NULL,
    "title" VARCHAR(200),
    "image_url" TEXT,
    "link_url" TEXT,
    "operator_id" INTEGER,
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "display_order" INTEGER DEFAULT 0,

    CONSTRAINT "banners_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "popular_routes" (
    "id" SERIAL NOT NULL,
    "route_id" INTEGER NOT NULL,
    "image_url" TEXT,
    "description" VARCHAR(300),
    "display_order" INTEGER DEFAULT 0,
    "is_active" BOOLEAN NOT NULL DEFAULT true,

    CONSTRAINT "popular_routes_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "faqs" (
    "id" SERIAL NOT NULL,
    "keywords" TEXT NOT NULL,
    "question" VARCHAR(500),
    "answer" TEXT NOT NULL,
    "category" VARCHAR(50),

    CONSTRAINT "faqs_pkey" PRIMARY KEY ("id")
);
