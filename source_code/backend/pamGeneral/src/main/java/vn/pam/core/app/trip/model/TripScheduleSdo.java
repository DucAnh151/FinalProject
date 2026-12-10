package vn.pam.core.app.trip.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public record TripScheduleSdo(
        Long id,
        Integer routeId,
        String route,
        Integer vehicleId,
        String vehicle,
        Integer operatorId,
        String operator,
        String departureTime,
        List<Integer> daysOfWeek,
        Integer priceOverride,
        Long assignedDriverId,
        @JsonProperty("isActive") Boolean isActive,
        String validFrom,
        String validTo,
        Instant createdAt) {
}
