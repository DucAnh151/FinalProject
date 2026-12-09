package vn.pam.core.app.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.model.PatchBody;
import vn.pam.core.app.admin.mapper.AdminMapper;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.fleet.entity.Operator;
import vn.pam.core.app.fleet.entity.Seat;
import vn.pam.core.app.fleet.entity.Vehicle;
import vn.pam.core.app.fleet.entity.VehicleType;
import vn.pam.core.app.fleet.repo.OperatorRepo;
import vn.pam.core.app.fleet.repo.SeatRepo;
import vn.pam.core.app.fleet.repo.VehicleRepo;
import vn.pam.core.app.fleet.repo.VehicleTypeRepo;
import vn.pam.core.app.route.repo.RouteRepo;
import vn.pam.core.app.trip.repo.TripRepo;

import java.util.*;

import static vn.pam.common.util.TextUtil.isBlank;
import static vn.pam.common.util.TextUtil.trimToNull;

@Service
@RequiredArgsConstructor
public class AdminFleetServiceImpl implements AdminFleetService {

    private static final int DEFAULT_TOTAL_SEATS = 16;
    private static final int DEFAULT_FLOORS = 1;
    /** Sơ đồ ghế mặc định: 2 cột, lối đi sau cột 1. */
    private static final int SEAT_COLS = 2;
    private static final String[] COL_NAMES = {"A", "B"};

    private final OperatorRepo operatorRepo;
    private final VehicleRepo vehicleRepo;
    private final VehicleTypeRepo vehicleTypeRepo;
    private final SeatRepo seatRepo;
    private final RouteRepo routeRepo;
    private final TripRepo tripRepo;
    private final AdminMapper adminMapper;

