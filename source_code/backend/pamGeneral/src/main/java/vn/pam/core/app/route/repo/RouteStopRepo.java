package vn.pam.core.app.route.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.route.entity.RouteStop;

@Repository
public interface RouteStopRepo extends JpaRepository<RouteStop, Integer> {

    List<RouteStop> findByRouteIdOrderByStopOrderAsc(Integer routeId);
}
