package vn.pam.core.app.review.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.review.entity.Review;

@Repository
public interface ReviewRepo extends JpaRepository<Review, Long> {

    boolean existsByBookingIdAndUserId(Long bookingId, Long userId);

    @EntityGraph(attributePaths = {"user", "trip.route.originProvince", "trip.route.destinationProvince"})
    List<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** Một dòng [avg(rating), count] của mọi đánh giá thuộc chuyến của nhà xe. */
    @Query("select avg(r.rating), count(r) from Review r where r.trip.operatorId = :operatorId")
    List<Object[]> aggregateByOperator(@Param("operatorId") Integer operatorId);

    /** Điểm trung bình toàn hệ thống; null nếu chưa có đánh giá. */
    @Query("select avg(r.rating) from Review r")
    Double averageAll();

    @Modifying
    @Query("delete from Review r where r.tripId = :tripId")
    int deleteByTripId(@Param("tripId") Long tripId);

    @Modifying
    @Query("delete from Review r where r.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
