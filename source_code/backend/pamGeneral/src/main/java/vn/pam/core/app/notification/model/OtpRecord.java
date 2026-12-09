package vn.pam.core.app.notification.model;

import com.fasterxml.jackson.databind.JsonNode;
import vn.pam.core.app.notification.entity.Notification;

/** OTP đã verify: bản ghi notification + dữ liệu đi kèm (paymentId, amount...). */
public record OtpRecord(Notification notification, JsonNode data) {
}
