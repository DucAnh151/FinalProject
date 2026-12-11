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
    /** BR-07: ngưỡng số vé CONFIRMED lên VIP (PYC-01: 10 → 100, bỏ điều kiện số chuyến). */
    public static final int VIP_TICKET_THRESHOLD = 100;
    /** BR-08: VIP trả 80% giá vé. */
    public static final BigDecimal VIP_PRICE_FACTOR = new BigDecimal("0.8");
    /** BR-11: PIN 6 chữ số. */
    public static final String PIN_PATTERN = "^\\d{6}$";
    /** BR-12: OTP hiệu lực 5 phút. */
    public static final int OTP_TTL_MINUTES = 5;
    /** BR-12: phải chờ 60 giây giữa hai lần xin OTP cùng mục đích. */
    public static final int OTP_RESEND_SECONDS = 60;
    /** BR-12: nhập sai 5 lần trên cùng một mã → huỷ mã. */
    public static final int OTP_MAX_ATTEMPTS = 5;
    /** BR-19: sai mật khẩu / PIN 5 lần liên tiếp → khoá tạm. */
    public static final int MAX_FAILED_ATTEMPTS = 5;
    /** BR-19: thời gian khoá tạm (tự mở, admin mở sớm được). */
    public static final int LOCK_MINUTES = 15;

    /** PYC-03 D-9 (BR-02): mỗi khách tối đa 1 đơn tiền mặt chờ thu trên 1 chuyến. */
    public static final int MAX_CASH_PENDING_PER_TRIP = 1;
    /** PYC-03 D-9: đơn tiền mặt chưa thu quá giờ khởi hành chừng này giờ thì job dọn tự huỷ + nhả ghế. */
    public static final int CASH_PENDING_STALE_HOURS = 24;
    /** PYC-03 D-12: "Vé của tôi" chỉ trả chừng này đơn gần nhất. */
    public static final int MY_BOOKINGS_LIMIT = 100;
    /** PYC-03 D-12: "Chuyến của tài xế" chỉ lấy chuyến khởi hành từ chừng này ngày trước. */
    public static final int DRIVER_TRIPS_LOOKBACK_DAYS = 30;
    /** PYC-03: chỉ soát vé của chuyến khởi hành trong khoảng ± chừng này giờ quanh thời điểm soát. */
    public static final int CHECKIN_WINDOW_HOURS = 12;

    /** BR-21: lịch chạy cố định sinh chuyến trước 60 ngày. */
    public static final int SCHEDULE_HORIZON_DAYS = 60;
    /** Độ dài tối đa tiêu đề / nội dung thông báo. */
    public static final int NOTIFICATION_TITLE_MAX = 200;
    public static final int NOTIFICATION_CONTENT_MAX = 2000;

    /** BR-20: độ dài tối đa lý do khiếu nại / ghi chú xử lý của admin. */
    public static final int COMPLAINT_REASON_MAX = 1000;
    public static final int COMPLAINT_ADMIN_NOTE_MAX = 1000;
    /** BR-20: ảnh khiếu nại tối đa 2 MB sau khi giải mã (PNG/JPEG/WebP). */
    public static final int COMPLAINT_IMAGE_MAX_BYTES = 2 * 1024 * 1024;
    /** PYC-01 §3.9: ảnh upload (avatar, khiếu nại...) tối đa 2 MB (PNG/JPEG/WebP). */
    public static final int IMAGE_UPLOAD_MAX_BYTES = 2 * 1024 * 1024;
    /** Độ dài tối đa nội dung một mục ở trang Quy định. */
    public static final int POLICY_CONTENT_MAX = 20000;

    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MIN_FULL_NAME_LENGTH = 2;
}
