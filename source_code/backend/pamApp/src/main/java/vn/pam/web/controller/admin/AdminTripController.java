package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.PatchBody;
import vn.pam.common.model.SuccessSdo;
import vn.pam.core.app.admin.model.AdminTripSdi;
import vn.pam.core.app.admin.model.AdminTripSdo;
import vn.pam.core.app.admin.service.AdminTripService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/trips")
@Tag(name = "Admin - Chuyến xe")
@RequiredArgsConstructor
public class AdminTripController {

    private final AdminTripService adminTripService;

    // GET /api/admin/trips
    @GetMapping
    @Operation(summary = "100 chuyến gần nhất")
    public List<AdminTripSdo> list() {
        return adminTripService.list();
    }

    // POST /api/admin/trips
    @PostMapping
    @Operation(summary = "Tạo chuyến (OPEN)")
    public ResponseEntity<AdminTripSdo> create(@RequestBody AdminTripSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminTripService.create(sdi));
    }

    // PUT /api/admin/trips/{id}
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật một phần: phân công tài xế, trạng thái, giá, giờ chạy...")
    public AdminTripSdo update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return adminTripService.update(id, new PatchBody(body));
    }

    // DELETE /api/admin/trips/{id}
    @DeleteMapping("/{id}")
    @Operation(summary = "Xoá chuyến chưa có đơn đặt vé")
    public SuccessSdo delete(@PathVariable Long id) {
        adminTripService.delete(id);
        return SuccessSdo.ok();
    }
}
