package vn.pam.core.app.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.ImageFileUtil;
import vn.pam.config.security.jwt.JwtTokenProvider;
import vn.pam.core.app.file.service.FileStorageService;
import vn.pam.core.app.notification.model.OtpRecord;
import vn.pam.core.app.notification.service.OtpService;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.mapper.UserMapper;
import vn.pam.core.app.user.model.*;
import vn.pam.core.app.user.repo.UserRepo;
import vn.pam.core.app.wallet.model.OtpIssuedSdo;

import java.util.Map;

import static vn.pam.common.util.TextUtil.isBlank;
import static vn.pam.common.util.TextUtil.trimToNull;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** PYC-03: thông báo chung cho cả "không tồn tại" và "sai mật khẩu" — không lộ tài khoản có tồn tại. */
    private static final String LOGIN_FAILED = "Số điện thoại/email hoặc mật khẩu không đúng";
    private static final String DUPLICATE_MSG = "Số điện thoại hoặc email đã được sử dụng";
    /** Cùng một thông báo cho mọi trường hợp để không lộ tài khoản có tồn tại hay không. */
    private static final String FORGOT_MSG = "Nếu tài khoản tồn tại, mã OTP đặt lại mật khẩu đã được gửi "
            + "(hiệu lực " + BusinessRule.OTP_TTL_MINUTES + " phút, có thể yêu cầu lại sau "
            + BusinessRule.OTP_RESEND_SECONDS + " giây)";
    private static final String RESET_FAILED = "OTP không đúng hoặc đã hết hạn. Vui lòng yêu cầu mã mới";

    private final UserRepo userRepo;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UserLookup userLookup;
    private final AttemptLimiter attemptLimiter;
    private final OtpService otpService;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public LoginResult register(RegisterSdi sdi) {
        validateFullName(sdi.fullName());
        String phone = trimToNull(sdi.phone());
        String email = trimToNull(sdi.email());
        if (phone == null && email == null) {
            throw BusinessException.badRequest("Vui lòng nhập số điện thoại hoặc email");
        }
        if (sdi.password() == null || sdi.password().length() < BusinessRule.MIN_PASSWORD_LENGTH) {
            throw BusinessException.badRequest("Mật khẩu tối thiểu 6 ký tự");
        }
        if ((phone != null && userRepo.existsByPhoneNumber(phone)) || (email != null && userRepo.existsByEmail(email))) {
            throw BusinessException.conflict(DUPLICATE_MSG);
        }

        User user = new User();
        user.setFullName(sdi.fullName().trim());
        user.setPhoneNumber(phone);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(sdi.password()));
        user.setRole(AppStatus.Role.CUSTOMER);
        userRepo.save(user);
        return issue(user);
    }

    @Override
    @Transactional
    public LoginResult login(LoginSdi sdi) {
        if (isBlank(sdi.identifier()) || isBlank(sdi.password())) {
            throw BusinessException.badRequest("Vui lòng nhập tài khoản và mật khẩu");
        }
        User user = userRepo.findByIdentifier(sdi.identifier().trim()).stream().findFirst()
                .orElseThrow(() -> BusinessException.unauthorized(LOGIN_FAILED));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw BusinessException.forbidden("Tài khoản đã bị khóa");
        }
        // BR-19: đang khoá tạm thì từ chối trước khi kiểm mật khẩu (không lộ đúng/sai)
        attemptLimiter.assertNotLocked(user, AttemptLimiter.Kind.LOGIN);
        if (user.getPasswordHash() == null || !passwordEncoder.matches(sdi.password(), user.getPasswordHash())) {
            throw attemptLimiter.recordFailure(user.getId(), AttemptLimiter.Kind.LOGIN,
                    HttpStatus.UNAUTHORIZED, LOGIN_FAILED);
        }
        attemptLimiter.reset(user, AttemptLimiter.Kind.LOGIN);
        return issue(user);
    }

    @Override
    @Transactional
    public AuthSdo updateProfile(Long userId, ProfileSdi sdi) {
        validateFullName(sdi.fullName());
        String phone = trimToNull(sdi.phone());
        String email = trimToNull(sdi.email());
        if (phone == null && email == null) {
            throw BusinessException.badRequest("Cần có số điện thoại hoặc email");
        }
        if ((phone != null && userRepo.existsByPhoneNumberAndIdNot(phone, userId))
                || (email != null && userRepo.existsByEmailAndIdNot(email, userId))) {
            throw BusinessException.conflict(DUPLICATE_MSG);
        }

        User user = userLookup.require(userId);
        user.setFullName(sdi.fullName().trim());
        user.setPhoneNumber(phone);
        user.setEmail(email);
        // Ảnh đại diện do PUT /api/auth/avatar quản lý: form hồ sơ không gửi avatarUrl
        // → không được coi là "xoá ảnh", nếu không ảnh vừa lưu sẽ mất (L-31)
        if (!isBlank(sdi.avatarUrl())) {
            replaceAvatar(user, sdi.avatarUrl());
        }
        return AuthSdo.of(userMapper.toSdo(user));
    }

    @Override
    @Transactional
    public String changePassword(Long userId, ChangePasswordSdi sdi) {
        if (isBlank(sdi.currentPassword()) || isBlank(sdi.newPassword())) {
            throw BusinessException.badRequest("Thiếu thông tin mật khẩu");
        }
        if (sdi.newPassword().length() < BusinessRule.MIN_PASSWORD_LENGTH) {
            throw BusinessException.badRequest("Mật khẩu mới tối thiểu 6 ký tự");
        }
        User user = userLookup.require(userId);
        // BR-19: đoán mật khẩu hiện tại cũng tính vào bộ đếm đăng nhập
        attemptLimiter.assertNotLocked(user, AttemptLimiter.Kind.LOGIN);
        // 400 thay vì 401: 401 làm frontend tự đăng xuất
        if (user.getPasswordHash() == null || !passwordEncoder.matches(sdi.currentPassword(), user.getPasswordHash())) {
            throw attemptLimiter.recordFailure(user.getId(), AttemptLimiter.Kind.LOGIN,
                    HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng");
        }
        attemptLimiter.reset(user, AttemptLimiter.Kind.LOGIN);
        user.setPasswordHash(passwordEncoder.encode(sdi.newPassword()));
        // Đăng xuất các phiên khác, cấp token mới cho phiên đang dùng
        user.setTokenVersion(user.tokenVer() + 1);
        return tokenProvider.generate(user.getId(), user.getRole(), user.tokenVer());
    }

    @Override
    @Transactional
    public AuthSdo updateAvatar(Long userId, String avatarUrl) {
        User user = userLookup.require(userId);
        replaceAvatar(user, avatarUrl);
        return AuthSdo.of(userMapper.toSdo(user));
    }

    /**
     * Đổi ảnh đại diện và xoá file ảnh cũ trong UPLOAD_DIR để thư mục upload không phình theo mỗi lần đổi ảnh.
     * Chỉ xoá sau khi transaction commit — rollback thì DB giữ ảnh cũ và file vẫn còn.
     */
    private void replaceAvatar(User user, String avatarUrl) {
        String oldPath = user.getAvatarUrl();
        String newPath = ImageFileUtil.validatePathOrNull(avatarUrl);
        user.setAvatarUrl(newPath);
        if (oldPath != null && !oldPath.equals(newPath)) {
            fileStorageService.deleteImageAfterCommit(oldPath);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserSdo me(Long userId) {
        return userMapper.toSdo(userLookup.require(userId));
    }

    /** Không @Transactional: lỗi 429 của OtpService.issue sẽ đánh dấu rollback-only nếu chung transaction với ta. */
    @Override
    public OtpIssuedSdo forgotPassword(ForgotPasswordSdi sdi) {
        if (sdi == null || isBlank(sdi.identifier())) {
            throw BusinessException.badRequest("Vui lòng nhập email hoặc số điện thoại");
        }
        User user = userRepo.findByIdentifier(sdi.identifier().trim()).stream().findFirst()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .orElse(null);
        if (user == null) {
            return new OtpIssuedSdo(true, null, FORGOT_MSG, null);
        }
        String otp;
        try {
            otp = otpService.issue(user.getId(), AppStatus.OtpPurpose.RESET_PASSWORD, Map.of());
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.TOO_MANY_REQUESTS) {
                throw e;
            }
            // Đang trong 60 giây chờ: không phát mã mới, vẫn trả thông báo chung (chống dò tài khoản)
            return new OtpIssuedSdo(true, null, FORGOT_MSG, null);
        }
        return new OtpIssuedSdo(true, null, FORGOT_MSG, otpService.exposeInResponse() ? otp : null);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordSdi sdi) {
        if (sdi == null || isBlank(sdi.identifier()) || isBlank(sdi.otp()) || isBlank(sdi.newPassword())) {
            throw BusinessException.badRequest("Thiếu thông tin đặt lại mật khẩu");
        }
        if (sdi.newPassword().length() < BusinessRule.MIN_PASSWORD_LENGTH) {
            throw BusinessException.badRequest("Mật khẩu mới tối thiểu 6 ký tự");
        }
        // 400 (không 401/404) cho mọi lỗi xác thực: không lộ tài khoản, không làm frontend tự đăng xuất
        User user = userRepo.findByIdentifier(sdi.identifier().trim()).stream().findFirst()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> BusinessException.badRequest(RESET_FAILED));
        OtpRecord otp = otpService.verifyLatest(user.getId(), AppStatus.OtpPurpose.RESET_PASSWORD, sdi.otp());
        otpService.markUsed(otp);

        user.setPasswordHash(passwordEncoder.encode(sdi.newPassword()));
        // Đăng xuất mọi phiên cũ và mở khoá đăng nhập (BR-19)
        user.setTokenVersion(user.tokenVer() + 1);
        attemptLimiter.reset(user, AttemptLimiter.Kind.LOGIN);
    }

    @Override
    @Transactional
    public void logout(Long userId) {
        User user = userLookup.require(userId);
        user.setTokenVersion(user.tokenVer() + 1);
    }

    private LoginResult issue(User user) {
        String token = tokenProvider.generate(user.getId(), user.getRole(), user.tokenVer());
        return new LoginResult(AuthSdo.of(userMapper.toSdo(user)), token);
    }

    private static void validateFullName(String fullName) {
        if (fullName == null || fullName.trim().length() < BusinessRule.MIN_FULL_NAME_LENGTH) {
            throw BusinessException.badRequest("Họ tên tối thiểu 2 ký tự");
        }
    }
}
