package vn.pam.core.app.booking.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import vn.pam.core.app.ticket.model.TicketSdo;

import java.time.Instant;
import java.util.List;

public record MyBookingSdo(
        Long id,
        Long bookingId,
        Long tripId,
        String status,
        int totalAmount,
        Instant expiresAt,
        Instant createdAt,
        String origin,
        String destination,
        Instant departure,
        String tripStatus,
        @JsonProperty("hasReview") boolean hasReview,
        ReviewBrief review,
        TripBrief trip,
        List<String> seats,
        List<SeatDetail> seatDetails,
        List<TicketSdo> tickets,
        /** PYC-03 D-10: UI hiện nút khiếu nại khi true (đơn chưa có khiếu nại PENDING và thuộc 1 trong 3 trường hợp BR-20). */
        boolean canComplain) {

    public record ReviewBrief(Integer rating, String comment) {
    }

    public record TripBrief(Long id, String origin, String destination, Instant departureTime, Number price) {
    }

    public record SeatDetail(Long bookingSeatId, Long seatId, String seatName, String passengerName, String passengerPhone) {
    }
}
