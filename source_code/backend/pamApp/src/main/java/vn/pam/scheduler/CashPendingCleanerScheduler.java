package vn.pam.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.pam.core.app.booking.service.BookingExpiryService;

import java.time.Instant;
import java.util.List;

/**
 * PYC-03 D-9: mỗi 10 phút dọn đơn tiền mặt chưa thu của chuyến đã quá giờ khởi hành 24 giờ
 * (dự phòng cho trường hợp chuyến không được hoàn thành/hủy qua luồng thường).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CashPendingCleanerScheduler {

    private static final long INTERVAL_MS = 600_000L;

    private final BookingExpiryService bookingExpiryService;

    @Scheduled(fixedDelay = INTERVAL_MS, initialDelay = 60_000L)
    public void run() {
        try {
            List<Long> ids = bookingExpiryService.findStaleCashBookingIds(Instant.now());
            int cancelled = 0;
            for (Long id : ids) {
                // Mỗi đơn 1 transaction: 1 đơn lỗi không chặn các đơn còn lại
                try {
                    if (bookingExpiryService.cancelUncollectedCash(id)) {
                        cancelled++;
                    }
                } catch (RuntimeException e) {
                    log.error("[CashPendingCleaner] Lỗi hủy booking {}: {}", id, e.getMessage());
                }
            }
            if (cancelled > 0) {
                log.info("[CashPendingCleaner] Hủy {} đơn tiền mặt chưa thu", cancelled);
            }
        } catch (RuntimeException e) {
            log.error("[CashPendingCleaner] Lỗi: {}", e.getMessage());
        }
    }
}
