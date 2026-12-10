package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.SuccessSdo;
import vn.pam.core.app.trip.model.TripGeneratedSdo;
import vn.pam.core.app.trip.model.TripScheduleSdi;
import vn.pam.core.app.trip.model.TripScheduleSdo;
import vn.pam.core.app.trip.service.TripScheduleService;

import java.util.List;

@RestController
@RequestMapping("/api/admin/trip-schedules")
@Tag(name = "Admin - Lịch chạy", description = "BR-21: lịch chạy cố định, hệ thống tự sinh chuyến trước 60 ngày")
@RequiredArgsConstructor
public class AdminTripScheduleController {

    private final TripScheduleService tripScheduleService;

    // GET /api/admin/trip-schedules
    @GetMapping
    @Operation(summary = "Danh sách lịch chạy cố định")
    public List<TripScheduleSdo> list() {
        return tripScheduleService.list();
    }

    // POST /api/admin/trip-schedules
    @PostMapping
    @Operation(summary = "Tạo lịch chạy; đang bật thì sinh chuyến 60 ngày tới ngay (BR-21)")
    public ResponseEntity<TripScheduleSdo> create(@RequestBody TripScheduleSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tripScheduleService.create(sdi));
    }

    // PUT /api/admin/trip-schedules/{id}
    @PutMapping("/{id}")
    @Operation(summary = "Sửa lịch chạy (chuyến đã sinh giữ nguyên)")
    public TripScheduleSdo update(@PathVariable Long id, @RequestBody TripScheduleSdi sdi) {
        return tripScheduleService.update(id, sdi);
    }

    // DELETE /api/admin/trip-schedules/{id}
    @DeleteMapping("/{id}")
    @Operation(summary = "Xoá lịch chạy (chuyến đã sinh giữ nguyên)")
    public SuccessSdo delete(@PathVariable Long id) {
        tripScheduleService.delete(id);
        return SuccessSdo.ok();
    }

    // POST /api/admin/trip-schedules/{id}/generate
    @PostMapping("/{id}/generate")
    @Operation(summary = "Sinh ngay các chuyến còn thiếu trong 60 ngày tới (BR-21)")
    public TripGeneratedSdo generate(@PathVariable Long id) {
        return tripScheduleService.generate(id);
    }
}
