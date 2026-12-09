package vn.pam.core.app.fleet.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "seats")
@Getter
@Setter
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer vehicleId;

    private String seatName;

    private Integer floorNumber = 1;

    private Integer rowNumber;

    private Integer colNumber;
}
