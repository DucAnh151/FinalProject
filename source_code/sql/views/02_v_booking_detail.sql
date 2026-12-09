-- ============================================================
-- Pam Travel — VIEW v_booking_detail
-- Một dòng / booking: khách, chuyến, tuyến, số ghế, tiền, trạng thái thanh toán.
-- Dùng cho tra cứu hỗ trợ khách hàng và đối soát; backend không phụ thuộc view này.
-- Idempotent: CREATE OR REPLACE.
-- ============================================================

SET search_path TO public;

CREATE OR REPLACE VIEW v_booking_detail AS
SELECT b.id                    AS booking_id,
       b.status                AS booking_status,
       b.payment_method,
       b.total_amount,
       b.created_at,
       b.expires_at,
       u.id                    AS user_id,
       u.full_name,
       u.phone_number,
       u.loyalty_tier,
       t.id                    AS trip_id,
       t.departure_time,
       po.name                 AS origin_name,
       pd.name                 AS destination_name,
       ps.stop_name            AS pickup_stop,
       ds.stop_name            AS dropoff_stop,
       (SELECT COUNT(*) FROM booking_seats bs WHERE bs.booking_id = b.id)              AS seat_count,
       (SELECT p.status  FROM payments p WHERE p.booking_id = b.id
         ORDER BY p.id DESC LIMIT 1)                                                    AS last_payment_status,
       (SELECT p.gateway FROM payments p WHERE p.booking_id = b.id
         ORDER BY p.id DESC LIMIT 1)                                                    AS last_payment_gateway
  FROM bookings b
  JOIN users u           ON u.id  = b.user_id
  JOIN trips t           ON t.id  = b.trip_id
  JOIN routes r          ON r.id  = t.route_id
  JOIN provinces po      ON po.id = r.origin_province_id
  JOIN provinces pd      ON pd.id = r.destination_province_id
  LEFT JOIN route_stops ps ON ps.id = b.pickup_stop_id
  LEFT JOIN route_stops ds ON ds.id = b.dropoff_stop_id;
