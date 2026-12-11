package vn.pam.core.app.user.service;

import vn.pam.core.app.user.entity.User;

/** BR-07: điều kiện lên hạng VIP_CUSTOMER. */
public interface LoyaltyService {

    /** Cộng số vé vừa xuất rồi xét VIP theo số vé. */
    void addTicketsAndEvaluate(User user, int newTickets);

    /** PYC-02 D-8: huỷ vé / hoàn tiền khiếu nại → trừ lại số vé (không âm). Đã lên VIP thì không hạ hạng. */
    void removeTickets(User user, int tickets);

    /** Xét VIP theo số vé CONFIRMED (≥ 100). */
    void evaluateByTickets(User user);

    /** Xét VIP theo tổng tiền nạp tích lũy. */
    void evaluateByTopup(User user);
}
