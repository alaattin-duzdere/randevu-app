package RandevuApp.domain.subscription.mapper;

import RandevuApp.domain.subscription.dto.BillingPolicyResponse;
import RandevuApp.domain.subscription.model.BillingPolicy;
import org.springframework.stereotype.Component;

@Component
public class BillingPolicyMapper {

    public BillingPolicyResponse toResponse(BillingPolicy policy) {
        return new BillingPolicyResponse(
                policy.getDefaultOnboardingPlanPriceId(),
                policy.getFallbackPlanPriceId(),
                policy.getGracePeriodDays(),
                policy.getTrialEligibilityScope(),
                policy.getMaxTrialsPerOwner(),
                policy.getActiveBillingProvider(),
                policy.getUpdatedAt()
        );
    }
}
