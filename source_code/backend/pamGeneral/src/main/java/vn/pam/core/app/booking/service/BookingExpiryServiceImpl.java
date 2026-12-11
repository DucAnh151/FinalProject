package vn.pam.core.app.booking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.notification.service.NotificationService;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingExpiryServiceImpl implements BookingExpiryService {

    private final BookingRepo bookingRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final BookingReleaser bookingReleaser;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public List<Long> findExpiredBookingIds(Instant now) {
        return bookingRepo.findByStatusAndExpiresAtBefore(AppStatus.Booking.PENDING, now).stream()
                .map(Booking::getId)
                .toList();
    }

    @Override
    @Transactional
    public boolean expireBooking(Long bookingId, Instant now) {
        Booking booking = bookingRepo.findByIdForUpdate(bookingId).orElse(null);
        // Kiểm tra lại sau khi khoá: có thể vừa được thanh toán xong
        if (booking == null || !AppStatus.Booking.PENDING.equals(booking.getStatus())
                || booking.getExpiresAt() == null || !booking.getExpiresAt().isBefore(now)) {
            return false;
        }
        bookingReleaser.release(booking);
        return true;
    }

    @Override
    @Transactional
    public int releaseOrphanLocks(Instant now) {
        return tripSeatStatusRepo.releaseExpiredLocks(now, AppStatus.Seat.LOCKED, AppStatus.Seat.AVAILABLE);
    }

    @Override
    @Transactional
    public int cancelUncollectedCashByTrip(Long tripId) {
        int cancelled = 0;
        for (Long id : bookingRepo.findIdsByTripAndStatusAndMethod(tripId, AppStatus.Booking.PENDING,
                AppStatus.PaymentMethod.CASH)) {
            if (cancelUncollectedCash(id)) {
                cancelled++;
            }
        }
        return cancelled;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findStaleCashBookingIds(Instant now) {
        Instant cutoff = now.minus(BusinessRule.CASH_PENDING_STALE_HOURS, ChronoUnit.HOURS);
        return bookingRepo.findIdsByStatusAndMethodDepartedBefore(AppStatus.Booking.PENDING,
                AppStatus.PaymentMethod.CASH, cutoff);
    }

    @Override
    @Transactional
    public boolean cancelUncollectedCash(Long bookingId) {
        Booking booking = bookingRepo.findByIdForUpdate(bookingId).orElse(null);
        // Kiểm lại sau khi khoá: tài xế có thể vừa xác nhận thu tiền
        if (booking == null || !booking.isCashPending()) {
            return false;
        }
        bookingReleaser.release(booking);
        notificationService.notifyUser(booking.getUserId(), AppStatus.NotificationType.BOOKING_CANCELLED,
                "Đơn tiền mặt đã bị hủy",
                "Đơn #" + booking.getId() + " thanh toán tiền mặt chưa được thu khi chuyến kết thúc nên đã tự động hủy.");
        log.info("[CashPending] Tự hủy đơn tiền mặt chưa thu {}", booking.getId());
        return true;
    }
}
