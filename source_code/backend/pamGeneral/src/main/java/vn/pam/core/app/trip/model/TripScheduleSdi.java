package vn.pam.core.app.trip.model;

import java.util.List;

/** departureTime "HH:mm" (giờ VN); daysOfWeek 1..7 (1 = Thứ hai); validFrom/validTo "YYYY-MM-DD" hoặc null. */
public record TripScheduleSdi(
        Integer routeId,
        Integer vehicleId,
        Integer operatorId,
        String departureTime,
        List<Integer> daysOfWeek,
        Integer priceOverride,
        Long assignedDriverId,
        Boolean isActive,
        String validFrom,
        String validTo) {
}
