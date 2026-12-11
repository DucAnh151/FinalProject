package vn.pam.common.constant;

import java.util.Set;

/** Giá trị trạng thái lưu trong DB (cột VARCHAR có CHECK constraint). */
public final class AppStatus {

    private AppStatus() {
    }

    public static final class Role {
        public static final String CUSTOMER = "CUSTOMER";
        public static final String DRIVER = "DRIVER";
        public static final String ADMIN = "ADMIN";

        private Role() {
        }
    }

    public static final class Loyalty {
        public static final String STANDARD = "STANDARD";
        public static final String VIP = "VIP_CUSTOMER";

        private Loyalty() {
        }
    }

    public static final class Trip {
        public static final String OPEN = "OPEN";
        public static final String CLOSED = "CLOSED";
        public static final String COMPLETED = "COMPLETED";
        /** Chuyến bị nhà xe hủy/hoãn (admin đặt tay khi sửa chuyến) — căn cứ khiếu nại TRIP_CANCELLED_BY_OPERATOR. */
        public static final String CANCELLED = "CANCELLED";

        private Trip() {
        }
    }

    public static final class Seat {
        public static final String AVAILABLE = "AVAILABLE";
        public static final String LOCKED = "LOCKED";
        public static final String CONFIRMED = "CONFIRMED";

        private Seat() {
        }
    }

    public static final class Booking {
        public static final String PENDING = "PENDING";
        public static final String CONFIRMED = "CONFIRMED";
        public static final String CANCELLED = "CANCELLED";
        public static final String COMPLETED = "COMPLETED";

        private Booking() {
        }
    }

    public static final class PaymentMethod {
        public static final String ONLINE = "ONLINE";
        public static final String CASH = "CASH";

        private PaymentMethod() {
        }
    }

    public static final class Payment {
        public static final String PENDING = "PENDING";
        public static final String SUCCESS = "SUCCESS";
        public static final String FAILED = "FAILED";

        private Payment() {
        }
    }

    public static final class Gateway {
        public static final String CASH = "CASH";
        public static final String WALLET = "WALLET";
        /** Ba cổng giả lập (PYC-02 D-5): không thu tiền thật, bật/tắt bằng {@code pam.payment.simulated-enabled}. */
        public static final String VNPAY = "VNPAY";
        public static final String MOMO = "MOMO";
        public static final String CARD = "CARD";

        /** Cổng giả lập — chỉ cho dùng khi cờ cấu hình bật. */
        public static final Set<String> SIMULATED = Set.of(VNPAY, MOMO, CARD);
        /** Whitelist cổng hợp lệ (D-5); giá trị khác → 400. */
        public static final Set<String> ALLOWED = Set.of(CASH, WALLET, VNPAY, MOMO, CARD);

        private Gateway() {
        }
    }

    public static final class Ticket {
        public static final String ISSUED = "ISSUED";
        public static final String USED = "USED";
        public static final String CANCELLED = "CANCELLED";

        private Ticket() {
        }
    }

    public static final class WalletTxn {
        public static final String TOPUP = "TOPUP";
        public static final String PAYMENT = "PAYMENT";
        public static final String REFUND = "REFUND";

        private WalletTxn() {
        }
    }

    /** Loại thông báo (bảng notifications). */
    public static final class NotificationType {
        public static final String ADMIN_MESSAGE = "ADMIN_MESSAGE";
        public static final String BOOKING_CONFIRMED = "BOOKING_CONFIRMED";
        public static final String BOOKING_CANCELLED = "BOOKING_CANCELLED";
        public static final String REFUND = "REFUND";
        public static final String COMPLAINT = "COMPLAINT";

        private NotificationType() {
        }
    }

    /** Đối tượng nhận khi admin gửi thông báo. */
    public static final class NotificationTarget {
        public static final String ALL_CUSTOMERS = "ALL_CUSTOMERS";
        public static final String ALL_DRIVERS = "ALL_DRIVERS";
        public static final String ALL = "ALL";
        public static final String USER = "USER";

        private NotificationTarget() {
        }
    }

    /** Mục đích của OTP (bảng otp_codes). */
    public static final class OtpPurpose {
        public static final String PAYMENT = "PAYMENT";
        public static final String TOPUP = "TOPUP";
        public static final String RESET_PASSWORD = "RESET_PASSWORD";

        private OtpPurpose() {
        }
    }

    /** Trạng thái khiếu nại (BR-20). */
    public static final class Complaint {
        public static final String PENDING = "PENDING";
        public static final String APPROVED = "APPROVED";
        public static final String REJECTED = "REJECTED";

        private Complaint() {
        }
    }

    /** Loại khiếu nại được chấp nhận (BR-20, quyết định D-4). */
    public static final class ComplaintType {
        /** Khách đã trả tiền nhưng vé vẫn PENDING. */
        public static final String PAID_BUT_PENDING = "PAID_BUT_PENDING";
        /** Chuyến bị nhà xe hủy/hoãn. */
        public static final String TRIP_CANCELLED_BY_OPERATOR = "TRIP_CANCELLED_BY_OPERATOR";
        /** Hủy vé CONFIRMED vì lý do bất khả kháng. */
        public static final String FORCE_MAJEURE = "FORCE_MAJEURE";

        private ComplaintType() {
        }
    }

    /** Trạng thái bảng refunds. */
    public static final class RefundStatus {
        public static final String COMPLETED = "COMPLETED";

        private RefundStatus() {
        }
    }
}
