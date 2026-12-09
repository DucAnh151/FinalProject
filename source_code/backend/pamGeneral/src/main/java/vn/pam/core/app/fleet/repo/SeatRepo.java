package vn.pam.core.app.fleet.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.fleet.entity.Seat;

@Repository
public interface SeatRepo extends JpaRepository<Seat, Long> {

    List<Seat> findByVehicleIdOrderByFloorNumberAscRowNumberAscColNumberAsc(Integer vehicleId);

    long countByIdInAndVehicleId(Collection<Long> ids, Integer vehicleId);

    @Modifying
    @Query("delete from Seat s where s.vehicleId = :vehicleId")
    int deleteByVehicleId(@Param("vehicleId") Integer vehicleId);
}
