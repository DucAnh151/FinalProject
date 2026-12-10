package vn.pam.core.app.notification.model;

/** target: ALL_CUSTOMERS | ALL_DRIVERS | ALL | USER (USER cần userId). */
public record NotificationSendSdi(String target, Long userId, String title, String content) {
}
