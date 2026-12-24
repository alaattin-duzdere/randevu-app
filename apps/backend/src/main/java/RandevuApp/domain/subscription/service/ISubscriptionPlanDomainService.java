package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.service.params.CreateSubscriptionPlanParams;
import RandevuApp.domain.subscription.service.params.UpdateSubscriptionPlanParams;

import java.util.List;

public interface ISubscriptionPlanDomainService {

    String normalizeCode(String rawCode);

    void validateCodeIsUnique(String normalizedCode);

    void validatePublishable(SubscriptionPlan plan, List<PlanPrice> activePrices);

    SubscriptionPlan createEntity(CreateSubscriptionPlanParams params);

    SubscriptionPlan applyUpdate(SubscriptionPlan plan, UpdateSubscriptionPlanParams params);

    SubscriptionPlan markPublished(SubscriptionPlan plan);

    SubscriptionPlan markArchived(SubscriptionPlan plan);

    SubscriptionPlan save(SubscriptionPlan plan);

    SubscriptionPlan getById(Long planId);

    List<SubscriptionPlan> findAll(SubscriptionPlanStatus statusFilter);

    List<SubscriptionPlan> findAllPublishedPublic();
}
