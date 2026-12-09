package vn.pam.core.app.admin.model;

import java.time.Instant;

public record AdminBookingSdo(
        Long id,
        String userName,
        String origin,
        String destination,
        Integer operatorId,
        String operatorName,
        int totalAmount,
        String status,
        Instant createdAt) {
}
