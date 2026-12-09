package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.review.model.*;
import vn.pam.core.app.review.service.ReviewService;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@Tag(name = "Reviews", description = "Đánh giá chuyến đi")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUser currentUser;

    // POST /api/reviews
    @PostMapping
    @Operation(summary = "Đánh giá 1-5 sao sau khi hoàn thành chuyến (BR-16)")
    public ResponseEntity<ReviewCreatedSdo> create(@RequestBody ReviewSdi sdi) {
        Long userId = currentUser.assertSelf(sdi.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(userId, sdi));
    }

    // GET /api/reviews/recent?limit=10
    @GetMapping("/recent")
    @Operation(summary = "Đánh giá mới nhất cho trang chủ (tối đa 20)")
    public List<RecentReviewSdo> recent(@RequestParam(required = false) Integer limit) {
        return reviewService.recent(limit);
    }
}
