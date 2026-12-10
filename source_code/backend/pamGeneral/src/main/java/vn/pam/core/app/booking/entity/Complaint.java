package vn.pam.core.app.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.user.entity.User;

import java.time.Instant;

/** Khiếu nại hoàn tiền (BR-20). */
@Entity
@Table(name = "complaints")
@Getter
@Setter
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "user_id")
    private Long userId;

    private String type;

    private String reason;

    /** Tạm là data URL base64 (giai đoạn 4 chuyển sang đường dẫn file); null nếu không đính kèm. */
    @Column(columnDefinition = "MEDIUMTEXT")
    private String imageUrl;

    /** Số tiền khách khai đã trả — chỉ dùng với PAID_BUT_PENDING. */
    private Integer claimedAmount;

    private String status = AppStatus.Complaint.PENDING;

    private Integer refundAmount;

    private String adminNote;

    @Column(name = "handled_by")
    private Long handledBy;

    private Instant createdAt;

    private Instant handledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", insertable = false, updatable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
