package vn.pam.core.app.admin.service;

import vn.pam.common.model.PageSdo;
import vn.pam.common.model.PatchBody;
import vn.pam.core.app.admin.model.AdminTripSdi;
import vn.pam.core.app.admin.model.AdminTripSdo;

public interface AdminTripService {

    /** Phân trang + tìm kiếm (PYC-01 §3.7); status rỗng = mọi trạng thái. */
    PageSdo<AdminTripSdo> list(Integer page, Integer size, String q, String status);

    AdminTripSdo create(AdminTripSdi sdi);

    AdminTripSdo update(Long tripId, PatchBody body);

    void delete(Long tripId);
}
