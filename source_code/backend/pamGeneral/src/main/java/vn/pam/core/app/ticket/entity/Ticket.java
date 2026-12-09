package vn.pam.core.app.ticket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;

import java.time.Instant;

@Entity
@Table(name = "tickets")
@Getter
@Setter
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "booking_seat_id")
    private Long bookingSeatId;

    private String qrCode;

    private String status = AppStatus.Ticket.ISSUED;

    private Instant checkedInAt;

    private Long checkedInBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", insertable = false, updatable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_seat_id", insertable = false, updatable = false)
    private BookingSeat bookingSeat;
}
