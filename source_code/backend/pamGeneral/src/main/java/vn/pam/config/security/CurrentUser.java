package vn.pam.config.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.pam.common.exception.BusinessException;

import java.util.Objects;
import java.util.Optional;

/**
 * Truy cập user đang đăng nhập. API cũ nhận userId/driverId từ client;
 * các hàm assert* bảo đảm id đó đúng là người gọi (chặn IDOR).
 */
@Component
public class CurrentUser {

    private static final String FORBIDDEN_MSG = "Bạn không có quyền truy cập dữ liệu của người khác";

    public AuthUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthUser user)) {
            throw BusinessException.unauthorized("Vui lòng đăng nhập");
        }
        return user;
    }

    public Long id() {
        return get().id();
    }

    /** Id người gọi nếu đã đăng nhập (endpoint công khai như đăng xuất). */
    public Optional<Long> optionalId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof AuthUser user ? Optional.of(user.id()) : Optional.empty();
    }

    /** userId client gửi phải trùng người đang đăng nhập. */
    public Long assertSelf(Long userId) {
        AuthUser me = get();
        if (userId != null && !Objects.equals(userId, me.id())) {
            throw BusinessException.forbidden(FORBIDDEN_MSG);
        }
        return me.id();
    }

    /** Như assertSelf nhưng ADMIN được xem dữ liệu của người khác. */
    public Long assertSelfOrAdmin(Long userId) {
        AuthUser me = get();
        if (me.isAdmin()) {
            return userId != null ? userId : me.id();
        }
        return assertSelf(userId);
    }
}
