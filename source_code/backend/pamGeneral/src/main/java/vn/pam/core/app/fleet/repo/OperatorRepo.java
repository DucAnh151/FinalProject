package vn.pam.core.app.fleet.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.fleet.entity.Operator;

@Repository
public interface OperatorRepo extends JpaRepository<Operator, Integer> {

    List<Operator> findAllByOrderByNameAsc();

    List<Operator> findTop6ByIsActiveTrueOrderByRatingDescIdAsc();

    long countByIsActiveTrue();
}
