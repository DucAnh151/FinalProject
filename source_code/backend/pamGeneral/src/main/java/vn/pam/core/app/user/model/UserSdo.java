package vn.pam.core.app.user.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Thông tin user trả về client. token chỉ có khi đăng nhập/đăng ký. */
public record UserSdo(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        String avatarUrl,
        long walletBalance,
        String loyaltyTier,
        int totalTickets,
        int totalTrips,
        @JsonProperty("hasPin") boolean hasPin,
        @JsonInclude(JsonInclude.Include.NON_NULL) String token) {
}
