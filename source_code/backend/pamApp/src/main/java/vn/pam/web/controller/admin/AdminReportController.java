package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.admin.model.AdminBookingSdo;
import vn.pam.core.app.admin.model.AdminPaymentSdo;
import vn.pam.core.app.admin.model.AdminStatsSdo;
import vn.pam.core.app.admin.service.AdminReportService;
import vn.pam.core.app.driver.model.DriverTripSdo;
import vn.pam.core.app.driver.model.ManifestSdo;
import vn.pam.core.app.driver.service.DriverService;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin - Báo cáo")
@RequiredArgsConstructor
public class AdminReportController {

    private final AdminReportService adminReportService;
    private final DriverService driverService;
    private final CurrentUser currentUser;

    // GET /api/admin/bookings
    @GetMapping("/bookings")
    @Operation(summary = "200 đơn gần nhất")
    public List<AdminBookingSdo> bookings() {
        return adminReportService.bookings();
    }

    // GET /api/admin/payments
    @GetMapping("/payments")
    @Operation(summary = "100 giao dịch gần nhất")
    public List<AdminPaymentSdo> payments() {
        return adminReportService.payments();
    }

    // GET /api/admin/stats
    @GetMapping("/stats")
    @Operation(summary = "Doanh thu 30 ngày theo ngày (giờ VN) + tổng hợp đơn")
    public AdminStatsSdo stats() {
        return adminReportService.stats();
    }

    // GET /api/admin/driver-trips?driverId= — alias màn tài xế đang gọi (DRIVER được phép)
    @GetMapping("/driver-trips")
    @Operation(summary = "Alias của GET /api/driver/trips")
    public List<DriverTripSdo> driverTrips(@RequestParam(required = false) Long driverId) {
        return driverService.trips(currentUser.assertSelfOrAdmin(driverId));
    }

    // GET /api/admin/driver-manifest/{tripId} — alias màn tài xế đang gọi (DRIVER được phép)
    @GetMapping("/driver-manifest/{tripId}")
    @Operation(summary = "Alias của GET /api/driver/trips/{tripId}/manifest")
    public ManifestSdo driverManifest(@PathVariable Long tripId) {
        return driverService.manifest(tripId, currentUser.get());
    }
}
