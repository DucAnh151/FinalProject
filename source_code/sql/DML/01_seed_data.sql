-- ============================================================
-- Pam Travel — DML 01: dữ liệu mẫu (seed) — MariaDB
-- ⚠️ CẢNH BÁO: TRUNCATE toàn bộ 21 bảng (reset AUTO_INCREMENT) trước khi insert.
--    Chỉ chạy trên DB dev/demo. KHÔNG chạy trên DB đang có dữ liệu thật.
-- Yêu cầu: đã chạy DDL/01 → 08.
-- Script chạy lại nhiều lần cho cùng kết quả (truncate rồi nạp lại).
-- Mọi mốc thời gian ghi theo GIỜ UTC (cột DATETIME lưu UTC):
--   '2026-06-20 01:00:00' UTC = 08:00 ngày 20/06 giờ VN.
-- Ngày chuyến xe viết cố định quanh 20/06/2026 cho dễ đọc, sau khi insert được DỜI theo ngày chạy seed:
--   chuyến 1 và 4 (đã có vé CONFIRMED + đánh giá) thành COMPLETED trong quá khứ (BR-16),
--   các chuyến còn lại bắt đầu từ ngày mai → luôn còn chuyến để đặt (BR-06).
-- Ghế LOCKED / booking PENDING trong seed được giữ 5 phút tính từ lúc chạy.
-- Tài khoản mẫu: xem source_code/sql/README.md.
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 2. XOA DU LIEU CU VA RESET ID
-- TRUNCATE tự commit và không chạy được khi còn khoá ngoại → tắt kiểm FK tạm thời.
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE `otp_codes`;
TRUNCATE TABLE `trip_schedules`;
TRUNCATE TABLE `complaints`;
TRUNCATE TABLE `wallet_transactions`;
TRUNCATE TABLE `faqs`;
TRUNCATE TABLE `popular_routes`;
TRUNCATE TABLE `banners`;
TRUNCATE TABLE `refunds`;
TRUNCATE TABLE `reviews`;
TRUNCATE TABLE `notifications`;
TRUNCATE TABLE `tickets`;
TRUNCATE TABLE `payments`;
TRUNCATE TABLE `booking_seats`;
TRUNCATE TABLE `bookings`;
TRUNCATE TABLE `trip_seat_status`;
TRUNCATE TABLE `trips`;
TRUNCATE TABLE `route_stops`;
TRUNCATE TABLE `routes`;
TRUNCATE TABLE `seats`;
TRUNCATE TABLE `vehicles`;
TRUNCATE TABLE `vehicle_types`;
TRUNCATE TABLE `operators`;
TRUNCATE TABLE `provinces`;
TRUNCATE TABLE `users`;
SET FOREIGN_KEY_CHECKS = 1;

START TRANSACTION;

-- ============================================================
-- 3. MASTER DATA
-- ============================================================

INSERT INTO provinces (name, slug) VALUES
                                       ('Hà Nội',      'ha-noi'),
                                       ('Hồ Chí Minh', 'ho-chi-minh'),
                                       ('Đà Nẵng',     'da-nang'),
                                       ('Hải Phòng',   'hai-phong'),
                                       ('Cần Thơ',     'can-tho');

INSERT INTO operators (name, hotline, logo_url, is_active, banner_url, description, rating) VALUES
                                                                                                ('Nhà xe Phương Trang', '1900 6067', '/images/operators/phuong-trang.png', TRUE, '/images/banners/phuong-trang-offer.png', 'Mạng lưới tuyến phủ rộng, phù hợp khách đi liên tỉnh thường xuyên.', 4.8),
                                                                                                ('Nhà xe Thành Bưởi',   '1900 6918', '/images/operators/thanh-buoi.png',  TRUE, '/images/banners/thanh-buoi-offer.png',  'Dịch vụ ổn định, nhiều khung giờ trên các tuyến trọng điểm.', 4.7),
                                                                                                ('Nhà xe Hoàng Long',   '1900 6677', '/images/operators/hoang-long.png',  TRUE, '/images/banners/hoang-long-offer.png',  'Xe giường nằm đường dài, tối ưu cho hành trình Bắc Nam.', 4.6),
                                                                                                ('Nhà xe Kumho',        '1900 6060', '/images/operators/kumho.png',       TRUE, '/images/banners/kumho-offer.png',       'Không gian xe gọn gàng, phù hợp các tuyến đô thị lớn.', 4.5),
                                                                                                ('Nhà xe Hải Vân',      '1900 1234', '/images/operators/hai-van.png',     TRUE, '/images/banners/hai-van-offer.png',     'Tuyến ngắn linh hoạt, giá tốt cho hành khách đi trong ngày.', 4.6);

