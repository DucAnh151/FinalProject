package vn.pam.core.app.notification.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.notification.entity.Notification;

@Repository
public interface NotificationRepo extends JpaRepository<Notification, Long> {

    Optional<Notification> findFirstByUserIdAndTypeAndIsReadFalseOrderByCreatedAtDesc(Long userId, String type);

    @Modifying
    @Query("delete from Notification n where n.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
