package vn.pam.core.app.trip.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.DateUtil;
import vn.pam.core.app.route.entity.Route;
import vn.pam.core.app.route.repo.RouteRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.entity.TripSchedule;
import vn.pam.core.app.trip.mapper.TripScheduleMapper;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.trip.repo.TripScheduleRepo;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class TripScheduleGeneratorImpl implements TripScheduleGenerator {

    private final TripScheduleRepo scheduleRepo;
    private final TripRepo tripRepo;
    private final RouteRepo routeRepo;

    @Override
    @Transactional
    public int generate(Long scheduleId) {
        TripSchedule schedule = scheduleRepo.findById(scheduleId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy lịch chạy"));
        if (!Boolean.TRUE.equals(schedule.getIsActive())) {
            return 0;
        }
        Route route = routeRepo.findById(schedule.getRouteId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tuyến của lịch chạy"));
        if (route.getDurationMinutes() == null || route.getDurationMinutes() <= 0) {
            log.warn("[TripGenerator] Lịch #{} bị bỏ qua: tuyến #{} chưa có thời lượng", scheduleId, route.getId());
            return 0;
        }

        List<Instant> departures = upcomingDepartures(schedule);
        if (departures.isEmpty()) {
            return 0;
        }
        Set<Instant> existing = new HashSet<>(tripRepo.findDepartureTimesBySchedule(scheduleId,
                departures.get(0), departures.get(departures.size() - 1).plusSeconds(1)));

        List<Trip> created = new ArrayList<>();
        for (Instant departure : departures) {
            if (existing.contains(departure)) {
                continue;
            }
            Trip trip = new Trip();
            trip.setRouteId(schedule.getRouteId());
            trip.setVehicleId(schedule.getVehicleId());
            trip.setOperatorId(schedule.getOperatorId());
            trip.setDepartureTime(departure);
            trip.setArrivalTime(departure.plus(route.getDurationMinutes(), ChronoUnit.MINUTES));
            trip.setPriceOverride(schedule.getPriceOverride());
            trip.setAssignedDriverId(schedule.getAssignedDriverId());
            trip.setStatus(AppStatus.Trip.OPEN);
            trip.setScheduleId(scheduleId);
            created.add(trip);
        }
        tripRepo.saveAll(created);
        return created.size();
    }

    /** Giờ khởi hành (UTC) của các ngày khớp lịch từ hôm nay VN đến +60 ngày, loại chuyến trong 60 phút tới (BR-06). */
    private List<Instant> upcomingDepartures(TripSchedule schedule) {
        LocalDate today = LocalDate.now(DateUtil.VN_ZONE);
        LocalDate from = schedule.getValidFrom() != null ? max(today, LocalDate.parse(schedule.getValidFrom())) : today;
        LocalDate horizon = today.plusDays(BusinessRule.SCHEDULE_HORIZON_DAYS);
        LocalDate to = schedule.getValidTo() != null ? min(horizon, LocalDate.parse(schedule.getValidTo())) : horizon;

        LocalTime time = LocalTime.parse(schedule.getDepartureTime());
        Set<Integer> days = new HashSet<>(TripScheduleMapper.parseDays(schedule.getDaysOfWeek()));
        Instant earliest = Instant.now().plus(BusinessRule.CLOSE_BEFORE_DEPARTURE_MINUTES, ChronoUnit.MINUTES);

        List<Instant> result = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (!days.contains(d.getDayOfWeek().getValue())) {
                continue;
            }
            Instant departure = d.atTime(time).atZone(DateUtil.VN_ZONE).toInstant();
            if (departure.isBefore(earliest)) {
                continue;
            }
            result.add(departure);
        }
        return result;
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}
