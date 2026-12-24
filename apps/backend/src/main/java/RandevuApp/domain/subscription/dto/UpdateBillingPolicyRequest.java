package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.TrialEligibilityScope;
import RandevuApp.integration.billing.model.BillingProvider;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateBillingPolicyRequest(
        Long defaultOnboardingPlanPriceId,
        Long fallbackPlanPriceId,
        @NotNull(message = "gracePeriodDays is required")
        @Min(value = 0, message = "gracePeriodDays must be zero or greater")
        Integer gracePeriodDays,
        @NotNull(message = "trialEligibilityScope is required")
        TrialEligibilityScope trialEligibilityScope,
        @NotNull(message = "maxTrialsPerOwner is required")
        @Min(value = 1, message = "maxTrialsPerOwner must be at least 1")
        Integer maxTrialsPerOwner,
        @NotNull(message = "activeBillingProvider is required")
        BillingProvider activeBillingProvider
) {
}
