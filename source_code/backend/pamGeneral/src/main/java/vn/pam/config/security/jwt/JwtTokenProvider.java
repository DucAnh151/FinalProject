package vn.pam.config.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

@Slf4j
@Component
public class JwtTokenProvider {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String VERSION_CLAIM = "ver";

    public record TokenClaims(Long userId, int version) {
    }

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtTokenProvider(JwtProperties props) {
        // Thiếu secret thì dừng khởi động ngay, không chạy với khoá rỗng
        if (props.secret() == null || props.secret().getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET chưa cấu hình hoặc ngắn hơn 32 ký tự (xem .env.example)");
        }
        this.key = Keys.hmacShaKeyFor(props.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = props.expirationMinutes();
    }

    public long expirationMinutes() {
        return expirationMinutes;
    }

    /** {@code version} = users.token_version: tăng khi đăng xuất / đổi mật khẩu → token cũ hết hiệu lực. */
    public String generate(Long userId, String role, int version) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim(VERSION_CLAIM, version)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    /** Trả userId + version nếu token hợp lệ và chưa hết hạn. */
    public Optional<TokenClaims> parse(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Integer version = claims.get(VERSION_CLAIM, Integer.class);
            return Optional.of(new TokenClaims(Long.valueOf(claims.getSubject()), version != null ? version : 0));
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("[Jwt] token không hợp lệ: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
