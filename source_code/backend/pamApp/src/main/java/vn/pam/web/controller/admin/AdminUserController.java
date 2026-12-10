package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.PageSdo;
import vn.pam.common.model.PatchBody;
import vn.pam.common.model.SuccessSdo;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.admin.service.AdminUserService;
import vn.pam.core.app.wallet.model.WalletBalanceSdo;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Admin - Người dùng", description = "BR-14: chỉ CRUD tài khoản CUSTOMER / DRIVER")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    // GET /api/admin/users?page=&size=&q=&role=&status=
    @GetMapping
    @Operation(summary = "Danh sách user phân trang (page từ 1, size mặc định 20, tối đa 100); lọc role, status=ACTIVE|INACTIVE")
    public PageSdo<AdminUserSdo> list(@RequestParam(required = false) Integer page,
                                      @RequestParam(required = false) Integer size,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(required = false) String role,
                                      @RequestParam(required = false) String status) {
        return adminUserService.list(page, size, q, role, status);
    }

    // POST /api/admin/users
    @PostMapping
    @Operation(summary = "Tạo tài khoản CUSTOMER / DRIVER")
    public ResponseEntity<AdminUserSdo> create(@RequestBody AdminUserSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminUserService.create(sdi));
    }

    // PUT /api/admin/users/{id}
    @PutMapping("/{id}")
    @Operation(summary = "Sửa thông tin / khoá - mở khoá tài khoản")
    public AdminUserSdo update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return adminUserService.update(id, new PatchBody(body));
    }

    // PUT /api/admin/users/{id}/reset-password
    @PutMapping("/{id}/reset-password")
    @Operation(summary = "Đặt lại mật khẩu")
    public SuccessSdo resetPassword(@PathVariable Long id, @RequestBody PasswordResetSdi sdi) {
        adminUserService.resetPassword(id, sdi.newPassword());
        return SuccessSdo.ok("Đã cập nhật mật khẩu thành công");
    }

    // PUT /api/admin/users/{id}/role
    @PutMapping("/{id}/role")
    @Operation(summary = "Đổi role CUSTOMER ↔ DRIVER")
    public UserRoleSdo changeRole(@PathVariable Long id, @RequestBody RoleSdi sdi) {
        return adminUserService.changeRole(id, sdi.role());
    }

    // POST /api/admin/users/{id}/topup
    @PostMapping("/{id}/topup")
    @Operation(summary = "Nạp tiền hộ, tự xét VIP theo tổng nạp (BR-07)")
    public WalletBalanceSdo topup(@PathVariable Long id, @RequestBody AmountSdi sdi) {
        return adminUserService.topup(id, sdi.amount());
    }

    // PUT /api/admin/users/{id}/vip
    @PutMapping("/{id}/vip")
    @Operation(summary = "Nâng VIP thủ công")
    public UserTierSdo upgradeVip(@PathVariable Long id) {
        return adminUserService.upgradeVip(id);
    }

    // POST /api/admin/users/{id}/unlock
    @PostMapping("/{id}/unlock")
    @Operation(summary = "Mở khoá sớm tài khoản bị khoá tạm do nhập sai mật khẩu/PIN (BR-19)")
    public AdminUserSdo unlock(@PathVariable Long id) {
        return adminUserService.unlock(id);
    }

    // DELETE /api/admin/users/{id}
    @DeleteMapping("/{id}")
    @Operation(summary = "Xoá tài khoản CUSTOMER không còn đơn đang hoạt động")
    public SuccessSdo delete(@PathVariable Long id) {
        adminUserService.delete(id);
        return SuccessSdo.ok("Đã xóa tài khoản thành công");
    }
}
