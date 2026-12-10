package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.PageSdo;
import vn.pam.common.model.SuccessSdo;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.notification.model.NotificationSdo;
import vn.pam.core.app.notification.model.UnreadCountSdo;
import vn.pam.core.app.notification.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notification", description = "Hộp thư thông báo của người dùng đang đăng nhập")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    // GET /api/notifications?page=&size=
    @GetMapping
    @Operation(summary = "Thông báo của tôi, mới nhất trước (page từ 1, size mặc định 20, tối đa 100)")
    public PageSdo<NotificationSdo> list(@RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer size) {
        return notificationService.list(currentUser.id(), page, size);
    }

    // GET /api/notifications/unread-count
    @GetMapping("/unread-count")
    @Operation(summary = "Số thông báo chưa đọc của tôi")
    public UnreadCountSdo unreadCount() {
        return new UnreadCountSdo(notificationService.unreadCount(currentUser.id()));
    }

    // PUT /api/notifications/read-all
    @PutMapping("/read-all")
    @Operation(summary = "Đánh dấu đã đọc tất cả thông báo của tôi")
    public SuccessSdo markAllRead() {
        notificationService.markAllRead(currentUser.id());
        return SuccessSdo.ok();
    }

    // PUT /api/notifications/{id}/read
    @PutMapping("/{id}/read")
    @Operation(summary = "Đánh dấu đã đọc một thông báo của tôi")
    public SuccessSdo markRead(@PathVariable Long id) {
        notificationService.markRead(currentUser.id(), id);
        return SuccessSdo.ok();
    }
}
