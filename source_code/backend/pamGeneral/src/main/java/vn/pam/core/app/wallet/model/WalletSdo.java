package vn.pam.core.app.wallet.model;

import java.util.List;

public record WalletSdo(long balance, List<WalletTxnSdo> transactions) {
}
