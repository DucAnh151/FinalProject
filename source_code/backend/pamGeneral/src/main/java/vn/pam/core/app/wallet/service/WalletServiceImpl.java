package vn.pam.core.app.wallet.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.MoneyUtil;
import vn.pam.core.app.notification.model.OtpRecord;
import vn.pam.core.app.notification.service.OtpService;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.service.AttemptLimiter;
import vn.pam.core.app.user.service.LoyaltyService;
import vn.pam.core.app.user.service.UserLookup;
import vn.pam.core.app.wallet.entity.WalletTransaction;
import vn.pam.core.app.wallet.mapper.WalletMapper;
import vn.pam.core.app.wallet.model.*;
import vn.pam.core.app.wallet.repo.WalletTransactionRepo;

import java.util.Map;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private final UserLookup userLookup;
    private final WalletTransactionRepo walletTransactionRepo;
    private final WalletMapper walletMapper;
    private final LoyaltyService loyaltyService;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final AttemptLimiter attemptLimiter;

    @Override
    @Transactional(readOnly = true)
    public WalletSdo getWallet(Long userId) {
        User user = userLookup.require(userId);
        var txns = walletTransactionRepo.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(walletMapper::toSdo)
                .toList();
        return new WalletSdo(user.balance(), txns);
    }

    @Override
    @Transactional
    public OtpIssuedSdo topupInitiate(Long userId, TopupInitiateSdi sdi) {
        if (sdi.amount() == null || sdi.amount() <= 0) {
            throw BusinessException.badRequest("Thiếu thông tin nạp tiền");
        }
        if (isBlank(sdi.pin())) {
            throw BusinessException.badRequest("Vui lòng nhập mã PIN thanh toán");
        }
        User user = userLookup.require(userId);
        verifyPin(user, sdi.pin(), "Mã PIN thanh toán không đúng");

        String otp = otpService.issue(userId, AppStatus.OtpPurpose.TOPUP, Map.of("amount", sdi.amount()));
        boolean expose = otpService.exposeInResponse();
        String message = expose ? "Mã OTP đã được gửi (dev: OTP = " + otp + ")" : "Mã OTP đã được gửi";
        return new OtpIssuedSdo(true, null, message, expose ? otp : null);
    }

    @Override
    @Transactional
    public WalletBalanceSdo topupConfirm(Long userId, TopupConfirmSdi sdi) {
        if (sdi.amount() == null || sdi.amount() <= 0 || isBlank(sdi.otp())) {
            throw BusinessException.badRequest("Thiếu thông tin xác nhận");
        }
        OtpRecord otp = otpService.verifyLatest(userId, AppStatus.OtpPurpose.TOPUP, sdi.otp());
        if (otp.data().path("amount").asLong(-1) != sdi.amount()) {
            throw BusinessException.badRequest("OTP không khớp số tiền");
        }

        User user = topup(userId, sdi.amount(), "Nạp tiền vào ví");
        otpService.markUsed(otp);
        return new WalletBalanceSdo(true, user.balance(), user.tier(),
                "Đã nạp thành công " + MoneyUtil.format(sdi.amount()) + "đ vào ví!");
    }

    @Override
    @Transactional
    public User topup(Long userId, long amount, String description) {
        User user = credit(userId, amount, AppStatus.WalletTxn.TOPUP, description, null);
        loyaltyService.evaluateByTopup(user);
        return user;
    }

    @Override
    @Transactional
    public User credit(Long userId, long amount, String type, String description, Long bookingId) {
        User user = userLookup.requireForUpdate(userId);
        user.setWalletBalance(user.balance() + amount);
        record(user, type, amount, description, bookingId);
        return user;
    }

    @Override
    @Transactional
    public User debit(Long userId, long amount, String type, String description, Long bookingId) {
        User user = userLookup.requireForUpdate(userId);
        // BR-09: số dư không được âm
        if (user.balance() < amount) {
            throw BusinessException.badRequest("Số dư ví không đủ");
        }
        user.setWalletBalance(user.balance() - amount);
        record(user, type, amount, description, bookingId);
        return user;
    }

    @Override
    public void verifyPin(User user, String pin, String wrongPinMessage) {
        if (user.getPaymentPin() == null) {
            throw BusinessException.badRequest("Bạn chưa cài mật khẩu thanh toán");
        }
        // BR-19: sai 5 lần → khoá PIN 15 phút
        attemptLimiter.assertNotLocked(user, AttemptLimiter.Kind.PIN);
        // 400 thay vì 401: 401 làm frontend tự đăng xuất
        if (pin == null || !passwordEncoder.matches(pin, user.getPaymentPin())) {
            throw attemptLimiter.recordFailure(user.getId(), AttemptLimiter.Kind.PIN, HttpStatus.BAD_REQUEST, wrongPinMessage);
        }
        attemptLimiter.reset(user, AttemptLimiter.Kind.PIN);
    }

    private void record(User user, String type, long amount, String description, Long bookingId) {
        WalletTransaction t = new WalletTransaction();
        t.setUserId(user.getId());
        t.setType(type);
        t.setAmount(amount);
        t.setBalanceAfter(user.balance());
        t.setDescription(description);
        t.setBookingId(bookingId);
        walletTransactionRepo.save(t);
    }
}
