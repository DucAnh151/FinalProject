package vn.pam.core.app.fleet.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.fleet.entity.Vehicle;

@Repository
public interface VehicleRepo extends JpaRepository<Vehicle, Integer> {

    @EntityGraph(attributePaths = {"vehicleType", "operator"})
    List<Vehicle> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"vehicleType"})
    List<Vehicle> findByOperatorIdOrderByIdAsc(Integer operatorId);

    boolean existsByLicensePlate(String licensePlate);

    @Query("select v.operatorId, count(v) from Vehicle v group by v.operatorId")
    List<Object[]> countGroupByOperator();
}
