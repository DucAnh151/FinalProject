package vn.pam.core.app.booking.model;

import java.time.Instant;

/** totalAmount: tổng tiền do backend tính (đã gồm giảm VIP — BR-08), frontend hiển thị đúng số này. */
public record CreateBookingSdo(boolean success, Long bookingId, String status, Instant expiresAt, long totalAmount) {
}
