-- ============================================================
-- Pam Travel — DDL 03: khoá ngoại
-- Database: pam_travel (MariaDB ≥ 10.6, InnoDB, utf8mb4)
-- Idempotent: FOREIGN KEY IF NOT EXISTS (cú pháp riêng MariaDB).
-- InnoDB tự tạo index cho cột khoá ngoại nếu chưa có.
-- Thứ tự chạy: DDL/01 → 02 → 03 → DML/01 → views → congthuctinhtoan
-- ============================================================

ALTER TABLE `booking_seats` ADD CONSTRAINT `booking_seats_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `booking_seats` ADD CONSTRAINT `booking_seats_seat_id_fkey` FOREIGN KEY IF NOT EXISTS (`seat_id`) REFERENCES `seats` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `bookings` ADD CONSTRAINT `bookings_dropoff_stop_id_fkey` FOREIGN KEY IF NOT EXISTS (`dropoff_stop_id`) REFERENCES `route_stops` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `bookings` ADD CONSTRAINT `bookings_pickup_stop_id_fkey` FOREIGN KEY IF NOT EXISTS (`pickup_stop_id`) REFERENCES `route_stops` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `bookings` ADD CONSTRAINT `bookings_trip_id_fkey` FOREIGN KEY IF NOT EXISTS (`trip_id`) REFERENCES `trips` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `bookings` ADD CONSTRAINT `bookings_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `notifications` ADD CONSTRAINT `notifications_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `payments` ADD CONSTRAINT `payments_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `refunds` ADD CONSTRAINT `refunds_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `refunds` ADD CONSTRAINT `refunds_payment_id_fkey` FOREIGN KEY IF NOT EXISTS (`payment_id`) REFERENCES `payments` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `reviews` ADD CONSTRAINT `reviews_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `reviews` ADD CONSTRAINT `reviews_trip_id_fkey` FOREIGN KEY IF NOT EXISTS (`trip_id`) REFERENCES `trips` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `reviews` ADD CONSTRAINT `reviews_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `route_stops` ADD CONSTRAINT `route_stops_province_id_fkey` FOREIGN KEY IF NOT EXISTS (`province_id`) REFERENCES `provinces` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `route_stops` ADD CONSTRAINT `route_stops_route_id_fkey` FOREIGN KEY IF NOT EXISTS (`route_id`) REFERENCES `routes` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `routes` ADD CONSTRAINT `routes_destination_province_id_fkey` FOREIGN KEY IF NOT EXISTS (`destination_province_id`) REFERENCES `provinces` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `routes` ADD CONSTRAINT `routes_origin_province_id_fkey` FOREIGN KEY IF NOT EXISTS (`origin_province_id`) REFERENCES `provinces` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `seats` ADD CONSTRAINT `seats_vehicle_id_fkey` FOREIGN KEY IF NOT EXISTS (`vehicle_id`) REFERENCES `vehicles` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `tickets` ADD CONSTRAINT `tickets_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `tickets` ADD CONSTRAINT `tickets_booking_seat_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_seat_id`) REFERENCES `booking_seats` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `tickets` ADD CONSTRAINT `tickets_checked_in_by_fkey` FOREIGN KEY IF NOT EXISTS (`checked_in_by`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trip_seat_status` ADD CONSTRAINT `trip_seat_status_locked_by_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`locked_by_user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trip_seat_status` ADD CONSTRAINT `trip_seat_status_seat_id_fkey` FOREIGN KEY IF NOT EXISTS (`seat_id`) REFERENCES `seats` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trip_seat_status` ADD CONSTRAINT `trip_seat_status_trip_id_fkey` FOREIGN KEY IF NOT EXISTS (`trip_id`) REFERENCES `trips` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trips` ADD CONSTRAINT `trips_assigned_driver_id_fkey` FOREIGN KEY IF NOT EXISTS (`assigned_driver_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trips` ADD CONSTRAINT `trips_operator_id_fkey` FOREIGN KEY IF NOT EXISTS (`operator_id`) REFERENCES `operators` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trips` ADD CONSTRAINT `trips_route_id_fkey` FOREIGN KEY IF NOT EXISTS (`route_id`) REFERENCES `routes` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `trips` ADD CONSTRAINT `trips_vehicle_id_fkey` FOREIGN KEY IF NOT EXISTS (`vehicle_id`) REFERENCES `vehicles` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `vehicles` ADD CONSTRAINT `vehicles_operator_id_fkey` FOREIGN KEY IF NOT EXISTS (`operator_id`) REFERENCES `operators` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `vehicles` ADD CONSTRAINT `vehicles_vehicle_type_id_fkey` FOREIGN KEY IF NOT EXISTS (`vehicle_type_id`) REFERENCES `vehicle_types` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `banners` ADD CONSTRAINT `banners_operator_id_fkey` FOREIGN KEY IF NOT EXISTS (`operator_id`) REFERENCES `operators` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `popular_routes` ADD CONSTRAINT `popular_routes_route_id_fkey` FOREIGN KEY IF NOT EXISTS (`route_id`) REFERENCES `routes` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `wallet_transactions` ADD CONSTRAINT `wallet_transactions_booking_id_fkey` FOREIGN KEY IF NOT EXISTS (`booking_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

ALTER TABLE `wallet_transactions` ADD CONSTRAINT `wallet_transactions_user_id_fkey` FOREIGN KEY IF NOT EXISTS (`user_id`) REFERENCES `users` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;
