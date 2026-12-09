package vn.pam.core.app.route.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.route.entity.Province;

@Repository
public interface ProvinceRepo extends JpaRepository<Province, Integer> {

    List<Province> findAllByOrderByNameAsc();
}
