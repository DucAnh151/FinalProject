package vn.pam.core.app.admin.service;

import vn.pam.common.model.PageSdo;
import vn.pam.common.model.PatchBody;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.wallet.model.WalletBalanceSdo;

/** BR-14: Admin chỉ thao tác trên tài khoản CUSTOMER / DRIVER. */
public interface AdminUserService {

    /** Phân trang + tìm kiếm (PYC-01 §3.7); role / status (ACTIVE|INACTIVE) rỗng = bỏ lọc. */
    PageSdo<AdminUserSdo> list(Integer page, Integer size, String q, String role, String status);

    AdminUserSdo create(AdminUserSdi sdi);

    AdminUserSdo update(Long userId, PatchBody body);

    void resetPassword(Long userId, String newPassword);

    UserRoleSdo changeRole(Long userId, String role);

    WalletBalanceSdo topup(Long userId, Long amount);

    UserTierSdo upgradeVip(Long userId);

    void delete(Long userId);

    /** BR-19: mở khoá sớm (đăng nhập + PIN) cho user bị khoá tạm do nhập sai. */
    AdminUserSdo unlock(Long userId);
}
