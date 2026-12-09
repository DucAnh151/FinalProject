package vn.pam.core.app.payment.model;

public record PaymentInitiateSdi(Long bookingId, Long userId, String gateway, String pin) {
}
