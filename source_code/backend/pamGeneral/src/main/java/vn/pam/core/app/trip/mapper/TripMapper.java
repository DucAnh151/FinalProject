package vn.pam.core.app.trip.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.fleet.entity.Seat;
import vn.pam.core.app.route.entity.Province;
import vn.pam.core.app.route.entity.RouteStop;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.entity.TripSeatStatus;
import vn.pam.core.app.trip.model.*;
import vn.pam.common.constant.AppStatus;

@Component
public class TripMapper {

    public ProvinceSdo toSdo(Province p) {
        return new ProvinceSdo(p.getId(), p.getName(), p.getSlug());
    }

    public TripSearchItemSdo toSearchItem(Trip t) {
        return new TripSearchItemSdo(
                t.getId(),
                t.getDepartureTime(),
                t.getArrivalTime(),
                t.effectivePrice(),
                t.getStatus(),
                origin(t),
                destination(t),
                t.getOperator().getName(),
                t.getVehicle().getVehicleType().getName(),
                t.getVehicle().getVehicleType().getTotalSeats());
    }

    /** Ghế chưa có dòng trong trip_seat_status coi như AVAILABLE. */
    public SeatSdo toSeat(Seat s, TripSeatStatus status) {
        return new SeatSdo(
                s.getId(),
                s.getSeatName(),
                s.getFloorNumber(),
                s.getRowNumber(),
                s.getColNumber(),
                status != null ? status.getStatus() : AppStatus.Seat.AVAILABLE,
                status != null ? status.getLockedUntil() : null);
    }

    public StopSdo toStop(RouteStop s) {
        return new StopSdo(s.getId(), s.getStopName(), s.getStopOrder(), s.getStopType(), s.getOffsetMinutes());
    }

    public static String origin(Trip t) {
        return t.getRoute().getOriginProvince().getName();
    }

    public static String destination(Trip t) {
        return t.getRoute().getDestinationProvince().getName();
    }
}
