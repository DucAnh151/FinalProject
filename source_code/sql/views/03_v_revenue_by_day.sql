-- ============================================================
-- Pam Travel — VIEW v_revenue_by_day
-- Doanh thu theo ngày (giờ VN) từ payments SUCCESS.
-- Cùng công thức với PaymentRepoCustomImpl.revenueByDaySince (báo cáo admin),
-- nhưng không giới hạn mốc thời gian — lọc thêm bằng WHERE day >= ... khi cần.
-- Idempotent: CREATE OR REPLACE.
-- ============================================================

SET search_path TO public;

CREATE OR REPLACE VIEW v_revenue_by_day AS
SELECT DATE(p.paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh') AS day,
       SUM(p.amount)::BIGINT                            AS revenue,
       COUNT(*)::INTEGER                                AS payment_count
  FROM payments p
 WHERE p.status = 'SUCCESS'
   AND p.paid_at IS NOT NULL
 GROUP BY 1;
