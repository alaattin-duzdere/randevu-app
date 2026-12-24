package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.dto.PublicSubscriptionPlanResponse;
import RandevuApp.domain.subscription.mapper.SubscriptionPlanMapper;
import RandevuApp.domain.subscription.model.PlanEntitlement;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.service.IPlanEntitlementDomainService;
import RandevuApp.domain.subscription.service.IPlanPriceDomainService;
import RandevuApp.domain.subscription.service.IPublicBillingCatalogService;
import RandevuApp.domain.subscription.service.ISubscriptionPlanDomainService;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PublicBillingCatalogServiceImpl implements IPublicBillingCatalogService {

    private final ISubscriptionPlanDomainService planDomainService;
    private final IPlanPriceDomainService planPriceDomainService;
    private final IPlanEntitlementDomainService planEntitlementDomainService;
    private final SubscriptionPlanMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<PublicSubscriptionPlanResponse> listPublishedPublicPlans() {
        List<SubscriptionPlan> plans = planDomainService.findAllPublishedPublic();
        List<Long> planIds = plans.stream().map(SubscriptionPlan::getId).toList();
        Map<Long, List<PlanPrice>> activePricesByPlanId = planPriceDomainService.findActiveByPlanIds(planIds).stream()
                .collect(Collectors.groupingBy(price -> price.getPlan().getId()));
        Map<Long, List<PlanEntitlement>> entitlementsByPlanId = planEntitlementDomainService.findAllByPlanIds(planIds).stream()
                .collect(Collectors.groupingBy(entitlement -> entitlement.getPlan().getId()));

        return plans.stream()
                .filter(plan -> !activePricesByPlanId.getOrDefault(plan.getId(), Collections.emptyList()).isEmpty())
                .map(plan -> mapper.toPublicResponse(
                        plan,
                        activePricesByPlanId.get(plan.getId()),
                        entitlementsByPlanId.getOrDefault(plan.getId(), Collections.emptyList())
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PublicSubscriptionPlanResponse getPublicPlan(Long planId) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        if (!plan.isPublic() || plan.getStatus() == SubscriptionPlanStatus.DRAFT) {
            throw new ResourceNotFoundException("SubscriptionPlan", "id", planId);
        }

        List<PlanPrice> prices = plan.getStatus() == SubscriptionPlanStatus.PUBLISHED
                ? planPriceDomainService.findActiveByPlanId(plan.getId())
                : planPriceDomainService.findAllByPlanId(plan.getId());
        List<PlanEntitlement> entitlements = planEntitlementDomainService.findAllByPlanId(plan.getId());

        return mapper.toPublicResponse(plan, prices, entitlements);
    }
}
