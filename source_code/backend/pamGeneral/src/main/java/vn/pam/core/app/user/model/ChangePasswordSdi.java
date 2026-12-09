package vn.pam.core.app.user.model;

public record ChangePasswordSdi(Long userId, String currentPassword, String newPassword) {
}
