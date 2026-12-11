package vn.pam.common.util;

import vn.pam.common.exception.BusinessException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Mọi ngày/giờ client gửi lên đều hiểu theo giờ Việt Nam (+07:00). */
public final class DateUtil {

    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private DateUtil() {
    }

    /** "YYYY-MM-DD" → thời điểm 00:00 giờ VN của ngày đó. */
    public static Instant startOfVnDay(String date) {
        try {
            return LocalDate.parse(date).atStartOfDay(VN_ZONE).toInstant();
        } catch (DateTimeParseException e) {
            throw BusinessException.badRequest("Ngày không hợp lệ (định dạng YYYY-MM-DD)");
        }
    }

    /** 00:00 giờ VN của ngày hôm nay. */
    public static Instant startOfVnToday() {
        return LocalDate.now(VN_ZONE).atStartOfDay(VN_ZONE).toInstant();
    }

    /** Chuỗi ISO có offset/Z giữ nguyên; không có offset thì hiểu là giờ VN. */
    public static Instant parseDateTime(String value) {
        try {
            if (value.endsWith("Z") || value.matches(".*[+-]\\d{2}:\\d{2}$")) {
                return OffsetDateTime.parse(value).toInstant();
            }
            return LocalDateTime.parse(value).atZone(VN_ZONE).toInstant();
        } catch (DateTimeParseException e) {
            throw BusinessException.badRequest("Thời gian không hợp lệ");
        }
    }
}
