package vn.pam.core.app.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.core.app.notification.repo.OtpCodeRepo;

/**
 * Ghi 1 lần nhập sai OTP trong transaction riêng: lỗi "OTP không đúng" làm rollback
 * transaction của caller, nếu ghi chung thì bộ đếm cũng mất.
 */
@Component
@RequiredArgsConstructor
public class OtpAttemptRecorder {

    private final OtpCodeRepo otpCodeRepo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordWrong(Long otpId) {
        otpCodeRepo.incrementAttempts(otpId);
    }
}
