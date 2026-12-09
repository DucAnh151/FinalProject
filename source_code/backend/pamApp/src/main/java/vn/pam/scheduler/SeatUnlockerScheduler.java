package vn.pam.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.pam.core.app.booking.service.BookingExpiryService;

import java.time.Instant;
import java.util.List;

/** BR-01: mỗi 60 giây hủy đơn PENDING quá hạn giữ ghế và nhả ghế LOCKED đã hết hạn. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatUnlockerScheduler {

    private static final long INTERVAL_MS = 60_000L;

    private final BookingExpiryService bookingExpiryService;

    @Scheduled(fixedDelay = INTERVAL_MS, initialDelay = 0)
    public void run() {
        try {
            Instant now = Instant.now();
            List<Long> expiredIds = bookingExpiryService.findExpiredBookingIds(now);
            int cancelled = 0;
            for (Long id : expiredIds) {
                // Mỗi đơn 1 transaction: 1 đơn lỗi không chặn các đơn còn lại
                try {
                    if (bookingExpiryService.expireBooking(id, now)) {
                        cancelled++;
                    }
                } catch (RuntimeException e) {
                    log.error("[SeatUnlocker] Lỗi hủy booking {}: {}", id, e.getMessage());
                }
            }
            int released = bookingExpiryService.releaseOrphanLocks(now);
            if (cancelled > 0 || released > 0) {
                log.info("[SeatUnlocker] Hủy {} booking quá hạn, nhả {} ghế", cancelled, released);
            }
        } catch (RuntimeException e) {
            log.error("[SeatUnlocker] Lỗi: {}", e.getMessage());
        }
    }
}
