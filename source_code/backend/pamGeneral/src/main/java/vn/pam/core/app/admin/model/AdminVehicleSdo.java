package vn.pam.core.app.admin.model;

import com.fasterxml.jackson.annotation.JsonInclude;

public record AdminVehicleSdo(
        Integer id,
        String name,
        String licensePlate,
        String vehicleType,
        @JsonInclude(JsonInclude.Include.NON_NULL) Integer vehicleTypeId,
        Integer totalSeats,
        @JsonInclude(JsonInclude.Include.NON_NULL) Integer operatorId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String operatorName) {
}
