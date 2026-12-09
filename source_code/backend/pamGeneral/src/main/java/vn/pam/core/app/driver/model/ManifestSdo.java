package vn.pam.core.app.driver.model;

import java.util.List;

public record ManifestSdo(Long tripId, List<ManifestItemSdo> manifest, List<CashPendingSdo> cashPendingBookings) {
}
