package vn.pam.core.app.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.wallet.repo.WalletTransactionRepo;

@Service
@RequiredArgsConstructor
public class LoyaltyServiceImpl implements LoyaltyService {

    private final WalletTransactionRepo walletTransactionRepo;

    @Override
    public void addTicketsAndEvaluate(User user, int newTickets) {
        user.setTotalTickets(user.ticketCount() + newTickets);
        evaluateByTickets(user);
    }

    @Override
    public void removeTickets(User user, int tickets) {
        // D-8: không hạ hạng VIP khi trừ vé, chỉ giữ số đếm đúng và không âm
        user.setTotalTickets(Math.max(0, user.ticketCount() - tickets));
    }

    @Override
    public void evaluateByTickets(User user) {
        // BR-07 (PYC-01): ≥ 100 vé CONFIRMED; số chuyến không còn là điều kiện
        if (user.ticketCount() >= BusinessRule.VIP_TICKET_THRESHOLD) {
            user.setLoyaltyTier(AppStatus.Loyalty.VIP);
        }
    }

    @Override
    public void evaluateByTopup(User user) {
        if (user.isVip()) {
            return;
        }
        long totalTopup = walletTransactionRepo
                .sumAmountByUserIdAndType(user.getId(), AppStatus.WalletTxn.TOPUP).longValue();
        if (totalTopup >= BusinessRule.VIP_TOPUP_THRESHOLD) {
            user.setLoyaltyTier(AppStatus.Loyalty.VIP);
        }
    }
}
