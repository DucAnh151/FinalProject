package vn.pam.core.app.user.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;

import java.time.Instant;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String phoneNumber;

    private String email;

    private String fullName;

    private String passwordHash;

    private String role = AppStatus.Role.CUSTOMER;

    private String avatarUrl;

    private Boolean isActive = Boolean.TRUE;

    private Instant createdAt;

    private String paymentPin;

    private String loyaltyTier = AppStatus.Loyalty.STANDARD;

    private Integer totalTickets = 0;

    private Integer totalTrips = 0;

    private Long walletBalance = 0L;

    // BR-19: khoá tạm sau 5 lần sai
    private Integer failedLoginCount = 0;

    private Instant loginLockedUntil;

    private Integer failedPinCount = 0;

    private Instant pinLockedUntil;

    /** Tăng khi đăng xuất / đổi mật khẩu → JWT mang version cũ bị từ chối. */
    private Integer tokenVersion = 0;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public long balance() {
        return walletBalance != null ? walletBalance : 0L;
    }

    public int ticketCount() {
        return totalTickets != null ? totalTickets : 0;
    }

    public int tripCount() {
        return totalTrips != null ? totalTrips : 0;
    }

    public String tier() {
        return loyaltyTier != null ? loyaltyTier : AppStatus.Loyalty.STANDARD;
    }

    public int tokenVer() {
        return tokenVersion != null ? tokenVersion : 0;
    }

    public boolean isVip() {
        return AppStatus.Loyalty.VIP.equals(loyaltyTier);
    }
}
