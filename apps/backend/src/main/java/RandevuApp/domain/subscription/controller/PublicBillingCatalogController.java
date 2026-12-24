package RandevuApp.domain.subscription.controller;

import RandevuApp.domain.subscription.dto.PublicSubscriptionPlanResponse;
import RandevuApp.domain.subscription.service.IPublicBillingCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/billing/plans")
@RequiredArgsConstructor
public class PublicBillingCatalogController {

    private final IPublicBillingCatalogService publicBillingCatalogService;

    @GetMapping
    public List<PublicSubscriptionPlanResponse> listPublishedPlans() {
        return publicBillingCatalogService.listPublishedPublicPlans();
    }

    @GetMapping("/{planId}")
    public PublicSubscriptionPlanResponse getPublicPlan(@PathVariable Long planId) {
        return publicBillingCatalogService.getPublicPlan(planId);
    }
}
