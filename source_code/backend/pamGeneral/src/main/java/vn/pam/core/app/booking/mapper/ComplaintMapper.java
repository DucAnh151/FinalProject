package vn.pam.core.app.booking.mapper;

import org.springframework.stereotype.Component;
import vn.pam.core.app.booking.entity.Complaint;
import vn.pam.core.app.booking.model.ComplaintSdo;
import vn.pam.core.app.trip.entity.Trip;
import vn.pam.core.app.trip.mapper.TripMapper;
import vn.pam.core.app.user.entity.User;

@Component
public class ComplaintMapper {

    /** Bản danh sách: không kèm ảnh. Gọi trong transaction (quan hệ LAZY). */
    public ComplaintSdo toSdo(Complaint c) {
        return build(c, false);
    }

    /** Bản chi tiết: kèm ảnh. */
    public ComplaintSdo toDetailSdo(Complaint c) {
        return build(c, true);
    }

    private ComplaintSdo build(Complaint c, boolean withImage) {
        Trip t = c.getBooking().getTrip();
        User u = c.getUser();
        boolean hasImage = c.getImageUrl() != null && !c.getImageUrl().isBlank();
        return new ComplaintSdo(c.getId(), c.getBookingId(), c.getUserId(),
                u != null ? u.getFullName() : null, u != null ? u.getPhoneNumber() : null,
                TripMapper.origin(t) + " → " + TripMapper.destination(t), t.getDepartureTime(),
                c.getType(), c.getReason(), hasImage, withImage ? c.getImageUrl() : null,
                c.getClaimedAmount(), c.getStatus(), c.getRefundAmount(), c.getAdminNote(),
                c.getCreatedAt(), c.getHandledAt());
    }
}
