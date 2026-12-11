package vn.pam.core.app.admin.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.model.PageSdo;
import vn.pam.common.model.PatchBody;
import vn.pam.common.util.DateUtil;
import vn.pam.common.util.PageUtil;
import vn.pam.core.app.admin.mapper.AdminMapper;
import vn.pam.core.app.admin.model.AdminTripSdi;
import vn.pam.core.app.admin.model.AdminTripSdo;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.booking.service.BookingExpiryService;
import vn.pam.core.app.review.repo.ReviewRepo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;
import vn.pam.core.app.user.repo.UserRepo;

import java.time.Instant;
import java.util.Set;

import static vn.pam.common.util.TextUtil.isBlank;

@Service
@RequiredArgsConstructor
public class AdminTripServiceImpl implements AdminTripService {

    private static final String TRIP_NOT_FOUND = "Không tìm thấy chuyến xe";
    private static final Set<String> TRIP_STATUSES = Set.of(AppStatus.Trip.OPEN, AppStatus.Trip.CLOSED,
            AppStatus.Trip.COMPLETED, AppStatus.Trip.CANCELLED);

    private final TripRepo tripRepo;
    private final BookingRepo bookingRepo;
    private final BookingExpiryService bookingExpiryService;
    private final ReviewRepo reviewRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final UserRepo userRepo;
    private final AdminMapper adminMapper;
    private final EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public PageSdo<AdminTripSdo> list(Integer page, Integer size, String q, String status) {
        int p = PageUtil.page(page);
        int s = PageUtil.size(size);
        Page<Trip> result = tripRepo.searchForAdmin(PageUtil.orEmpty(status), PageUtil.likePattern(q), PageUtil.of(p, s));
        return PageSdo.of(result, result.map(adminMapper::toTrip).getContent(), p, s);
    }

    @Override
    @Transactional
    public AdminTripSdo create(AdminTripSdi sdi) {
        if (sdi.routeId() == null || sdi.vehicleId() == null || sdi.operatorId() == null
                || isBlank(sdi.departureTime()) || isBlank(sdi.arrivalTime())) {
            throw BusinessException.badRequest("Thiếu thông tin bắt buộc");
        }
        Instant departure = DateUtil.parseDateTime(sdi.departureTime());
        Instant arrival = DateUtil.parseDateTime(sdi.arrivalTime());
        assertArrivalAfterDeparture(departure, arrival);

        Trip trip = new Trip();
        trip.setRouteId(sdi.routeId());
        trip.setVehicleId(sdi.vehicleId());
        trip.setOperatorId(sdi.operatorId());
        trip.setDepartureTime(departure);
        trip.setArrivalTime(arrival);
        trip.setPriceOverride(sdi.priceOverride());
        trip.setStatus(AppStatus.Trip.OPEN);
        return reload(trip);
    }

    @Override
    @Transactional
    public AdminTripSdo update(Long tripId, PatchBody body) {
        Trip trip = tripRepo.findById(tripId).orElseThrow(() -> BusinessException.notFound(TRIP_NOT_FOUND));

        if (body.has("assignedDriverId")) {
            trip.setAssignedDriverId(validDriverId(body.getLong("assignedDriverId")));
        }
        if (body.hasValue("status")) {
            String oldStatus = trip.getStatus();
            trip.setStatus(validStatus(body.getString("status")));
            // D-9: chuyến kết thúc/hủy → đơn tiền mặt chưa thu tự hủy + nhả ghế
            boolean ended = AppStatus.Trip.COMPLETED.equals(trip.getStatus()) || AppStatus.Trip.CANCELLED.equals(trip.getStatus());
            if (ended && !trip.getStatus().equals(oldStatus)) {
                bookingExpiryService.cancelUncollectedCashByTrip(tripId);
            }
        }
        if (body.has("priceOverride")) {
            trip.setPriceOverride(body.getInt("priceOverride"));
        }
        if (body.hasValue("routeId") && !body.getInt("routeId").equals(trip.getRouteId())) {
            assertNoBookings(tripId, "tuyến");
            trip.setRouteId(body.getInt("routeId"));
        }
        if (body.hasValue("vehicleId") && !body.getInt("vehicleId").equals(trip.getVehicleId())) {
            assertNoBookings(tripId, "xe");
            trip.setVehicleId(body.getInt("vehicleId"));
        }
        if (body.hasValue("operatorId")) {
            trip.setOperatorId(body.getInt("operatorId"));
        }
        if (body.hasValue("departureTime")) {
            trip.setDepartureTime(DateUtil.parseDateTime(body.getString("departureTime")));
        }
        if (body.hasValue("arrivalTime")) {
            trip.setArrivalTime(DateUtil.parseDateTime(body.getString("arrivalTime")));
        }
        assertArrivalAfterDeparture(trip.getDepartureTime(), trip.getArrivalTime());
        return reload(trip).withSuccess();
    }

    @Override
    @Transactional
    public void delete(Long tripId) {
        if (!tripRepo.existsById(tripId)) {
            throw BusinessException.notFound(TRIP_NOT_FOUND);
        }
        long bookingCount = bookingRepo.countByTripId(tripId);
        if (bookingCount > 0) {
            throw BusinessException.conflict("Không thể xóa: chuyến này đã có " + bookingCount
                    + " đơn đặt vé. Hãy đóng chuyến thay vì xóa.");
        }
        // Xoá theo thứ tự FK: reviews → trip_seat_status → trips
        reviewRepo.deleteByTripId(tripId);
        tripSeatStatusRepo.deleteByTripId(tripId);
        tripRepo.deleteById(tripId);
    }

    /**
     * Ghi xuống DB rồi refresh: entity chỉ được set *_id, quan hệ route/operator/vehicle/driver
     * phải nạp lại theo id mới trước khi build response.
     */
    private AdminTripSdo reload(Trip trip) {
        tripRepo.saveAndFlush(trip);
        entityManager.refresh(trip);
        return adminMapper.toTrip(trip);
    }

    /** Trạng thái chuyến chỉ nhận giá trị trong AppStatus.Trip. */
    private static String validStatus(String status) {
        if (!TRIP_STATUSES.contains(status)) {
            throw BusinessException.badRequest("Trạng thái chuyến không hợp lệ");
        }
        return status;
    }

    /** Đổi tuyến/xe khi đã có đơn sẽ làm sai ghế, điểm đón/trả và giá của đơn → cấm. */
    private void assertNoBookings(Long tripId, String what) {
        if (bookingRepo.countByTripId(tripId) > 0) {
            throw BusinessException.conflict("Chuyến đã có đơn đặt vé, không thể đổi " + what);
        }
    }

    /** null = bỏ phân công; có giá trị thì phải là tài khoản DRIVER. */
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

    private static void assertArrivalAfterDeparture(Instant departure, Instant arrival) {
        if (departure != null && arrival != null && !arrival.isAfter(departure)) {
            throw BusinessException.badRequest("Giờ đến phải sau giờ khởi hành");
        }
    }
}
