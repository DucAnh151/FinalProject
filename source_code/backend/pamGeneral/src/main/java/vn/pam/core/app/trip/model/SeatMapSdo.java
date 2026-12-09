package vn.pam.core.app.trip.model;

import java.util.List;
import java.util.Map;

public record SeatMapSdo(
        Long tripId,
        String vehicleType,
        Map<String, Object> layout,
        Integer totalSeats,
        List<SeatSdo> seats) {
}
