package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.notification.model.NotificationSendSdi;
import vn.pam.core.app.notification.model.NotificationSentSdo;
import vn.pam.core.app.notification.service.NotificationService;

@RestController
@RequestMapping("/api/admin/notifications")
@Tag(name = "Admin - Thông báo")
@RequiredArgsConstructor
public class AdminNotificationController {

    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    // POST /api/admin/notifications
    @PostMapping
    @Operation(summary = "Gửi thông báo tới tất cả khách / tất cả tài xế / tất cả / một tài khoản")
    public NotificationSentSdo send(@RequestBody NotificationSendSdi sdi) {
        return notificationService.send(currentUser.id(), sdi);
    }
}
