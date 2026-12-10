package vn.pam.core.app.notification.model;

import com.fasterxml.jackson.databind.JsonNode;
import vn.pam.core.app.notification.entity.OtpCode;

/** OTP đã verify: bản ghi otp_codes + dữ liệu đi kèm (paymentId, amount...). */
public record OtpRecord(OtpCode code, JsonNode data) {
}
