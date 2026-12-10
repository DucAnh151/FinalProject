package vn.pam.core.app.notification.service;

import vn.pam.core.app.notification.model.OtpRecord;

import java.util.Map;

/**
 * BR-12: OTP 6 số, hiệu lực 5 phút, lưu hash ở bảng otp_codes, dùng 1 lần,
 * sai 5 lần thì huỷ mã, phải chờ 60 giây giữa 2 lần xin mã cùng mục đích.
 */
public interface OtpService {

    /** Sinh OTP, lưu hash kèm dữ liệu giao dịch, huỷ các mã cũ chưa dùng; trả về mã nguyên văn để gửi đi. */
    String issue(Long userId, String purpose, Map<String, Object> data);

    /** Kiểm tra OTP mới nhất chưa dùng; sai/hết hạn/đã huỷ thì ném BusinessException (400). */
    OtpRecord verifyLatest(Long userId, String purpose, String otp);

    /** Đánh dấu đã dùng — không xác thực được lần thứ hai. */
    void markUsed(OtpRecord record);

    /** Có trả OTP trong response không (môi trường dev chưa có kênh gửi SMS/email). */
    boolean exposeInResponse();
}
