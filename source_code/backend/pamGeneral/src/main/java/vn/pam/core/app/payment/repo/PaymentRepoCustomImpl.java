package vn.pam.core.app.payment.repo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.payment.model.RevenueByDaySdo;

import java.time.Instant;
import java.util.List;

public class PaymentRepoCustomImpl implements PaymentRepoCustom {

    private static final String SQL = """
            SELECT CAST(DATE(paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh') AS TEXT) AS day,
                   CAST(SUM(amount) AS BIGINT)                                AS revenue,
                   CAST(COUNT(*) AS INTEGER)                                  AS cnt
              FROM payments
             WHERE status = :status
               AND paid_at >= :since
             GROUP BY 1
             ORDER BY 1 ASC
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
