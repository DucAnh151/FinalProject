package vn.pam.core.app.admin.model;

import vn.pam.core.app.payment.model.RevenueByDaySdo;

import java.util.List;

public record AdminStatsSdo(List<RevenueByDaySdo> revenueByDay, Summary summary) {

    public record Summary(
            long totalRevenue,
            long successCount,
            long totalBookings,
            long confirmedBookings,
            long pendingBookings,
            long cancelledBookings,
            long completedBookings) {
    }
}
