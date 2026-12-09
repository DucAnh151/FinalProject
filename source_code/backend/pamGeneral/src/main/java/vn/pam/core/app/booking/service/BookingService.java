package vn.pam.core.app.booking.service;

import vn.pam.core.app.booking.model.*;

import java.util.List;

public interface BookingService {

    CreateBookingSdo create(Long userId, CreateBookingSdi sdi);

    List<MyBookingSdo> myBookings(Long userId);

    void updatePassengers(Long bookingId, Long userId, PassengersSdi sdi);

    CancelBookingSdo cancel(Long bookingId, Long userId, String reason);

    BookingStatusSdo complete(Long bookingId, Long userId);
}
