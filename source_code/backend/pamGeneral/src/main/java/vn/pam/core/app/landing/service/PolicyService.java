package vn.pam.core.app.landing.service;

import vn.pam.core.app.landing.model.PolicySdo;
import vn.pam.core.app.landing.model.PolicyUpdateSdi;

import java.util.List;

/** Trang Quy định (công khai đọc; chỉ ADMIN sửa). */
public interface PolicyService {

    List<PolicySdo> list();

    /** Không có slug → 404. */
    PolicySdo get(String slug);

    PolicySdo update(Long adminId, String slug, PolicyUpdateSdi sdi);
}
