package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.dto.PublicSubscriptionPlanResponse;

import java.util.List;

public interface IPublicBillingCatalogService {

    List<PublicSubscriptionPlanResponse> listPublishedPublicPlans();

    PublicSubscriptionPlanResponse getPublicPlan(Long planId);
}
