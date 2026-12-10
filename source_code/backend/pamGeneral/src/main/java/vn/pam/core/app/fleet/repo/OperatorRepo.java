package vn.pam.core.app.fleet.repo;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.fleet.entity.Operator;

@Repository
public interface OperatorRepo extends JpaRepository<Operator, Integer> {

    List<Operator> findAllByOrderByNameAsc();

    List<Operator> findTop6ByIsActiveTrueOrderByRatingDescIdAsc();

    long countByIsActiveTrue();

    /** Khoá nhà xe khi tính lại rating — 2 đánh giá đồng thời không ghi đè nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Operator o where o.id = :id")
    Optional<Operator> findByIdForUpdate(@Param("id") Integer id);
}
