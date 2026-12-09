package vn.pam.common.util;

public final class TextUtil {

    private TextUtil() {
    }

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /** "" hoặc toàn khoảng trắng → null (tương đương `value || null` bên JS cũ). */
    public static String trimToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
