package vn.pam.core.app.trip.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.core.app.fleet.repo.OperatorRepo;
import vn.pam.core.app.fleet.repo.VehicleRepo;
import vn.pam.core.app.route.entity.Route;
import vn.pam.core.app.route.repo.RouteRepo;
import vn.pam.core.app.trip.entity.TripSchedule;
import vn.pam.core.app.trip.mapper.TripScheduleMapper;
import vn.pam.core.app.trip.model.TripGeneratedSdo;
import vn.pam.core.app.trip.model.TripScheduleSdi;
import vn.pam.core.app.trip.model.TripScheduleSdo;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.trip.repo.TripScheduleRepo;
import vn.pam.core.app.user.repo.UserRepo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TripScheduleServiceImpl implements TripScheduleService {

    private static final String NOT_FOUND = "Không tìm thấy lịch chạy";
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final TripScheduleRepo scheduleRepo;
    private final TripRepo tripRepo;
    private final RouteRepo routeRepo;
    private final VehicleRepo vehicleRepo;
    private final OperatorRepo operatorRepo;
    private final UserRepo userRepo;
    private final TripScheduleGenerator generator;
    private final TripScheduleMapper mapper;
    private final EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public List<TripScheduleSdo> list() {
        return scheduleRepo.findAllByOrderByIdDesc().stream().map(mapper::toSdo).toList();
    }

    @Override
    @Transactional
    public TripScheduleSdo create(TripScheduleSdi sdi) {
        TripSchedule schedule = new TripSchedule();
        apply(schedule, sdi);
        scheduleRepo.saveAndFlush(schedule);
        if (Boolean.TRUE.equals(schedule.getIsActive())) {
            generator.generate(schedule.getId());
        }
        return reload(schedule);
    }

    @Override
    @Transactional
    public TripScheduleSdo update(Long id, TripScheduleSdi sdi) {
        TripSchedule schedule = scheduleRepo.findById(id).orElseThrow(() -> BusinessException.notFound(NOT_FOUND));
        apply(schedule, sdi);
        scheduleRepo.saveAndFlush(schedule);
        return reload(schedule);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!scheduleRepo.existsById(id)) {
            throw BusinessException.notFound(NOT_FOUND);
        }
        tripRepo.clearSchedule(id);
        scheduleRepo.deleteById(id);
    }

    @Override
    public TripGeneratedSdo generate(Long id) {
        TripSchedule schedule = scheduleRepo.findById(id).orElseThrow(() -> BusinessException.notFound(NOT_FOUND));
        if (!Boolean.TRUE.equals(schedule.getIsActive())) {
            throw BusinessException.badRequest("Lịch chạy đang tắt, hãy bật lịch trước khi sinh chuyến");
        }
        return new TripGeneratedSdo(true, generator.generate(id));
    }

    @Override
    public int generateAllActive() {
        int total = 0;
        for (Long id : scheduleRepo.findActiveIds()) {
            try {
                total += generator.generate(id);
            } catch (RuntimeException e) {
                log.error("[TripGenerator] Lịch #{} lỗi: {}", id, e.getMessage());
            }
        }
        return total;
    }

    /** Ghi xuống DB rồi refresh: entity chỉ được set *_id, quan hệ phải nạp lại trước khi build response. */
    private TripScheduleSdo reload(TripSchedule schedule) {
        entityManager.refresh(schedule);
        return mapper.toSdo(schedule);
    }

    private void apply(TripSchedule schedule, TripScheduleSdi sdi) {
        if (sdi.routeId() == null || sdi.vehicleId() == null || sdi.operatorId() == null) {
            throw BusinessException.badRequest("Tuyến, xe và nhà xe là bắt buộc");
        }
        Route route = routeRepo.findById(sdi.routeId())
                .orElseThrow(() -> BusinessException.badRequest("Tuyến không hợp lệ"));
        if (route.getDurationMinutes() == null || route.getDurationMinutes() <= 0) {
            throw BusinessException.badRequest("Tuyến chưa có thời lượng di chuyển, không thể sinh chuyến");
        }
        if (!vehicleRepo.existsById(sdi.vehicleId())) {
            throw BusinessException.badRequest("Xe không hợp lệ");
        }
        if (!operatorRepo.existsById(sdi.operatorId())) {
            throw BusinessException.badRequest("Nhà xe không hợp lệ");
        }
        if (sdi.priceOverride() != null && sdi.priceOverride() < 0) {
            throw BusinessException.badRequest("Giá vé không hợp lệ");
        }
        String validFrom = parseDate(sdi.validFrom());
        String validTo = parseDate(sdi.validTo());
        if (validFrom != null && validTo != null && LocalDate.parse(validTo).isBefore(LocalDate.parse(validFrom))) {
            throw BusinessException.badRequest("Ngày kết thúc phải sau ngày bắt đầu");
        }

        schedule.setRouteId(sdi.routeId());
        schedule.setVehicleId(sdi.vehicleId());
        schedule.setOperatorId(sdi.operatorId());
        schedule.setDepartureTime(parseTime(sdi.departureTime()));
        schedule.setDaysOfWeek(normalizeDays(sdi.daysOfWeek()));
        schedule.setPriceOverride(sdi.priceOverride());
        schedule.setAssignedDriverId(validDriverId(sdi.assignedDriverId()));
        schedule.setIsActive(sdi.isActive() == null || sdi.isActive());
        schedule.setValidFrom(validFrom);
        schedule.setValidTo(validTo);
    }

    private static String parseTime(String value) {
        try {
            return LocalTime.parse(value == null ? "" : value.trim()).format(HH_MM);
        } catch (DateTimeParseException e) {
            throw BusinessException.badRequest("Giờ khởi hành không hợp lệ (định dạng HH:mm)");
        }
    }

    private static String parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim()).toString();
        } catch (DateTimeParseException e) {
            throw BusinessException.badRequest("Ngày không hợp lệ (định dạng YYYY-MM-DD)");
        }
    }

    /** 1..7 (1 = Thứ hai), không trùng, sắp xếp tăng dần. */
    private static String normalizeDays(List<Integer> days) {
        if (days == null || days.isEmpty()) {
            throw BusinessException.badRequest("Chọn ít nhất một ngày trong tuần");
        }
        if (days.stream().anyMatch(d -> d == null || d < 1 || d > 7)) {
            throw BusinessException.badRequest("Ngày trong tuần phải từ 1 (Thứ hai) đến 7 (Chủ nhật)");
        }
        return days.stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }

    private Long validDriverId(Long driverId) {
        if (driverId == null) {
            return null;
        }
        boolean isDriver = userRepo.findById(driverId)
                .map(u -> AppStatus.Role.DRIVER.equals(u.getRole()))
                .orElse(false);
        if (!isDriver) {
            throw BusinessException.badRequest("Tài xế không hợp lệ");
        }
        return driverId;
    }
}
