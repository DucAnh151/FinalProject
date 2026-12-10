package vn.pam.core.app.notification.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record NotificationSdo(
        Long id,
        String type,
        String title,
        String content,
        @JsonProperty("isRead") boolean isRead,
        Instant createdAt) {
}
