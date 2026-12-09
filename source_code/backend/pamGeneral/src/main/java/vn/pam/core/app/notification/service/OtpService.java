package vn.pam.core.app.notification.service;

import vn.pam.core.app.notification.model.OtpRecord;

import java.util.Map;

/** BR-12: OTP 6 số, hiệu lực 5 phút, lưu trong bảng notifications. */
public interface OtpService {

    /** Sinh OTP, lưu kèm dữ liệu giao dịch, trả về mã OTP. */
    String issue(Long userId, String type, Map<String, Object> data);

    /** Kiểm tra OTP mới nhất chưa dùng; sai/hết hạn thì ném BusinessException. */
    OtpRecord verifyLatest(Long userId, String type, String otp);

    void markUsed(OtpRecord record);

    /** Có trả OTP trong response không (môi trường dev chưa có SMS). */
    boolean exposeInResponse();
}
