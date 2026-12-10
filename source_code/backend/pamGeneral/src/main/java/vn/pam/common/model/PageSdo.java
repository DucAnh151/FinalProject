package vn.pam.common.model;

import org.springframework.data.domain.Page;

import java.util.List;

/** Danh sách có phân trang: page đếm từ 1 (đúng như client gửi lên). */
public record PageSdo<T>(List<T> items, long total, int page, int size) {

    public static <T> PageSdo<T> of(Page<?> source, List<T> items, int page, int size) {
        return new PageSdo<>(items, source.getTotalElements(), page, size);
    }
}
