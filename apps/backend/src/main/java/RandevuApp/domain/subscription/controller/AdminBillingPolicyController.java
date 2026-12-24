package RandevuApp.domain.subscription.controller;

import RandevuApp.domain.subscription.dto.BillingPolicyResponse;
import RandevuApp.domain.subscription.dto.UpdateBillingPolicyRequest;
import RandevuApp.domain.subscription.service.IAdminBillingPolicyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/billing/policy")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminBillingPolicyController {

    private final IAdminBillingPolicyService adminBillingPolicyService;

    @GetMapping
    public BillingPolicyResponse getPolicy() {
        return adminBillingPolicyService.getPolicy();
    }

    @PutMapping
    public BillingPolicyResponse updatePolicy(@Valid @RequestBody UpdateBillingPolicyRequest request) {
        return adminBillingPolicyService.updatePolicy(request);
    }
}
