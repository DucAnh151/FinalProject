-- ============================================================
-- Pam Travel — VIEW v_revenue_by_day (MariaDB)
-- Doanh thu theo ngày (giờ VN) từ payments SUCCESS.
-- Cùng công thức với PaymentRepoCustomImpl.revenueByDaySince (báo cáo admin),
-- nhưng không giới hạn mốc thời gian — lọc thêm bằng WHERE day >= ... khi cần.
-- paid_at lưu UTC; đổi sang giờ VN bằng offset cố định +07:00 (VN không có giờ
-- mùa hè) để không phụ thuộc bảng múi giờ mysql.time_zone_* (Windows thường chưa nạp).
-- Idempotent: CREATE OR REPLACE.
-- ============================================================

CREATE OR REPLACE VIEW v_revenue_by_day AS
SELECT DATE(CONVERT_TZ(p.paid_at, '+00:00', '+07:00')) AS day,
       SUM(p.amount)                                     AS revenue,
       COUNT(*)                                          AS payment_count
  FROM payments p
 WHERE p.status = 'SUCCESS'
   AND p.paid_at IS NOT NULL
 GROUP BY DATE(CONVERT_TZ(p.paid_at, '+00:00', '+07:00'));
