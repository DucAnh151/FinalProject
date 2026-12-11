package vn.pam.core.app.driver.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.config.security.AuthUser;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.BookingSeat;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.booking.service.BookingConfirmService;
import vn.pam.core.app.booking.service.BookingExpiryService;
import vn.pam.core.app.driver.model.*;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.payment.repo.PaymentRepo;
import vn.pam.core.app.route.entity.RouteStop;
import vn.pam.core.app.ticket.entity.Ticket;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.mapper.TripMapper;
import vn.pam.core.app.trip.repo.TripRepo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DriverServiceImpl implements DriverService {

    private static final List<String> ACTIVE_STATUSES = List.of(AppStatus.Booking.CONFIRMED, AppStatus.Booking.PENDING);
    private static final String NOT_ASSIGNED = "Bạn không được phân công chuyến này";
    private static final String NO_STOP = "—";

    private final TripRepo tripRepo;
    private final BookingRepo bookingRepo;
    private final PaymentRepo paymentRepo;
    private final BookingConfirmService bookingConfirmService;
    private final BookingExpiryService bookingExpiryService;

    @Override
    @Transactional(readOnly = true)
    public List<DriverTripSdo> trips(Long driverId) {
        // D-12: chỉ chuyến khởi hành từ 30 ngày trước trở đi
        Instant from = Instant.now().minus(BusinessRule.DRIVER_TRIPS_LOOKBACK_DAYS, ChronoUnit.DAYS);
        List<Trip> trips = tripRepo.findByAssignedDriverIdAndDepartureTimeGreaterThanEqualOrderByDepartureTimeAsc(driverId, from);
        if (trips.isEmpty()) {
            return List.of();
        }
        Map<Long, Integer> passengersByTrip = new HashMap<>();
        bookingRepo.findByTripIdInAndStatusIn(trips.stream().map(Trip::getId).toList(), ACTIVE_STATUSES).stream()
                .filter(DriverServiceImpl::isOnManifest)
                .forEach(b -> passengersByTrip.merge(b.getTripId(), b.getBookingSeats().size(), Integer::sum));

        return trips.stream().map(t -> new DriverTripSdo(
                t.getId(),
                TripMapper.origin(t),
                TripMapper.destination(t),
                t.getOperator().getName(),
                t.getVehicle().getVehicleType().getName(),
                t.getDepartureTime(),
                t.getArrivalTime(),
                t.getStatus(),
                passengersByTrip.getOrDefault(t.getId(), 0))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ManifestSdo manifest(Long tripId, AuthUser viewer) {
        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy chuyến xe"));
        if (viewer.isDriver() && !viewer.id().equals(trip.getAssignedDriverId())) {
            throw BusinessException.forbidden(NOT_ASSIGNED);
        }

        List<ManifestItemSdo> manifest = new ArrayList<>();
        List<CashPendingSdo> cashPending = new ArrayList<>();
        for (Booking b : bookingRepo.findByTripIdAndStatusIn(tripId, ACTIVE_STATUSES)) {
            if (!isOnManifest(b)) {
                continue;
            }
            if (b.isCashPending()) {
                cashPending.add(new CashPendingSdo(b.getId(), b.getTotalAmount(), b.getBookingSeats().size()));
            }
            Map<Long, Ticket> ticketBySeat = b.getTickets().stream()
                    .collect(Collectors.toMap(Ticket::getBookingSeatId, Function.identity(), (a, c) -> a));
            for (BookingSeat bs : b.getBookingSeats()) {
                manifest.add(toManifestItem(b, bs, ticketBySeat.get(bs.getId())));
            }
        }
        manifest.sort(Comparator.comparing(ManifestItemSdo::floor, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ManifestItemSdo::seatName));
        return new ManifestSdo(tripId, manifest, cashPending);
    }

    @Override
    @Transactional
    public BookingConfirmedSdo confirmCash(Long bookingId, Long driverId) {
        Booking booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn đặt vé"));
        if (!booking.isCashPending()) {
            throw BusinessException.badRequest("Đơn không ở trạng thái chờ xác nhận tiền mặt");
        }
        Payment payment = paymentRepo
                .findByBookingIdAndGatewayAndStatus(bookingId, AppStatus.Gateway.CASH, AppStatus.Payment.PENDING)
                .stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy giao dịch tiền mặt"));
        // BR-10: chỉ tài xế được phân công chuyến mới xác nhận tiền mặt
        if (!driverId.equals(booking.getTrip().getAssignedDriverId())) {
            throw BusinessException.forbidden(NOT_ASSIGNED);
        }
        // Tài xế thu tiền lúc lên xe nên không đòi "chưa khởi hành", chỉ chặn chuyến đã kết thúc/hủy
        String tripStatus = booking.getTrip().getStatus();
        if (!AppStatus.Trip.OPEN.equals(tripStatus) && !AppStatus.Trip.CLOSED.equals(tripStatus)) {
            throw BusinessException.badRequest("Chuyến xe đã kết thúc hoặc bị hủy, không thể xác nhận tiền mặt");
        }

        payment.setStatus(AppStatus.Payment.SUCCESS);
        payment.setPaidAt(Instant.now());
        return bookingConfirmService.confirmAndIssueTickets(booking, AppStatus.PaymentMethod.CASH);
    }

    @Override
    @Transactional
    public TripStatusSdo completeTrip(Long tripId, Long driverId) {
        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy chuyến xe"));
        if (!driverId.equals(trip.getAssignedDriverId())) {
            throw BusinessException.forbidden(NOT_ASSIGNED);
        }
        if (!AppStatus.Trip.OPEN.equals(trip.getStatus()) && !AppStatus.Trip.CLOSED.equals(trip.getStatus())) {
            throw BusinessException.badRequest("Chuyến không ở trạng thái có thể hoàn thành");
        }
        // Chỉ hoàn thành chuyến khi đã tới giờ khởi hành
        if (Instant.now().isBefore(trip.getDepartureTime())) {
            throw BusinessException.badRequest("Chưa tới giờ khởi hành, không thể hoàn thành chuyến");
        }
        trip.setStatus(AppStatus.Trip.COMPLETED);
        // D-9: đơn tiền mặt chưa thu khi chuyến kết thúc → tự hủy + nhả ghế
        bookingExpiryService.cancelUncollectedCashByTrip(tripId);
        return new TripStatusSdo(true, trip.getId(), trip.getStatus());
    }

    /** Danh sách hành khách: đơn đã xác nhận + đơn tiền mặt chờ thu (BR-15). */
    private static boolean isOnManifest(Booking b) {
        return AppStatus.Booking.CONFIRMED.equals(b.getStatus()) || b.isCashPending();
    }

    private static ManifestItemSdo toManifestItem(Booking b, BookingSeat bs, Ticket ticket) {
        RouteStop pickup = b.getPickupStop();
        RouteStop dropoff = b.getDropoffStop();
        return new ManifestItemSdo(
                b.getId(),
                b.getStatus(),
                bs.getPassengerName(),
                bs.getPassengerPhone(),
                bs.getSeat().getSeatName(),
                bs.getSeat().getFloorNumber(),
                pickup != null ? pickup.getStopName() : NO_STOP,
                dropoff != null ? dropoff.getStopName() : NO_STOP,
                ticket != null ? ticket.getQrCode() : null,
                ticket != null ? ticket.getStatus() : null,
                ticket != null ? ticket.getId() : null);
    }
}
