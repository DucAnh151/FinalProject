package vn.pam.core.app.fleet.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "vehicles")
@Getter
@Setter
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "operator_id")
    private Integer operatorId;

    @Column(name = "vehicle_type_id")
    private Integer vehicleTypeId;

    private String licensePlate;

    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id", insertable = false, updatable = false)
    private Operator operator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_type_id", insertable = false, updatable = false)
    private VehicleType vehicleType;

    /** Tên hiển thị: tên xe, không có thì dùng biển số. */
    public String displayName() {
        return name != null && !name.isBlank() ? name : licensePlate;
    }
}
