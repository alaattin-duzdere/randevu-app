package RandevuApp.domain.subscription.controller;

import RandevuApp.domain.subscription.dto.CreatePlanEntitlementRequest;
import RandevuApp.domain.subscription.dto.CreatePlanPriceRequest;
import RandevuApp.domain.subscription.dto.CreateSubscriptionPlanRequest;
import RandevuApp.domain.subscription.dto.PlanEntitlementResponse;
import RandevuApp.domain.subscription.dto.PlanPriceResponse;
import RandevuApp.domain.subscription.dto.SubscriptionPlanResponse;
import RandevuApp.domain.subscription.dto.UpdatePlanEntitlementRequest;
import RandevuApp.domain.subscription.dto.UpdatePlanPriceRequest;
import RandevuApp.domain.subscription.dto.UpdateSubscriptionPlanRequest;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.service.IAdminSubscriptionPlanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/billing/plans")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminSubscriptionPlanController {

    private final IAdminSubscriptionPlanService adminSubscriptionPlanService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionPlanResponse createPlan(@Valid @RequestBody CreateSubscriptionPlanRequest request) {
        return adminSubscriptionPlanService.createPlan(request);
    }

    @PutMapping("/{planId}")
    public SubscriptionPlanResponse updatePlan(
            @PathVariable Long planId,
            @Valid @RequestBody UpdateSubscriptionPlanRequest request
    ) {
        return adminSubscriptionPlanService.updatePlan(planId, request);
    }

    @PostMapping("/{planId}/publish")
    public SubscriptionPlanResponse publishPlan(@PathVariable Long planId) {
        return adminSubscriptionPlanService.publishPlan(planId);
    }

    @PostMapping("/{planId}/archive")
    public SubscriptionPlanResponse archivePlan(@PathVariable Long planId) {
        return adminSubscriptionPlanService.archivePlan(planId);
    }

    @GetMapping("/{planId}")
    public SubscriptionPlanResponse getPlan(@PathVariable Long planId) {
        return adminSubscriptionPlanService.getPlan(planId);
    }

    @GetMapping
    public List<SubscriptionPlanResponse> listPlans(
            @RequestParam(required = false) SubscriptionPlanStatus status
    ) {
        return adminSubscriptionPlanService.listPlans(status);
    }

    @PostMapping("/{planId}/prices")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanPriceResponse createPlanPrice(
            @PathVariable Long planId,
            @Valid @RequestBody CreatePlanPriceRequest request
    ) {
        return adminSubscriptionPlanService.createPlanPrice(planId, request);
    }

    @PutMapping("/{planId}/prices/{priceId}")
    public PlanPriceResponse updatePlanPrice(
            @PathVariable Long planId,
            @PathVariable Long priceId,
            @Valid @RequestBody UpdatePlanPriceRequest request
    ) {
        return adminSubscriptionPlanService.updatePlanPrice(planId, priceId, request);
    }

    @PostMapping("/{planId}/prices/{priceId}/deactivate")
    public PlanPriceResponse deactivatePlanPrice(
            @PathVariable Long planId,
            @PathVariable Long priceId
    ) {
        return adminSubscriptionPlanService.deactivatePlanPrice(planId, priceId);
    }

    @PostMapping("/{planId}/entitlements")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanEntitlementResponse addPlanEntitlement(
            @PathVariable Long planId,
            @Valid @RequestBody CreatePlanEntitlementRequest request
    ) {
        return adminSubscriptionPlanService.addPlanEntitlement(planId, request);
    }

    @PutMapping("/{planId}/entitlements/{entitlementId}")
    public PlanEntitlementResponse updatePlanEntitlement(
            @PathVariable Long planId,
            @PathVariable Long entitlementId,
            @Valid @RequestBody UpdatePlanEntitlementRequest request
    ) {
        return adminSubscriptionPlanService.updatePlanEntitlement(planId, entitlementId, request);
    }

    @DeleteMapping("/{planId}/entitlements/{entitlementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePlanEntitlement(
            @PathVariable Long planId,
            @PathVariable Long entitlementId
    ) {
        adminSubscriptionPlanService.removePlanEntitlement(planId, entitlementId);
    }
}
