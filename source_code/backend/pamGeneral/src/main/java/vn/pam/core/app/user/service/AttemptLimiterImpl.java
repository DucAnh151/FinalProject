package vn.pam.core.app.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.DateUtil;
import vn.pam.core.app.user.entity.User;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AttemptLimiterImpl implements AttemptLimiter {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm").withZone(DateUtil.VN_ZONE);

    private final UserLookup userLookup;

    @Override
    public void assertNotLocked(User user, Kind kind) {
        Instant until = lockedUntil(user, kind);
        if (until != null && Instant.now().isBefore(until)) {
            throw lockedError(kind, until);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public BusinessException recordFailure(Long userId, Kind kind, HttpStatus wrongStatus, String wrongMessage) {
        User user = userLookup.requireForUpdate(userId);
        // Dòng user đã khoá + đọc lại: request song song đã khoá tài khoản trước đó thì không đếm thêm
        Instant lockedUntil = lockedUntil(user, kind);
        if (lockedUntil != null && Instant.now().isBefore(lockedUntil)) {
            return lockedError(kind, lockedUntil);
        }
        int failed = failedCount(user, kind) + 1;
        if (failed >= BusinessRule.MAX_FAILED_ATTEMPTS) {
            Instant until = Instant.now().plus(BusinessRule.LOCK_MINUTES, ChronoUnit.MINUTES);
            setState(user, kind, 0, until);
            return lockedError(kind, until);
        }
        setState(user, kind, failed, lockedUntil(user, kind));
        int remaining = BusinessRule.MAX_FAILED_ATTEMPTS - failed;
        return new BusinessException(wrongStatus, wrongMessage + " (còn " + remaining + " lần thử)");
    }

    @Override
    public void reset(User user, Kind kind) {
        if (failedCount(user, kind) != 0 || lockedUntil(user, kind) != null) {
            setState(user, kind, 0, null);
        }
    }

    @Override
    public void unlockAll(User user) {
        setState(user, Kind.LOGIN, 0, null);
        setState(user, Kind.PIN, 0, null);
    }

    private static BusinessException lockedError(Kind kind, Instant until) {
        String what = kind == Kind.LOGIN ? "Tài khoản" : "Mật khẩu thanh toán";
        return BusinessException.tooManyRequests(what + " tạm khóa do nhập sai quá "
                + BusinessRule.MAX_FAILED_ATTEMPTS + " lần. Thử lại sau " + HH_MM.format(until)
                + " hoặc liên hệ quản trị viên");
    }

    private static int failedCount(User user, Kind kind) {
        Integer v = kind == Kind.LOGIN ? user.getFailedLoginCount() : user.getFailedPinCount();
        return v != null ? v : 0;
    }

    private static Instant lockedUntil(User user, Kind kind) {
        return kind == Kind.LOGIN ? user.getLoginLockedUntil() : user.getPinLockedUntil();
    }

    private static void setState(User user, Kind kind, int failed, Instant until) {
        if (kind == Kind.LOGIN) {
            user.setFailedLoginCount(failed);
            user.setLoginLockedUntil(until);
        } else {
            user.setFailedPinCount(failed);
            user.setPinLockedUntil(until);
        }
    }
}
