package vn.pam.core.app.booking.model;

/** Khách gửi khiếu nại. {@code imageUrl}: data URL ảnh (PNG/JPEG/WebP ≤ 2 MB); {@code claimedAmount}: chỉ với PAID_BUT_PENDING. */
public record ComplaintCreateSdi(Long bookingId, String type, String reason, String imageUrl, Integer claimedAmount) {
}
