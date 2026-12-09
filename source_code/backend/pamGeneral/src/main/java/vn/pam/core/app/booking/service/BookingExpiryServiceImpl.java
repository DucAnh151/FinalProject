package vn.pam.core.app.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingExpiryServiceImpl implements BookingExpiryService {

    private final BookingRepo bookingRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final BookingReleaser bookingReleaser;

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
}
