package vn.pam.core.app.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.OtpUtil;
import vn.pam.core.app.notification.entity.OtpCode;
import vn.pam.core.app.notification.model.OtpRecord;
import vn.pam.core.app.notification.repo.OtpCodeRepo;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private static final String NOT_FOUND = "OTP không tồn tại hoặc đã hết hạn. Vui lòng yêu cầu mã mới";
    private static final String REVOKED = "Mã OTP đã bị huỷ do nhập sai quá "
            + BusinessRule.OTP_MAX_ATTEMPTS + " lần. Vui lòng yêu cầu mã mới";

    private final OtpCodeRepo otpCodeRepo;
    private final OtpAttemptRecorder attemptRecorder;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    @Value("${pam.otp.expose-in-response:false}")
    private boolean exposeInResponse;

    @Override
    @Transactional
    public String issue(Long userId, String purpose, Map<String, Object> data) {
        Instant now = Instant.now();
        assertResendAllowed(userId, purpose, now);
        otpCodeRepo.expireActive(userId, purpose, now);

        String otp = OtpUtil.generate();
        OtpCode code = new OtpCode();
        code.setUserId(userId);
        code.setPurpose(purpose);
        code.setCodeHash(passwordEncoder.encode(otp));
        code.setPayload(toJson(data));
        code.setExpiresAt(now.plus(BusinessRule.OTP_TTL_MINUTES, ChronoUnit.MINUTES));
        code.setCreatedAt(now);
        otpCodeRepo.save(code);
        return otp;
    }

    @Override
    public OtpRecord verifyLatest(Long userId, String purpose, String otp) {
        OtpCode code = otpCodeRepo.findFirstByUserIdAndPurposeAndUsedAtIsNullOrderByCreatedAtDescIdDesc(userId, purpose)
                .orElseThrow(() -> BusinessException.badRequest(NOT_FOUND));
        if (!Instant.now().isBefore(code.getExpiresAt())) {
            throw BusinessException.badRequest(NOT_FOUND);
        }
        if (code.attempts() >= BusinessRule.OTP_MAX_ATTEMPTS) {
            throw BusinessException.badRequest(REVOKED);
        }
        // Trừ lượt thử nguyên tử trước khi so mã: request song song không vượt được giới hạn (BR-12)
        if (!attemptRecorder.consumeAttempt(code.getId(), BusinessRule.OTP_MAX_ATTEMPTS)) {
            throw BusinessException.badRequest(REVOKED);
        }
        // 400 thay vì 401: 401 làm frontend tự đăng xuất
        if (otp == null || !passwordEncoder.matches(otp.trim(), code.getCodeHash())) {
            int remaining = BusinessRule.OTP_MAX_ATTEMPTS - code.attempts() - 1;
            throw BusinessException.badRequest(remaining > 0
                    ? "OTP không đúng (còn " + remaining + " lần thử)"
                    : REVOKED);
        }
        return new OtpRecord(code, parse(code.getPayload()));
    }

    @Override
    public void markUsed(OtpRecord record) {
        // BR-12: dùng 1 lần — UPDATE ... WHERE used_at IS NULL phải đúng 1 dòng, request song song thua → rollback
        if (otpCodeRepo.markUsedIfUnused(record.code().getId(), Instant.now()) != 1) {
            throw BusinessException.badRequest(NOT_FOUND);
        }
    }

    @Override
    public boolean exposeInResponse() {
        return exposeInResponse;
    }

    /** BR-12: chờ 60 giây giữa hai lần xin OTP cùng mục đích. */
    private void assertResendAllowed(Long userId, String purpose, Instant now) {
        otpCodeRepo.findFirstByUserIdAndPurposeOrderByCreatedAtDescIdDesc(userId, purpose).ifPresent(last -> {
            long waited = Duration.between(last.getCreatedAt(), now).getSeconds();
            if (waited < BusinessRule.OTP_RESEND_SECONDS) {
                throw BusinessException.tooManyRequests("Vui lòng đợi "
                        + (BusinessRule.OTP_RESEND_SECONDS - waited) + " giây trước khi yêu cầu OTP mới");
            }
        });
    }

    private String toJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không ghi được dữ liệu OTP", e);
        }
    }

    private JsonNode parse(String payload) {
        try {
            return objectMapper.readTree(payload == null ? "{}" : payload);
        } catch (JsonProcessingException e) {
            throw BusinessException.badRequest(NOT_FOUND);
        }
    }
}
