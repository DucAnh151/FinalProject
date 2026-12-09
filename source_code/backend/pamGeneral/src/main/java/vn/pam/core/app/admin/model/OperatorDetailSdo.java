package vn.pam.core.app.admin.model;

import java.util.List;

public record OperatorDetailSdo(List<AdminVehicleSdo> vehicles, List<AdminTripSdo> trips) {
}
