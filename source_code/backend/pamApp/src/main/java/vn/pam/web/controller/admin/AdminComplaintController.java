package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.PageSdo;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.booking.model.ComplaintApproveSdi;
import vn.pam.core.app.booking.model.ComplaintRejectSdi;
import vn.pam.core.app.booking.model.ComplaintSdo;
import vn.pam.core.app.booking.service.ComplaintService;

@RestController
@RequestMapping("/api/admin/complaints")
@Tag(name = "Admin - Khiếu nại")
@RequiredArgsConstructor
public class AdminComplaintController {

    private final ComplaintService complaintService;
    private final CurrentUser currentUser;

    // GET /api/admin/complaints?page=&size=&q=&status=
    @GetMapping
    @Operation(summary = "Danh sách khiếu nại phân trang (page từ 1, size mặc định 20, tối đa 100), tìm theo mã/khách/SĐT")
    public PageSdo<ComplaintSdo> list(@RequestParam(required = false) Integer page,
                                      @RequestParam(required = false) Integer size,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(required = false) String status) {
        return complaintService.list(page, size, q, status);
    }

    // GET /api/admin/complaints/{id}
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết khiếu nại, kèm ảnh minh chứng")
    public ComplaintSdo detail(@PathVariable Long id) {
        return complaintService.detail(id);
    }

    // POST /api/admin/complaints/{id}/approve
    @PostMapping("/{id}/approve")
    @Operation(summary = "Duyệt khiếu nại: hoàn tiền vào ví, hủy đơn + nhả ghế, báo khách (BR-20, BR-09)")
    public ComplaintSdo approve(@PathVariable Long id, @RequestBody ComplaintApproveSdi sdi) {
        return complaintService.approve(currentUser.id(), id, sdi);
    }

    // POST /api/admin/complaints/{id}/reject
    @PostMapping("/{id}/reject")
    @Operation(summary = "Từ chối khiếu nại (bắt buộc ghi chú), báo khách (BR-20)")
    public ComplaintSdo reject(@PathVariable Long id, @RequestBody ComplaintRejectSdi sdi) {
        return complaintService.reject(currentUser.id(), id, sdi);
    }
}
