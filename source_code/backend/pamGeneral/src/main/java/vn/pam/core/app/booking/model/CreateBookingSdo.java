package vn.pam.core.app.booking.model;

import java.time.Instant;

public record CreateBookingSdo(boolean success, Long bookingId, String status, Instant expiresAt) {
}
