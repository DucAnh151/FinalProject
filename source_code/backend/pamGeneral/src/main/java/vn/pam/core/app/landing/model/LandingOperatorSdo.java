package vn.pam.core.app.landing.model;

public record LandingOperatorSdo(
        Integer id,
        String name,
        String hotline,
        String logoUrl,
        String bannerUrl,
        String description,
        Double rating) {
}
