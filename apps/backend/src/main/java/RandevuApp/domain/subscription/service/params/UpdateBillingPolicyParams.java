package RandevuApp.domain.subscription.service.params;

import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.TrialEligibilityScope;
import RandevuApp.integration.billing.model.BillingProvider;
import lombok.Builder;

@Builder
public record UpdateBillingPolicyParams(
        PlanPrice defaultOnboardingPlanPrice,
        PlanPrice fallbackPlanPrice,
        Integer gracePeriodDays,
        TrialEligibilityScope trialEligibilityScope,
        Integer maxTrialsPerOwner,
        BillingProvider activeBillingProvider
) {
}
