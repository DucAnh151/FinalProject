package vn.pam.core.app.notification.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** BR-12: OTP lưu dạng hash (bcrypt), dùng 1 lần. */
@Entity
@Table(name = "otp_codes")
@Getter
@Setter
public class OtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private String purpose;

    private String codeHash;

    /** JSON dữ liệu giao dịch đi kèm (paymentId, amount...). */
    private String payload;

    private Integer attemptCount = 0;

    private Instant expiresAt;

    private Instant usedAt;

    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public int attempts() {
        return attemptCount != null ? attemptCount : 0;
    }
}
