package vn.pam.core.app.user.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    List<User> findAllByOrderByIdAsc();

    List<User> findByRoleOrderByIdAsc(String role);

    long countByRole(String role);

    @Modifying
    @Query("update User u set u.totalTrips = coalesce(u.totalTrips, 0) + 1 where u.id = :id")
    int incrementTotalTrips(@Param("id") Long id);
}
