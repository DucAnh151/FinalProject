package vn.pam.core.app.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.model.PageSdo;
import vn.pam.common.util.PageUtil;
import vn.pam.core.app.notification.entity.Notification;
import vn.pam.core.app.notification.mapper.NotificationMapper;
import vn.pam.core.app.notification.model.NotificationSdo;
import vn.pam.core.app.notification.model.NotificationSendSdi;
import vn.pam.core.app.notification.model.NotificationSentSdo;
import vn.pam.core.app.notification.repo.NotificationRepo;
import vn.pam.core.app.user.repo.UserRepo;

import java.util.List;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final List<String> CUSTOMERS = List.of(AppStatus.Role.CUSTOMER);
    private static final List<String> DRIVERS = List.of(AppStatus.Role.DRIVER);
    private static final List<String> EVERYONE = List.of(AppStatus.Role.CUSTOMER, AppStatus.Role.DRIVER);

    private final NotificationRepo notificationRepo;
    private final UserRepo userRepo;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public NotificationSentSdo send(Long adminId, NotificationSendSdi sdi) {
        String title = validateText(sdi.title(), "Tiêu đề", BusinessRule.NOTIFICATION_TITLE_MAX);
        String content = validateText(sdi.content(), "Nội dung", BusinessRule.NOTIFICATION_CONTENT_MAX);
        String target = sdi.target() == null ? "" : sdi.target();
        String type = AppStatus.NotificationType.ADMIN_MESSAGE;

        long sent = switch (target) {
            case AppStatus.NotificationTarget.ALL_CUSTOMERS -> notificationRepo.broadcast(CUSTOMERS, type, title, content, adminId);
            case AppStatus.NotificationTarget.ALL_DRIVERS -> notificationRepo.broadcast(DRIVERS, type, title, content, adminId);
            case AppStatus.NotificationTarget.ALL -> notificationRepo.broadcast(EVERYONE, type, title, content, adminId);
            case AppStatus.NotificationTarget.USER -> sendToOne(adminId, sdi.userId(), title, content);
            default -> throw BusinessException.badRequest("Đối tượng nhận không hợp lệ");
        };
        return new NotificationSentSdo(true, sent);
    }

    @Override
    @Transactional
    public void notifyUser(Long userId, String type, String title, String content) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        notificationRepo.save(n);
    }

    @Override
    @Transactional(readOnly = true)
    public PageSdo<NotificationSdo> list(Long userId, Integer page, Integer size) {
        int p = PageUtil.page(page);
        int s = PageUtil.size(size);
        Page<Notification> result = notificationRepo.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageUtil.of(p, s));
        return PageSdo.of(result, result.map(notificationMapper::toSdo).getContent(), p, s);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepo.countByUserIdAndIsReadFalse(userId);
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        if (!notificationRepo.existsByIdAndUserId(notificationId, userId)) {
            throw BusinessException.notFound("Không tìm thấy thông báo");
        }
        notificationRepo.markRead(notificationId, userId);
    }

    @Override
    @Transactional
    public void markAllRead(Long userId) {
        notificationRepo.markAllRead(userId);
    }

    private long sendToOne(Long adminId, Long userId, String title, String content) {
        if (userId == null || !userRepo.existsById(userId)) {
            throw BusinessException.notFound("Không tìm thấy tài khoản nhận thông báo");
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(AppStatus.NotificationType.ADMIN_MESSAGE);
        n.setTitle(title);
        n.setContent(content);
        n.setSenderId(adminId);
        notificationRepo.save(n);
        return 1;
    }

    private static String validateText(String value, String label, int maxLength) {
        if (isBlank(value)) {
            throw BusinessException.badRequest(label + " là bắt buộc");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw BusinessException.badRequest(label + " tối đa " + maxLength + " ký tự");
        }
        return trimmed;
    }
}
