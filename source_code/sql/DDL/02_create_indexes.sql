-- ============================================================
-- Pam Travel — DDL 02: index + unique
-- Database: pam_travel, schema public (PostgreSQL)
-- Sinh từ schema chuẩn (Prisma schema cũ, đã đối chiếu entity JPA).
-- Idempotent: chạy lại nhiều lần không lỗi, không mất dữ liệu.
-- Thứ tự chạy: DDL/01 → 02 → 03 → DML/01 → views → congthuctinhtoan
-- ============================================================

SET search_path TO public;

CREATE INDEX IF NOT EXISTS "idx_bookings_trip" ON "bookings"("trip_id");

CREATE INDEX IF NOT EXISTS "idx_bookings_user" ON "bookings"("user_id");

CREATE UNIQUE INDEX IF NOT EXISTS "payments_gateway_txn_id_key" ON "payments"("gateway_txn_id");

CREATE UNIQUE INDEX IF NOT EXISTS "provinces_slug_key" ON "provinces"("slug");

CREATE UNIQUE INDEX IF NOT EXISTS "reviews_booking_id_user_id_key" ON "reviews"("booking_id", "user_id");

CREATE UNIQUE INDEX IF NOT EXISTS "route_stops_route_id_stop_order_key" ON "route_stops"("route_id", "stop_order");

CREATE UNIQUE INDEX IF NOT EXISTS "seats_vehicle_id_seat_name_key" ON "seats"("vehicle_id", "seat_name");

CREATE UNIQUE INDEX IF NOT EXISTS "tickets_qr_code_key" ON "tickets"("qr_code");

CREATE UNIQUE INDEX IF NOT EXISTS "trip_seat_status_trip_id_seat_id_key" ON "trip_seat_status"("trip_id", "seat_id");

CREATE INDEX IF NOT EXISTS "idx_trips_route_departure" ON "trips"("route_id", "departure_time");

CREATE UNIQUE INDEX IF NOT EXISTS "users_phone_number_key" ON "users"("phone_number");

CREATE UNIQUE INDEX IF NOT EXISTS "users_email_key" ON "users"("email");

CREATE UNIQUE INDEX IF NOT EXISTS "vehicles_license_plate_key" ON "vehicles"("license_plate");
