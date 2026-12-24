package RandevuApp.domain.subscription.service.params;

import RandevuApp.domain.subscription.model.EntitlementKey;

public record CreatePlanEntitlementParams(
        EntitlementKey entitlementKey,
        Long limitValue,
        Boolean unlimited,
        Boolean enabled
) {
}
