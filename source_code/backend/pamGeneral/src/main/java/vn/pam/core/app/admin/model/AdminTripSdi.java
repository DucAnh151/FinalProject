package vn.pam.core.app.admin.model;

/** departureTime/arrivalTime: ISO-8601; không có offset thì hiểu là giờ VN. */
public record AdminTripSdi(
        Integer routeId,
        Integer vehicleId,
        Integer operatorId,
        String departureTime,
        String arrivalTime,
        Integer priceOverride) {
}
