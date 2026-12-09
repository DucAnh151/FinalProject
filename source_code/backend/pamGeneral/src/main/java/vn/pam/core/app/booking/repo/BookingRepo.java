package vn.pam.core.app.booking.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.booking.entity.Booking;

@Repository
public interface BookingRepo extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"trip.route.originProvince", "trip.route.destinationProvince"})
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Khoá booking khi hủy/thanh toán — chặn hoàn tiền hoặc trừ tiền 2 lần. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"trip"})
    Optional<Booking> findWithTripById(Long id);

    List<Booking> findByStatusAndExpiresAtBefore(String status, Instant time);

    List<Booking> findByTripIdInAndStatusIn(Collection<Long> tripIds, Collection<String> statuses);

    @EntityGraph(attributePaths = {"pickupStop", "dropoffStop"})
    List<Booking> findByTripIdAndStatusIn(Long tripId, Collection<String> statuses);

    @EntityGraph(attributePaths = {"user", "trip.operator", "trip.route.originProvince", "trip.route.destinationProvince"})
    List<Booking> findTop200ByOrderByCreatedAtDesc();

    long countByTripId(Long tripId);

    long countByUserIdAndStatusIn(Long userId, Collection<String> statuses);

    @Query("select b.status, count(b) from Booking b group by b.status")
    List<Object[]> countGroupByStatus();

    @Query("select b.id from Booking b where b.userId = :userId")
    List<Long> findIdsByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from Booking b where b.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
