package vn.pam.core.app.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.booking.mapper.BookingMapper;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.notification.service.NotificationService;
import vn.pam.core.app.ticket.entity.Ticket;
import vn.pam.core.app.ticket.repo.TicketRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.service.LoyaltyService;
import vn.pam.core.app.user.service.UserLookup;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingConfirmServiceImpl implements BookingConfirmService {

    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final TicketRepo ticketRepo;
    private final UserLookup userLookup;
    private final LoyaltyService loyaltyService;
    private final BookingMapper bookingMapper;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public BookingConfirmedSdo confirmAndIssueTickets(Booking booking, String paymentMethod) {
        List<BookingSeat> seats = booking.getBookingSeats();
        if (seats.isEmpty() || !seats.stream().allMatch(BookingSeat::hasPassenger)) {
            throw BusinessException.badRequest("Thiếu thông tin hành khách");
        }

        tripSeatStatusRepo.setStatus(booking.getTripId(),
                seats.stream().map(BookingSeat::getSeatId).toList(), AppStatus.Seat.CONFIRMED);

        long now = System.currentTimeMillis();
        List<Ticket> tickets = seats.stream().map(bs -> {
            Ticket t = new Ticket();
            t.setBookingId(booking.getId());
            t.setBookingSeatId(bs.getId());
            t.setQrCode("PAM-" + booking.getId() + "-" + bs.getSeatId() + "-" + now);
            t.setStatus(AppStatus.Ticket.ISSUED);
            return t;
        }).toList();
        ticketRepo.saveAll(tickets);

        booking.setStatus(AppStatus.Booking.CONFIRMED);
        booking.setExpiresAt(null);
        booking.setPaymentMethod(paymentMethod != null ? paymentMethod : AppStatus.PaymentMethod.ONLINE);

        // BR-07: cộng số vé, đủ ngưỡng thì lên VIP
        User user = userLookup.requireForUpdate(booking.getUserId());
        loyaltyService.addTicketsAndEvaluate(user, seats.size());

        notificationService.notifyUser(booking.getUserId(), AppStatus.NotificationType.BOOKING_CONFIRMED,
                "Vé đã được xác nhận",
                "Đơn đặt vé #" + booking.getId() + " (" + seats.size() + " ghế) đã được xác nhận. "
                        + "Bạn có thể xem mã QR trong mục Vé của tôi.");

        return new BookingConfirmedSdo(true, booking.getId(), AppStatus.Booking.CONFIRMED,
                user.tier(), user.ticketCount(), tickets.stream().map(bookingMapper::toTicket).toList());
    }
}
