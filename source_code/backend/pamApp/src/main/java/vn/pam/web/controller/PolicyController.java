package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.core.app.landing.model.PolicySdo;
import vn.pam.core.app.landing.service.PolicyService;

import java.util.List;

@RestController
@RequestMapping("/api/policies")
@Tag(name = "Policies", description = "Trang Quy định (công khai)")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;

    // GET /api/policies
    @GetMapping
    @Operation(summary = "Danh sách mục Quy định (quy chế, khiếu nại, hoàn tiền) — công khai")
    public List<PolicySdo> list() {
        return policyService.list();
    }

    // GET /api/policies/{slug}
    @GetMapping("/{slug}")
    @Operation(summary = "Một mục Quy định theo slug — công khai")
    public PolicySdo get(@PathVariable String slug) {
        return policyService.get(slug);
    }
}
