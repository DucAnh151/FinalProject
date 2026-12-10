package vn.pam.core.app.user.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Thông tin user trả về client. JWT không nằm trong body mà ở cookie HttpOnly (L-10). */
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
        @JsonProperty("hasPin") boolean hasPin) {
}
