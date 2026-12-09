package vn.pam.core.app.wallet.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/** otp chỉ có khi pam.otp.expose-in-response=true (dev). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OtpIssuedSdo(boolean success, Long paymentId, String message, String otp) {
}
