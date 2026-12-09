package vn.pam.core.app.payment.model;

public record PaymentConfirmSdi(Long paymentId, Long userId, String otp) {
}
