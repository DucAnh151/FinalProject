package vn.pam.core.app.admin.service;

import vn.pam.common.model.PatchBody;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.wallet.model.WalletBalanceSdo;

import java.util.List;

/** BR-14: Admin chỉ thao tác trên tài khoản CUSTOMER / DRIVER. */
public interface AdminUserService {

    List<AdminUserSdo> list(String role);

    AdminUserSdo create(AdminUserSdi sdi);

    AdminUserSdo update(Long userId, PatchBody body);

    void resetPassword(Long userId, String newPassword);

    UserRoleSdo changeRole(Long userId, String role);

    WalletBalanceSdo topup(Long userId, Long amount);

    UserTierSdo upgradeVip(Long userId);

    void delete(Long userId);
}
