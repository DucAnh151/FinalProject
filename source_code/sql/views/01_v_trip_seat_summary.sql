-- ============================================================
-- Pam Travel — VIEW v_trip_seat_summary (MariaDB)
-- Tổng hợp ghế theo chuyến: tổng ghế xe, đã bán, đang giữ, còn trống.
-- Ghế LOCKED đã quá locked_until được tính là trống (BR-01: job nhả ghế
-- chạy 60 giây/lần nên có độ trễ — view phản ánh trạng thái "thật").
-- locked_until lưu giờ UTC → so với UTC_TIMESTAMP(), không dùng NOW() (giờ phiên).
-- Dùng cho báo cáo / tra cứu tay trong DataGrip; backend không phụ thuộc view này.
-- Idempotent: CREATE OR REPLACE.
-- ============================================================

CREATE OR REPLACE VIEW v_trip_seat_summary AS
SELECT t.id                                   AS trip_id,
       t.status                               AS trip_status,
       t.departure_time,
       po.name                                AS origin_name,
       pd.name                                AS destination_name,
       o.name                                 AS operator_name,
       vt.total_seats,
       COALESCE(SUM(tss.status = 'CONFIRMED'), 0)                                       AS booked_seats,
       COALESCE(SUM(tss.status = 'LOCKED' AND tss.locked_until > UTC_TIMESTAMP(6)), 0)  AS locked_seats,
       vt.total_seats
         - COALESCE(SUM(tss.status = 'CONFIRMED'), 0)
         - COALESCE(SUM(tss.status = 'LOCKED' AND tss.locked_until > UTC_TIMESTAMP(6)), 0) AS available_seats
  FROM trips t
  JOIN routes r          ON r.id  = t.route_id
  JOIN provinces po      ON po.id = r.origin_province_id
  JOIN provinces pd      ON pd.id = r.destination_province_id
  JOIN operators o       ON o.id  = t.operator_id
  JOIN vehicles v        ON v.id  = t.vehicle_id
  JOIN vehicle_types vt  ON vt.id = v.vehicle_type_id
  LEFT JOIN trip_seat_status tss ON tss.trip_id = t.id
 GROUP BY t.id, t.status, t.departure_time, po.name, pd.name, o.name, vt.total_seats;
