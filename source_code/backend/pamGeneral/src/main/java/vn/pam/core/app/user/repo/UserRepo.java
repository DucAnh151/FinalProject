package vn.pam.core.app.user.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.user.entity.User;

@Repository
public interface UserRepo extends JpaRepository<User, Long> {

    /** Đăng nhập bằng email hoặc số điện thoại. */
    @Query("select u from User u where u.email = :identifier or u.phoneNumber = :identifier")
    List<User> findByIdentifier(@Param("identifier") String identifier);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumberAndIdNot(String phoneNumber, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    /** Khoá dòng user khi cộng/trừ ví — chống 2 giao dịch đồng thời làm sai số dư (BR-09). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    /** Admin: phân trang + lọc role / trạng thái hoạt động ('' = bỏ qua) + tìm theo mã / tên / email / SĐT. */
    @Query(value = """
            select u from User u
            where (:role = '' or u.role = :role)
              and (:active = '' or (:active = 'ACTIVE' and u.isActive = true) or (:active = 'INACTIVE' and u.isActive = false))
              and (:q = '' or cast(u.id as string) like :q escape '!'
                   or lower(u.fullName) like :q escape '!'
                   or lower(u.email) like :q escape '!'
                   or lower(u.phoneNumber) like :q escape '!')
            order by u.id asc
            """,
            countQuery = """
            select count(u) from User u
            where (:role = '' or u.role = :role)
              and (:active = '' or (:active = 'ACTIVE' and u.isActive = true) or (:active = 'INACTIVE' and u.isActive = false))
              and (:q = '' or cast(u.id as string) like :q escape '!'
                   or lower(u.fullName) like :q escape '!'
                   or lower(u.email) like :q escape '!'
                   or lower(u.phoneNumber) like :q escape '!')
            """)
    Page<User> searchForAdmin(@Param("role") String role, @Param("active") String active,
                              @Param("q") String q, Pageable pageable);

    long countByRole(String role);

    @Modifying
    @Query("update User u set u.totalTrips = coalesce(u.totalTrips, 0) + 1 where u.id = :id")
    int incrementTotalTrips(@Param("id") Long id);
}
