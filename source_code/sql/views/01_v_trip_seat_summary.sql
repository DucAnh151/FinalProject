-- ============================================================
-- Pam Travel — VIEW v_trip_seat_summary
-- Tổng hợp ghế theo chuyến: tổng ghế xe, đã bán, đang giữ, còn trống.
-- Ghế LOCKED đã quá locked_until được tính là trống (BR-01: job nhả ghế
-- chạy 60 giây/lần nên có độ trễ — view phản ánh trạng thái "thật").
-- Dùng cho báo cáo / tra cứu tay trong DataGrip; backend không phụ thuộc view này.
-- Idempotent: CREATE OR REPLACE.
-- ============================================================

SET search_path TO public;

CREATE OR REPLACE VIEW v_trip_seat_summary AS
SELECT t.id                                   AS trip_id,
       t.status                               AS trip_status,
       t.departure_time,
       po.name                                AS origin_name,
       pd.name                                AS destination_name,
       o.name                                 AS operator_name,
       vt.total_seats,
       COUNT(tss.id) FILTER (WHERE tss.status = 'CONFIRMED')                                   AS booked_seats,
       COUNT(tss.id) FILTER (WHERE tss.status = 'LOCKED' AND tss.locked_until > NOW())      AS locked_seats,
       vt.total_seats
         - COUNT(tss.id) FILTER (WHERE tss.status = 'CONFIRMED')
         - COUNT(tss.id) FILTER (WHERE tss.status = 'LOCKED' AND tss.locked_until > NOW())  AS available_seats
  FROM trips t
  JOIN routes r          ON r.id  = t.route_id
  JOIN provinces po      ON po.id = r.origin_province_id
  JOIN provinces pd      ON pd.id = r.destination_province_id
  JOIN operators o       ON o.id  = t.operator_id
  JOIN vehicles v        ON v.id  = t.vehicle_id
  JOIN vehicle_types vt  ON vt.id = v.vehicle_type_id
  LEFT JOIN trip_seat_status tss ON tss.trip_id = t.id
 GROUP BY t.id, t.status, t.departure_time, po.name, pd.name, o.name, vt.total_seats;
