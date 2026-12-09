package vn.pam.core.app.booking.service;

import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;

/**
 * Xác nhận đơn + xuất vé QR + xét VIP. Dùng chung cho thanh toán online
 * (PaymentService) và tài xế thu tiền mặt (DriverService). Phải gọi trong transaction.
 */
public interface BookingConfirmService {

    BookingConfirmedSdo confirmAndIssueTickets(Booking booking, String paymentMethod);
}
