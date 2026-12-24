package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.TrialEligibilityScope;
import RandevuApp.integration.billing.model.BillingProvider;

import java.time.Instant;

public record BillingPolicyResponse(
        Long defaultOnboardingPlanPriceId,
        Long fallbackPlanPriceId,
        Integer gracePeriodDays,
        TrialEligibilityScope trialEligibilityScope,
        Integer maxTrialsPerOwner,
        BillingProvider activeBillingProvider,
        Instant updatedAt
) {
}
