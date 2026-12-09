package vn.pam.core.app.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.OtpUtil;
import vn.pam.core.app.notification.entity.Notification;
import vn.pam.core.app.notification.model.OtpRecord;
import vn.pam.core.app.notification.repo.NotificationRepo;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private final NotificationRepo notificationRepo;
    private final ObjectMapper objectMapper;

    @Value("${pam.otp.expose-in-response:false}")
    private boolean exposeInResponse;

    @Override
    public String issue(Long userId, String type, Map<String, Object> data) {
        String otp = OtpUtil.generate();
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("otp", otp);
        content.putAll(data);
        content.put("expiry", Instant.now().plus(BusinessRule.OTP_TTL_MINUTES, ChronoUnit.MINUTES).toString());

        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setContent(toJson(content));
        notificationRepo.save(n);
        return otp;
    }

    @Override
    public OtpRecord verifyLatest(Long userId, String type, String otp) {
        Notification n = notificationRepo.findFirstByUserIdAndTypeAndIsReadFalseOrderByCreatedAtDesc(userId, type)
                .orElseThrow(() -> BusinessException.badRequest("Không tìm thấy OTP"));
        JsonNode content = parse(n.getContent());

        // 400 thay vì 401: 401 làm frontend tự đăng xuất
        if (!OtpUtil.matches(content.path("otp").asText(null), otp)) {
            throw BusinessException.badRequest("OTP không đúng");
        }
        if (isExpired(content.path("expiry").asText(null))) {
            throw BusinessException.badRequest("OTP đã hết hạn");
        }
        return new OtpRecord(n, content);
    }

    @Override
    public void markUsed(OtpRecord record) {
        record.notification().setIsRead(true);
        notificationRepo.save(record.notification());
    }

    @Override
    public boolean exposeInResponse() {
        return exposeInResponse;
    }

    private static boolean isExpired(String expiry) {
        try {
            return expiry == null || Instant.now().isAfter(Instant.parse(expiry));
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    private String toJson(Map<String, Object> content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không ghi được nội dung OTP", e);
        }
    }

    private JsonNode parse(String content) {
        try {
            return objectMapper.readTree(content);
        } catch (JsonProcessingException e) {
            throw BusinessException.badRequest("Không tìm thấy OTP");
        }
    }
}
