package vn.pam.core.app.landing.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.landing.entity.Policy;

import java.util.List;
import java.util.Optional;

@Repository
public interface PolicyRepo extends JpaRepository<Policy, Long> {

    List<Policy> findAllByOrderByIdAsc();

    Optional<Policy> findBySlug(String slug);
}
