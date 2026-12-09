package vn.pam.core.app.wallet.service;

import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.wallet.model.*;

public interface WalletService {

    WalletSdo getWallet(Long userId);

    OtpIssuedSdo topupInitiate(Long userId, TopupInitiateSdi sdi);

    WalletBalanceSdo topupConfirm(Long userId, TopupConfirmSdi sdi);

    /** Nạp tiền: cộng ví + ghi TOPUP + xét VIP theo tổng nạp (BR-07). */
    User topup(Long userId, long amount, String description);

    /** Cộng ví (hoàn tiền...). Phải gọi trong transaction. */
    User credit(Long userId, long amount, String type, String description, Long bookingId);

    /** Trừ ví, không cho âm (BR-09). Phải gọi trong transaction. */
    User debit(Long userId, long amount, String type, String description, Long bookingId);

    /** Kiểm tra PIN thanh toán (BR-11). */
    void verifyPin(User user, String pin, String wrongPinMessage);
}
