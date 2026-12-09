package vn.pam.core.app.driver.service;

import vn.pam.config.security.AuthUser;
import vn.pam.core.app.booking.model.BookingConfirmedSdo;
import vn.pam.core.app.driver.model.*;

import java.util.List;

public interface DriverService {

    List<DriverTripSdo> trips(Long driverId);

    ManifestSdo manifest(Long tripId, AuthUser viewer);

    BookingConfirmedSdo confirmCash(Long bookingId, Long driverId);

    TripStatusSdo completeTrip(Long tripId, Long driverId);
}
