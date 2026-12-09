package vn.pam.core.app.landing.model;

public record BannerSdo(
        Integer id,
        String title,
        String imageUrl,
        String linkUrl,
        Integer operatorId,
        String operator) {
}
