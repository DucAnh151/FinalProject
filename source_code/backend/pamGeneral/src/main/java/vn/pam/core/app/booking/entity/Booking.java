package vn.pam.core.app.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.review.entity.Review;
import vn.pam.core.app.route.entity.RouteStop;
import vn.pam.core.app.ticket.entity.Ticket;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.user.entity.User;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
@Getter
@Setter
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "trip_id")
    private Long tripId;

    @Column(name = "pickup_stop_id")
    private Integer pickupStopId;

    @Column(name = "dropoff_stop_id")
    private Integer dropoffStopId;

    private Integer totalAmount;

    private String status = AppStatus.Booking.PENDING;

    private Instant expiresAt;

    private Instant createdAt;

    private String paymentMethod = AppStatus.PaymentMethod.ONLINE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", insertable = false, updatable = false)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pickup_stop_id", insertable = false, updatable = false)
    private RouteStop pickupStop;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dropoff_stop_id", insertable = false, updatable = false)
    private RouteStop dropoffStop;

    @OneToMany(mappedBy = "booking")
    @OrderBy("id ASC")
    private List<BookingSeat> bookingSeats = new ArrayList<>();

    @OneToMany(mappedBy = "booking")
    @OrderBy("id ASC")
    private List<Ticket> tickets = new ArrayList<>();

    @OneToMany(mappedBy = "booking")
    @OrderBy("id ASC")
    private List<Payment> payments = new ArrayList<>();

    @OneToMany(mappedBy = "booking")
    private List<Review> reviews = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /** Đơn tiền mặt đang chờ tài xế thu tiền (BR-10, BR-15). */
    public boolean isCashPending() {
        return AppStatus.Booking.PENDING.equals(status) && AppStatus.PaymentMethod.CASH.equals(paymentMethod);
    }
}
