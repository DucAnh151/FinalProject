package vn.pam.core.app.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.booking.service.BookingConfirmService;
import vn.pam.core.app.notification.model.OtpRecord;
import vn.pam.core.app.notification.service.OtpService;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.payment.model.*;
import vn.pam.core.app.payment.repo.PaymentRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.entity.TripSeatStatus;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.service.UserLookup;
import vn.pam.core.app.wallet.service.WalletService;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final String BOOKING_NOT_FOUND = "Không tìm thấy đơn đặt vé";
    private static final String BOOKING_EXPIRED = "Đơn đặt vé đã hết hạn";
    private static final String PASSENGERS_MISSING = "Vui lòng nhập thông tin hành khách trước khi thanh toán";
    private static final String OTP_MISMATCH = "OTP không khớp với giao dịch";
    private static final String SEATS_NOT_HELD = "Ghế đã hết thời gian giữ hoặc không còn thuộc đơn này";

    private final BookingRepo bookingRepo;
    private final PaymentRepo paymentRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final BookingConfirmService bookingConfirmService;
    private final WalletService walletService;
    private final OtpService otpService;
    private final UserLookup userLookup;
    private final PasswordEncoder passwordEncoder;

    /** D-5: bật/tắt 3 cổng giả lập (VNPAY/MOMO/CARD); production phải false. */
    @Value("${pam.payment.simulated-enabled:false}")
    private boolean simulatedEnabled;

    @Override
    @Transactional
    public PaymentInitiateSdo initiate(Long userId, PaymentInitiateSdi sdi) {
        if (sdi.bookingId() == null || isBlank(sdi.gateway())) {
            throw BusinessException.badRequest("Thiếu thông tin thanh toán");
        }
        String gateway = sdi.gateway().trim().toUpperCase();
        assertGatewayAllowed(gateway);
        Booking booking = bookingRepo.findByIdForUpdate(sdi.bookingId())
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền thanh toán đơn này");
        }
        // Gọi lại CASH khi đơn đã đăng ký tiền mặt → trả thành công (idempotent)
        if (booking.isCashPending() && AppStatus.Gateway.CASH.equals(gateway)) {
            return new PaymentInitiateSdo(true, null, AppStatus.Booking.PENDING, AppStatus.PaymentMethod.CASH,
                    "Đơn đã được đăng ký thanh toán tiền mặt.", null);
        }
        assertPayable(booking);

        if (AppStatus.Gateway.CASH.equals(gateway)) {
            return registerCash(booking);
        }
        return startOnlinePayment(booking, gateway, sdi.pin());
    }

    @Override
    @Transactional
    public BookingConfirmedSdo confirm(Long userId, PaymentConfirmSdi sdi) {
        if (sdi.paymentId() == null || isBlank(sdi.otp())) {
            throw BusinessException.badRequest("Thiếu thông tin xác nhận");
        }
        OtpRecord otp = otpService.verifyLatest(userId, AppStatus.OtpPurpose.PAYMENT, sdi.otp());
        if (otp.data().path("paymentId").asLong(-1) != sdi.paymentId()) {
            throw BusinessException.badRequest(OTP_MISMATCH);
        }

        Payment payment = paymentRepo.findByIdForUpdate(sdi.paymentId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy giao dịch thanh toán"));
        if (!AppStatus.Payment.PENDING.equals(payment.getStatus())) {
            throw BusinessException.badRequest("Giao dịch thanh toán không còn hợp lệ");
        }
        assertGatewayAllowed(payment.getGateway());
        if (otp.data().path("bookingId").asLong(-1) != payment.getBookingId()) {
            throw BusinessException.badRequest(OTP_MISMATCH);
        }

        Booking booking = bookingRepo.findByIdForUpdate(payment.getBookingId())
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền xác nhận thanh toán này");
        }
        if (!AppStatus.Booking.PENDING.equals(booking.getStatus())) {
            throw BusinessException.badRequest("Đơn đặt vé không còn chờ thanh toán");
        }
        assertPayable(booking);

        if (AppStatus.Gateway.WALLET.equals(payment.getGateway())) {
            walletService.debit(userId, payment.getAmount(), AppStatus.WalletTxn.PAYMENT,
                    "Thanh toán đơn đặt vé #" + booking.getId(), booking.getId());
        }
        payment.setStatus(AppStatus.Payment.SUCCESS);
        payment.setPaidAt(Instant.now());
        otpService.markUsed(otp);

        return bookingConfirmService.confirmAndIssueTickets(booking, booking.getPaymentMethod());
    }

    @Override
    @Transactional
    public void setPin(Long userId, String pin) {
        if (pin == null || !pin.matches(BusinessRule.PIN_PATTERN)) {
            throw BusinessException.badRequest("PIN phải là 6 chữ số");
        }
        User user = userLookup.require(userId);
        // BR-17: tài xế không dùng PIN thanh toán
        if (AppStatus.Role.DRIVER.equals(user.getRole())) {
            throw BusinessException.forbidden("Tài xế không sử dụng mật khẩu thanh toán");
        }
        user.setPaymentPin(passwordEncoder.encode(pin));
    }

    /**
     * Đơn còn chờ thanh toán, chưa hết hạn giữ ghế, khai đủ hành khách, chuyến còn bán (OPEN/CLOSED, chưa khởi hành)
     * và ghế vẫn đang được chính user giữ (PYC-02 mục 1, 2).
     */
    private void assertPayable(Booking booking) {
        if (!AppStatus.Booking.PENDING.equals(booking.getStatus())) {
            throw BusinessException.badRequest("Đơn đặt vé không hợp lệ");
        }
        Instant now = Instant.now();
        if (booking.getExpiresAt() == null || now.isAfter(booking.getExpiresAt())) {
            throw BusinessException.badRequest(BOOKING_EXPIRED);
        }
        List<BookingSeat> seats = booking.getBookingSeats();
        if (seats.isEmpty() || !seats.stream().allMatch(BookingSeat::hasPassenger)) {
            throw BusinessException.badRequest(PASSENGERS_MISSING);
        }
        Trip trip = booking.getTrip();
        boolean sellable = AppStatus.Trip.OPEN.equals(trip.getStatus()) || AppStatus.Trip.CLOSED.equals(trip.getStatus());
        if (!sellable || !trip.getDepartureTime().isAfter(now)) {
            throw BusinessException.badRequest("Chuyến xe không còn nhận thanh toán (đã khởi hành, đóng hoặc bị hủy)");
        }
        assertSeatsStillHeld(booking, seats);
    }

    /** Ghế của đơn phải còn LOCKED bởi đúng user — tránh thanh toán cho ghế đã bị người khác giữ lại. */
    private void assertSeatsStillHeld(Booking booking, List<BookingSeat> seats) {
        List<Long> seatIds = seats.stream().map(BookingSeat::getSeatId).toList();
        List<TripSeatStatus> statuses = tripSeatStatusRepo.findByTripIdAndSeatIdIn(booking.getTripId(), seatIds);
        boolean allHeld = statuses.size() == seatIds.size()
                && statuses.stream().allMatch(s -> AppStatus.Seat.LOCKED.equals(s.getStatus())
                && booking.getUserId().equals(s.getLockedByUserId()));
        if (!allHeld) {
            throw BusinessException.badRequest(SEATS_NOT_HELD);
        }
    }

    /** D-5: chỉ nhận cổng trong whitelist; cổng giả lập chỉ dùng khi bật cờ cấu hình. */
    private void assertGatewayAllowed(String gateway) {
        if (!AppStatus.Gateway.ALLOWED.contains(gateway)) {
            throw BusinessException.badRequest("Phương thức thanh toán không hợp lệ");
        }
        if (AppStatus.Gateway.SIMULATED.contains(gateway) && !simulatedEnabled) {
            throw BusinessException.badRequest("Cổng thanh toán " + gateway + " hiện chưa được hỗ trợ");
        }
    }

    /** BR-10 / BR-15: tiền mặt — giữ ghế luôn, đơn PENDING chờ tài xế được phân công xác nhận. */
    private PaymentInitiateSdo registerCash(Booking booking) {
        // D-9: khoá dòng user để hai đơn của cùng khách đăng ký tiền mặt song song không cùng qua được kiểm giới hạn
        userLookup.requireForUpdate(booking.getUserId());
        boolean otherCash = bookingRepo.existsByUserIdAndTripIdAndStatusAndPaymentMethodAndIdNot(
                booking.getUserId(), booking.getTripId(), AppStatus.Booking.PENDING,
                AppStatus.PaymentMethod.CASH, booking.getId());
        if (otherCash) {
            throw BusinessException.conflict("Bạn đã có một đơn thanh toán tiền mặt chờ thu cho chuyến này. "
                    + "Vui lòng thanh toán hoặc hủy đơn đó trước khi đặt thêm.");
        }
        Payment payment = newPayment(booking, AppStatus.Gateway.CASH);
        booking.setExpiresAt(null);
        booking.setPaymentMethod(AppStatus.PaymentMethod.CASH);
        tripSeatStatusRepo.setStatus(booking.getTripId(),
                booking.getBookingSeats().stream().map(BookingSeat::getSeatId).toList(),
                AppStatus.Seat.CONFIRMED);
        return new PaymentInitiateSdo(true, payment.getId(), AppStatus.Booking.PENDING, AppStatus.PaymentMethod.CASH,
                "Đã chọn thanh toán tiền mặt. Vui lòng thanh toán cho tài xế khi lên xe.", null);
    }

    /** Online/ví: kiểm tra PIN (BR-11) → tạo payment PENDING → sinh OTP (BR-12). */
    private PaymentInitiateSdo startOnlinePayment(Booking booking, String gateway, String pin) {
        if (isBlank(pin)) {
            throw BusinessException.badRequest("Thiếu mã PIN thanh toán");
        }
        User user = userLookup.require(booking.getUserId());
        if (AppStatus.Gateway.WALLET.equals(gateway) && user.balance() < booking.getTotalAmount()) {
            throw BusinessException.badRequest("Số dư ví không đủ. Vui lòng nạp thêm tiền.");
        }
        walletService.verifyPin(user, pin, "Mật khẩu thanh toán không đúng");

        // D-13: khởi tạo lại → các thanh toán PENDING cũ của đơn này thành FAILED (OTP cũ cũng hết giá trị)
        paymentRepo.updateStatusByBooking(booking.getId(), AppStatus.Payment.PENDING, AppStatus.Payment.FAILED);
        Payment payment = newPayment(booking, gateway);
        String otp = otpService.issue(user.getId(), AppStatus.OtpPurpose.PAYMENT,
                Map.of("paymentId", payment.getId(), "bookingId", booking.getId()));
        boolean expose = otpService.exposeInResponse();
        String message = expose ? "Mã OTP đã được gửi (môi trường dev: OTP = " + otp + ")" : "Mã OTP đã được gửi";
        return new PaymentInitiateSdo(true, payment.getId(), null, null, message, expose ? otp : null);
    }

    private Payment newPayment(Booking booking, String gateway) {
        Payment payment = new Payment();
        payment.setBookingId(booking.getId());
        payment.setGateway(gateway);
        payment.setAmount(booking.getTotalAmount());
        payment.setStatus(AppStatus.Payment.PENDING);
        return paymentRepo.save(payment);
    }
}
