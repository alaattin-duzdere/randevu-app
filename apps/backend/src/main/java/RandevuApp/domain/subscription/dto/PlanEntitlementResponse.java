package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.EntitlementKey;
import RandevuApp.domain.subscription.model.EntitlementValueType;

import java.time.Instant;

public record PlanEntitlementResponse(
        Long id,
        Long planId,
        EntitlementKey entitlementKey,
        EntitlementValueType valueType,
        Long limitValue,
        boolean unlimited,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
}
