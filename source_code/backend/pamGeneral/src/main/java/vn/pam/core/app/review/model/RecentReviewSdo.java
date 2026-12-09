package vn.pam.core.app.review.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record RecentReviewSdo(
        Long id,
        Integer rating,
        String comment,
        Instant createdAt,
        String userName,
        String avatarUrl,
        @JsonProperty("isVip") boolean isVip,
        String origin,
        String destination) {
}
