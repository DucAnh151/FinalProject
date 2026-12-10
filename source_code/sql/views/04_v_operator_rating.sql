-- ============================================================
-- Pam Travel — VIEW v_operator_rating (MariaDB)
-- Điểm đánh giá thực tế của nhà xe tính từ reviews (BR-16: chỉ trip COMPLETED
-- + booking CONFIRMED mới được đánh giá, nên mọi review trong bảng đều hợp lệ),
-- đặt cạnh cột operators.rating (lưu sẵn, cập nhật khi có đánh giá mới; NULL = chưa có) để so sánh.
-- Idempotent: CREATE OR REPLACE.
-- ============================================================


CREATE OR REPLACE VIEW v_operator_rating AS
SELECT o.id                                     AS operator_id,
       o.name                                   AS operator_name,
       o.rating                                 AS display_rating,
       ROUND(AVG(rv.rating), 1)                 AS avg_review_rating,
       COUNT(rv.id)                             AS review_count
  FROM operators o
  LEFT JOIN trips t    ON t.operator_id = o.id
  LEFT JOIN reviews rv ON rv.trip_id    = t.id
 GROUP BY o.id, o.name, o.rating;
