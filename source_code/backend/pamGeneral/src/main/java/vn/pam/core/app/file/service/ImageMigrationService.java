package vn.pam.core.app.file.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chuyển ảnh base64 cũ trong cột ảnh thành file (PYC-01 §3.9). Mỗi dòng 1 transaction riêng
 * (gọi qua bean này từ {@link ImageMigrator}) → lỗi một dòng không ảnh hưởng dòng khác.
 */
@Service
@RequiredArgsConstructor
public class ImageMigrationService {

    /** Bảng/cột cố định (không nhận từ người dùng) nên ghép vào SQL native an toàn. */
    public record Target(String table, String column) {
    }

    public static final List<Target> TARGETS = List.of(
            new Target("users", "avatar_url"),
            new Target("operators", "logo_url"),
            new Target("operators", "banner_url"),
            new Target("banners", "image_url"),
            new Target("popular_routes", "image_url"),
            new Target("complaints", "image_url"));

    private static final String DATA_PREFIX = "data:image/";
    private static final Pattern DATA_URL = Pattern.compile("^data:image/(?:png|jpeg|webp);base64,(.+)$", Pattern.DOTALL);

    private final FileStorageService fileStorageService;

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public List<Long> findPendingIds(Target t) {
        List<?> rows = em.createNativeQuery("SELECT id FROM " + t.table() + " WHERE " + t.column() + " LIKE :p")
                .setParameter("p", DATA_PREFIX + "%")
                .getResultList();
        return rows.stream().map(r -> ((Number) r).longValue()).toList();
    }

    /** Trả true nếu đã chuyển; false nếu dòng không còn là data URL (idempotent). Ném lỗi nếu base64/kiểu ảnh sai. */
    @Transactional
    public boolean migrateRow(Target t, Long id) {
        Object current = em.createNativeQuery("SELECT " + t.column() + " FROM " + t.table() + " WHERE id = :id")
                .setParameter("id", id)
                .getResultStream().findFirst().orElse(null);
        if (!(current instanceof String value) || !value.startsWith(DATA_PREFIX)) {
            return false;
        }
        Matcher m = DATA_URL.matcher(value.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("kiểu ảnh không hỗ trợ");
        }
        String url = fileStorageService.storeImageBytes(Base64.getMimeDecoder().decode(m.group(1)));
        em.createNativeQuery("UPDATE " + t.table() + " SET " + t.column() + " = :url WHERE id = :id AND " + t.column() + " LIKE :p")
                .setParameter("url", url)
                .setParameter("id", id)
                .setParameter("p", DATA_PREFIX + "%")
                .executeUpdate();
        return true;
    }
}
