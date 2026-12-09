package vn.pam.core.app.landing.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import vn.pam.core.app.route.entity.Route;

@Entity
@Table(name = "popular_routes")
@Getter
@Setter
public class PopularRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "route_id")
    private Integer routeId;

    private String imageUrl;

    private String description;

    private Integer displayOrder = 0;

    private Boolean isActive = Boolean.TRUE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", insertable = false, updatable = false)
    private Route route;
}
