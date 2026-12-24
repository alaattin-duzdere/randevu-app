package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.service.params.CreatePlanPriceParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanPriceParams;

import java.util.Collection;
import java.util.List;

public interface IPlanPriceDomainService {

    PlanPrice createEntity(SubscriptionPlan plan, CreatePlanPriceParams params);

    PlanPrice applyUpdate(PlanPrice price, UpdatePlanPriceParams params);

    PlanPrice deactivate(PlanPrice price);

    PlanPrice save(PlanPrice price);

    PlanPrice getById(Long priceId);

    PlanPrice getByIdAndPlanId(Long priceId, Long planId);

    List<PlanPrice> findAllByPlanId(Long planId);

    List<PlanPrice> findActiveByPlanId(Long planId);

    List<PlanPrice> findAllByPlanIds(Collection<Long> planIds);

    List<PlanPrice> findActiveByPlanIds(Collection<Long> planIds);
}
