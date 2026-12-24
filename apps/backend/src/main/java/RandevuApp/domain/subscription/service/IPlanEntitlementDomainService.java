package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.PlanEntitlement;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.service.params.CreatePlanEntitlementParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanEntitlementParams;

import java.util.Collection;
import java.util.List;

public interface IPlanEntitlementDomainService {

    PlanEntitlement createEntity(SubscriptionPlan plan, CreatePlanEntitlementParams params);

    PlanEntitlement applyUpdate(PlanEntitlement entitlement, UpdatePlanEntitlementParams params);

    void validateRemovable(PlanEntitlement entitlement);

    PlanEntitlement save(PlanEntitlement entitlement);

    void delete(PlanEntitlement entitlement);

    PlanEntitlement getByIdAndPlanId(Long entitlementId, Long planId);

    List<PlanEntitlement> findAllByPlanId(Long planId);

    List<PlanEntitlement> findAllByPlanIds(Collection<Long> planIds);
}
