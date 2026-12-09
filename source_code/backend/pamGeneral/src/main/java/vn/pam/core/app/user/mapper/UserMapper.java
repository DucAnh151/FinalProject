package vn.pam.core.app.user.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.model.UserSdo;

@Component
public class UserMapper {

    public UserSdo toSdo(User u) {
        return toSdo(u, null);
    }

    public UserSdo toSdo(User u, String token) {
        return new UserSdo(
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getPhoneNumber(),
                u.getRole(),
                u.getAvatarUrl(),
                u.balance(),
                u.tier(),
                u.ticketCount(),
                u.tripCount(),
                u.getPaymentPin() != null,
                token);
    }
}
