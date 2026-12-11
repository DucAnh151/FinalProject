package vn.pam.core.app.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.model.PageSdo;
import vn.pam.common.util.PageUtil;
import vn.pam.core.app.admin.mapper.AdminMapper;
import vn.pam.core.app.admin.model.AdminBookingSdo;
import vn.pam.core.app.admin.model.AdminOverviewSdo;
import vn.pam.core.app.admin.model.AdminPaymentSdo;
import vn.pam.core.app.admin.model.AdminStatsSdo;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.fleet.repo.OperatorRepo;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.payment.repo.PaymentRepo;
import vn.pam.core.app.payment.repo.RefundRepo;
import vn.pam.core.app.trip.repo.TripRepo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminReportServiceImpl implements AdminReportService {

    private static final int REVENUE_DAYS = 30;

    private final BookingRepo bookingRepo;
    private final PaymentRepo paymentRepo;
    private final RefundRepo refundRepo;
    private final OperatorRepo operatorRepo;
    private final TripRepo tripRepo;
    private final AdminMapper adminMapper;

    @Override
    @Transactional(readOnly = true)
    public PageSdo<AdminBookingSdo> bookings(Integer page, Integer size, String q, String status) {
        int p = PageUtil.page(page);
        int s = PageUtil.size(size);
        Page<Booking> result = bookingRepo.searchForAdmin(PageUtil.orEmpty(status), PageUtil.likePattern(q), PageUtil.of(p, s));
        return PageSdo.of(result, result.map(adminMapper::toBooking).getContent(), p, s);
    }

    @Override
    @Transactional(readOnly = true)
    public PageSdo<AdminPaymentSdo> payments(Integer page, Integer size, String q, String status) {
        int p = PageUtil.page(page);
        int s = PageUtil.size(size);
        Page<Payment> result = paymentRepo.searchForAdmin(PageUtil.orEmpty(status), PageUtil.likePattern(q), PageUtil.of(p, s));
        return PageSdo.of(result, result.map(adminMapper::toPayment).getContent(), p, s);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStatsSdo stats() {
        Instant since = Instant.now().minus(REVENUE_DAYS, ChronoUnit.DAYS);

        Map<String, Long> byStatus = new HashMap<>();
        for (Object[] row : bookingRepo.countGroupByStatus()) {
            byStatus.put((String) row[0], ((Number) row[1]).longValue());
        }
        long totalBookings = byStatus.values().stream().mapToLong(Long::longValue).sum();

        var summary = new AdminStatsSdo.Summary(
                netRevenue(),
                paymentRepo.countByStatus(AppStatus.Payment.SUCCESS),
                totalBookings,
                byStatus.getOrDefault(AppStatus.Booking.CONFIRMED, 0L),
                byStatus.getOrDefault(AppStatus.Booking.PENDING, 0L),
                byStatus.getOrDefault(AppStatus.Booking.CANCELLED, 0L),
                byStatus.getOrDefault(AppStatus.Booking.COMPLETED, 0L));
        return new AdminStatsSdo(paymentRepo.revenueByDaySince(since), summary);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOverviewSdo overview() {
        return new AdminOverviewSdo(operatorRepo.count(), tripRepo.count(), bookingRepo.count(), netRevenue());
    }

    /** Doanh thu = thanh toán SUCCESS trừ các khoản đã hoàn (refunds COMPLETED) — PYC-02. */
    private long netRevenue() {
        return paymentRepo.sumAmountByStatus(AppStatus.Payment.SUCCESS).longValue()
                - refundRepo.sumAmountByStatus(AppStatus.RefundStatus.COMPLETED).longValue();
    }
}
