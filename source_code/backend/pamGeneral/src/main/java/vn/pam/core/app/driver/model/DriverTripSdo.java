package vn.pam.core.app.driver.model;

import java.time.Instant;

public record DriverTripSdo(
        Long id,
        String origin,
        String destination,
        String operator,
        String vehicleType,
        Instant departureTime,
        Instant arrivalTime,
        String status,
        int passengerCount) {
}
