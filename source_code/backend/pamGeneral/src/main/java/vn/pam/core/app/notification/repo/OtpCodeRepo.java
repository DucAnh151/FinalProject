package vn.pam.core.app.notification.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.pam.core.app.notification.entity.OtpCode;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface OtpCodeRepo extends JpaRepository<OtpCode, Long> {

    /** Mã mới nhất (kể cả đã dùng) — để tính thời gian chờ gửi lại. */
    Optional<OtpCode> findFirstByUserIdAndPurposeOrderByCreatedAtDescIdDesc(Long userId, String purpose);

    /** Mã mới nhất chưa dùng. */
    Optional<OtpCode> findFirstByUserIdAndPurposeAndUsedAtIsNullOrderByCreatedAtDescIdDesc(Long userId, String purpose);

    /** Huỷ các mã cũ chưa dùng khi phát mã mới (cho hết hạn ngay). */
    @Modifying
    @Query("""
            update OtpCode o set o.expiresAt = :now
             where o.userId = :userId and o.purpose = :purpose and o.usedAt is null and o.expiresAt > :now
            """)
    int expireActive(@Param("userId") Long userId, @Param("purpose") String purpose, @Param("now") Instant now);

    /** Tăng số lần thử nhưng chỉ khi chưa chạm trần — request song song không vượt được giới hạn (BR-12). Trả 0 = đã hết lượt/đã dùng. */
    @Modifying
    @Query("update OtpCode o set o.attemptCount = o.attemptCount + 1 where o.id = :id and o.usedAt is null and o.attemptCount < :max")
    int incrementAttemptsIfBelow(@Param("id") Long id, @Param("max") int max);

    /** Đánh dấu đã dùng nguyên tử: chỉ 1 request thắng (trả 1), request còn lại trả 0 (BR-12: dùng 1 lần). */
    @Modifying
    @Query("update OtpCode o set o.usedAt = :now where o.id = :id and o.usedAt is null")
    int markUsedIfUnused(@Param("id") Long id, @Param("now") Instant now);

    @Modifying
    @Query("delete from OtpCode o where o.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
