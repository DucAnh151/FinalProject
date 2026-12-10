package vn.pam.core.app.notification.service;

import vn.pam.common.model.PageSdo;
import vn.pam.core.app.notification.model.NotificationSdo;
import vn.pam.core.app.notification.model.NotificationSendSdi;
import vn.pam.core.app.notification.model.NotificationSentSdo;

/** Hộp thư thông báo (PYC-01 §3.4): admin gửi, hệ thống tự gửi, người dùng đọc thông báo của chính mình. */
public interface NotificationService {

    /** Admin gửi tới tất cả khách / tất cả tài xế / tất cả / một tài khoản. */
    NotificationSentSdo send(Long adminId, NotificationSendSdi sdi);

    /** Hệ thống tự gửi 1 thông báo; tham gia transaction của caller (không tự mở transaction mới). */
    void notifyUser(Long userId, String type, String title, String content);

    PageSdo<NotificationSdo> list(Long userId, Integer page, Integer size);

    long unreadCount(Long userId);

    /** Chỉ đánh dấu được thông báo của chính mình; không phải của mình → 404. */
    void markRead(Long userId, Long notificationId);

    void markAllRead(Long userId);
}
