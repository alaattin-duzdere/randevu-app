package RandevuApp.domain.subscription.dto;

import jakarta.validation.constraints.Min;

public record UpdatePlanEntitlementRequest(
        @Min(value = 0, message = "Entitlement limit value must be zero or greater.")
        Long limitValue,

        Boolean unlimited,

        Boolean enabled
) {
}
