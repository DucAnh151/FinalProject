package vn.pam.core.app.landing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.core.app.landing.entity.Policy;
import vn.pam.core.app.landing.model.PolicySdo;
import vn.pam.core.app.landing.model.PolicyUpdateSdi;
import vn.pam.core.app.landing.repo.PolicyRepo;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyServiceImpl implements PolicyService {

    private static final int TITLE_MAX = 200;

    private final PolicyRepo policyRepo;

    @Override
    @Transactional(readOnly = true)
    public List<PolicySdo> list() {
        return policyRepo.findAllByOrderByIdAsc().stream().map(PolicyServiceImpl::toSdo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PolicySdo get(String slug) {
        return toSdo(require(slug));
    }

    @Override
    @Transactional
    public PolicySdo update(Long adminId, String slug, PolicyUpdateSdi sdi) {
        if (sdi == null || sdi.title() == null || sdi.title().isBlank()) {
            throw BusinessException.badRequest("Tiêu đề không được để trống");
        }
        if (sdi.content() == null || sdi.content().isBlank()) {
            throw BusinessException.badRequest("Nội dung không được để trống");
        }
        if (sdi.title().trim().length() > TITLE_MAX) {
            throw BusinessException.badRequest("Tiêu đề tối đa " + TITLE_MAX + " ký tự");
        }
        if (sdi.content().length() > BusinessRule.POLICY_CONTENT_MAX) {
            throw BusinessException.badRequest("Nội dung tối đa " + BusinessRule.POLICY_CONTENT_MAX + " ký tự");
        }
        Policy p = require(slug);
        p.setTitle(sdi.title().trim());
        p.setContent(sdi.content().trim());
        p.setUpdatedBy(adminId);
        log.info("[Policy] Admin {} sửa mục {}", adminId, slug);
        return toSdo(policyRepo.saveAndFlush(p));
    }

    private Policy require(String slug) {
        return policyRepo.findBySlug(slug).orElseThrow(() -> BusinessException.notFound("Không tìm thấy mục quy định"));
    }

    private static PolicySdo toSdo(Policy p) {
        return new PolicySdo(p.getSlug(), p.getTitle(), p.getContent(), p.getUpdatedAt());
    }
}
