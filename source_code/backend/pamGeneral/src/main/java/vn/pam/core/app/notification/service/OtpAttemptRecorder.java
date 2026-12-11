package vn.pam.core.app.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.core.app.notification.repo.OtpCodeRepo;

/**
 * Ghi 1 lượt thử OTP trong transaction riêng: lỗi "OTP không đúng" làm rollback
 * transaction của caller, nếu ghi chung thì bộ đếm cũng mất.
 */
@Component
@RequiredArgsConstructor
public class OtpAttemptRecorder {

    private final OtpCodeRepo otpCodeRepo;

    /**
     * Trừ 1 lượt thử trước khi so mã (PYC-02): tăng có điều kiện {@code attempts < max} nên
     * các request song song không thử được quá giới hạn. Trả false nếu đã hết lượt hoặc mã đã dùng.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean consumeAttempt(Long otpId, int maxAttempts) {
        return otpCodeRepo.incrementAttemptsIfBelow(otpId, maxAttempts) == 1;
    }
}
