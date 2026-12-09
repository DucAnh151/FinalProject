-- ============================================================
-- Pam Travel — Công thức: điều kiện lên VIP (BR-07)
--
--   VIP khi thoả MỘT trong các điều kiện:
--     (a) tổng nạp ví tích lũy (wallet_transactions type TOPUP) ≥ 10.000.000 VNĐ
--     (b) users.total_tickets ≥ 10
--     (c) users.total_trips   ≥ 10
--   Đã VIP thì không hạ hạng tự động.
--
-- Nguồn chuẩn trong code: LoyaltyServiceImpl (evaluateByTopup / evaluateByTrips),
-- BusinessRule.VIP_TOPUP_THRESHOLD / VIP_TICKET_THRESHOLD.
-- File này CHỈ ĐỌC (SELECT) — dùng để soát khách đủ điều kiện mà chưa được nâng hạng.
-- Muốn nâng hạng hàng loạt: tự viết UPDATE sau khi xem kết quả, chạy có kiểm soát.
-- ============================================================

SET search_path TO public;

CREATE OR REPLACE VIEW v_vip_eligibility AS
SELECT u.id                                         AS user_id,
       u.full_name,
       u.loyalty_tier,
       COALESCE(u.total_tickets, 0)                 AS total_tickets,
       COALESCE(u.total_trips, 0)                   AS total_trips,
       COALESCE(tp.total_topup, 0)                  AS total_topup,
       (COALESCE(tp.total_topup, 0) >= 10000000
        OR COALESCE(u.total_tickets, 0) >= 10
        OR COALESCE(u.total_trips, 0) >= 10)        AS is_eligible
  FROM users u
  LEFT JOIN (SELECT user_id, SUM(amount) AS total_topup
               FROM wallet_transactions
              WHERE type = 'TOPUP'
              GROUP BY user_id) tp ON tp.user_id = u.id
 WHERE u.role = 'CUSTOMER';

-- Khách đủ điều kiện nhưng chưa VIP:
-- SELECT * FROM v_vip_eligibility WHERE is_eligible AND loyalty_tier IS DISTINCT FROM 'VIP_CUSTOMER';
