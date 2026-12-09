-- ============================================================
-- Pam Travel — Công thức: giá vé (BR-08)
--
--   giá 1 ghế   = trips.price_override  nếu có, ngược lại routes.base_price
--   tổng tiền   = giá 1 ghế × số ghế
--   khách VIP   = tổng tiền × 0.8  (giảm 20%), làm tròn HALF_UP về đồng
--
-- Nguồn chuẩn trong code: Trip.effectivePrice() và BookingServiceImpl.calcTotal()
-- (BusinessRule.VIP_PRICE_FACTOR). Sửa công thức → sửa CẢ Java lẫn file này.
-- Hàm SQL dưới đây chỉ phục vụ đối soát/báo cáo, backend không gọi.
-- Idempotent: CREATE OR REPLACE (MariaDB). Thân hàm là 1 câu RETURN → không cần DELIMITER.
-- ============================================================

-- Giá 1 ghế của chuyến
CREATE OR REPLACE FUNCTION fn_trip_price(p_trip_id BIGINT)
RETURNS INT
NOT DETERMINISTIC READS SQL DATA
RETURN (SELECT COALESCE(t.price_override, r.base_price)
          FROM trips t
          JOIN routes r ON r.id = t.route_id
         WHERE t.id = p_trip_id);

-- Tổng tiền một lần đặt (BR-08: VIP × 0.8). ROUND trên DECIMAL = HALF_UP như Java.
CREATE OR REPLACE FUNCTION fn_booking_total(p_price_per_seat INT, p_seat_count INT, p_is_vip BOOLEAN)
RETURNS INT
DETERMINISTIC NO SQL
RETURN ROUND(CAST(p_price_per_seat AS DECIMAL(15,2)) * p_seat_count
             * CASE WHEN p_is_vip THEN 0.8 ELSE 1 END);

-- Ví dụ đối soát: booking nào có total_amount lệch công thức
-- (khác biệt có thể hợp lệ nếu giá chuyến bị đổi sau khi đặt).
-- SELECT b.id, b.total_amount,
--        fn_booking_total(fn_trip_price(b.trip_id),
--                         (SELECT COUNT(*) FROM booking_seats bs WHERE bs.booking_id = b.id),
--                         u.loyalty_tier = 'VIP_CUSTOMER') AS expected
--   FROM bookings b JOIN users u ON u.id = b.user_id
--  WHERE b.status = 'CONFIRMED';
