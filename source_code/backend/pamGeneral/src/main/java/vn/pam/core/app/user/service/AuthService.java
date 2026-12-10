package vn.pam.core.app.user.service;

import vn.pam.core.app.user.model.*;
import vn.pam.core.app.wallet.model.OtpIssuedSdo;

public interface AuthService {

    LoginResult register(RegisterSdi sdi);

    /** BR-19: sai mật khẩu 5 lần → khoá đăng nhập 15 phút. */
    LoginResult login(LoginSdi sdi);

    AuthSdo updateProfile(Long userId, ProfileSdi sdi);

    /** Đổi mật khẩu → mọi phiên khác bị đăng xuất; trả JWT mới cho phiên hiện tại. */
    String changePassword(Long userId, ChangePasswordSdi sdi);

    AuthSdo updateAvatar(Long userId, String avatarUrl);

    UserSdo me(Long userId);

    /** BR-12: tạo OTP đặt lại mật khẩu; luôn trả cùng một thông báo dù tài khoản có tồn tại hay không. */
    OtpIssuedSdo forgotPassword(ForgotPasswordSdi sdi);

    /** Xác thực OTP, đổi mật khẩu, đăng xuất mọi phiên, mở khoá đăng nhập (BR-19). */
    void resetPassword(ResetPasswordSdi sdi);

    /** Đăng xuất: tăng token_version → mọi JWT đã cấp của user mất hiệu lực. */
    void logout(Long userId);
}
