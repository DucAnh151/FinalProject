package vn.pam.config.security;

import vn.pam.common.constant.AppStatus;

/** Principal sau khi xác thực JWT. */
public record AuthUser(Long id, String role) {

    public boolean isAdmin() {
        return AppStatus.Role.ADMIN.equals(role);
    }

    public boolean isDriver() {
        return AppStatus.Role.DRIVER.equals(role);
    }
}
