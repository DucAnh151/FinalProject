package vn.pam.core.app.admin.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.fleet.entity.Operator;
import vn.pam.core.app.fleet.entity.Vehicle;
import vn.pam.core.app.fleet.entity.VehicleType;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.route.entity.Route;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.mapper.TripMapper;
import vn.pam.core.app.user.entity.User;

import java.time.Instant;

@Component
public class AdminMapper {

    public AdminTripSdo toTrip(Trip t) {
        User driver = t.getAssignedDriver();
        return new AdminTripSdo(
                null,
                t.getId(),
                TripMapper.origin(t),
                TripMapper.destination(t),
                t.getOperator().getName(),
                t.getVehicle().getVehicleType().getName(),
                t.getDepartureTime(),
                t.getArrivalTime(),
                t.effectivePrice(),
                t.getStatus(),
                t.getAssignedDriverId(),
                driver != null ? driver.getFullName() : null,
                t.getRouteId(),
                t.getVehicleId(),
                t.getOperatorId(),
                t.getPriceOverride());
    }

    public AdminBookingSdo toBooking(Booking b) {
        Trip t = b.getTrip();
        return new AdminBookingSdo(
                b.getId(),
                b.getUser().getFullName(),
                TripMapper.origin(t),
                TripMapper.destination(t),
                t.getOperatorId(),
                t.getOperator().getName(),
                b.getTotalAmount(),
                b.getStatus(),
                b.getCreatedAt());
    }

    /** Danh sách user: đủ field, kể cả ví và hạng. */
    public AdminUserSdo toUser(User u) {
        return new AdminUserSdo(u.getId(), u.getFullName(), u.getEmail(), u.getPhoneNumber(), u.getRole(),
                u.getIsActive(), u.getCreatedAt(), u.balance(), u.tier(),
                activeLock(u.getLoginLockedUntil()), activeLock(u.getPinLockedUntil()));
    }

    private static Instant activeLock(Instant until) {
        return until != null && until.isAfter(Instant.now()) ? until : null;
    }

    /** Response tạo/sửa user: không kèm ví/hạng (giữ shape API cũ). */
    public AdminUserSdo toUserBasic(User u, boolean withCreatedAt) {
        return new AdminUserSdo(u.getId(), u.getFullName(), u.getEmail(), u.getPhoneNumber(), u.getRole(),
                u.getIsActive(), withCreatedAt ? u.getCreatedAt() : null, null, null, null, null);
    }

    public AdminPaymentSdo toPayment(Payment p) {
        return new AdminPaymentSdo(p.getId(), p.getBookingId(), p.getGateway(), p.getAmount(), p.getStatus(), p.getPaidAt());
    }

    public OperatorSdo toOperator(Operator o, long tripCount, long vehicleCount) {
        return new OperatorSdo(null, o.getId(), o.getName(), o.getHotline(), o.getIsActive(),
                o.getRating() != null ? o.getRating().doubleValue() : null, o.getDescription(), tripCount, vehicleCount);
    }

    /** Vehicle đầy đủ (danh sách xe / tạo xe). */
    public AdminVehicleSdo toVehicle(Vehicle v) {
        VehicleType type = v.getVehicleType();
        return new AdminVehicleSdo(v.getId(), v.displayName(), v.getLicensePlate(), type.getName(),
                v.getVehicleTypeId(), type.getTotalSeats(), v.getOperatorId(), v.getOperator().getName());
    }

    /** Vehicle rút gọn (chi tiết nhà xe). */
    public AdminVehicleSdo toVehicleBrief(Vehicle v) {
        VehicleType type = v.getVehicleType();
        return new AdminVehicleSdo(v.getId(), v.displayName(), v.getLicensePlate(), type.getName(),
                null, type.getTotalSeats(), null, null);
    }

    public VehicleTypeSdo toVehicleType(VehicleType t) {
        return new VehicleTypeSdo(t.getId(), t.getName(), t.getTotalSeats(), t.getFloors());
    }

    public AdminRouteSdo toRoute(Route r) {
        return new AdminRouteSdo(r.getId(), r.getOriginProvince().getName(), r.getDestinationProvince().getName(),
                r.getBasePrice(), r.getDurationMinutes());
    }
}
