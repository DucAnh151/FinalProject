package vn.pam.core.app.trip.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.trip.entity.TripSchedule;
import vn.pam.core.app.trip.model.TripScheduleSdo;

import java.util.Arrays;
import java.util.List;

@Component
public class TripScheduleMapper {

    /** Gọi trong transaction: đọc quan hệ LAZY route / vehicle / operator. */
    public TripScheduleSdo toSdo(TripSchedule s) {
        return new TripScheduleSdo(
                s.getId(),
                s.getRouteId(),
                s.getRoute().getOriginProvince().getName() + " → " + s.getRoute().getDestinationProvince().getName(),
                s.getVehicleId(),
                s.getVehicle().displayName(),
                s.getOperatorId(),
                s.getOperator().getName(),
                hhmm(s.getDepartureTime()),
                parseDays(s.getDaysOfWeek()),
                s.getPriceOverride(),
                s.getAssignedDriverId(),
                s.getIsActive(),
                s.getValidFrom(),
                s.getValidTo(),
                s.getCreatedAt());
    }

    /** Cột TIME đọc về dạng "08:00:00" → "08:00". */
    private static String hhmm(String time) {
        return time != null && time.length() > 5 ? time.substring(0, 5) : time;
    }

    public static List<Integer> parseDays(String daysOfWeek) {
        if (daysOfWeek == null || daysOfWeek.isBlank()) {
            return List.of();
        }
        return Arrays.stream(daysOfWeek.split(",")).map(String::trim).filter(x -> !x.isEmpty()).map(Integer::valueOf).toList();
    }
}
