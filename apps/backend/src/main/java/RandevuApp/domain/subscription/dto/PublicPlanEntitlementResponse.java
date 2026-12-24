package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.EntitlementKey;
import RandevuApp.domain.subscription.model.EntitlementValueType;

public record PublicPlanEntitlementResponse(
        EntitlementKey entitlementKey,
        EntitlementValueType valueType,
        Long limitValue,
        boolean unlimited,
        boolean enabled
) {
}
