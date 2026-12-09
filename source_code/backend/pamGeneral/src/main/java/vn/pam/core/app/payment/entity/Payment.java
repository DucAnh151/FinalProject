package vn.pam.core.app.payment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.booking.entity.Booking;

import java.time.Instant;

@Entity
@Table(name = "payments")
@Getter
@Setter
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id")
    private Long bookingId;

    private String gateway;

    private String gatewayTxnId;

    private Integer amount;

    private String status = AppStatus.Payment.PENDING;

    private Instant paidAt;

    private String gatewayRawResponse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", insertable = false, updatable = false)
    private Booking booking;
}
