package vn.pam.core.app.trip.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.trip.entity.TripSchedule;

import java.util.List;
import java.util.Optional;

@Repository
public interface TripScheduleRepo extends JpaRepository<TripSchedule, Long> {

    @EntityGraph(attributePaths = {"route.originProvince", "route.destinationProvince", "vehicle", "operator"})
    List<TripSchedule> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"route.originProvince", "route.destinationProvince", "vehicle", "operator"})
    Optional<TripSchedule> findDetailById(Long id);

    @Query("select s.id from TripSchedule s where s.isActive = true order by s.id")
    List<Long> findActiveIds();
}
