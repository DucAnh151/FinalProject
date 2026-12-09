package vn.pam.core.app.admin.service;

import vn.pam.common.model.PatchBody;
import vn.pam.core.app.admin.model.AdminTripSdi;
import vn.pam.core.app.admin.model.AdminTripSdo;

import java.util.List;

public interface AdminTripService {

    List<AdminTripSdo> list();

    AdminTripSdo create(AdminTripSdi sdi);

    AdminTripSdo update(Long tripId, PatchBody body);

    void delete(Long tripId);
}
