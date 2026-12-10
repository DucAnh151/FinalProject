package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.pam.common.model.SuccessSdo;
import vn.pam.config.security.CurrentUser;
import vn.pam.config.security.jwt.AuthCookie;
import vn.pam.core.app.user.model.*;
import vn.pam.core.app.user.service.AuthService;
import vn.pam.core.app.wallet.model.OtpIssuedSdo;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Đăng ký, đăng nhập, hồ sơ cá nhân")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;
    private final AuthCookie authCookie;

    // POST /api/auth/register
    @PostMapping("/register")
    @Operation(summary = "Đăng ký tài khoản CUSTOMER, đặt cookie phiên HttpOnly")
    public ResponseEntity<AuthSdo> register(@RequestBody RegisterSdi sdi, HttpServletResponse response) {
        LoginResult result = authService.register(sdi);
        authCookie.write(response, result.token());
        return ResponseEntity.status(HttpStatus.CREATED).body(result.body());
    }

    // POST /api/auth/login
    @PostMapping("/login")
    @Operation(summary = "Đăng nhập bằng email hoặc SĐT, đặt cookie phiên HttpOnly; sai 5 lần khoá 15 phút (BR-19)")
    public AuthSdo login(@RequestBody LoginSdi sdi, HttpServletResponse response) {
        LoginResult result = authService.login(sdi);
        authCookie.write(response, result.token());
        return result.body();
    }

    // POST /api/auth/forgot-password
    @PostMapping("/forgot-password")
    @Operation(summary = "Quên mật khẩu: gửi OTP (BR-12); luôn trả cùng thông báo dù tài khoản có tồn tại hay không")
    public OtpIssuedSdo forgotPassword(@RequestBody ForgotPasswordSdi sdi) {
        return authService.forgotPassword(sdi);
    }

    // POST /api/auth/reset-password
    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu bằng OTP; đăng xuất mọi phiên cũ, mở khoá đăng nhập (BR-19)")
    public SuccessSdo resetPassword(@RequestBody ResetPasswordSdi sdi) {
        authService.resetPassword(sdi);
        return SuccessSdo.ok("Đã đặt lại mật khẩu. Vui lòng đăng nhập bằng mật khẩu mới");
    }

    // POST /api/auth/logout
    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất: vô hiệu mọi phiên của user và xoá cookie")
    public SuccessSdo logout(HttpServletResponse response) {
        currentUser.optionalId().ifPresent(authService::logout);
        authCookie.clear(response);
        return SuccessSdo.ok("Đã đăng xuất");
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
    public SuccessSdo changePassword(@RequestBody ChangePasswordSdi sdi, HttpServletResponse response) {
        authCookie.write(response, authService.changePassword(currentUser.assertSelf(sdi.userId()), sdi));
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
