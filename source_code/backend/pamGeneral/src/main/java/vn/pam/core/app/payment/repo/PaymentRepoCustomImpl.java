package vn.pam.core.app.payment.repo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.payment.model.RevenueByDaySdo;

import java.time.Instant;
import java.util.List;

public class PaymentRepoCustomImpl implements PaymentRepoCustom {

    // paid_at / processed_at lưu UTC; "ngày" tính theo giờ VN bằng offset +07:00 (VN không có giờ mùa hè,
    // không cần nạp bảng múi giờ mysql.time_zone_* của MariaDB).
    // Doanh thu ngày = thanh toán SUCCESS (+) và khoản hoàn COMPLETED (−, tính theo ngày xử lý hoàn); cnt chỉ đếm thanh toán.
    private static final String SQL = """
            SELECT day, SUM(revenue) AS revenue, SUM(cnt) AS cnt
              FROM (
                    SELECT DATE_FORMAT(CONVERT_TZ(paid_at, '+00:00', '+07:00'), '%Y-%m-%d') AS day,
                           amount AS revenue, 1 AS cnt
                      FROM payments
                     WHERE status = :status
                       AND paid_at >= :since
                    UNION ALL
                    SELECT DATE_FORMAT(CONVERT_TZ(processed_at, '+00:00', '+07:00'), '%Y-%m-%d') AS day,
                           -amount AS revenue, 0 AS cnt
                      FROM refunds
                     WHERE status = :refundStatus
                       AND processed_at >= :since
                   ) t
             GROUP BY day
             ORDER BY day ASC
            """;

    @PersistenceContext
    private EntityManager em;

    @Override
    @SuppressWarnings("unchecked")
    public List<RevenueByDaySdo> revenueByDaySince(Instant since) {
        List<Object[]> rows = em.createNativeQuery(SQL)
                .setParameter("status", AppStatus.Payment.SUCCESS)
                .setParameter("refundStatus", AppStatus.RefundStatus.COMPLETED)
                .setParameter("since", since)
                .getResultList();
        return rows.stream()
                .map(r -> new RevenueByDaySdo(
                        String.valueOf(r[0]),
                        ((Number) r[1]).longValue(),
                        ((Number) r[2]).intValue()))
                .toList();
    }
}
