package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.booking.model.ComplaintCreateSdi;
import vn.pam.core.app.booking.model.ComplaintSdo;
import vn.pam.core.app.booking.service.ComplaintService;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
@Tag(name = "Complaints", description = "Khiếu nại hoàn tiền của khách (BR-20)")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;
    private final CurrentUser currentUser;

    // POST /api/complaints
    @PostMapping
    @Operation(summary = "Gửi khiếu nại cho đơn của mình (BR-20): 3 loại D-4, mỗi đơn 1 khiếu nại đang chờ")
    public ResponseEntity<ComplaintSdo> create(@RequestBody ComplaintCreateSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(complaintService.create(currentUser.id(), sdi));
    }

    // GET /api/complaints/my
    @GetMapping("/my")
    @Operation(summary = "50 khiếu nại gần nhất của tôi")
    public List<ComplaintSdo> my() {
        return complaintService.mine(currentUser.id());
    }
}
