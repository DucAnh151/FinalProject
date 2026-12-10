package vn.pam.core.app.admin.service;

import vn.pam.common.model.PageSdo;
import vn.pam.core.app.admin.model.AdminBookingSdo;
import vn.pam.core.app.admin.model.AdminPaymentSdo;
import vn.pam.core.app.admin.model.AdminStatsSdo;

public interface AdminReportService {

    /** Phân trang + tìm kiếm (PYC-01 §3.7); status rỗng = mọi trạng thái. */
    PageSdo<AdminBookingSdo> bookings(Integer page, Integer size, String q, String status);

    PageSdo<AdminPaymentSdo> payments(Integer page, Integer size, String q, String status);

    AdminStatsSdo stats();
}
