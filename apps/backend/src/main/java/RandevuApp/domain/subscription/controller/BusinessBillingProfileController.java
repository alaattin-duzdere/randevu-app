package RandevuApp.domain.subscription.controller;

import RandevuApp.domain.subscription.dto.BusinessBillingProfileResponse;
import RandevuApp.domain.subscription.dto.UpsertBusinessBillingProfileRequest;
import RandevuApp.domain.subscription.service.IBusinessBillingProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/businesses/{businessId}/subscription/billing-profile")
@PreAuthorize("hasRole('BUSINESS_OWNER') and @businessAccess.isOwner(#businessId)")
@RequiredArgsConstructor
public class BusinessBillingProfileController {

    private final IBusinessBillingProfileService billingProfileService;

    @GetMapping
    public BusinessBillingProfileResponse getBillingProfile(@PathVariable Long businessId) {
        return billingProfileService.getBillingProfile(businessId);
    }

    @PutMapping
    public BusinessBillingProfileResponse upsertBillingProfile(
            @PathVariable Long businessId,
            @Valid @RequestBody UpsertBusinessBillingProfileRequest request
    ) {
        return billingProfileService.upsertBillingProfile(businessId, request);
    }
}
