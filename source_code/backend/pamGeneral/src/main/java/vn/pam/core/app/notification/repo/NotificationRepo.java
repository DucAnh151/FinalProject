package vn.pam.core.app.notification.repo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.notification.entity.Notification;

import java.util.Collection;

@Repository
public interface NotificationRepo extends JpaRepository<Notification, Long> {

    @Modifying
    @Query("delete from Notification n where n.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);

    Page<Notification> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    long countByUserIdAndIsReadFalse(Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("update Notification n set n.isRead = true where n.id = :id and n.userId = :userId and n.isRead = false")
    int markRead(@Param("id") Long id, @Param("userId") Long userId);

    @Modifying
    @Query("update Notification n set n.isRead = true where n.userId = :userId and n.isRead = false")
    int markAllRead(@Param("userId") Long userId);

    /** Gửi hàng loạt: mỗi tài khoản đang hoạt động thuộc các role một dòng (INSERT ... SELECT, không nạp user vào bộ nhớ). */
    @Modifying
    @Query(value = """
            insert into notifications (user_id, type, title, content, is_read, sender_id, created_at)
            select u.id, :type, :title, :content, 0, :senderId, UTC_TIMESTAMP(6)
            from users u where u.role in (:roles) and u.is_active = 1
            """, nativeQuery = true)
    int broadcast(@Param("roles") Collection<String> roles, @Param("type") String type,
                  @Param("title") String title, @Param("content") String content,
                  @Param("senderId") Long senderId);
}
