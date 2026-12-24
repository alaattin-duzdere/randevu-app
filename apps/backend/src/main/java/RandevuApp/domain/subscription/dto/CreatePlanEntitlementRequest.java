package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.EntitlementKey;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreatePlanEntitlementRequest(
        @NotNull(message = "Entitlement key is required.")
        EntitlementKey entitlementKey,

        @Min(value = 0, message = "Entitlement limit value must be zero or greater.")
        Long limitValue,

        Boolean unlimited,

        Boolean enabled
) {
}
