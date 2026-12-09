package vn.pam.core.app.fleet.repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.fleet.entity.VehicleType;

@Repository
public interface VehicleTypeRepo extends JpaRepository<VehicleType, Integer> {

    List<VehicleType> findAllByOrderByNameAsc();

    Optional<VehicleType> findFirstByNameIgnoreCase(String name);
}
