package vn.pam.core.app.trip.model;

import java.time.Instant;

public record SeatSdo(
        Long seatId,
        String seatName,
        Integer floor,
        Integer row,
        Integer col,
        String status,
        Instant lockedUntil) {
}
