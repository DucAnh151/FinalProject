package vn.pam.core.app.user.service;

import vn.pam.core.app.user.model.*;

public interface AuthService {

    AuthSdo register(RegisterSdi sdi);

    AuthSdo login(LoginSdi sdi);

    AuthSdo updateProfile(Long userId, ProfileSdi sdi);

    void changePassword(Long userId, ChangePasswordSdi sdi);

    AuthSdo updateAvatar(Long userId, String avatarUrl);

    UserSdo me(Long userId);
}
