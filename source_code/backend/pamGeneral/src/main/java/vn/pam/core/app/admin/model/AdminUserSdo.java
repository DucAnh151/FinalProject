package vn.pam.core.app.admin.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record AdminUserSdo(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        @JsonProperty("isActive") Boolean isActive,
        @JsonInclude(JsonInclude.Include.NON_NULL) Instant createdAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long walletBalance,
        @JsonInclude(JsonInclude.Include.NON_NULL) String loyaltyTier,
        // BR-19: chỉ có giá trị khi đang bị khoá tạm
        @JsonInclude(JsonInclude.Include.NON_NULL) Instant loginLockedUntil,
        @JsonInclude(JsonInclude.Include.NON_NULL) Instant pinLockedUntil) {
}
