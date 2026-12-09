package vn.pam.core.app.booking.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.booking.entity.BookingSeat;

@Repository
public interface BookingSeatRepo extends JpaRepository<BookingSeat, Long> {

    @Modifying
    @Query("delete from BookingSeat bs where bs.bookingId = :bookingId")
    int deleteByBookingId(@Param("bookingId") Long bookingId);

    @Modifying
    @Query("delete from BookingSeat bs where bs.bookingId in :bookingIds")
    int deleteByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);
}
