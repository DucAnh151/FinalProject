package vn.pam.config.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pam.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
