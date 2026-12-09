package vn.pam.common.util;

import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyUtil {

    private static final Locale VI_VN = Locale.forLanguageTag("vi-VN");

    private MoneyUtil() {
    }

    /** 1500000 → "1.500.000" (giống toLocaleString('vi-VN')). */
    public static String format(long amount) {
        return NumberFormat.getIntegerInstance(VI_VN).format(amount);
    }

    /** Số nguyên thì trả long (JSON không có ".0"), lẻ thì giữ double. */
    public static Number compact(double value) {
        return value == Math.rint(value) ? (Number) Math.round(value) : (Number) value;
    }
}
