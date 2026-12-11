package vn.pam.core.app.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.core.app.fleet.entity.Seat;

@Entity
@Table(name = "booking_seats")
@Getter
@Setter
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "seat_id")
    private Long seatId;

    private String passengerName;

    private String passengerPhone;

    /** Đã khai đủ tên + SĐT hành khách (lúc tạo đơn để trống, khai ở bước hành khách). */
    public boolean hasPassenger() {
        return passengerName != null && !passengerName.isBlank() && passengerPhone != null && !passengerPhone.isBlank();
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", insertable = false, updatable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", insertable = false, updatable = false)
    private Seat seat;
}
