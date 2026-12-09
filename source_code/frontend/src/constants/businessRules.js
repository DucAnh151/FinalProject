// Hằng số nghiệp vụ phía UI — phải khớp BusinessRule.java ở backend
// Nguồn chuẩn: tai_lieu/00_dau_vao/BRD.md §5

/** BR-01: thời gian giữ ghế (giây) */
export const SEAT_LOCK_SECONDS = 5 * 60

/** BR-02: tối đa số ghế mỗi lần đặt */
export const MAX_SEATS_PER_BOOKING = 5

/** BR-04: tỉ lệ hoàn tiền khi hủy vé đã thanh toán */
export const REFUND_RATE = 0.9
