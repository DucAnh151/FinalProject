package vn.pam.common.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/** Chuẩn hoá tham số phân trang + tìm kiếm của các danh sách admin (PYC-01 §3.7). */
public final class PageUtil {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    /** Ký tự escape cho LIKE (dùng cùng {@code escape '!'} trong query). */
    private static final char ESCAPE = '!';

    private PageUtil() {
    }

    /** page từ 1 (null/&lt;1 → 1); size mặc định 20, tối đa 100. */
    public static int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    public static int size(Integer size) {
        if (size == null || size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    public static Pageable of(int page, int size) {
        return PageRequest.of(page - 1, size);
    }

    /** "" nếu không tìm; ngược lại "%từ khoá%" thường hoá, đã escape % _ (query dùng {@code escape '!'}). */
    public static String likePattern(String q) {
        if (q == null || q.isBlank()) {
            return "";
        }
        String s = q.trim().toLowerCase();
        StringBuilder sb = new StringBuilder("%");
        for (char c : s.toCharArray()) {
            if (c == '%' || c == '_' || c == ESCAPE) {
                sb.append(ESCAPE);
            }
            sb.append(c);
        }
        return sb.append('%').toString();
    }

    /** null → "" để query dùng {@code (:p = '' or ...)} thay vì {@code :p is null}. */
    public static String orEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
