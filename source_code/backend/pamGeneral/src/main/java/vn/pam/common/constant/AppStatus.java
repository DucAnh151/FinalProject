package vn.pam.common.constant;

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

    public static final class Notification {
        public static final String OTP_PAYMENT = "OTP_PAYMENT";
        public static final String OTP_TOPUP = "OTP_TOPUP";

        private Notification() {
        }
    }
}
