package vn.pam.core.app.review.model;

public record ReviewSdi(Long tripId, Long userId, Long bookingId, Integer rating, String comment) {
}
