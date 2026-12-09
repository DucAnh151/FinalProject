package vn.pam.core.app.admin.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** success chỉ có ở response PUT (giữ đúng shape { success, ...trip } của API cũ). */
public record AdminTripSdo(
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean success,
        Long id,
        String origin,
        String destination,
        String operator,
        String vehicleType,
        Instant departureTime,
        Instant arrivalTime,
        int price,
        String status,
        Long assignedDriverId,
        String assignedDriverName,
        Integer routeId,
        Integer vehicleId,
        Integer operatorId,
        Integer priceOverride) {

    public AdminTripSdo withSuccess() {
        return new AdminTripSdo(true, id, origin, destination, operator, vehicleType, departureTime, arrivalTime,
                price, status, assignedDriverId, assignedDriverName, routeId, vehicleId, operatorId, priceOverride);
    }
}
