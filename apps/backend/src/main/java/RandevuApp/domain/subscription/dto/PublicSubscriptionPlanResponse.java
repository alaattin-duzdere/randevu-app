package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;

import java.util.List;

public record PublicSubscriptionPlanResponse(
        Long id,
        String code,
        String name,
        String description,
        SubscriptionPlanStatus status,
        Integer displayOrder,
        List<PublicPlanPriceResponse> prices,
        List<PublicPlanEntitlementResponse> entitlements
) {
}
