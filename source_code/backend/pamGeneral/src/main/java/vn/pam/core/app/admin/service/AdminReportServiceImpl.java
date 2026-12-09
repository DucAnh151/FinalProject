package vn.pam.core.app.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.admin.mapper.AdminMapper;
import vn.pam.core.app.admin.model.AdminBookingSdo;
import vn.pam.core.app.admin.model.AdminPaymentSdo;
import vn.pam.core.app.admin.model.AdminStatsSdo;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.payment.repo.PaymentRepo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminReportServiceImpl implements AdminReportService {

    private static final int REVENUE_DAYS = 30;

    private final BookingRepo bookingRepo;
    private final PaymentRepo paymentRepo;
    private final AdminMapper adminMapper;

    @Override
    @Transactional(readOnly = true)
    public List<AdminBookingSdo> bookings() {
        return bookingRepo.findTop200ByOrderByCreatedAtDesc().stream().map(adminMapper::toBooking).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminPaymentSdo> payments() {
        return paymentRepo.findTop100ByOrderByIdDesc().stream().map(adminMapper::toPayment).toList();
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
                paymentRepo.sumAmountByStatus(AppStatus.Payment.SUCCESS).longValue(),
                paymentRepo.countByStatus(AppStatus.Payment.SUCCESS),
                totalBookings,
                byStatus.getOrDefault(AppStatus.Booking.CONFIRMED, 0L),
                byStatus.getOrDefault(AppStatus.Booking.PENDING, 0L),
                byStatus.getOrDefault(AppStatus.Booking.CANCELLED, 0L),
                byStatus.getOrDefault(AppStatus.Booking.COMPLETED, 0L));
        return new AdminStatsSdo(paymentRepo.revenueByDaySince(since), summary);
    }
}
