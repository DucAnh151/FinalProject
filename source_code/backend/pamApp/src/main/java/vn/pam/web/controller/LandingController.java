package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.core.app.landing.model.*;
import vn.pam.core.app.landing.service.LandingService;

import java.util.List;

@RestController
@RequestMapping("/api/landing")
@Tag(name = "Landing", description = "Dữ liệu trang chủ (public)")
@RequiredArgsConstructor
public class LandingController {

    private final LandingService landingService;

    // GET /api/landing/popular-routes
    @GetMapping("/popular-routes")
    @Operation(summary = "Tuyến phổ biến")
    public List<PopularRouteSdo> popularRoutes() {
        return landingService.popularRoutes();
    }

    // GET /api/landing/operators
    @GetMapping("/operators")
    @Operation(summary = "6 nhà xe nổi bật")
    public List<LandingOperatorSdo> operators() {
        return landingService.operators();
    }

    // GET /api/landing/banners
    @GetMapping("/banners")
    @Operation(summary = "Banner đang bật")
    public List<BannerSdo> banners() {
        return landingService.banners();
    }

    // GET /api/landing/stats
    @GetMapping("/stats")
    @Operation(summary = "Số liệu tổng quan trang chủ")
    public LandingStatsSdo stats() {
        return landingService.stats();
    }
}
