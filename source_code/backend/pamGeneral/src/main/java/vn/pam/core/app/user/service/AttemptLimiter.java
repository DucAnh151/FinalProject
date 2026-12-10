package vn.pam.core.app.user.service;

import org.springframework.http.HttpStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.core.app.user.entity.User;

/** BR-19: đếm số lần nhập sai mật khẩu / PIN, khoá tạm 15 phút sau 5 lần sai liên tiếp. */
public interface AttemptLimiter {

    enum Kind { LOGIN, PIN }

    /** Đang trong thời gian khoá → ném 429. Gọi TRƯỚC khi kiểm mật khẩu/PIN để không lộ đúng/sai. */
    void assertNotLocked(User user, Kind kind);

    /**
     * Ghi 1 lần sai trong transaction riêng (không bị rollback theo lỗi của caller).
     * Trả về lỗi để caller ném: {@code wrongStatus} kèm số lần còn lại, hoặc 429 nếu vừa bị khoá.
     * Không gọi khi transaction hiện tại đã khoá dòng user (SELECT ... FOR UPDATE) — sẽ chờ khoá.
     */
    BusinessException recordFailure(Long userId, Kind kind, HttpStatus wrongStatus, String wrongMessage);

    /** Nhập đúng → xoá bộ đếm. {@code user} phải là entity đang được quản lý trong transaction của caller. */
    void reset(User user, Kind kind);

    /** Admin mở khoá sớm: xoá mọi khoá + bộ đếm. */
    void unlockAll(User user);
}
