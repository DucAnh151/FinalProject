package vn.pam.core.app.ticket.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.config.security.AuthUser;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.ticket.entity.Ticket;
import vn.pam.core.app.ticket.model.CheckInSdo;
import vn.pam.core.app.ticket.repo.TicketRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.mapper.TripMapper;

import java.time.Instant;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final TicketRepo ticketRepo;

    @Override
    @Transactional
    public CheckInSdo checkIn(String qrCode, AuthUser checker) {
        if (isBlank(qrCode)) {
            throw BusinessException.badRequest("Thiếu mã QR");
        }
        Ticket ticket = ticketRepo.findByQrCode(qrCode.trim())
                .orElseThrow(() -> BusinessException.notFound("Mã QR không tồn tại"));
        if (AppStatus.Ticket.USED.equals(ticket.getStatus())) {
            throw BusinessException.badRequest("Vé đã được sử dụng");
        }
        if (AppStatus.Ticket.CANCELLED.equals(ticket.getStatus())) {
            throw BusinessException.badRequest("Vé đã bị hủy");
        }
        Trip trip = ticket.getBooking().getTrip();
        // Tài xế chỉ soát vé chuyến mình được phân công
        if (checker.isDriver() && !checker.id().equals(trip.getAssignedDriverId())) {
            throw BusinessException.forbidden("Bạn không được phân công chuyến này");
        }

        ticket.setStatus(AppStatus.Ticket.USED);
        ticket.setCheckedInAt(Instant.now());
        ticket.setCheckedInBy(checker.id());

        BookingSeat seat = ticket.getBookingSeat();
        return new CheckInSdo(
                seat.getPassengerName(),
                seat.getPassengerPhone(),
                seat.getSeat().getSeatName(),
                TripMapper.origin(trip),
                TripMapper.destination(trip),
                trip.getDepartureTime(),
                ticket.getQrCode());
    }
}
