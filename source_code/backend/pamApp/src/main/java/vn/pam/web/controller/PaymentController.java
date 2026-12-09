package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.SuccessSdo;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.payment.model.*;
import vn.pam.core.app.payment.service.PaymentService;
import vn.pam.core.app.wallet.model.WalletBalanceSdo;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Thanh toán PIN + OTP, tiền mặt, PIN thanh toán")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final CurrentUser currentUser;

    // POST /api/payments/initiate
    @PostMapping("/initiate")
    @Operation(summary = "Bước 1: CASH → chờ tài xế; online/ví → kiểm PIN rồi sinh OTP")
    public PaymentInitiateSdo initiate(@RequestBody PaymentInitiateSdi sdi) {
        return paymentService.initiate(currentUser.assertSelf(sdi.userId()), sdi);
    }

    // POST /api/payments/confirm
    @PostMapping("/confirm")
    @Operation(summary = "Bước 2: xác nhận OTP → trừ ví (nếu WALLET) → xuất vé QR")
    public BookingConfirmedSdo confirm(@RequestBody PaymentConfirmSdi sdi) {
        return paymentService.confirm(currentUser.assertSelf(sdi.userId()), sdi);
    }

    // POST /api/payments/set-pin
    @PostMapping("/set-pin")
    @Operation(summary = "Cài PIN thanh toán 6 số (BR-11, BR-17)")
    public SuccessSdo setPin(@RequestBody SetPinSdi sdi) {
        paymentService.setPin(currentUser.assertSelf(sdi.userId()), sdi.pin());
        return SuccessSdo.ok("Đã cài mật khẩu thanh toán");
    }

    // POST /api/payments/recharge
    @PostMapping("/recharge")
    @Operation(summary = "Nạp tiền giả lập vào ví (không qua OTP)")
    public WalletBalanceSdo recharge(@RequestBody RechargeSdi sdi) {
        return paymentService.recharge(currentUser.assertSelf(sdi.userId()), sdi);
    }
}
