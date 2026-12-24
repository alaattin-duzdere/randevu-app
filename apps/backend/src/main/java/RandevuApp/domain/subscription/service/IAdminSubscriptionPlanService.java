package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.dto.CreatePlanPriceRequest;
import RandevuApp.domain.subscription.dto.CreateSubscriptionPlanRequest;
import RandevuApp.domain.subscription.dto.PlanPriceResponse;
import RandevuApp.domain.subscription.dto.SubscriptionPlanResponse;
import RandevuApp.domain.subscription.dto.UpdatePlanPriceRequest;
import RandevuApp.domain.subscription.dto.UpdateSubscriptionPlanRequest;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;

import java.util.List;

public interface IAdminSubscriptionPlanService {

    SubscriptionPlanResponse createPlan(CreateSubscriptionPlanRequest request);

    SubscriptionPlanResponse updatePlan(Long planId, UpdateSubscriptionPlanRequest request);

    SubscriptionPlanResponse publishPlan(Long planId);

    SubscriptionPlanResponse archivePlan(Long planId);

    SubscriptionPlanResponse getPlan(Long planId);

    List<SubscriptionPlanResponse> listPlans(SubscriptionPlanStatus statusFilter);

    PlanPriceResponse createPlanPrice(Long planId, CreatePlanPriceRequest request);

    PlanPriceResponse updatePlanPrice(Long planId, Long priceId, UpdatePlanPriceRequest request);

    PlanPriceResponse deactivatePlanPrice(Long planId, Long priceId);
}
