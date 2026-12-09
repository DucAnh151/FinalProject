package vn.pam.core.app.wallet.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.wallet.entity.WalletTransaction;
import vn.pam.core.app.wallet.model.WalletTxnSdo;

@Component
public class WalletMapper {

    public WalletTxnSdo toSdo(WalletTransaction t) {
        return new WalletTxnSdo(
                t.getId(),
                t.getType(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getDescription(),
                t.getBookingId(),
                t.getCreatedAt());
    }
}
