package vn.pam.common.util;

import vn.pam.common.exception.BusinessException;

import java.util.regex.Pattern;

/**
 * Nhận dạng ảnh theo magic bytes (không tin Content-Type / đuôi file do client gửi) và kiểm đường dẫn ảnh
 * được phép lưu vào cột ảnh (đường dẫn upload hoặc ảnh tĩnh sẵn có của frontend).
 */
public final class ImageFileUtil {

    private static final Pattern UPLOAD_PATH =
            Pattern.compile("^/uploads/\\d{4}/\\d{2}/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(png|jpg|webp)$");
    private static final Pattern STATIC_PATH = Pattern.compile("^/images/[A-Za-z0-9_./-]+$");

    private ImageFileUtil() {
    }

    /** Trả về "png" / "jpg" / "webp" theo nội dung file; null nếu không phải 3 định dạng được phép. */
    public static String extensionOf(byte[] d) {
        if (d == null) {
            return null;
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "png";
        }
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "webp";
        }
        return null;
    }

    /**
     * True nếu là ảnh do {@code POST /api/files/images} sinh ({@code /uploads/yyyy/MM/uuid.ext}).
     * Chỉ những file này mới được phép xoá khỏi UPLOAD_DIR — ảnh tĩnh {@code /images/...} của frontend thì không.
     */
    public static boolean isUploadPath(String path) {
        return path != null && UPLOAD_PATH.matcher(path.trim()).matches();
    }

    /**
     * Chuẩn hoá đường dẫn ảnh client gửi: null/rỗng → null; chấp nhận {@code /uploads/yyyy/MM/uuid.ext}
     * (do POST /api/files/images sinh) và {@code /images/...} (ảnh tĩnh của frontend). Còn lại (URL ngoài,
     * {@code javascript:}, data URL, {@code ..}) → 400.
     */
    public static String validatePathOrNull(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String value = path.trim();
        boolean ok = UPLOAD_PATH.matcher(value).matches()
                || (STATIC_PATH.matcher(value).matches() && !value.contains(".."));
        if (!ok) {
            throw BusinessException.badRequest("Đường dẫn ảnh không hợp lệ");
        }
        return value;
    }
}
