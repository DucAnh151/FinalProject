package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.PatchBody;
import vn.pam.common.model.SuccessSdo;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.admin.service.AdminFleetService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin - Nhà xe & phương tiện")
@RequiredArgsConstructor
public class AdminFleetController {

    private final AdminFleetService adminFleetService;

    // GET /api/admin/operators
    @GetMapping("/operators")
    @Operation(summary = "Nhà xe kèm số chuyến / số xe")
    public List<OperatorSdo> operators() {
        return adminFleetService.operators();
    }

    // GET /api/admin/operators/{id}
    @GetMapping("/operators/{id}")
    @Operation(summary = "Chi tiết nhà xe: danh sách xe + 30 chuyến gần nhất")
    public OperatorDetailSdo operatorDetail(@PathVariable Integer id) {
        return adminFleetService.operatorDetail(id);
    }

    // POST /api/admin/operators
    @PostMapping("/operators")
    @Operation(summary = "Tạo nhà xe")
    public ResponseEntity<OperatorSdo> createOperator(@RequestBody OperatorSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminFleetService.createOperator(sdi));
    }

    // PUT /api/admin/operators/{id}
    @PutMapping("/operators/{id}")
    @Operation(summary = "Cập nhật nhà xe")
    public OperatorSdo updateOperator(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return adminFleetService.updateOperator(id, new PatchBody(body));
    }

    // GET /api/admin/routes
    @GetMapping("/routes")
    @Operation(summary = "Tuyến đường cho form chuyến")
    public List<AdminRouteSdo> routes() {
        return adminFleetService.routes();
    }

    // GET /api/admin/vehicles
    @GetMapping("/vehicles")
    @Operation(summary = "Danh sách xe")
    public List<AdminVehicleSdo> vehicles() {
        return adminFleetService.vehicles();
    }

    // GET /api/admin/vehicle-types
    @GetMapping("/vehicle-types")
    @Operation(summary = "Danh sách loại xe")
    public List<VehicleTypeSdo> vehicleTypes() {
        return adminFleetService.vehicleTypes();
    }

    // POST /api/admin/vehicle-types
    @PostMapping("/vehicle-types")
    @Operation(summary = "Tạo loại xe (trùng tên thì trả bản đã có, HTTP 200)")
    public ResponseEntity<VehicleTypeSdo> createVehicleType(@RequestBody VehicleTypeSdi sdi) {
        AdminFleetService.VehicleTypeResult result = adminFleetService.createVehicleType(sdi);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.vehicleType());
    }

    // POST /api/admin/vehicles
    @PostMapping("/vehicles")
    @Operation(summary = "Thêm xe và tự sinh ghế theo loại xe")
    public ResponseEntity<AdminVehicleSdo> createVehicle(@RequestBody VehicleSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminFleetService.createVehicle(sdi));
    }

    // DELETE /api/admin/vehicles/{id}
    @DeleteMapping("/vehicles/{id}")
    @Operation(summary = "Xoá xe chưa gắn chuyến nào")
    public SuccessSdo deleteVehicle(@PathVariable Integer id) {
        adminFleetService.deleteVehicle(id);
        return SuccessSdo.ok();
    }
}
