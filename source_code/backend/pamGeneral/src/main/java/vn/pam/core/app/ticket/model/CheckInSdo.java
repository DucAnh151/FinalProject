package vn.pam.core.app.ticket.model;

import java.time.Instant;

public record CheckInSdo(
        String passengerName,
        String passengerPhone,
        String seatName,
        String origin,
        String destination,
        Instant departureTime,
        String qrCode) {
}