INSERT INTO vehicle_types (name, seat_layout_json, total_seats, floors) VALUES
                                                                            ('Limousine 16',  '{"floors":2,"floor_1":{"rows":4,"cols":2,"aisle_after_col":1},"floor_2":{"rows":4,"cols":2,"aisle_after_col":1}}', 16, 2),
                                                                            ('Giường nằm 16', '{"floors":2,"floor_1":{"rows":4,"cols":2,"aisle_after_col":1},"floor_2":{"rows":4,"cols":2,"aisle_after_col":1}}', 16, 2),
                                                                            ('Ghế ngồi 16',   '{"floors":2,"floor_1":{"rows":4,"cols":2,"aisle_after_col":1},"floor_2":{"rows":4,"cols":2,"aisle_after_col":1}}', 16, 2);

INSERT INTO users (phone_number, email, full_name, password_hash, role, is_active) VALUES
                                                                                       ('0398514436', 'admin@pamtravel.vn',   'Nguyễn Thùy Linh',  '$2b$10$F2JFjLqs3AuWb8v9uOTJx.Aaxk2GxlXlir/8xIz0TOUvJ50P.XM4a', 'ADMIN', TRUE),
                                                                                       ('0943560104', 'ckadmin@pamtravel.vn',   'Phạm Đức Anh',  '$2b$10$F2JFjLqs3AuWb8v9uOTJx.Aaxk2GxlXlir/8xIz0TOUvJ50P.XM4a', 'ADMIN', TRUE),
                                                                                       ('0912345678', 'driver1@travel.vn',   'Tài Văn Xế',  '$2b$10$BwZFmnRsbgKk/nh/LKQHH.yW/zuvFzT8RSDHsJvV1wHw3t7bY6gJS', 'DRIVER', TRUE),
                                                                                       ('0923456789', 'driver2@travel.vn',   'Lơ Thị Xe',   '$2b$10$BwZFmnRsbgKk/nh/LKQHH.yW/zuvFzT8RSDHsJvV1wHw3t7bY6gJS', 'DRIVER', TRUE),
                                                                                       ('0956789012', 'khach1@gmail.com', 'Lê Thị Hường',   '$2b$10$VXsMDOkOgzhfU8rieok3OOHWTk/CUeSDxrWfpifwcLTmocfUvW1ja', 'CUSTOMER',    TRUE,
                                                                                       ('0967890123', 'khach2@gmail.com', 'Trần Minh Quân',  '$2b$10$VXsMDOkOgzhfU8rieok3OOHWTk/CUeSDxrWfpifwcLTmocfUvW1ja', 'CUSTOMER',    TRUE),
                                                                                       ('0978901234', 'khach3@gmail.com', 'Nguyễn Thu Hà',   '$2b$10$VXsMDOkOgzhfU8rieok3OOHWTk/CUeSDxrWfpifwcLTmocfUvW1ja', 'CUSTOMER',    TRUE);

INSERT INTO vehicles (operator_id, vehicle_type_id, license_plate, name) VALUES
                                                                             (1, 1, '51B-11111', 'Limousine PT-01'),
                                                                             (2, 1, '51B-22222', 'Limousine TB-01'),
                                                                             (3, 2, '29B-33333', 'Giường nằm HL-01'),
                                                                             (4, 2, '29B-44444', 'Giường nằm KH-01'),
                                                                             (5, 3, '43B-55555', 'Ghế ngồi HV-01');

INSERT INTO seats (vehicle_id, seat_name, floor_number, `row_number`, col_number) VALUES
                                                                                    (1,'1-A1',1,1,1),(1,'1-A2',1,1,2),(1,'1-B1',1,2,1),(1,'1-B2',1,2,2),
                                                                                    (1,'1-C1',1,3,1),(1,'1-C2',1,3,2),(1,'1-D1',1,4,1),(1,'1-D2',1,4,2),
                                                                                    (1,'2-A1',2,1,1),(1,'2-A2',2,1,2),(1,'2-B1',2,2,1),(1,'2-B2',2,2,2),
                                                                                    (1,'2-C1',2,3,1),(1,'2-C2',2,3,2),(1,'2-D1',2,4,1),(1,'2-D2',2,4,2),
                                                                                    (2,'1-A1',1,1,1),(2,'1-A2',1,1,2),(2,'1-B1',1,2,1),(2,'1-B2',1,2,2),
                                                                                    (2,'1-C1',1,3,1),(2,'1-C2',1,3,2),(2,'1-D1',1,4,1),(2,'1-D2',1,4,2),
                                                                                    (2,'2-A1',2,1,1),(2,'2-A2',2,1,2),(2,'2-B1',2,2,1),(2,'2-B2',2,2,2),
                                                                                    (2,'2-C1',2,3,1),(2,'2-C2',2,3,2),(2,'2-D1',2,4,1),(2,'2-D2',2,4,2),
                                                                                    (3,'1-A1',1,1,1),(3,'1-A2',1,1,2),(3,'1-B1',1,2,1),(3,'1-B2',1,2,2),
                                                                                    (3,'1-C1',1,3,1),(3,'1-C2',1,3,2),(3,'1-D1',1,4,1),(3,'1-D2',1,4,2),
                                                                                    (3,'2-A1',2,1,1),(3,'2-A2',2,1,2),(3,'2-B1',2,2,1),(3,'2-B2',2,2,2),
                                                                                    (3,'2-C1',2,3,1),(3,'2-C2',2,3,2),(3,'2-D1',2,4,1),(3,'2-D2',2,4,2),
                                                                                    (4,'1-A1',1,1,1),(4,'1-A2',1,1,2),(4,'1-B1',1,2,1),(4,'1-B2',1,2,2),
                                                                                    (4,'1-C1',1,3,1),(4,'1-C2',1,3,2),(4,'1-D1',1,4,1),(4,'1-D2',1,4,2),
                                                                                    (4,'2-A1',2,1,1),(4,'2-A2',2,1,2),(4,'2-B1',2,2,1),(4,'2-B2',2,2,2),
                                                                                    (4,'2-C1',2,3,1),(4,'2-C2',2,3,2),(4,'2-D1',2,4,1),(4,'2-D2',2,4,2),
                                                                                    (5,'1-A1',1,1,1),(5,'1-A2',1,1,2),(5,'1-B1',1,2,1),(5,'1-B2',1,2,2),
                                                                                    (5,'1-C1',1,3,1),(5,'1-C2',1,3,2),(5,'1-D1',1,4,1),(5,'1-D2',1,4,2),
                                                                                    (5,'2-A1',2,1,1),(5,'2-A2',2,1,2),(5,'2-B1',2,2,1),(5,'2-B2',2,2,2),
                                                                                    (5,'2-C1',2,3,1),(5,'2-C2',2,3,2),(5,'2-D1',2,4,1),(5,'2-D2',2,4,2);

INSERT INTO routes (origin_province_id, destination_province_id, base_price, duration_minutes) VALUES
                                                                                                   (1, 3, 350000,  960),
                                                                                                   (3, 2, 180000,  480),
                                                                                                   (1, 2, 500000, 1440),
                                                                                                   (1, 4,  80000,  120),
                                                                                                   (2, 5,  90000,  180);

INSERT INTO route_stops (route_id, province_id, stop_order, stop_name, offset_minutes, stop_type) VALUES
                                                                                                      (1, 1, 1, 'Bến xe Mỹ Đình',    0,    'PICKUP'),
                                                                                                      (1, 1, 2, 'Bến xe Giáp Bát',   30,   'PICKUP'),
                                                                                                      (1, 3, 3, 'Bến xe Đà Nẵng',    960,  'DROPOFF'),
                                                                                                      (1, 3, 4, 'Sân bay Đà Nẵng',   990,  'DROPOFF'),
                                                                                                      (2, 3, 1, 'Bến xe Đà Nẵng',    0,    'PICKUP'),
                                                                                                      (2, 3, 2, 'Sân bay Đà Nẵng',   20,   'PICKUP'),
                                                                                                      (2, 2, 3, 'Bến xe Miền Đông',  480,  'DROPOFF'),
                                                                                                      (2, 2, 4, 'Bến xe Miền Tây',   510,  'DROPOFF'),
                                                                                                      (3, 1, 1, 'Bến xe Mỹ Đình',    0,    'PICKUP'),
                                                                                                      (3, 1, 2, 'Bến xe Giáp Bát',   30,   'PICKUP'),
                                                                                                      (3, 2, 3, 'Bến xe Miền Đông',  1440, 'DROPOFF'),
                                                                                                      (3, 2, 4, 'Bến xe Miền Tây',   1470, 'DROPOFF'),
                                                                                                      (4, 1, 1, 'Bến xe Mỹ Đình',    0,    'PICKUP'),
                                                                                                      (4, 1, 2, 'Bến xe Gia Lâm',    20,   'PICKUP'),
                                                                                                      (4, 4, 3, 'Bến xe Hải Phòng',  120,  'DROPOFF'),
                                                                                                      (4, 4, 4, 'Cảng Hải Phòng',    140,  'DROPOFF'),
                                                                                                      (5, 2, 1, 'Bến xe Miền Tây',   0,    'PICKUP'),
                                                                                                      (5, 2, 2, 'Quận 8 HCM',        30,   'PICKUP'),
                                                                                                      (5, 5, 3, 'Bến xe Cần Thơ',    180,  'DROPOFF'),
                                                                                                      (5, 5, 4, 'Chợ Cần Thơ',       200,  'DROPOFF');

-- ============================================================
-- 4. TRIP / BOOKING / PAYMENT DATA
-- ============================================================

INSERT INTO trips (route_id, vehicle_id, operator_id, departure_time, arrival_time, price_override, status) VALUES

-- Operator 1 (Phương Trang) — Hà Nội → Đà Nẵng
(1,1,1,'2026-06-20 01:00:00','2026-06-20 17:00:00',NULL,'OPEN'),
(1,1,1,'2026-06-20 13:00:00','2026-06-21 05:00:00',NULL,'OPEN'),
(1,1,1,'2026-06-21 01:00:00','2026-06-21 17:00:00',NULL,'OPEN'),
(1,1,1,'2026-06-22 01:00:00','2026-06-22 17:00:00',NULL,'OPEN'),
(1,1,1,'2026-06-23 01:00:00','2026-06-23 17:00:00',NULL,'OPEN'),
(1,1,1,'2026-06-24 01:00:00','2026-06-24 17:00:00',NULL,'OPEN'),
(1,1,1,'2026-06-25 01:00:00','2026-06-25 17:00:00',NULL,'OPEN'),

-- Operator 2 (Thành Bưởi) — Hà Nội → Đà Nẵng
(1,2,2,'2026-06-20 07:00:00','2026-06-20 23:00:00',320000,'OPEN'),
(1,2,2,'2026-06-21 07:00:00','2026-06-21 23:00:00',320000,'OPEN'),
(1,2,2,'2026-06-22 07:00:00','2026-06-22 23:00:00',320000,'OPEN'),
(1,2,2,'2026-06-23 07:00:00','2026-06-23 23:00:00',320000,'OPEN'),
(1,2,2,'2026-06-24 07:00:00','2026-06-24 23:00:00',320000,'OPEN'),
(1,2,2,'2026-06-25 07:00:00','2026-06-25 23:00:00',320000,'OPEN'),

-- Operator 3 (Hoàng Long) — Đà Nẵng → Hồ Chí Minh
(2,3,3,'2026-06-19 23:00:00','2026-06-20 07:00:00',NULL,'OPEN'),
(2,3,3,'2026-06-20 23:00:00','2026-06-21 07:00:00',NULL,'OPEN'),
(2,3,3,'2026-06-21 23:00:00','2026-06-22 07:00:00',NULL,'OPEN'),
(2,3,3,'2026-06-22 23:00:00','2026-06-23 07:00:00',NULL,'OPEN'),
(2,3,3,'2026-06-23 23:00:00','2026-06-24 07:00:00',NULL,'OPEN'),
(2,3,3,'2026-06-24 23:00:00','2026-06-25 07:00:00',NULL,'OPEN'),

-- Operator 4 (Kumho) — Hà Nội → Hồ Chí Minh
(3,4,4,'2026-06-20 11:00:00','2026-06-21 11:00:00',480000,'OPEN'),
(3,4,4,'2026-06-21 11:00:00','2026-06-22 11:00:00',480000,'OPEN'),
(3,4,4,'2026-06-22 11:00:00','2026-06-23 11:00:00',480000,'OPEN'),
(3,4,4,'2026-06-23 11:00:00','2026-06-24 11:00:00',480000,'OPEN'),
(3,4,4,'2026-06-24 11:00:00','2026-06-25 11:00:00',480000,'OPEN'),
(3,4,4,'2026-06-25 11:00:00','2026-06-26 11:00:00',480000,'OPEN'),

-- Operator 5 (Hải Vân) — Hà Nội → Hải Phòng
(4,5,5,'2026-06-20 00:00:00','2026-06-20 02:00:00',NULL,'OPEN'),
(4,5,5,'2026-06-21 00:00:00','2026-06-21 02:00:00',NULL,'OPEN'),
(4,5,5,'2026-06-22 00:00:00','2026-06-22 02:00:00',NULL,'OPEN'),
(4,5,5,'2026-06-23 00:00:00','2026-06-23 02:00:00',NULL,'OPEN'),
(4,5,5,'2026-06-24 00:00:00','2026-06-24 02:00:00',NULL,'OPEN'),
(4,5,5,'2026-06-25 00:00:00','2026-06-25 02:00:00',NULL,'OPEN'),

-- Operator 5 (Hải Vân) — Hồ Chí Minh → Cần Thơ
(5,5,5,'2026-06-20 06:00:00','2026-06-20 09:00:00',NULL,'OPEN'),
(5,5,5,'2026-06-21 06:00:00','2026-06-21 09:00:00',NULL,'OPEN'),
(5,5,5,'2026-06-22 06:00:00','2026-06-22 09:00:00',NULL,'OPEN'),
(5,5,5,'2026-06-23 06:00:00','2026-06-23 09:00:00',NULL,'OPEN'),
(5,5,5,'2026-06-24 06:00:00','2026-06-24 09:00:00',NULL,'OPEN'),
(5,5,5,'2026-06-25 06:00:00','2026-06-25 09:00:00',NULL,'OPEN');


-- PYC-02: booking thuộc user CUSTOMER (BR-13: ADMIN không đặt vé; DRIVER không phải khách), ghế thuộc xe của chuyến,
-- điểm đón/trả thuộc tuyến của chuyến, tiền khớp giá (giá tuyến 1 = 350.000/ghế; VIP × 0,8 — BR-08).
-- Người dùng: 5 = khach1, 6 = khach2, 7 = khach3 (VIP). Chuyến 1–4 thuộc tuyến 1 (xe 1, ghế id 1–16).
INSERT INTO bookings (user_id, trip_id, pickup_stop_id, dropoff_stop_id, total_amount, status, expires_at) VALUES
                                                                                                               (5, 1, 1, 3, 350000, 'CONFIRMED', NULL),
                                                                                                               (6, 1, 2, 4, 350000, 'CONFIRMED', NULL),
                                                                                                               (7, 2, 1, 3, 280000, 'PENDING',   UTC_TIMESTAMP(6) + INTERVAL 5 MINUTE),
                                                                                                               (6, 3, 1, 3, 350000, 'CANCELLED', NULL),
                                                                                                               (5, 4, 1, 3, 350000, 'CONFIRMED', NULL);

INSERT INTO booking_seats (booking_id, seat_id, passenger_name, passenger_phone) VALUES
                                                                                     (1, 1, 'Nguyễn Văn An',  '0901234567'),
                                                                                     (2, 2, 'Trần Thị Bình',  '0912345678'),
                                                                                     (3, 3, 'Lê Văn Cường',   '0923456789'),
                                                                                     (4, 5, 'Phạm Thị Dung',  '0934567890'),
                                                                                     (5, 7, 'Nguyễn Văn An',  '0901234567');

INSERT INTO trip_seat_status (trip_id, seat_id, status, locked_until, locked_by_user_id) VALUES
                                                                                             (1, 1, 'CONFIRMED', NULL, NULL),
                                                                                             (1, 2, 'CONFIRMED', NULL, NULL),
                                                                                             (2, 3, 'LOCKED',    UTC_TIMESTAMP(6) + INTERVAL 5 MINUTE, 7),
                                                                                             (3, 5, 'AVAILABLE', NULL, NULL),
                                                                                             (4, 7, 'CONFIRMED', NULL, NULL);

INSERT INTO payments (booking_id, gateway, gateway_txn_id, amount, status, paid_at) VALUES
                                                                                        (1, 'VNPAY', 'VNPAY-001', 350000, 'SUCCESS', '2026-06-10 03:00:00'),
                                                                                        (2, 'MOMO',  'MOMO-002',  350000, 'SUCCESS', '2026-06-10 04:00:00'),
                                                                                        (3, 'VNPAY', 'VNPAY-003', 280000, 'PENDING', NULL),
                                                                                        (4, 'CARD',  'CARD-004',  350000, 'SUCCESS', '2026-06-10 00:30:00'),
                                                                                        (5, 'MOMO',  'MOMO-005',  350000, 'SUCCESS', '2026-06-10 05:00:00');

INSERT INTO tickets (booking_id, booking_seat_id, qr_code, status) VALUES
                                                                       (1, 1, 'PAM-1-1-001', 'ISSUED'),
                                                                       (2, 2, 'PAM-2-2-002', 'ISSUED'),
                                                                       (4, 4, 'PAM-4-4-004', 'CANCELLED'),
                                                                       (5, 5, 'PAM-5-5-005', 'ISSUED');

-- BR-04: chỉ đơn đã thanh toán rồi hủy mới có hoàn tiền, hoàn 90% (350.000 → 315.000)
INSERT INTO refunds (booking_id, payment_id, amount, refund_rate, status, requested_at, processed_at) VALUES
                                                                                            (4, 4, 315000, 0.90, 'COMPLETED', '2026-06-10 01:00:00', '2026-06-10 01:00:00');

-- Tiền hoàn đã vào ví user 6 (BR-04, BR-09)
INSERT INTO wallet_transactions (user_id, type, amount, balance_after, description, booking_id, created_at) VALUES
    (6, 'REFUND', 315000, 315000, 'Hoàn 90% vé hủy đơn #4', 4, '2026-06-10 01:00:00');
UPDATE users SET wallet_balance = 315000 WHERE id = 6;
-- Số vé CONFIRMED (BR-07): khach1 có đơn 1 + 5, khach2 có đơn 2 (đơn 4 đã hủy → đã trừ lại); khach3 là VIP mẫu (BR-08)
UPDATE users SET total_tickets = 2 WHERE id = 5;
UPDATE users SET total_tickets = 1 WHERE id = 6;
UPDATE users SET loyalty_tier = 'VIP_CUSTOMER' WHERE id = 7;

-- Nội dung đánh giá giữ nguyên theo yêu cầu của user; chỉ gắn vào booking CONFIRMED của đúng người đánh giá
INSERT INTO reviews (trip_id, user_id, booking_id, rating, comment) VALUES
                                                                        (1, 5, 1, 5, 'Xe sạch, đúng giờ, tài xế thân thiện.'),
                                                                        (1, 6, 2, 4, 'Chuyến đi tốt, ghế hơi cứng.'),
                                                                        (4, 5, 5, 5, 'Tuyệt vời, admin xinh gái vcl.');

INSERT INTO notifications (user_id, type, content, is_read) VALUES
                                                                (5, 'BOOKING_CONFIRMED', 'Vé của bạn đã xác nhận. Chuyến HN→ĐN ngày 15/06.', FALSE),
                                                                (6, 'BOOKING_CONFIRMED', 'Vé của bạn đã xác nhận. Chuyến HN→ĐN ngày 15/06.', FALSE),
                                                                (7, 'TRIP_REMINDER',     'Chuyến xe của bạn khởi hành sau 2 tiếng.',           FALSE),
                                                                (6, 'REFUND_PROCESSED',  'Đã hoàn 315.000đ (90% giá vé) vào ví.',            TRUE),
                                                                (5, 'TRIP_REMINDER',     'Nhắc nhở: Chuyến HN→ĐN ngày 16/06.',               FALSE);

-- ============================================================
-- 5. LANDING / SUPPORT DATA
-- ============================================================

INSERT INTO banners (title, image_url, link_url, operator_id, is_active, display_order) VALUES
                                                                                            ('Phương Trang — Ưu đãi 20%', '/images/banners/phuong-trang-offer.png', NULL, 1, TRUE, 1),
                                                                                            ('Thành Bưởi — Giá tốt nhất', '/images/banners/thanh-buoi-offer.png',  NULL, 2, TRUE, 2),
                                                                                            ('Hoàng Long — Flash sale',   '/images/banners/hoang-long-offer.png',  NULL, 3, TRUE, 3);

INSERT INTO popular_routes (route_id, image_url, description, display_order) VALUES
                                                                                 (1, '/images/routes/ha-noi-da-nang.png',  'Hà Nội → Đà Nẵng, 16 giờ di chuyển',      1),
                                                                                 (2, '/images/routes/da-nang-sai-gon.png', 'Đà Nẵng → Hồ Chí Minh, 8 giờ di chuyển',  2),
                                                                                 (3, '/images/routes/ha-noi-sai-gon.png',  'Hà Nội → Hồ Chí Minh, 24 giờ di chuyển',  3);

INSERT INTO faqs (keywords, question, answer, category) VALUES
                                                            ('hủy,cancel,hoàn tiền',       'Hủy vé có mất phí không?',         'Hủy vé sẽ tính phí 10%, hoàn lại 90% số tiền đã thanh toán.',                   'cancel'),
                                                            ('thanh toán,pin,mật khẩu',    'Cách cài mật khẩu thanh toán?',    'Vào Settings → Cài PIN → Nhập 6 chữ số.',                                      'payment'),
                                                            ('ghế,chọn ghế,sơ đồ',         'Chọn ghế như thế nào?',            'Sau khi chọn chuyến, bấm vào ghế màu xanh trên sơ đồ để chọn.',                 'booking'),
                                                            ('ví,nạp tiền,số dư',          'Cách nạp tiền vào ví?',            'Vào Settings → Ví điện tử → Nạp tiền → Nhập số tiền → Xác nhận PIN + OTP.',     'wallet'),
                                                            ('vé,qr,check in',             'Cách dùng vé QR lên xe?',          'Vào Vé của tôi → Chọn vé → Hiện mã QR cho tài xế quét.',                        'ticket');

-- Dời ngày chuyến theo ngày chạy seed (xem đầu file). Mốc gốc: 2026-06-20 giờ VN.
SET @shift_days = DATEDIFF(DATE(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '+07:00')), '2026-06-20') + 1;
UPDATE trips
SET departure_time = departure_time + INTERVAL @shift_days DAY,
    arrival_time   = arrival_time   + INTERVAL @shift_days DAY
WHERE id NOT IN (1, 4);
UPDATE trips
SET departure_time = departure_time + INTERVAL (@shift_days - 8) DAY,
    arrival_time   = arrival_time   + INTERVAL (@shift_days - 8) DAY,
    status         = 'COMPLETED'
WHERE id IN (1, 4);

-- Điểm nhà xe tính từ đánh giá thật (PYC-01 §3.6); nhà xe chưa có đánh giá → NULL
UPDATE operators o
LEFT JOIN (
    SELECT t.operator_id, ROUND(AVG(r.rating), 1) AS avg_rating, COUNT(*) AS cnt
    FROM reviews r JOIN trips t ON t.id = r.trip_id
    GROUP BY t.operator_id
) a ON a.operator_id = o.id
SET o.rating = a.avg_rating,
    o.review_count = COALESCE(a.cnt, 0)
WHERE o.id > 0;

COMMIT;
