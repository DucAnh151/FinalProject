package vn.pam.core.app.user.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.pam.common.exception.BusinessException;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.repo.UserRepo;

/** Lấy user hoặc 404 — dùng chung cho các service. */
@Component
@RequiredArgsConstructor
public class UserLookup {

    private static final String NOT_FOUND = "Không tìm thấy tài khoản";

    private final UserRepo userRepo;
    private final EntityManager entityManager;

    public User require(Long id) {
        return userRepo.findById(id).orElseThrow(() -> BusinessException.notFound(NOT_FOUND));
    }

    /**
     * Khoá dòng user (SELECT ... FOR UPDATE) — dùng khi đổi số dư ví.
     * User có thể đã nằm sẵn trong persistence context của transaction (số dư cũ); query khoá không
     * làm mới instance đó, nên phải refresh để đọc số dư mới nhất sau khi giữ khoá (BR-09).
     * Thay đổi chưa ghi đã được Hibernate auto-flush trước query khoá nên không bị mất.
     */
    public User requireForUpdate(Long id) {
        User user = userRepo.findByIdForUpdate(id).orElseThrow(() -> BusinessException.notFound(NOT_FOUND));
        entityManager.refresh(user);
        return user;
    }
}
