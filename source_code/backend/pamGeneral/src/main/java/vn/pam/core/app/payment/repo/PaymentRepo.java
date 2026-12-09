package vn.pam.core.app.payment.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.payment.entity.Payment;

@Repository
public interface PaymentRepo extends JpaRepository<Payment, Long>, PaymentRepoCustom {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    List<Payment> findByBookingIdAndGatewayAndStatus(Long bookingId, String gateway, String status);

    List<Payment> findTop100ByOrderByIdDesc();

    long countByStatus(String status);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = :status")
    Number sumAmountByStatus(@Param("status") String status);

    @Query("select p.id from Payment p where p.bookingId in :bookingIds")
    List<Long> findIdsByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);

    @Modifying
    @Query("update Payment p set p.status = :to where p.bookingId = :bookingId and p.status = :from")
    int updateStatusByBooking(@Param("bookingId") Long bookingId,
                              @Param("from") String from,
                              @Param("to") String to);

    @Modifying
    @Query("delete from Payment p where p.bookingId in :bookingIds")
    int deleteByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);
}
