package vn.pam.core.app.booking.mapper;

import org.springframework.stereotype.Component;
import vn.pam.common.util.MoneyUtil;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.booking.model.MyBookingSdo;
import vn.pam.core.app.review.entity.Review;
import vn.pam.core.app.ticket.entity.Ticket;
import vn.pam.core.app.ticket.model.TicketSdo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.mapper.TripMapper;

import java.util.List;

@Component
public class BookingMapper {

    public TicketSdo toTicket(Ticket t) {
        return new TicketSdo(t.getId(), t.getQrCode(), t.getStatus());
    }

    public MyBookingSdo toMyBooking(Booking b, boolean canComplain) {
        Trip trip = b.getTrip();
        String origin = TripMapper.origin(trip);
        String destination = TripMapper.destination(trip);
        List<BookingSeat> seats = b.getBookingSeats();
        Review review = b.getReviews().isEmpty() ? null : b.getReviews().get(0);
        double pricePerSeat = (double) b.getTotalAmount() / Math.max(seats.size(), 1);

        return new MyBookingSdo(
                b.getId(),
                b.getId(),
                b.getTripId(),
                b.getStatus(),
                b.getTotalAmount(),
                b.getExpiresAt(),
                b.getCreatedAt(),
                origin,
                destination,
                trip.getDepartureTime(),
                trip.getStatus(),
                review != null,
                review != null ? new MyBookingSdo.ReviewBrief(review.getRating(), review.getComment()) : null,
                new MyBookingSdo.TripBrief(trip.getId(), origin, destination, trip.getDepartureTime(),
                        MoneyUtil.compact(pricePerSeat)),
                seats.stream().map(bs -> bs.getSeat().getSeatName()).toList(),
                seats.stream().map(bs -> new MyBookingSdo.SeatDetail(
                        bs.getId(), bs.getSeatId(), bs.getSeat().getSeatName(),
                        bs.getPassengerName(), bs.getPassengerPhone())).toList(),
                b.getTickets().stream().map(this::toTicket).toList(),
                canComplain);
    }
}
