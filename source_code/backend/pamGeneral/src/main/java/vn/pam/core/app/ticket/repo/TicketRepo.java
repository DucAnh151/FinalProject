package vn.pam.core.app.ticket.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.ticket.entity.Ticket;

@Repository
public interface TicketRepo extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = {"bookingSeat.seat", "booking.trip.route.originProvince", "booking.trip.route.destinationProvince"})
    Optional<Ticket> findByQrCode(String qrCode);

    /**
     * Soát vé nguyên tử: chỉ đổi ISSUED → USED nếu vé còn ISSUED (khoá dòng vé) — hai lần quét đồng thời
     * chỉ một lần trả 1, lần còn lại trả 0.
     */
    @Modifying
    @Query("update Ticket t set t.status = :used, t.checkedInAt = :at, t.checkedInBy = :by "
            + "where t.id = :id and t.status = :issued")
    int markUsedIfIssued(@Param("id") Long id, @Param("issued") String issued, @Param("used") String used,
                         @Param("at") java.time.Instant at, @Param("by") Long by);

    @Modifying
    @Query("update Ticket t set t.status = :status where t.bookingId = :bookingId")
    int updateStatusByBooking(@Param("bookingId") Long bookingId, @Param("status") String status);

    @Modifying
    @Query("delete from Ticket t where t.bookingId in :bookingIds")
    int deleteByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);
}
