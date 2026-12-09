package vn.pam.core.app.user.service;

import vn.pam.core.app.user.entity.User;

/** BR-07: điều kiện lên hạng VIP_CUSTOMER. */
public interface LoyaltyService {

    /** Cộng số vé vừa xuất rồi xét VIP theo số vé / số chuyến. */
    void addTicketsAndEvaluate(User user, int newTickets);

    /** Xét VIP theo số chuyến đã hoàn thành. */
    void evaluateByTrips(User user);

    /** Xét VIP theo tổng tiền nạp tích lũy. */
    void evaluateByTopup(User user);
}
