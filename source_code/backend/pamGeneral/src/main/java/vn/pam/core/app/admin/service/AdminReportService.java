package vn.pam.core.app.admin.service;

import vn.pam.core.app.admin.model.AdminBookingSdo;
import vn.pam.core.app.admin.model.AdminPaymentSdo;
import vn.pam.core.app.admin.model.AdminStatsSdo;

import java.util.List;

public interface AdminReportService {

    List<AdminBookingSdo> bookings();

    List<AdminPaymentSdo> payments();

    AdminStatsSdo stats();
}
