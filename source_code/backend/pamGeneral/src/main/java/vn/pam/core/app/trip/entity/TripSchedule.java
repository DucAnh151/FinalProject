package vn.pam.core.app.trip.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.core.app.fleet.entity.Operator;
import vn.pam.core.app.fleet.entity.Vehicle;
import vn.pam.core.app.route.entity.Route;

import java.time.Instant;

/**
 * BR-21: lịch chạy cố định. Giờ chạy / ngày hiệu lực lưu dạng chuỗi ("HH:mm", "YYYY-MM-DD") để
 * tránh Hibernate dịch múi giờ JDBC cho TIME/DATE (hibernate.jdbc.time_zone = UTC); cột DB vẫn là TIME/DATE.
 */
@Entity
@Table(name = "trip_schedules")
@Getter
@Setter
public class TripSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_id")
    private Integer routeId;

    @Column(name = "vehicle_id")
    private Integer vehicleId;

    @Column(name = "operator_id")
    private Integer operatorId;

    /** Giờ khởi hành theo giờ VN, "HH:mm". */
    private String departureTime;

    /** Thứ trong tuần theo ISO: 1 = Thứ hai ... 7 = Chủ nhật, ngăn cách bằng dấu phẩy ("1,2,3"). */
    private String daysOfWeek;

    private Integer priceOverride;

    @Column(name = "assigned_driver_id")
    private Long assignedDriverId;

    private Boolean isActive = Boolean.TRUE;

    /** "YYYY-MM-DD" (ngày VN); null = hiệu lực ngay. */
    private String validFrom;

    /** "YYYY-MM-DD" (ngày VN); null = không giới hạn. */
    private String validTo;

    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", insertable = false, updatable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", insertable = false, updatable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id", insertable = false, updatable = false)
    private Operator operator;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
