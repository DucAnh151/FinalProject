package vn.pam.core.app.booking.service;

import java.time.Instant;
import java.util.List;

/** BR-01: hủy đơn PENDING quá hạn giữ ghế và nhả ghế mồ côi. Dùng bởi scheduler. */
public interface BookingExpiryService {

    List<Long> findExpiredBookingIds(Instant now);

    /** Hủy 1 đơn quá hạn trong transaction riêng; bỏ qua nếu đơn đã đổi trạng thái. */
    boolean expireBooking(Long bookingId, Instant now);

    int releaseOrphanLocks(Instant now);
}
