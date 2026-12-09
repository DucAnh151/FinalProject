package vn.pam.core.app.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.DateUtil;
import vn.pam.core.app.fleet.repo.SeatRepo;
import vn.pam.core.app.route.repo.ProvinceRepo;
import vn.pam.core.app.route.repo.RouteStopRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.entity.TripSeatStatus;
import vn.pam.core.app.trip.mapper.TripMapper;
import vn.pam.core.app.trip.model.*;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class TripServiceImpl implements TripService {

    private static final String TRIP_NOT_FOUND = "Không tìm thấy chuyến xe";

    private final TripRepo tripRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final SeatRepo seatRepo;
    private final ProvinceRepo provinceRepo;
    private final RouteStopRepo routeStopRepo;
    private final TripMapper tripMapper;

    @Override
    @Transactional(readOnly = true)
    public TripSearchSdo search(Integer originId, Integer destinationId, String departureDate) {
        if (originId == null || destinationId == null || isBlank(departureDate)) {
            throw BusinessException.badRequest("Thiếu thông tin tìm kiếm");
        }
        Instant dayStart = DateUtil.startOfVnDay(departureDate);
        Instant dayEnd = dayStart.plus(1, ChronoUnit.DAYS);
        // BR-06: không hiển thị chuyến khởi hành trong vòng 60 phút tới
        Instant minDeparture = Instant.now().plus(BusinessRule.CLOSE_BEFORE_DEPARTURE_MINUTES, ChronoUnit.MINUTES);
        Instant from = dayStart.isAfter(minDeparture) ? dayStart : minDeparture;
        if (!from.isBefore(dayEnd)) {
            return new TripSearchSdo(0, List.of());
        }

        List<TripSearchItemSdo> trips = tripRepo
                .search(AppStatus.Trip.OPEN, from, dayEnd, originId, destinationId).stream()
                .map(tripMapper::toSearchItem)
                .toList();
        return new TripSearchSdo(trips.size(), trips);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProvinceSdo> provinces() {
        return provinceRepo.findAllByOrderByNameAsc().stream().map(tripMapper::toSdo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SeatMapSdo seatMap(Long tripId) {
        Trip trip = tripRepo.findWithVehicleById(tripId)
                .orElseThrow(() -> BusinessException.notFound(TRIP_NOT_FOUND));

        Map<Long, TripSeatStatus> statusBySeat = tripSeatStatusRepo.findByTripId(tripId).stream()
                .collect(Collectors.toMap(TripSeatStatus::getSeatId, Function.identity()));
        List<SeatSdo> seats = seatRepo
                .findByVehicleIdOrderByFloorNumberAscRowNumberAscColNumberAsc(trip.getVehicleId()).stream()
                .map(s -> tripMapper.toSeat(s, statusBySeat.get(s.getId())))
                .toList();

        var type = trip.getVehicle().getVehicleType();
        return new SeatMapSdo(trip.getId(), type.getName(), type.getSeatLayoutJson(), type.getTotalSeats(), seats);
    }

    @Override
    @Transactional(readOnly = true)
    public TripStopsSdo stops(Long tripId) {
        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(() -> BusinessException.notFound(TRIP_NOT_FOUND));
        List<StopSdo> stops = routeStopRepo.findByRouteIdOrderByStopOrderAsc(trip.getRouteId()).stream()
                .map(tripMapper::toStop)
                .toList();
        return new TripStopsSdo(tripId, stops);
    }

    @Override
    @Transactional
    public int closeUpcomingTrips() {
        Instant cutoff = Instant.now().plus(BusinessRule.CLOSE_BEFORE_DEPARTURE_MINUTES, ChronoUnit.MINUTES);
        return tripRepo.closeTripsDepartingBefore(cutoff, AppStatus.Trip.OPEN, AppStatus.Trip.CLOSED);
    }
}
