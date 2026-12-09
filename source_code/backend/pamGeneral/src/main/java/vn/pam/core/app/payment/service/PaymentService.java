package vn.pam.core.app.payment.service;

import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.payment.model.*;
import vn.pam.core.app.wallet.model.WalletBalanceSdo;

public interface PaymentService {

    PaymentInitiateSdo initiate(Long userId, PaymentInitiateSdi sdi);

    BookingConfirmedSdo confirm(Long userId, PaymentConfirmSdi sdi);

    void setPin(Long userId, String pin);

    WalletBalanceSdo recharge(Long userId, RechargeSdi sdi);
}
