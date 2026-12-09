package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.driver.model.*;
import vn.pam.core.app.driver.service.DriverService;

import java.util.List;

@RestController
@RequestMapping("/api/driver")
@Tag(name = "Driver", description = "Chuyến được phân công, danh sách hành khách, thu tiền mặt")
@RequiredArgsConstructor
public class DriverController {

    private static final DriverActionSdi EMPTY_ACTION = new DriverActionSdi(null);

    private final DriverService driverService;
    private final CurrentUser currentUser;

    // GET /api/driver/trips?driverId=
    @GetMapping("/trips")
    @Operation(summary = "Chuyến được phân công cho tài xế")
    public List<DriverTripSdo> trips(@RequestParam(required = false) Long driverId) {
        return driverService.trips(currentUser.assertSelfOrAdmin(driverId));
    }

    // GET /api/driver/trips/{tripId}/manifest
    @GetMapping("/trips/{tripId}/manifest")
    @Operation(summary = "Danh sách hành khách + đơn tiền mặt chờ thu")
    public ManifestSdo manifest(@PathVariable Long tripId) {
        return driverService.manifest(tripId, currentUser.get());
    }

    // PUT /api/driver/bookings/{id}/confirm-cash
    @PutMapping("/bookings/{id}/confirm-cash")
    @Operation(summary = "Tài xế được phân công xác nhận đã thu tiền mặt (BR-10)")
    public BookingConfirmedSdo confirmCash(@PathVariable Long id, @RequestBody(required = false) DriverActionSdi sdi) {
        DriverActionSdi body = sdi != null ? sdi : EMPTY_ACTION;
        return driverService.confirmCash(id, currentUser.assertSelf(body.driverId()));
    }

    // PUT /api/driver/trips/{id}/complete
    @PutMapping("/trips/{id}/complete")
    @Operation(summary = "Tài xế xác nhận hoàn thành chuyến")
    public TripStatusSdo completeTrip(@PathVariable Long id, @RequestBody(required = false) DriverActionSdi sdi) {
        DriverActionSdi body = sdi != null ? sdi : EMPTY_ACTION;
        return driverService.completeTrip(id, currentUser.assertSelf(body.driverId()));
    }
}
