package vn.pam.web.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.landing.model.PolicySdo;
import vn.pam.core.app.landing.model.PolicyUpdateSdi;
import vn.pam.core.app.landing.service.PolicyService;

@RestController
@RequestMapping("/api/admin/policies")
@Tag(name = "Admin - Quy định")
@RequiredArgsConstructor
public class AdminPolicyController {

    private final PolicyService policyService;
    private final CurrentUser currentUser;

    // PUT /api/admin/policies/{slug}
    @PutMapping("/{slug}")
    @Operation(summary = "Sửa tiêu đề + nội dung (văn bản thuần) một mục Quy định")
    public PolicySdo update(@PathVariable String slug, @RequestBody PolicyUpdateSdi sdi) {
        return policyService.update(currentUser.id(), slug, sdi);
    }
}
