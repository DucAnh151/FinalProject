package vn.pam.core.app.notification.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.notification.entity.Notification;
import vn.pam.core.app.notification.model.NotificationSdo;

@Component
public class NotificationMapper {

    public NotificationSdo toSdo(Notification n) {
        return new NotificationSdo(n.getId(), n.getType(), n.getTitle(), n.getContent(),
                Boolean.TRUE.equals(n.getIsRead()), n.getCreatedAt());
    }
}
