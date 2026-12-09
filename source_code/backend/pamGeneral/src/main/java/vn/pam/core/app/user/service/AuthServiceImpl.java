package vn.pam.core.app.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.config.security.jwt.JwtTokenProvider;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.mapper.UserMapper;
import vn.pam.core.app.user.model.*;
import vn.pam.core.app.user.repo.UserRepo;

import static vn.pam.common.util.TextUtil.isBlank;
import static vn.pam.common.util.TextUtil.trimToNull;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String DUPLICATE_MSG = "Số điện thoại hoặc email đã được sử dụng";

    private final UserRepo userRepo;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UserLookup userLookup;

    @Override
    @Transactional
    public AuthSdo register(RegisterSdi sdi) {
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

        return AuthSdo.of(userMapper.toSdo(user, tokenProvider.generate(user.getId(), user.getRole())));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthSdo login(LoginSdi sdi) {
        if (isBlank(sdi.identifier()) || isBlank(sdi.password())) {
            throw BusinessException.badRequest("Vui lòng nhập tài khoản và mật khẩu");
        }
        User user = userRepo.findByIdentifier(sdi.identifier().trim()).stream().findFirst()
                .orElseThrow(() -> BusinessException.unauthorized("Tài khoản không tồn tại"));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw BusinessException.forbidden("Tài khoản đã bị khóa");
        }
        if (user.getPasswordHash() == null || !passwordEncoder.matches(sdi.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("Mật khẩu không đúng");
        }
        return AuthSdo.of(userMapper.toSdo(user, tokenProvider.generate(user.getId(), user.getRole())));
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
        user.setAvatarUrl(trimToNull(sdi.avatarUrl()));
        return AuthSdo.of(userMapper.toSdo(user));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordSdi sdi) {
        if (isBlank(sdi.currentPassword()) || isBlank(sdi.newPassword())) {
            throw BusinessException.badRequest("Thiếu thông tin mật khẩu");
        }
        if (sdi.newPassword().length() < BusinessRule.MIN_PASSWORD_LENGTH) {
            throw BusinessException.badRequest("Mật khẩu mới tối thiểu 6 ký tự");
        }
        User user = userLookup.require(userId);
        // 400 thay vì 401: 401 làm frontend tự đăng xuất
        if (user.getPasswordHash() == null || !passwordEncoder.matches(sdi.currentPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("Mật khẩu hiện tại không đúng");
        }
        user.setPasswordHash(passwordEncoder.encode(sdi.newPassword()));
    }

    @Override
    @Transactional
    public AuthSdo updateAvatar(Long userId, String avatarUrl) {
        User user = userLookup.require(userId);
        user.setAvatarUrl(trimToNull(avatarUrl));
        return AuthSdo.of(userMapper.toSdo(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserSdo me(Long userId) {
        return userMapper.toSdo(userLookup.require(userId));
    }

    private static void validateFullName(String fullName) {
        if (fullName == null || fullName.trim().length() < BusinessRule.MIN_FULL_NAME_LENGTH) {
            throw BusinessException.badRequest("Họ tên tối thiểu 2 ký tự");
        }
    }
}
