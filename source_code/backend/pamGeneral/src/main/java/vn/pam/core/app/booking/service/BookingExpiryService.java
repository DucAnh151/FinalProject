package vn.pam.core.app.booking.service;

import java.time.Instant;
import java.util.List;

/** BR-01: hủy đơn PENDING quá hạn giữ ghế và nhả ghế mồ côi. Dùng bởi scheduler. */
public interface BookingExpiryService {

    List<Long> findExpiredBookingIds(Instant now);

    /** Hủy 1 đơn quá hạn trong transaction riêng; bỏ qua nếu đơn đã đổi trạng thái. */
    boolean expireBooking(Long bookingId, Instant now);

    int releaseOrphanLocks(Instant now);

    /**
     * D-9: huỷ + nhả ghế mọi đơn tiền mặt chưa thu của chuyến vừa COMPLETED/CANCELLED. Tham gia transaction
     * của caller (đổi trạng thái chuyến và huỷ đơn cùng commit). Trả số đơn đã huỷ.
     */
    int cancelUncollectedCashByTrip(Long tripId);

    /** D-9: id đơn tiền mặt chưa thu của chuyến đã quá giờ khởi hành `CASH_PENDING_STALE_HOURS` giờ (job dọn dự phòng). */
    List<Long> findStaleCashBookingIds(Instant now);

    /** D-9: huỷ 1 đơn tiền mặt chưa thu trong transaction riêng; bỏ qua nếu đơn đã đổi trạng thái. */
    boolean cancelUncollectedCash(Long bookingId);
}
