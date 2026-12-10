package vn.pam.core.app.user.model;

/** Kết quả đăng nhập/đăng ký: body trả client + JWT để controller ghi vào cookie HttpOnly (L-10). */
public record LoginResult(AuthSdo body, String token) {
}