    @Override
    @Transactional(readOnly = true)
    public List<OperatorSdo> operators() {
        Map<Integer, Long> trips = countMap(tripRepo.countGroupByOperator());
        Map<Integer, Long> vehicles = countMap(vehicleRepo.countGroupByOperator());
        return operatorRepo.findAllByOrderByNameAsc().stream()
                .map(o -> adminMapper.toOperator(o, trips.getOrDefault(o.getId(), 0L), vehicles.getOrDefault(o.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OperatorDetailSdo operatorDetail(Integer operatorId) {
        return new OperatorDetailSdo(
                vehicleRepo.findByOperatorIdOrderByIdAsc(operatorId).stream().map(adminMapper::toVehicleBrief).toList(),
                tripRepo.findTop30ByOperatorIdOrderByDepartureTimeDesc(operatorId).stream().map(adminMapper::toTrip).toList());
    }

    @Override
    @Transactional
    public OperatorSdo createOperator(OperatorSdi sdi) {
        if (isBlank(sdi.name())) {
            throw BusinessException.badRequest("Tên nhà xe là bắt buộc");
        }
        Operator op = new Operator();
        op.setName(sdi.name().trim());
        op.setHotline(trimToNull(sdi.hotline()));
        op.setDescription(trimToNull(sdi.description()));
        op.setIsActive(true);
        operatorRepo.save(op);
        // DB lưu rating mặc định 5.0 nhưng response tạo mới trả null như API cũ
        return new OperatorSdo(null, op.getId(), op.getName(), op.getHotline(), op.getIsActive(),
                null, op.getDescription(), 0L, 0L);
    }

    @Override
    @Transactional
    public OperatorSdo updateOperator(Integer operatorId, PatchBody body) {
        Operator op = operatorRepo.findById(operatorId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhà xe"));
        if (body.has("name")) {
            String name = trimToNull(body.getString("name"));
            if (name == null) {
                throw BusinessException.badRequest("Tên nhà xe là bắt buộc");
            }
            op.setName(name);
        }
        if (body.has("hotline")) {
            op.setHotline(trimToNull(body.getString("hotline")));
        }
        if (body.has("description")) {
            op.setDescription(trimToNull(body.getString("description")));
        }
        if (body.has("isActive")) {
            op.setIsActive(Boolean.TRUE.equals(body.getBoolean("isActive")));
        }
        return new OperatorSdo(true, op.getId(), op.getName(), op.getHotline(), op.getIsActive(),
                op.getRating() != null ? op.getRating().doubleValue() : 0d, op.getDescription(), null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminRouteSdo> routes() {
        return routeRepo.findAllByOrderByIdAsc().stream().map(adminMapper::toRoute).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminVehicleSdo> vehicles() {
        return vehicleRepo.findAllByOrderByIdAsc().stream().map(adminMapper::toVehicle).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehicleTypeSdo> vehicleTypes() {
        return vehicleTypeRepo.findAllByOrderByNameAsc().stream().map(adminMapper::toVehicleType).toList();
    }

    @Override
    @Transactional
    public VehicleTypeResult createVehicleType(VehicleTypeSdi sdi) {
        if (isBlank(sdi.name())) {
            throw BusinessException.badRequest("Tên loại xe là bắt buộc");
        }
        Optional<VehicleType> existing = vehicleTypeRepo.findFirstByNameIgnoreCase(sdi.name().trim());
        if (existing.isPresent()) {
            return new VehicleTypeResult(adminMapper.toVehicleType(existing.get()), false);
        }
        int totalSeats = sdi.totalSeats() != null ? sdi.totalSeats() : DEFAULT_TOTAL_SEATS;
        int floors = sdi.floors() != null ? sdi.floors() : DEFAULT_FLOORS;
        if (totalSeats <= 0 || floors <= 0) {
            throw BusinessException.badRequest("Số ghế và số tầng phải lớn hơn 0");
        }

        VehicleType vt = new VehicleType();
        vt.setName(sdi.name().trim());
        vt.setTotalSeats(totalSeats);
        vt.setFloors(floors);
        vt.setSeatLayoutJson(buildLayout(totalSeats, floors));
        vehicleTypeRepo.save(vt);
        return new VehicleTypeResult(adminMapper.toVehicleType(vt), true);
    }

    @Override
    @Transactional
    public AdminVehicleSdo createVehicle(VehicleSdi sdi) {
        if (sdi.operatorId() == null || sdi.vehicleTypeId() == null || isBlank(sdi.licensePlate())) {
            throw BusinessException.badRequest("Nhà xe, loại xe và biển số là bắt buộc");
        }
        String plate = sdi.licensePlate().trim().toUpperCase(Locale.ROOT);
        if (vehicleRepo.existsByLicensePlate(plate)) {
            throw BusinessException.conflict("Biển số " + plate + " đã tồn tại trong hệ thống");
        }
        Operator operator = operatorRepo.findById(sdi.operatorId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhà xe"));
        VehicleType type = vehicleTypeRepo.findById(sdi.vehicleTypeId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy loại xe"));

        Vehicle vehicle = new Vehicle();
        vehicle.setOperatorId(operator.getId());
        vehicle.setVehicleTypeId(type.getId());
        vehicle.setLicensePlate(plate);
        vehicle.setName(trimToNull(sdi.name()));
        vehicleRepo.save(vehicle);
        seatRepo.saveAll(generateSeats(vehicle.getId(), type.getTotalSeats(), type.getFloors()));

        vehicle.setOperator(operator);
        vehicle.setVehicleType(type);
        return adminMapper.toVehicle(vehicle);
    }

    @Override
    @Transactional
    public void deleteVehicle(Integer vehicleId) {
        if (!vehicleRepo.existsById(vehicleId)) {
            throw BusinessException.notFound("Không tìm thấy xe");
        }
        long tripCount = tripRepo.countByVehicleId(vehicleId);
        if (tripCount > 0) {
            throw BusinessException.conflict("Không thể xóa: xe đã gắn với " + tripCount + " chuyến.");
        }
        seatRepo.deleteByVehicleId(vehicleId);
        vehicleRepo.deleteById(vehicleId);
    }

    /** { floors: n, floor_1: { rows, cols: 2, aisle_after_col: 1 }, ... } — đúng format FE đang đọc. */
    private static Map<String, Object> buildLayout(int totalSeats, int floors) {
        int seatsPerFloor = ceilDiv(totalSeats, floors);
        int rowsPerFloor = ceilDiv(seatsPerFloor, SEAT_COLS);
        Map<String, Object> layout = new LinkedHashMap<>();
        layout.put("floors", floors);
        for (int f = 1; f <= floors; f++) {
            Map<String, Object> floor = new LinkedHashMap<>();
            floor.put("rows", rowsPerFloor);
            floor.put("cols", SEAT_COLS);
            floor.put("aisle_after_col", 1);
            layout.put("floor_" + f, floor);
        }
        return layout;
    }

    /** Tên ghế dạng "{tầng}-{cột}{hàng}", ví dụ 1-A3. */
    private static List<Seat> generateSeats(Integer vehicleId, int totalSeats, int floors) {
        int seatsPerFloor = ceilDiv(totalSeats, floors);
        int rows = ceilDiv(seatsPerFloor, SEAT_COLS);
        List<Seat> seats = new ArrayList<>();
        for (int floor = 1; floor <= floors; floor++) {
            for (int row = 1; row <= rows; row++) {
                for (int col = 1; col <= SEAT_COLS; col++) {
                    int seatNum = (floor - 1) * seatsPerFloor + (row - 1) * SEAT_COLS + col;
                    if (seatNum > totalSeats) {
                        break;
                    }
                    Seat s = new Seat();
                    s.setVehicleId(vehicleId);
                    s.setSeatName(floor + "-" + COL_NAMES[col - 1] + row);
                    s.setFloorNumber(floor);
                    s.setRowNumber(row);
                    s.setColNumber(col);
                    seats.add(s);
                }
            }
        }
        return seats;
    }

    private static int ceilDiv(int a, int b) {
        return (a + b - 1) / b;
    }

    private static Map<Integer, Long> countMap(List<Object[]> rows) {
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] r : rows) {
            map.put(((Number) r[0]).intValue(), ((Number) r[1]).longValue());
        }
        return map;
    }
}
