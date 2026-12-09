package vn.pam.common.constant;

import java.math.BigDecimal;

/** Hằng số nghiệp vụ — nguồn chuẩn: tai_lieu/00_dau_vao/BRD.md §5. */
public final class BusinessRule {

    private BusinessRule() {
    }

    /** BR-01: giữ ghế 5 phút. */
    public static final int SEAT_LOCK_MINUTES = 5;
    /** BR-02: tối đa 5 ghế mỗi lần đặt. */
    public static final int MAX_SEATS_PER_BOOKING = 5;
    /** BR-04: hoàn 90% (phí hủy 10%). */
    public static final BigDecimal REFUND_RATE = new BigDecimal("0.9");
    /** BR-06: đóng bán trước giờ khởi hành 60 phút. */
    public static final int CLOSE_BEFORE_DEPARTURE_MINUTES = 60;
    /** BR-07: ngưỡng nạp tích lũy lên VIP. */
    public static final long VIP_TOPUP_THRESHOLD = 10_000_000L;
    /** BR-07: ngưỡng số vé / số chuyến lên VIP. */
    public static final int VIP_TICKET_THRESHOLD = 10;
    /** BR-08: VIP trả 80% giá vé. */
    public static final BigDecimal VIP_PRICE_FACTOR = new BigDecimal("0.8");
    /** BR-11: PIN 6 chữ số. */
    public static final String PIN_PATTERN = "^\\d{6}$";
    /** BR-12: OTP hiệu lực 5 phút. */
    public static final int OTP_TTL_MINUTES = 5;

    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MIN_FULL_NAME_LENGTH = 2;
}
