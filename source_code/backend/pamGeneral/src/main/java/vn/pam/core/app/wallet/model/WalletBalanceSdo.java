package vn.pam.core.app.wallet.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WalletBalanceSdo(Boolean success, long walletBalance, String loyaltyTier, String message) {
}
