package vn.pam.core.app.user.model;

public record ResetPasswordSdi(String identifier, String otp, String newPassword) {
}
