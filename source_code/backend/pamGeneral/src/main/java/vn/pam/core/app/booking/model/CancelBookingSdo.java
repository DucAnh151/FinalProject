package vn.pam.core.app.booking.model;

public record CancelBookingSdo(
        boolean success,
        Long bookingId,
        String status,
        String reason,
        long refundAmount,
        double refundRate) {
}
