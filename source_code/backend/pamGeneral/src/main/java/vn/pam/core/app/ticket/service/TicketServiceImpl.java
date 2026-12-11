package vn.pam.core.app.ticket.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.DateUtil;
import vn.pam.config.security.AuthUser;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.ticket.entity.Ticket;
import vn.pam.core.app.ticket.model.CheckInSdo;
import vn.pam.core.app.ticket.repo.TicketRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.mapper.TripMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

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

        // PYC-03: chỉ soát chuyến khởi hành trong khoảng hôm nay (giờ VN) ± 12 giờ
        Instant from = DateUtil.startOfVnToday().minus(BusinessRule.CHECKIN_WINDOW_HOURS, ChronoUnit.HOURS);
        Instant to = DateUtil.startOfVnToday().plus(1, ChronoUnit.DAYS).plus(BusinessRule.CHECKIN_WINDOW_HOURS, ChronoUnit.HOURS);
        if (trip.getDepartureTime().isBefore(from) || !trip.getDepartureTime().isBefore(to)) {
            throw BusinessException.badRequest("Vé không thuộc chuyến khởi hành trong thời gian soát vé (hôm nay ± 12 giờ)");
        }

        // PYC-03: đổi trạng thái có điều kiện (khoá dòng) — hai lần quét đồng thời chỉ một lần thành công
        Instant now = Instant.now();
        int updated = ticketRepo.markUsedIfIssued(ticket.getId(), AppStatus.Ticket.ISSUED, AppStatus.Ticket.USED,
                now, checker.id());
        if (updated == 0) {
            throw BusinessException.badRequest("Vé đã được sử dụng");
        }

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
