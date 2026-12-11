-- ============================================================
-- Pam Travel — VIEW v_revenue_by_day (MariaDB)
-- Doanh thu ròng theo ngày (giờ VN): payments SUCCESS (+) trừ refunds COMPLETED (−, tính theo ngày xử lý hoàn).
-- Cùng công thức với PaymentRepoCustomImpl.revenueByDaySince (báo cáo admin),
-- nhưng không giới hạn mốc thời gian — lọc thêm bằng WHERE day >= ... khi cần.
-- payment_count chỉ đếm thanh toán (khoản hoàn không tính). PYC-03: trừ refunds.
-- paid_at / processed_at lưu UTC; đổi sang giờ VN bằng offset cố định +07:00 (VN không có giờ
-- mùa hè) để không phụ thuộc bảng múi giờ mysql.time_zone_* (Windows thường chưa nạp).
-- Idempotent: CREATE OR REPLACE.
-- ============================================================

CREATE OR REPLACE VIEW v_revenue_by_day AS
SELECT t.day AS day,
       SUM(t.revenue) AS revenue,
       SUM(t.cnt) AS payment_count
  FROM (
        SELECT DATE(CONVERT_TZ(p.paid_at, '+00:00', '+07:00')) AS day,
               p.amount AS revenue,
               1 AS cnt
          FROM payments p
         WHERE p.status = 'SUCCESS'
           AND p.paid_at IS NOT NULL
        UNION ALL
        SELECT DATE(CONVERT_TZ(r.processed_at, '+00:00', '+07:00')) AS day,
               -r.amount AS revenue,
               0 AS cnt
          FROM refunds r
         WHERE r.status = 'COMPLETED'
           AND r.processed_at IS NOT NULL
       ) t
 GROUP BY t.day;
