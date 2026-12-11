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
     * MariaDB không có {@code ON CONFLICT ... DO UPDATE ... WHERE} nên tách 2 bước:
     * chèn nếu chưa có dòng (unique trip_id + seat_id chặn tranh chấp), không được
     * thì UPDATE có điều kiện (InnoDB khoá dòng và xét lại WHERE).
     */
    default int tryLockSeat(Long tripId, Long seatId, Instant lockedUntil, Long userId) {
        int inserted = insertLockIfAbsent(tripId, seatId, lockedUntil, userId);
        return inserted > 0 ? inserted : lockIfFree(tripId, seatId, lockedUntil, userId);
    }

    /** Trả 1 nếu chèn được, 0 nếu dòng (trip_id, seat_id) đã tồn tại. Chỉ dùng qua {@link #tryLockSeat}. */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT IGNORE INTO trip_seat_status (trip_id, seat_id, status, locked_until, locked_by_user_id)
            VALUES (:tripId, :seatId, 'LOCKED', :lockedUntil, :userId)
            """)
    int insertLockIfAbsent(@Param("tripId") Long tripId,
                           @Param("seatId") Long seatId,
                           @Param("lockedUntil") Instant lockedUntil,
                           @Param("userId") Long userId);

    /** locked_until lưu UTC → so với UTC_TIMESTAMP(6). Chỉ dùng qua {@link #tryLockSeat}. */
    @Modifying
    @Query(nativeQuery = true, value = """
            UPDATE trip_seat_status
               SET status = 'LOCKED',
                   locked_until = :lockedUntil,
                   locked_by_user_id = :userId
             WHERE trip_id = :tripId
               AND seat_id = :seatId
               AND (status = 'AVAILABLE'
                    OR (status = 'LOCKED' AND locked_until <= UTC_TIMESTAMP(6)))
            """)
    int lockIfFree(@Param("tripId") Long tripId,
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

    /**
     * Nhả ghế LOCKED còn thuộc đơn: do đúng user của đơn giữ và lock không muộn hơn hạn giữ của đơn
     * (lock mới hơn = user đặt lại ghế đó ở đơn khác → không đụng). PYC-02 mục 1.
     */
    @Modifying
    @Query("""
            update TripSeatStatus s
               set s.status = :available, s.lockedUntil = null, s.lockedByUserId = null
             where s.tripId = :tripId and s.seatId in :seatIds
               and s.status = :locked and s.lockedByUserId = :userId and s.lockedUntil <= :bookingExpiresAt
            """)
    int releaseLockedOfBooking(@Param("tripId") Long tripId,
                               @Param("seatIds") Collection<Long> seatIds,
                               @Param("userId") Long userId,
                               @Param("bookingExpiresAt") Instant bookingExpiresAt,
                               @Param("locked") String locked,
                               @Param("available") String available);

    /** Nhả ghế CONFIRMED của đơn đã chốt (CONFIRMED / tiền mặt chờ thu). Chỉ gọi khi đơn thật sự giữ ghế CONFIRMED. */
    @Modifying
    @Query("""
            update TripSeatStatus s
               set s.status = :available, s.lockedUntil = null, s.lockedByUserId = null
             where s.tripId = :tripId and s.seatId in :seatIds and s.status = :confirmed
            """)
    int releaseConfirmedOfBooking(@Param("tripId") Long tripId,
                                  @Param("seatIds") Collection<Long> seatIds,
                                  @Param("confirmed") String confirmed,
                                  @Param("available") String available);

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
