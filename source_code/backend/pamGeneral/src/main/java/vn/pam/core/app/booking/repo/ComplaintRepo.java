package vn.pam.core.app.booking.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.booking.entity.Complaint;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ComplaintRepo extends JpaRepository<Complaint, Long> {

    /** Mỗi booking chỉ một khiếu nại PENDING (BR-20). */
    boolean existsByBookingIdAndStatus(Long bookingId, String status);

    /** Mã đơn (trong danh sách) đã có khiếu nại ở một trong các trạng thái — tính cờ canComplain, không N+1. */
    @Query("select distinct c.bookingId from Complaint c where c.bookingId in :bookingIds and c.status in :statuses")
    List<Long> findBookingIdsByStatuses(@Param("bookingIds") Collection<Long> bookingIds,
                                        @Param("statuses") Collection<String> statuses);

    /** Ảnh đính kèm của các khiếu nại theo đơn — lấy trước khi xoá để dọn file trong UPLOAD_DIR. */
    @Query("select c.imageUrl from Complaint c where c.bookingId in :bookingIds and c.imageUrl is not null")
    List<String> findImageUrlsByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);

    /** Xoá khiếu nại theo đơn — dùng khi admin xoá user (khoá ngoại complaints → bookings). */
    @Modifying
    @Query("delete from Complaint c where c.bookingId in :bookingIds")
    int deleteByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);

    /** Khoá dòng khiếu nại khi xử lý — chặn hai admin duyệt/từ chối cùng lúc. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Complaint c where c.id = :id")
    Optional<Complaint> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"booking.trip.route.originProvince", "booking.trip.route.destinationProvince"})
    List<Complaint> findTop50ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "booking.trip.route.originProvince", "booking.trip.route.destinationProvince"})
    Optional<Complaint> findWithDetailById(Long id);

    /** Admin: phân trang + tìm theo mã khiếu nại / mã đơn / khách / SĐT + lọc trạng thái ('' = bỏ qua). */
    @EntityGraph(attributePaths = {"user", "booking.trip.route.originProvince", "booking.trip.route.destinationProvince"})
    @Query(value = """
            select c from Complaint c
            where (:status = '' or c.status = :status)
              and (:q = '' or cast(c.id as string) like :q escape '!'
                   or cast(c.bookingId as string) like :q escape '!'
                   or lower(c.user.fullName) like :q escape '!'
                   or lower(c.user.phoneNumber) like :q escape '!')
            order by c.createdAt desc, c.id desc
            """,
            countQuery = """
            select count(c) from Complaint c
            where (:status = '' or c.status = :status)
              and (:q = '' or cast(c.id as string) like :q escape '!'
                   or cast(c.bookingId as string) like :q escape '!'
                   or lower(c.user.fullName) like :q escape '!'
                   or lower(c.user.phoneNumber) like :q escape '!')
            """)
    Page<Complaint> searchForAdmin(@Param("status") String status, @Param("q") String q, Pageable pageable);
}
