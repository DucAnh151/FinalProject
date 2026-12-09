package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.wallet.model.*;
import vn.pam.core.app.wallet.service.WalletService;

@RestController
@RequestMapping("/api/wallet")
@Tag(name = "Wallet", description = "Số dư ví, lịch sử giao dịch, nạp tiền qua OTP")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final CurrentUser currentUser;

    // GET /api/wallet/{userId}
    @GetMapping("/{userId}")
    @Operation(summary = "Số dư + 50 giao dịch gần nhất")
    public WalletSdo getWallet(@PathVariable Long userId) {
        return walletService.getWallet(currentUser.assertSelfOrAdmin(userId));
    }

    // POST /api/wallet/topup/initiate
    @PostMapping("/topup/initiate")
    @Operation(summary = "Nạp tiền bước 1: kiểm PIN → sinh OTP")
    public OtpIssuedSdo topupInitiate(@RequestBody TopupInitiateSdi sdi) {
        return walletService.topupInitiate(currentUser.assertSelf(sdi.userId()), sdi);
    }

    // POST /api/wallet/topup/confirm
    @PostMapping("/topup/confirm")
    @Operation(summary = "Nạp tiền bước 2: xác nhận OTP → cộng ví, xét VIP (BR-07)")
    public WalletBalanceSdo topupConfirm(@RequestBody TopupConfirmSdi sdi) {
        return walletService.topupConfirm(currentUser.assertSelf(sdi.userId()), sdi);
    }
}
