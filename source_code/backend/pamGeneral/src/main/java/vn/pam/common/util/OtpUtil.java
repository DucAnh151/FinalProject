package vn.pam.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

public final class OtpUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private OtpUtil() {
    }

    /** BR-12: OTP 6 chữ số. */
    public static String generate() {
        return String.valueOf(100_000 + RANDOM.nextInt(900_000));
    }

    /** So sánh thời gian hằng để tránh dò OTP theo thời gian phản hồi. */
    public static boolean matches(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
