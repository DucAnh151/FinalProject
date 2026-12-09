package vn.pam.core.app.user.service;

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

    public User require(Long id) {
        return userRepo.findById(id).orElseThrow(() -> BusinessException.notFound(NOT_FOUND));
    }

    /** Khoá dòng user (SELECT ... FOR UPDATE) — dùng khi đổi số dư ví. */
    public User requireForUpdate(Long id) {
        return userRepo.findByIdForUpdate(id).orElseThrow(() -> BusinessException.notFound(NOT_FOUND));
    }
}
