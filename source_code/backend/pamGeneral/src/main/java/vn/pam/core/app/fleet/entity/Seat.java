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

    // ROW_NUMBER là từ khoá của MariaDB/MySQL → bắt Hibernate quote tên cột
    @Column(name = "`row_number`")
    private Integer rowNumber;

    private Integer colNumber;
}
