package vn.pam.common.model;

import vn.pam.common.exception.BusinessException;

import java.util.Map;

/**
 * Body cho API cập nhật một phần (PUT). Phân biệt "không gửi field" với
 * "gửi null" — record/DTO thường không làm được việc này.
 */
public final class PatchBody {

    private final Map<String, Object> raw;

    public PatchBody(Map<String, Object> raw) {
        this.raw = raw != null ? raw : Map.of();
    }

    public boolean has(String key) {
        return raw.containsKey(key);
    }

    /** Có gửi và khác null/"" (tương đương `value && {...}` bên JS cũ). */
    public boolean hasValue(String key) {
        Object v = raw.get(key);
        return v != null && !(v instanceof String s && s.isBlank());
    }

    public String getString(String key) {
        Object v = raw.get(key);
        return v == null ? null : String.valueOf(v);
    }

    public Long getLong(String key) {
        Object v = raw.get(key);
        if (v == null || (v instanceof String s && s.isBlank())) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.valueOf(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("Giá trị " + key + " không hợp lệ");
        }
    }

    public Integer getInt(String key) {
        Long v = getLong(key);
        return v == null ? null : Math.toIntExact(v);
    }

    public Boolean getBoolean(String key) {
        Object v = raw.get(key);
        if (v == null) {
            return null;
        }
        return v instanceof Boolean b ? b : Boolean.valueOf(String.valueOf(v));
    }
}
