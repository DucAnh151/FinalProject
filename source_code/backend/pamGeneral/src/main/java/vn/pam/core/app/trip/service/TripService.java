package vn.pam.core.app.trip.service;

import vn.pam.core.app.trip.model.*;

import java.util.List;

public interface TripService {

    TripSearchSdo search(Integer originId, Integer destinationId, String departureDate);

    List<ProvinceSdo> provinces();

    SeatMapSdo seatMap(Long tripId);

    TripStopsSdo stops(Long tripId);

    /** BR-06: job đóng bán chuyến sắp khởi hành. Trả về số chuyến đã đóng. */
    int closeUpcomingTrips();
}
