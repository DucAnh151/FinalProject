package vn.pam.core.app.payment.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Field null thì bỏ khỏi JSON (CASH không có otp, đơn CASH đã đăng ký không có paymentId). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentInitiateSdo(
        boolean success,
        Long paymentId,
        String status,
        String paymentMethod,
        String message,
        String otp) {
}
