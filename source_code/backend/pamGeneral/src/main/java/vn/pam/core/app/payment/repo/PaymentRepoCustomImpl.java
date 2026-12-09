package vn.pam.core.app.payment.repo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.payment.model.RevenueByDaySdo;

import java.time.Instant;
import java.util.List;

public class PaymentRepoCustomImpl implements PaymentRepoCustom {

    // paid_at lưu UTC; "ngày" tính theo giờ VN bằng offset +07:00 (VN không có giờ mùa hè,
    // không cần nạp bảng múi giờ mysql.time_zone_* của MariaDB)
    private static final String SQL = """
            SELECT DATE_FORMAT(CONVERT_TZ(paid_at, '+00:00', '+07:00'), '%Y-%m-%d') AS day,
                   SUM(amount)                                                     AS revenue,
                   COUNT(*)                                                        AS cnt
              FROM payments
             WHERE status = :status
               AND paid_at >= :since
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
