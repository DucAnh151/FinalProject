-- ============================================================
-- Pam Travel — Công thức: hoàn tiền khi hủy vé (BR-04, BR-05)
--
--   Chỉ áp dụng cho booking CONFIRMED có payment SUCCESS và chưa có vé USED.
--   tiền hoàn   = FLOOR(payments.amount × 0.9)   → cộng vào ví (wallet_transactions type REFUND)
--   phí hủy     = payments.amount − tiền hoàn     (≈ 10%)
--   Booking PENDING / CASH_PENDING hủy → không hoàn (chưa thu tiền).
--
-- Nguồn chuẩn trong code: BookingServiceImpl.cancel() (BusinessRule.REFUND_RATE, RoundingMode.FLOOR).
-- Hàm SQL chỉ phục vụ đối soát, backend không gọi.
-- Idempotent: CREATE OR REPLACE (MariaDB). Thân hàm là 1 câu RETURN → không cần DELIMITER.
-- ============================================================

CREATE OR REPLACE FUNCTION fn_refund_amount(p_paid_amount BIGINT)
RETURNS BIGINT
DETERMINISTIC NO SQL
RETURN FLOOR(p_paid_amount * 0.9);

CREATE OR REPLACE FUNCTION fn_cancel_fee(p_paid_amount BIGINT)
RETURNS BIGINT
DETERMINISTIC NO SQL
RETURN p_paid_amount - fn_refund_amount(p_paid_amount);

-- Ví dụ đối soát: tiền REFUND đã cộng ví có khớp 90% số đã trả không
-- SELECT wt.booking_id, wt.amount AS refunded,
--        fn_refund_amount(p.amount) AS expected
--   FROM wallet_transactions wt
--   JOIN payments p ON p.booking_id = wt.booking_id AND p.status = 'SUCCESS'
--  WHERE wt.type = 'REFUND';
