package vn.pam.core.app.route.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.route.entity.Route;

@Repository
public interface RouteRepo extends JpaRepository<Route, Integer> {

    @EntityGraph(attributePaths = {"originProvince", "destinationProvince"})
    List<Route> findAllByOrderByIdAsc();
}
