package vn.pam.core.app.trip.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.fleet.entity.Operator;
import vn.pam.core.app.fleet.entity.Vehicle;
import vn.pam.core.app.route.entity.Route;
import vn.pam.core.app.user.entity.User;

import java.time.Instant;

@Entity
@Table(name = "trips")
@Getter
@Setter
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_id")
    private Integer routeId;

    @Column(name = "vehicle_id")
    private Integer vehicleId;

    @Column(name = "operator_id")
    private Integer operatorId;

    private Instant departureTime;

    private Instant arrivalTime;

    private Integer priceOverride;

    private String status = AppStatus.Trip.OPEN;

    @Column(name = "assigned_driver_id")
    private Long assignedDriverId;

    /** BR-21: lịch chạy đã sinh ra chuyến này; null = chuyến tạo tay. */
    @Column(name = "schedule_id")
    private Long scheduleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", insertable = false, updatable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", insertable = false, updatable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id", insertable = false, updatable = false)
    private Operator operator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_driver_id", insertable = false, updatable = false)
    private User assignedDriver;

    /** Giá 1 ghế: giá riêng của chuyến, không có thì lấy giá gốc của tuyến. */
    public int effectivePrice() {
        return priceOverride != null ? priceOverride : route.getBasePrice();
    }
}
