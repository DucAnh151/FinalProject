package vn.pam.core.app.trip.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.trip.entity.Trip;

@Repository
public interface TripRepo extends JpaRepository<Trip, Long> {

    String FULL_GRAPH_ROUTE_ORIGIN = "route.originProvince";
    String FULL_GRAPH_ROUTE_DEST = "route.destinationProvince";

    @Query("""
            select t from Trip t
              join fetch t.route r
              join fetch r.originProvince
              join fetch r.destinationProvince
              join fetch t.operator
              join fetch t.vehicle v
              join fetch v.vehicleType
            where t.status = :status
              and t.departureTime >= :from and t.departureTime < :to
              and r.originProvinceId = :originId
              and r.destinationProvinceId = :destinationId
            order by t.departureTime asc
            """)
    List<Trip> search(@Param("status") String status,
                      @Param("from") Instant from,
                      @Param("to") Instant to,
                      @Param("originId") Integer originId,
                      @Param("destinationId") Integer destinationId);

    @EntityGraph(attributePaths = {FULL_GRAPH_ROUTE_ORIGIN, FULL_GRAPH_ROUTE_DEST, "operator", "vehicle.vehicleType", "assignedDriver"})
    Optional<Trip> findDetailById(Long id);

    /** Admin: phân trang + tìm theo mã chuyến / tuyến / nhà xe + lọc trạng thái ('' = bỏ qua). */
    @EntityGraph(attributePaths = {FULL_GRAPH_ROUTE_ORIGIN, FULL_GRAPH_ROUTE_DEST, "operator", "vehicle.vehicleType", "assignedDriver"})
    @Query(value = """
            select t from Trip t
            where (:status = '' or t.status = :status)
              and (:q = '' or cast(t.id as string) like :q escape '!'
                   or lower(t.operator.name) like :q escape '!'
                   or lower(t.route.originProvince.name) like :q escape '!'
                   or lower(t.route.destinationProvince.name) like :q escape '!')
            order by t.departureTime desc, t.id desc
            """,
            countQuery = """
            select count(t) from Trip t
            where (:status = '' or t.status = :status)
              and (:q = '' or cast(t.id as string) like :q escape '!'
                   or lower(t.operator.name) like :q escape '!'
                   or lower(t.route.originProvince.name) like :q escape '!'
                   or lower(t.route.destinationProvince.name) like :q escape '!')
            """)
    Page<Trip> searchForAdmin(@Param("status") String status, @Param("q") String q, Pageable pageable);

    /** BR-21: các giờ khởi hành đã sinh của một lịch chạy trong khoảng [from, to). */
    @Query("select t.departureTime from Trip t where t.scheduleId = :scheduleId and t.departureTime >= :from and t.departureTime < :to")
    List<Instant> findDepartureTimesBySchedule(@Param("scheduleId") Long scheduleId,
                                               @Param("from") Instant from,
                                               @Param("to") Instant to);

    /** Xoá lịch chạy: chuyến đã sinh giữ nguyên, chỉ bỏ liên kết. */
    @Modifying
    @Query("update Trip t set t.scheduleId = null where t.scheduleId = :scheduleId")
    int clearSchedule(@Param("scheduleId") Long scheduleId);

    @EntityGraph(attributePaths = {FULL_GRAPH_ROUTE_ORIGIN, FULL_GRAPH_ROUTE_DEST, "assignedDriver"})
    List<Trip> findTop30ByOperatorIdOrderByDepartureTimeDesc(Integer operatorId);

    @EntityGraph(attributePaths = {FULL_GRAPH_ROUTE_ORIGIN, FULL_GRAPH_ROUTE_DEST, "operator", "vehicle.vehicleType"})
    List<Trip> findByAssignedDriverIdOrderByDepartureTimeAsc(Long driverId);

    /** D-12: chuyến của tài xế khởi hành từ mốc `from` trở đi. */
    @EntityGraph(attributePaths = {FULL_GRAPH_ROUTE_ORIGIN, FULL_GRAPH_ROUTE_DEST, "operator", "vehicle.vehicleType"})
    List<Trip> findByAssignedDriverIdAndDepartureTimeGreaterThanEqualOrderByDepartureTimeAsc(Long driverId, Instant from);

    /** Đổi vai trò khỏi DRIVER: bỏ gán khỏi các chuyến chưa chạy (theo danh sách trạng thái). */
    @Modifying
    @Query("update Trip t set t.assignedDriverId = null where t.assignedDriverId = :driverId and t.status in :statuses")
    int clearDriverFromTrips(@Param("driverId") Long driverId, @Param("statuses") java.util.Collection<String> statuses);

    @EntityGraph(attributePaths = {"vehicle.vehicleType"})
    Optional<Trip> findWithVehicleById(Long id);

    @EntityGraph(attributePaths = {"route"})
    Optional<Trip> findWithRouteById(Long id);

    long countByVehicleId(Integer vehicleId);

    long countByOperatorId(Integer operatorId);

    @Query("select t.operatorId, count(t) from Trip t group by t.operatorId")
    List<Object[]> countGroupByOperator();

    /** BR-06: đóng bán các chuyến OPEN sắp khởi hành. */
    @Modifying
    @Query("update Trip t set t.status = :closed where t.status = :open and t.departureTime <= :cutoff")
    int closeTripsDepartingBefore(@Param("cutoff") Instant cutoff,
                                  @Param("open") String open,
                                  @Param("closed") String closed);
}
