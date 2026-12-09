package vn.pam.core.app.booking.model;

import java.util.List;

public record CreateBookingSdi(
        Long userId,
        Long tripId,
        Integer pickupStopId,
        Integer dropoffStopId,
        List<Long> selectedSeatIds) {
}
