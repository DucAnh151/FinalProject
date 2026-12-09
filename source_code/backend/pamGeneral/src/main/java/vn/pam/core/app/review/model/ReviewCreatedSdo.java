package vn.pam.core.app.review.model;

public record ReviewCreatedSdo(boolean success, Brief review) {

    public record Brief(Long id, Integer rating, String comment) {
    }
}
