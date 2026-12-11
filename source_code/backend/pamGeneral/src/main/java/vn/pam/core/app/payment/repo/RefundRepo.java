package vn.pam.core.app.payment.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.payment.entity.Refund;

@Repository
public interface RefundRepo extends JpaRepository<Refund, Long> {

    @Modifying
    @Query("delete from Refund r where r.paymentId in :paymentIds")
    int deleteByPaymentIdIn(@Param("paymentIds") Collection<Long> paymentIds);

    /** Xoá hoàn tiền theo đơn (gồm cả khoản không gắn payment_id) — dùng khi admin xoá user. */
    @Modifying
    @Query("delete from Refund r where r.bookingId in :bookingIds")
    int deleteByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);

    /** Tổng tiền đã hoàn theo trạng thái — trừ khỏi doanh thu báo cáo. */
    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.status = :status")
    Number sumAmountByStatus(@Param("status") String status);
}
