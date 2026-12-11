package vn.pam.core.app.booking.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    /** D-9: khách đã có đơn tiền mặt chờ thu khác trên cùng chuyến chưa. */
    boolean existsByUserIdAndTripIdAndStatusAndPaymentMethodAndIdNot(Long userId, Long tripId, String status,
                                                                    String paymentMethod, Long id);

    /** D-9: id đơn tiền mặt chờ thu của 1 chuyến (hook khi chuyến COMPLETED/CANCELLED). */
    @Query("select b.id from Booking b where b.tripId = :tripId and b.status = :status and b.paymentMethod = :method")
    List<Long> findIdsByTripAndStatusAndMethod(@Param("tripId") Long tripId,
                                               @Param("status") String status,
                                               @Param("method") String method);

    /** D-9: id đơn tiền mặt chờ thu của các chuyến đã khởi hành trước mốc cutoff (job dọn dự phòng). */
    @Query("select b.id from Booking b where b.status = :status and b.paymentMethod = :method "
            + "and b.trip.departureTime < :cutoff")
    List<Long> findIdsByStatusAndMethodDepartedBefore(@Param("status") String status,
                                                      @Param("method") String method,
                                                      @Param("cutoff") Instant cutoff);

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

    /** Admin: phân trang + tìm theo mã đơn / khách / tuyến / nhà xe + lọc trạng thái ('' = bỏ qua). */
    @EntityGraph(attributePaths = {"user", "trip.operator", "trip.route.originProvince", "trip.route.destinationProvince"})
    @Query(value = """
            select b from Booking b
            where (:status = '' or b.status = :status)
              and (:q = '' or cast(b.id as string) like :q escape '!'
                   or lower(b.user.fullName) like :q escape '!'
                   or lower(b.trip.operator.name) like :q escape '!'
                   or lower(b.trip.route.originProvince.name) like :q escape '!'
                   or lower(b.trip.route.destinationProvince.name) like :q escape '!')
            order by b.createdAt desc, b.id desc
            """,
            countQuery = """
            select count(b) from Booking b
            where (:status = '' or b.status = :status)
              and (:q = '' or cast(b.id as string) like :q escape '!'
                   or lower(b.user.fullName) like :q escape '!'
                   or lower(b.trip.operator.name) like :q escape '!'
                   or lower(b.trip.route.originProvince.name) like :q escape '!'
                   or lower(b.trip.route.destinationProvince.name) like :q escape '!')
            """)
    Page<Booking> searchForAdmin(@Param("status") String status, @Param("q") String q, Pageable pageable);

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
