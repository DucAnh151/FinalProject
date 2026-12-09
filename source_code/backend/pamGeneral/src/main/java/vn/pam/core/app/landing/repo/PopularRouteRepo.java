package vn.pam.core.app.landing.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.landing.entity.PopularRoute;

@Repository
public interface PopularRouteRepo extends JpaRepository<PopularRoute, Integer> {

    @EntityGraph(attributePaths = {"route.originProvince", "route.destinationProvince"})
    List<PopularRoute> findByIsActiveTrueOrderByDisplayOrderAsc();
}
