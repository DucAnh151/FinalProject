package vn.pam.core.app.trip.model;

import java.time.Instant;

public record TripSearchItemSdo(
        Long id,
        Instant departureTime,
        Instant arrivalTime,
        int price,
        String status,
        String origin,
        String destination,
        String operator,
        String vehicleType,
        Integer totalSeats) {
}
