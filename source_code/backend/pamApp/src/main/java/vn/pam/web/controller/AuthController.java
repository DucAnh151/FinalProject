package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.SuccessSdo;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.user.model.*;
import vn.pam.core.app.user.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Đăng ký, đăng nhập, hồ sơ cá nhân")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;

    // POST /api/auth/register
    @PostMapping("/register")
    @Operation(summary = "Đăng ký tài khoản CUSTOMER, trả kèm token")
    public ResponseEntity<AuthSdo> register(@RequestBody RegisterSdi sdi) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(sdi));
    }

    // POST /api/auth/login
    @PostMapping("/login")
    @Operation(summary = "Đăng nhập bằng email hoặc số điện thoại, trả kèm token")
    public AuthSdo login(@RequestBody LoginSdi sdi) {
        return authService.login(sdi);
    }

    // PUT /api/auth/profile
    @PutMapping("/profile")
    @Operation(summary = "Cập nhật hồ sơ cá nhân")
    public AuthSdo updateProfile(@RequestBody ProfileSdi sdi) {
        return authService.updateProfile(currentUser.assertSelf(sdi.userId()), sdi);
    }

    // PUT /api/auth/change-password
    @PutMapping("/change-password")
    @Operation(summary = "Đổi mật khẩu")
    public SuccessSdo changePassword(@RequestBody ChangePasswordSdi sdi) {
        authService.changePassword(currentUser.assertSelf(sdi.userId()), sdi);
        return SuccessSdo.ok("Đã cập nhật mật khẩu thành công");
    }

    // PUT /api/auth/avatar
    @PutMapping("/avatar")
    @Operation(summary = "Cập nhật ảnh đại diện (BR-18)")
    public AuthSdo updateAvatar(@RequestBody AvatarSdi sdi) {
        return authService.updateAvatar(currentUser.assertSelf(sdi.userId()), sdi.avatarUrl());
    }

    // GET /api/auth/me?userId=
    @GetMapping("/me")
    @Operation(summary = "Thông tin user mới nhất (số dư ví, hạng VIP...)")
    public UserSdo me(@RequestParam(required = false) Long userId) {
        return authService.me(currentUser.assertSelfOrAdmin(userId));
    }
}
