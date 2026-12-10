package vn.pam.core.app.file.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Lúc khởi động: quét các cột ảnh còn là data URL base64 và chuyển thành file (PYC-01 §3.9).
 * Idempotent: chỉ xử lý dòng còn bắt đầu bằng {@code data:image/}; dòng lỗi được log rồi bỏ qua.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ImageMigrator {

    private final ImageMigrationService migrationService;

    @EventListener(ApplicationReadyEvent.class)
    public void migrate() {
        for (ImageMigrationService.Target target : ImageMigrationService.TARGETS) {
            migrateColumn(target);
        }
    }

    private void migrateColumn(ImageMigrationService.Target target) {
        List<Long> ids;
        try {
            ids = migrationService.findPendingIds(target);
        } catch (RuntimeException e) {
            log.error("[ImageMigrator] Không quét được {}.{}: {}", target.table(), target.column(), e.getMessage());
            return;
        }
        int done = 0;
        for (Long id : ids) {
            try {
                if (migrationService.migrateRow(target, id)) {
                    done++;
                }
            } catch (RuntimeException e) {
                log.warn("[ImageMigrator] Bỏ qua {}.{} id={}: {}", target.table(), target.column(), id, e.getMessage());
            }
        }
        if (!ids.isEmpty()) {
            log.info("[ImageMigrator] {}.{}: chuyển {}/{} ảnh", target.table(), target.column(), done, ids.size());
        }
    }
}
