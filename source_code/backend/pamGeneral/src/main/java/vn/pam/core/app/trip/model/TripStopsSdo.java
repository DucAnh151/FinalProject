package vn.pam.core.app.trip.model;

import java.util.List;

public record TripStopsSdo(Long tripId, List<StopSdo> stops) {
}
