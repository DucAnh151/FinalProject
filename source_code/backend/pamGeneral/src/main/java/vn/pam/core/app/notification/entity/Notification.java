package vn.pam.core.app.notification.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter
@Setter
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private String type;

    /** Tiêu đề ngắn (PYC-01 §3.4); null với dòng cũ. */
    private String title;

    private String content;

    private Boolean isRead = Boolean.FALSE;

    /** Admin gửi; null nếu hệ thống tự gửi. */
    private Long senderId;

    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
