package vn.pam.core.app.payment.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /** Admin: phân trang + tìm theo mã giao dịch / mã đơn / cổng + lọc trạng thái ('' = bỏ qua). */
    @Query(value = """
            select p from Payment p
            where (:status = '' or p.status = :status)
              and (:q = '' or cast(p.id as string) like :q escape '!'
                   or cast(p.bookingId as string) like :q escape '!'
                   or lower(p.gateway) like :q escape '!')
            order by p.id desc
            """,
            countQuery = """
            select count(p) from Payment p
            where (:status = '' or p.status = :status)
              and (:q = '' or cast(p.id as string) like :q escape '!'
                   or cast(p.bookingId as string) like :q escape '!'
                   or lower(p.gateway) like :q escape '!')
            """)
    Page<Payment> searchForAdmin(@Param("status") String status, @Param("q") String q, Pageable pageable);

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
