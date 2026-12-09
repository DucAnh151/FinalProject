package vn.pam.core.app.trip.model;

import java.util.List;

public record TripSearchSdo(int total, List<TripSearchItemSdo> trips) {
}
