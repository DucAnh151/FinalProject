// Hằng số nghiệp vụ phía UI — phải khớp BusinessRule.java ở backend
// Nguồn chuẩn: tai_lieu/00_dau_vao/BRD.md §5

/** BR-01: thời gian giữ ghế (giây) */
export const SEAT_LOCK_SECONDS = 5 * 60

/** BR-02: tối đa số ghế mỗi lần đặt */
export const MAX_SEATS_PER_BOOKING = 5

/** BR-04: tỉ lệ hoàn tiền khi hủy vé đã thanh toán */
export const REFUND_RATE = 0.9

/** BR-07: số vé CONFIRMED để lên VIP (PYC-01: 100 vé) */
export const VIP_TICKET_THRESHOLD = 100

/** BR-07: tổng nạp tích lũy để lên VIP (VNĐ) */
export const VIP_TOPUP_THRESHOLD = 10_000_000

/** BR-08: hệ số giá vé của khách VIP (giảm 20%) — chỉ để ước tính hiển thị, tiền thật do backend tính */
export const VIP_PRICE_FACTOR = 0.8

/** BR-20: độ dài tối đa lý do khiếu nại */
export const COMPLAINT_REASON_MAX = 1000

/** BR-20: dung lượng ảnh khiếu nại tối đa (2 MB) */
export const COMPLAINT_IMAGE_MAX_BYTES = 2 * 1024 * 1024
