package vn.pam.core.app.wallet.model;

import java.time.Instant;

public record WalletTxnSdo(
        Long id,
        String type,
        long amount,
        long balanceAfter,
        String description,
        Long bookingId,
        Instant createdAt) {
}
