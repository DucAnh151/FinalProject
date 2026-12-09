package vn.pam.core.app.route.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "route_stops")
@Getter
@Setter
public class RouteStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "route_id")
    private Integer routeId;

    private Integer provinceId;

    private Integer stopOrder;

    private String stopName;

    private Integer offsetMinutes = 0;

    private String stopType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", insertable = false, updatable = false)
    private Route route;
}
