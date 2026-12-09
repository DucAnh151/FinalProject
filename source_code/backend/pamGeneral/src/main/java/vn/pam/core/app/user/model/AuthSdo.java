package vn.pam.core.app.user.model;

public record AuthSdo(boolean success, UserSdo user) {

    public static AuthSdo of(UserSdo user) {
        return new AuthSdo(true, user);
    }
}
