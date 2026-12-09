package vn.pam.core.app.landing.model;

public record PopularRouteSdo(
        Integer id,
        String imageUrl,
        String description,
        String origin,
        String destination,
        Integer originId,
        Integer destinationId,
        Integer basePrice,
        Integer routeId) {
}
