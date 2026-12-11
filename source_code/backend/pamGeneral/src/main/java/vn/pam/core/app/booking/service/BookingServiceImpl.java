package vn.pam.core.app.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.MoneyUtil;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.booking.mapper.BookingMapper;
import vn.pam.core.app.booking.model.*;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.booking.repo.BookingSeatRepo;
import vn.pam.core.app.fleet.repo.SeatRepo;
import vn.pam.core.app.notification.service.NotificationService;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.payment.entity.Refund;
import vn.pam.core.app.payment.repo.RefundRepo;
import vn.pam.core.app.route.entity.RouteStop;
import vn.pam.core.app.route.repo.RouteStopRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.entity.TripSeatStatus;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.repo.UserRepo;
import vn.pam.core.app.user.service.LoyaltyService;
import vn.pam.core.app.user.service.UserLookup;
import vn.pam.core.app.wallet.service.WalletService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final String BOOKING_NOT_FOUND = "Không tìm thấy đơn đặt vé";
    private static final String SEAT_LOCKED = "Ghế đang được người khác giữ";

    private final BookingRepo bookingRepo;
    private final BookingSeatRepo bookingSeatRepo;
    private final TripRepo tripRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final SeatRepo seatRepo;
    private final RouteStopRepo routeStopRepo;
    private final UserRepo userRepo;
    private final UserLookup userLookup;
    private final WalletService walletService;
    private final BookingMapper bookingMapper;
    private final BookingReleaser bookingReleaser;
    private final RefundRepo refundRepo;
    private final LoyaltyService loyaltyService;
    private final ComplaintService complaintService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public CreateBookingSdo create(Long userId, CreateBookingSdi sdi) {
        List<Long> seatIds = validateCreate(sdi);

        User user = userRepo.findById(userId)
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> BusinessException.forbidden("Tài khoản không khả dụng"));
        // BR-13: ADMIN không được đặt vé
        if (AppStatus.Role.ADMIN.equals(user.getRole())) {
            throw BusinessException.forbidden("Admin không được đặt vé");
        }

        Trip trip = tripRepo.findWithRouteById(sdi.tripId())
                .filter(t -> AppStatus.Trip.OPEN.equals(t.getStatus()))
                .orElseThrow(() -> BusinessException.badRequest("Chuyến xe không khả dụng"));
        Instant now = Instant.now();
        // BR-06: không cho đặt chuyến khởi hành trong vòng 60 phút
        if (!trip.getDepartureTime().isAfter(now.plus(BusinessRule.CLOSE_BEFORE_DEPARTURE_MINUTES, ChronoUnit.MINUTES))) {
            throw BusinessException.badRequest("Chuyến xe đã đóng bán (còn dưới 60 phút trước giờ khởi hành)");
        }
        if (seatRepo.countByIdInAndVehicleId(seatIds, trip.getVehicleId()) != seatIds.size()) {
            throw BusinessException.badRequest("Ghế không thuộc chuyến xe này");
        }
        validateStops(trip.getRouteId(), sdi.pickupStopId(), sdi.dropoffStopId());

        Instant expiresAt = now.plus(BusinessRule.SEAT_LOCK_MINUTES, ChronoUnit.MINUTES);
        lockSeats(trip.getId(), seatIds, userId, now, expiresAt);

        Booking booking = new Booking();
        booking.setUserId(userId);
        booking.setTripId(trip.getId());
        booking.setPickupStopId(sdi.pickupStopId());
        booking.setDropoffStopId(sdi.dropoffStopId());
        booking.setTotalAmount(calcTotal(trip.effectivePrice(), seatIds.size(), user.isVip()));
        booking.setStatus(AppStatus.Booking.PENDING);
        booking.setExpiresAt(expiresAt);
        bookingRepo.save(booking);
        // Lưu ghế vào đơn ngay (tên/SĐT hành khách khai sau) để nhả ghế / kiểm tra thanh toán đúng theo đơn
        bookingSeatRepo.saveAll(seatIds.stream().map(seatId -> {
            BookingSeat bs = new BookingSeat();
            bs.setBookingId(booking.getId());
            bs.setSeatId(seatId);
            return bs;
        }).toList());

        return new CreateBookingSdo(true, booking.getId(), AppStatus.Booking.PENDING, expiresAt, booking.getTotalAmount());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyBookingSdo> myBookings(Long userId) {
        // D-12: chỉ 100 đơn gần nhất
        List<Booking> bookings = bookingRepo.findByUserIdOrderByCreatedAtDesc(userId,
                PageRequest.of(0, BusinessRule.MY_BOOKINGS_LIMIT));
        Set<Long> complainable = complaintService.complainableBookingIds(bookings);
        return bookings.stream()
                .map(b -> bookingMapper.toMyBooking(b, complainable.contains(b.getId())))
                .toList();
    }

    @Override
    @Transactional
    public void updatePassengers(Long bookingId, Long userId, PassengersSdi sdi) {
        if (sdi.passengers() == null || sdi.passengers().isEmpty()
                || sdi.passengers().stream().anyMatch(p -> p.seatId() == null || isBlank(p.name()) || isBlank(p.phone()))) {
            throw BusinessException.badRequest("Thiếu thông tin hành khách");
        }
        // BR-02: tối đa 5 ghế; mỗi ghế khai đúng một lần
        if (sdi.passengers().size() > BusinessRule.MAX_SEATS_PER_BOOKING) {
            throw BusinessException.badRequest("Tối đa 5 ghế mỗi lần đặt");
        }
        Set<Long> passengerSeatIds = new HashSet<>(sdi.passengers().stream().map(PassengerSdi::seatId).toList());
        if (passengerSeatIds.size() != sdi.passengers().size()) {
            throw BusinessException.badRequest("Ghế hành khách bị trùng");
        }
        Booking booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền với đơn này");
        }
        if (!AppStatus.Booking.PENDING.equals(booking.getStatus())) {
            throw BusinessException.badRequest("Đơn đặt vé không còn chờ thanh toán");
        }
        // Tập ghế khai báo phải đúng bằng tập ghế của đơn (không thiếu, không thừa, không mượn ghế đơn khác)
        Map<Long, BookingSeat> orderSeats = new HashMap<>();
        booking.getBookingSeats().forEach(bs -> orderSeats.put(bs.getSeatId(), bs));
        if (!orderSeats.keySet().equals(passengerSeatIds)) {
            throw BusinessException.badRequest("Danh sách hành khách phải đúng bằng các ghế của đơn đặt vé");
        }
        assertSeatsHeldBy(booking, List.copyOf(orderSeats.keySet()));

        if (sdi.pickupStopId() != null || sdi.dropoffStopId() != null) {
            Integer pickup = sdi.pickupStopId() != null ? sdi.pickupStopId() : booking.getPickupStopId();
            Integer dropoff = sdi.dropoffStopId() != null ? sdi.dropoffStopId() : booking.getDropoffStopId();
            Trip trip = tripRepo.findById(booking.getTripId()).orElseThrow();
            validateStops(trip.getRouteId(), pickup, dropoff);
            booking.setPickupStopId(pickup);
            booking.setDropoffStopId(dropoff);
        }

        // Cập nhật tại chỗ (không xoá/chèn lại) để giữ id booking_seats và unique (booking_id, seat_id)
        for (PassengerSdi p : sdi.passengers()) {
            BookingSeat bs = orderSeats.get(p.seatId());
            bs.setPassengerName(p.name().trim());
            bs.setPassengerPhone(p.phone().trim());
        }
    }

    @Override
    @Transactional
    public CancelBookingSdo cancel(Long bookingId, Long userId, String reason) {
        String finalReason = isBlank(reason) ? "USER_CANCELLED" : reason;
        Booking booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền hủy đơn này");
        }
        if (AppStatus.Booking.CANCELLED.equals(booking.getStatus())) {
            return new CancelBookingSdo(true, bookingId, AppStatus.Booking.CANCELLED, finalReason, 0, 0);
        }
        if (AppStatus.Booking.COMPLETED.equals(booking.getStatus())) {
            throw BusinessException.badRequest("Đơn đã hoàn thành, không thể hủy");
        }
        boolean confirmed = AppStatus.Booking.CONFIRMED.equals(booking.getStatus());
        if (confirmed && booking.getTickets().stream().anyMatch(t -> AppStatus.Ticket.USED.equals(t.getStatus()))) {
            throw BusinessException.badRequest("Vé đã sử dụng, không thể hủy");
        }
        assertCancellableTrip(booking.getTrip());

        long refundAmount = 0;
        double refundRate = 0;
        Optional<Payment> paid = booking.getPayments().stream()
                .filter(p -> AppStatus.Payment.SUCCESS.equals(p.getStatus()))
                .findFirst();
        // BR-04: hủy vé đã thanh toán → hoàn 90% vào ví, giữ 10% phí
        if (confirmed && paid.isPresent()) {
            refundRate = BusinessRule.REFUND_RATE.doubleValue();
            refundAmount = BigDecimal.valueOf(paid.get().getAmount())
                    .multiply(BusinessRule.REFUND_RATE)
                    .setScale(0, RoundingMode.FLOOR)
                    .longValue();
            walletService.credit(userId, refundAmount, AppStatus.WalletTxn.REFUND,
                    "Hoàn tiền 90% hủy vé #" + bookingId + " (" + paid.get().getGateway() + ")", bookingId);
            notificationService.notifyUser(userId, AppStatus.NotificationType.REFUND, "Hoàn tiền hủy vé",
                    "Đã hoàn " + MoneyUtil.format(refundAmount) + "đ vào ví do hủy vé #" + bookingId + " (giữ lại phí hủy 10%).");
            recordRefund(booking, paid.get(), refundAmount);
        }
        if (confirmed) {
            // D-8 (BR-07): vé đã được cộng khi xác nhận → trừ lại khi hủy
            loyaltyService.removeTickets(userLookup.requireForUpdate(userId), booking.getBookingSeats().size());
        }

        bookingReleaser.release(booking);
        return new CancelBookingSdo(true, bookingId, AppStatus.Booking.CANCELLED, finalReason, refundAmount, refundRate);
    }

    @Override
    @Transactional
    public BookingStatusSdo complete(Long bookingId, Long userId) {
        Booking booking = bookingRepo.findWithTripById(bookingId)
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền với đơn này");
        }
        if (!AppStatus.Booking.CONFIRMED.equals(booking.getStatus())) {
            throw BusinessException.badRequest("Chỉ đơn đã xác nhận mới có thể hoàn thành");
        }
        if (!AppStatus.Trip.COMPLETED.equals(booking.getTrip().getStatus())) {
            throw BusinessException.badRequest("Chuyến xe chưa hoàn thành");
        }
        booking.setStatus(AppStatus.Booking.COMPLETED);

        User user = userLookup.requireForUpdate(userId);
        // Số chuyến chỉ để thống kê, không còn là điều kiện VIP (BR-07, PYC-01)
        user.setTotalTrips(user.tripCount() + 1);
        return new BookingStatusSdo(true, bookingId, booking.getStatus());
    }

    /** D-7: khách chỉ tự hủy khi chuyến chưa khởi hành và chưa COMPLETED/CANCELLED; chuyến bị hủy đi luồng khiếu nại (BR-20). */
    private static void assertCancellableTrip(Trip trip) {
        if (AppStatus.Trip.CANCELLED.equals(trip.getStatus())) {
            throw BusinessException.badRequest("Chuyến xe đã bị hủy, vui lòng gửi khiếu nại để được hoàn tiền");
        }
        if (AppStatus.Trip.COMPLETED.equals(trip.getStatus()) || !trip.getDepartureTime().isAfter(Instant.now())) {
            throw BusinessException.badRequest("Chuyến xe đã khởi hành hoặc kết thúc, không thể hủy vé");
        }
    }

    /** Ghi refunds COMPLETED cho khoản hoàn 90% (BR-04) để báo cáo doanh thu trừ đúng. */
    private void recordRefund(Booking booking, Payment payment, long amount) {
        Refund refund = new Refund();
        refund.setBookingId(booking.getId());
        refund.setPaymentId(payment.getId());
        refund.setAmount((int) amount);
        refund.setRefundRate(BusinessRule.REFUND_RATE);
        refund.setStatus(AppStatus.RefundStatus.COMPLETED);
        refund.setProcessedAt(Instant.now());
        refundRepo.save(refund);
    }

    private static List<Long> validateCreate(CreateBookingSdi sdi) {
        if (sdi.tripId() == null || sdi.pickupStopId() == null || sdi.dropoffStopId() == null
                || sdi.selectedSeatIds() == null || sdi.selectedSeatIds().isEmpty()) {
            throw BusinessException.badRequest("Thiếu thông tin đặt vé");
        }
        // BR-02: tối đa 5 ghế mỗi lần đặt
        if (sdi.selectedSeatIds().size() > BusinessRule.MAX_SEATS_PER_BOOKING) {
            throw BusinessException.badRequest("Tối đa 5 ghế mỗi lần đặt");
        }
        List<Long> seatIds = sdi.selectedSeatIds().stream().filter(Objects::nonNull).distinct().toList();
        if (seatIds.size() != sdi.selectedSeatIds().size()) {
            throw BusinessException.badRequest("Danh sách ghế không hợp lệ");
        }
        return seatIds;
    }

    private void validateStops(Integer routeId, Integer pickupStopId, Integer dropoffStopId) {
        Set<Integer> stopIds = new HashSet<>();
        for (RouteStop s : routeStopRepo.findByRouteIdOrderByStopOrderAsc(routeId)) {
            stopIds.add(s.getId());
        }
        if (!stopIds.contains(pickupStopId) || !stopIds.contains(dropoffStopId)) {
            throw BusinessException.badRequest("Điểm đón/trả không thuộc tuyến của chuyến xe");
        }
    }

    /** BR-01 + BR-03: kiểm tra rồi giữ ghế nguyên tử; có ghế bị tranh thì rollback cả đơn. */
    private void lockSeats(Long tripId, List<Long> seatIds, Long userId, Instant now, Instant expiresAt) {
        for (TripSeatStatus ss : tripSeatStatusRepo.findByTripIdAndSeatIdIn(tripId, seatIds)) {
            if (AppStatus.Seat.CONFIRMED.equals(ss.getStatus())) {
                throw BusinessException.conflict("Ghế đã được đặt");
            }
            if (AppStatus.Seat.LOCKED.equals(ss.getStatus()) && ss.getLockedUntil() != null && ss.getLockedUntil().isAfter(now)) {
                throw BusinessException.conflict(SEAT_LOCKED);
            }
        }
        for (Long seatId : seatIds) {
            if (tripSeatStatusRepo.tryLockSeat(tripId, seatId, expiresAt, userId) == 0) {
                throw BusinessException.conflict(SEAT_LOCKED);
            }
        }
    }

    /** Ghế khai báo hành khách phải đúng là ghế user này đang giữ trên chuyến. */
    private void assertSeatsHeldBy(Booking booking, List<Long> seatIds) {
        List<TripSeatStatus> statuses = tripSeatStatusRepo.findByTripIdAndSeatIdIn(booking.getTripId(), seatIds);
        boolean allHeld = statuses.size() == new HashSet<>(seatIds).size()
                && statuses.stream().allMatch(s -> AppStatus.Seat.LOCKED.equals(s.getStatus())
                && booking.getUserId().equals(s.getLockedByUserId()));
        if (!allHeld) {
            throw BusinessException.badRequest("Ghế không thuộc đơn đặt vé này hoặc đã hết thời gian giữ");
        }
    }

    /** BR-08: VIP giảm 20%; làm tròn như Math.round bên JS. */
    private static int calcTotal(int pricePerSeat, int seatCount, boolean vip) {
        BigDecimal total = BigDecimal.valueOf((long) pricePerSeat * seatCount);
        if (vip) {
            total = total.multiply(BusinessRule.VIP_PRICE_FACTOR);
        }
        return total.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
}
