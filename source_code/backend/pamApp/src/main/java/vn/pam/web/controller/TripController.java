package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.core.app.trip.model.*;
import vn.pam.core.app.trip.service.TripService;

import java.util.List;

@RestController
@RequestMapping("/api/trips")
@Tag(name = "Trips", description = "Tìm chuyến, sơ đồ ghế, điểm đón/trả (public)")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;

    // GET /api/trips/search?originId=&destinationId=&departureDate=YYYY-MM-DD
    @GetMapping("/search")
    @Operation(summary = "Tìm chuyến OPEN theo tuyến + ngày (giờ VN), bỏ chuyến còn < 60 phút (BR-06)")
    public TripSearchSdo search(@RequestParam(required = false) Integer originId,
                                @RequestParam(required = false) Integer destinationId,
                                @RequestParam(required = false) String departureDate) {
        return tripService.search(originId, destinationId, departureDate);
    }

    // GET /api/trips/provinces
    @GetMapping("/provinces")
    @Operation(summary = "Danh sách tỉnh/thành cho dropdown tìm kiếm")
    public List<ProvinceSdo> provinces() {
        return tripService.provinces();
    }

    // GET /api/trips/{id}/seat-map
    @GetMapping("/{id}/seat-map")
    @Operation(summary = "Sơ đồ ghế + trạng thái từng ghế của chuyến")
    public SeatMapSdo seatMap(@PathVariable Long id) {
        return tripService.seatMap(id);
    }

    // GET /api/trips/{id}/stops
    @GetMapping("/{id}/stops")
    @Operation(summary = "Điểm đón/trả theo tuyến của chuyến")
    public TripStopsSdo stops(@PathVariable Long id) {
        return tripService.stops(id);
    }
}
