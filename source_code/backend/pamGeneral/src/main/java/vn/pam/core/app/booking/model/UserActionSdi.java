package vn.pam.core.app.booking.model;

/** Body chung cho hủy / hoàn thành đơn: { userId, reason? }. */
public record UserActionSdi(Long userId, String reason) {
}
