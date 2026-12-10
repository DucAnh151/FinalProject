package vn.pam.config.security.jwt;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/**
 * L-10: JWT nằm trong cookie HttpOnly (JavaScript không đọc được) thay vì sessionStorage.
 * SameSite=Strict + CORS giới hạn origin → request từ site khác không mang cookie (chống CSRF).
 */
@Component
@RequiredArgsConstructor
public class AuthCookie {

    public static final String NAME = "pam_token";
    private static final String PATH = "/api";

    private final JwtTokenProvider tokenProvider;

    /** Trình duyệt chấp nhận cookie Secure trên http://localhost; môi trường http khác phải đặt COOKIE_SECURE=false. */
    @Value("${pam.cookie.secure:true}")
    private boolean secure;

    public void write(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE,
                build(token, Duration.ofMinutes(tokenProvider.expirationMinutes())).toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, build("", Duration.ZERO).toString());
    }

    public Optional<String> read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(c -> NAME.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank())
                .map(Cookie::getValue)
                .findFirst();
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build();
    }
}
