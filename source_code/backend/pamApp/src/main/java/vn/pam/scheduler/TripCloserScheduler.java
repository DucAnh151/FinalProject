package vn.pam.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.pam.core.app.trip.service.TripService;

/** BR-06: mỗi 5 phút đóng bán (OPEN → CLOSED) các chuyến khởi hành trong 60 phút tới. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TripCloserScheduler {

    private static final long INTERVAL_MS = 5 * 60_000L;

    private final TripService tripService;

    @Scheduled(fixedDelay = INTERVAL_MS, initialDelay = 0)
    public void run() {
        try {
            int closed = tripService.closeUpcomingTrips();
            if (closed > 0) {
                log.info("[TripCloser] Đóng {} chuyến sắp khởi hành", closed);
            }
        } catch (RuntimeException e) {
            log.error("[TripCloser] Lỗi: {}", e.getMessage());
        }
    }
}
