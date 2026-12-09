package vn.pam.core.app.driver.model;

public record ManifestItemSdo(
        Long bookingId,
        String bookingStatus,
        String passengerName,
        String passengerPhone,
        String seatName,
        Integer floor,
        String pickupStop,
        String dropoffStop,
        String qrCode,
        String ticketStatus,
        Long ticketId) {
}
