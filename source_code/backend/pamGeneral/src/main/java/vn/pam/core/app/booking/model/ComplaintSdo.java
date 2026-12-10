package vn.pam.core.app.booking.model;

import java.time.Instant;

/**
 * Khiếu nại trả cho khách (danh sách của tôi) và admin (danh sách + chi tiết).
 * {@code imageUrl} chỉ có ở chi tiết; danh sách chỉ báo {@code hasImage} để khỏi tải ảnh nặng.
 */
public record ComplaintSdo(
        Long id,
        Long bookingId,
        Long userId,
        String userName,
        String userPhone,
        String route,
        Instant departure,
        String type,
        String reason,
        boolean hasImage,
        String imageUrl,
        Integer claimedAmount,
        String status,
        Integer refundAmount,
        String adminNote,
        Instant createdAt,
        Instant handledAt) {
}
