package vn.pam.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.pam.core.app.trip.service.TripScheduleService;

/** BR-21: sinh chuyến từ lịch chạy cố định (trước 60 ngày) khi khởi động và 00:05 hằng ngày giờ VN. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TripGeneratorScheduler {

    private final TripScheduleService tripScheduleService;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        run();
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Ho_Chi_Minh")
    public void daily() {
        run();
    }

    private void run() {
        try {
            int created = tripScheduleService.generateAllActive();
            if (created > 0) {
                log.info("[TripGenerator] Sinh {} chuyến từ lịch chạy", created);
            }
        } catch (RuntimeException e) {
            log.error("[TripGenerator] Lỗi: {}", e.getMessage());
        }
    }
}
