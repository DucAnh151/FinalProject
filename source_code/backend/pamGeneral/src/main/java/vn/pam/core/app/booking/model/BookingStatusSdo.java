package vn.pam.core.app.booking.model;

public record BookingStatusSdo(boolean success, Long bookingId, String status) {
}
