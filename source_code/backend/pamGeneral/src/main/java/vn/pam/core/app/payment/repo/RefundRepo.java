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
}
