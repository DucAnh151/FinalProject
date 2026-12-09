package vn.pam.core.app.booking.model;

import vn.pam.core.app.ticket.model.TicketSdo;

import java.util.List;

/** Kết quả xác nhận đơn (thanh toán online hoặc tài xế thu tiền mặt). */
public record BookingConfirmedSdo(
        boolean success,
        Long bookingId,
        String status,
        String loyaltyTier,
        int totalTickets,
        List<TicketSdo> tickets) {
}
