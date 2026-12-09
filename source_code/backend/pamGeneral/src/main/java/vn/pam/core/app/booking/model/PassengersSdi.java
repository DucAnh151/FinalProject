package vn.pam.core.app.booking.model;

import java.util.List;

public record PassengersSdi(List<PassengerSdi> passengers, Integer pickupStopId, Integer dropoffStopId) {
}
