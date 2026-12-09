package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.SuccessSdo;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.booking.model.*;
import vn.pam.core.app.booking.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Giữ ghế, khai báo hành khách, hủy / hoàn thành đơn")
@RequiredArgsConstructor
public class BookingController {

    private static final UserActionSdi EMPTY_ACTION = new UserActionSdi(null, null);

    private final BookingService bookingService;
    private final CurrentUser currentUser;

    // POST /api/bookings
    @PostMapping
    @Operation(summary = "Giữ ghế 5 phút và tạo đơn PENDING (BR-01, BR-02, BR-03, BR-13)")
    public ResponseEntity<CreateBookingSdo> create(@RequestBody CreateBookingSdi sdi) {
        Long userId = currentUser.assertSelf(sdi.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(userId, sdi));
    }

    // GET /api/bookings/my?userId=
    @GetMapping("/my")
    @Operation(summary = "Danh sách đơn của tôi")
    public List<MyBookingSdo> myBookings(@RequestParam(required = false) Long userId) {
        return bookingService.myBookings(currentUser.assertSelf(userId));
    }

    // PUT /api/bookings/{id}/passengers
    @PutMapping("/{id}/passengers")
    @Operation(summary = "Khai báo hành khách cho từng ghế đang giữ")
    public SuccessSdo updatePassengers(@PathVariable Long id, @RequestBody PassengersSdi sdi) {
        bookingService.updatePassengers(id, currentUser.id(), sdi);
        return SuccessSdo.ok();
    }

    // POST /api/bookings/{id}/cancel
    @PostMapping("/{id}/cancel")
    @Operation(summary = "Hủy đơn; đơn đã thanh toán hoàn 90% vào ví (BR-04)")
    public CancelBookingSdo cancel(@PathVariable Long id, @RequestBody(required = false) UserActionSdi sdi) {
        UserActionSdi body = sdi != null ? sdi : EMPTY_ACTION;
        return bookingService.cancel(id, currentUser.assertSelf(body.userId()), body.reason());
    }

    // POST /api/bookings/{id}/complete
    @PostMapping("/{id}/complete")
    @Operation(summary = "Khách xác nhận đã đi xong chuyến")
    public BookingStatusSdo complete(@PathVariable Long id, @RequestBody(required = false) UserActionSdi sdi) {
        UserActionSdi body = sdi != null ? sdi : EMPTY_ACTION;
        return bookingService.complete(id, currentUser.assertSelf(body.userId()));
    }
}
