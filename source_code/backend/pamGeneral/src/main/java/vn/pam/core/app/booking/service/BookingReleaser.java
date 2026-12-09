package vn.pam.core.app.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.payment.repo.PaymentRepo;
import vn.pam.core.app.ticket.repo.TicketRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;

import java.util.List;

/**
 * Hủy đơn: vé → CANCELLED, payment chờ → FAILED, ghế → AVAILABLE, đơn → CANCELLED.
 * Dùng chung cho khách hủy và job hết hạn giữ ghế. Phải gọi trong transaction.
 */
@Component
@RequiredArgsConstructor
public class BookingReleaser {

    private final TicketRepo ticketRepo;
    private final PaymentRepo paymentRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;

    public void release(Booking booking) {
        ticketRepo.updateStatusByBooking(booking.getId(), AppStatus.Ticket.CANCELLED);
        paymentRepo.updateStatusByBooking(booking.getId(), AppStatus.Payment.PENDING, AppStatus.Payment.FAILED);
        List<Long> seatIds = booking.getBookingSeats().stream().map(BookingSeat::getSeatId).toList();
        if (!seatIds.isEmpty()) {
            tripSeatStatusRepo.setStatus(booking.getTripId(), seatIds, AppStatus.Seat.AVAILABLE);
        }
        booking.setStatus(AppStatus.Booking.CANCELLED);
        booking.setExpiresAt(null);
    }
}
