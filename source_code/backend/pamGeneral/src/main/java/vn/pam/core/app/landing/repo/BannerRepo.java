package vn.pam.core.app.landing.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.landing.entity.Banner;

@Repository
public interface BannerRepo extends JpaRepository<Banner, Integer> {

    @EntityGraph(attributePaths = {"operator"})
    List<Banner> findByIsActiveTrueOrderByDisplayOrderAsc();
}
