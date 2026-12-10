package vn.pam.core.app.booking.model;

/** Admin duyệt khiếu nại: số tiền hoàn (VNĐ) + ghi chú tuỳ chọn. */
public record ComplaintApproveSdi(Integer refundAmount, String adminNote) {
}
