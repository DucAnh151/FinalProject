package vn.pam.core.app.admin.model;

import java.time.Instant;

public record AdminPaymentSdo(Long id, Long bookingId, String gateway, int amount, String status, Instant paidAt) {
}
