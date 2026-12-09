package vn.pam.core.app.trip.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.trip.entity.TripSeatStatus;

@Repository
public interface TripSeatStatusRepo extends JpaRepository<TripSeatStatus, Long> {

    List<TripSeatStatus> findByTripId(Long tripId);

    List<TripSeatStatus> findByTripIdAndSeatIdIn(Long tripId, Collection<Long> seatIds);

    /**
     * BR-03: giữ ghế nguyên tử. Chỉ ghi khi ghế còn trống hoặc lock đã hết hạn;
     * trả về 0 nếu người khác vừa giữ/đặt ghế đó → caller rollback.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO trip_seat_status (trip_id, seat_id, status, locked_until, locked_by_user_id)
            VALUES (:tripId, :seatId, 'LOCKED', :lockedUntil, :userId)
            ON CONFLICT (trip_id, seat_id) DO UPDATE
               SET status = 'LOCKED',
                   locked_until = EXCLUDED.locked_until,
                   locked_by_user_id = EXCLUDED.locked_by_user_id
             WHERE trip_seat_status.status = 'AVAILABLE'
                OR (trip_seat_status.status = 'LOCKED' AND trip_seat_status.locked_until <= now())
            """)
    int tryLockSeat(@Param("tripId") Long tripId,
                    @Param("seatId") Long seatId,
                    @Param("lockedUntil") Instant lockedUntil,
                    @Param("userId") Long userId);

    @Modifying
    @Query("""
            update TripSeatStatus s
               set s.status = :status, s.lockedUntil = null, s.lockedByUserId = null
             where s.tripId = :tripId and s.seatId in :seatIds
            """)
    int setStatus(@Param("tripId") Long tripId,
                  @Param("seatIds") Collection<Long> seatIds,
                  @Param("status") String status);

    /** BR-01: nhả các ghế LOCKED đã quá hạn (kể cả ghế mồ côi không có booking). */
    @Modifying
    @Query("""
            update TripSeatStatus s
               set s.status = :available, s.lockedUntil = null, s.lockedByUserId = null
             where s.status = :locked and s.lockedUntil < :now
            """)
    int releaseExpiredLocks(@Param("now") Instant now,
                            @Param("locked") String locked,
                            @Param("available") String available);

    @Modifying
    @Query("delete from TripSeatStatus s where s.tripId = :tripId")
    int deleteByTripId(@Param("tripId") Long tripId);

    @Modifying
    @Query("delete from TripSeatStatus s where s.lockedByUserId = :userId")
    int deleteByLockedByUserId(@Param("userId") Long userId);
}
