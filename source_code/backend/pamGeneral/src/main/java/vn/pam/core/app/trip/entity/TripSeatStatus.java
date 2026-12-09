package vn.pam.core.app.trip.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;

import java.time.Instant;

@Entity
@Table(name = "trip_seat_status")
@Getter
@Setter
public class TripSeatStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long tripId;

    private Long seatId;

    private String status = AppStatus.Seat.AVAILABLE;

    private Instant lockedUntil;

    private Long lockedByUserId;
}
