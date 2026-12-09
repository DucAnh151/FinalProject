package vn.pam.core.app.wallet.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.wallet.entity.WalletTransaction;

@Repository
public interface WalletTransactionRepo extends JpaRepository<WalletTransaction, Long> {

    List<WalletTransaction> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("select coalesce(sum(w.amount), 0) from WalletTransaction w where w.userId = :userId and w.type = :type")
    Number sumAmountByUserIdAndType(@Param("userId") Long userId, @Param("type") String type);

    @Modifying
    @Query("delete from WalletTransaction w where w.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
