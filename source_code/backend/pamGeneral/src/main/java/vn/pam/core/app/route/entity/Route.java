package vn.pam.core.app.route.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "routes")
@Getter
@Setter
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "origin_province_id")
    private Integer originProvinceId;

    @Column(name = "destination_province_id")
    private Integer destinationProvinceId;

    private Integer basePrice;

    private Integer durationMinutes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_province_id", insertable = false, updatable = false)
    private Province originProvince;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_province_id", insertable = false, updatable = false)
    private Province destinationProvince;

    @OneToMany(mappedBy = "route")
    @OrderBy("stopOrder ASC")
    private List<RouteStop> stops = new ArrayList<>();
}
