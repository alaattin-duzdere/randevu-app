package RandevuApp.domain.subscription.service.impl;

import RandevuApp.config.BillingProperties;
import RandevuApp.domain.subscription.model.BillingPolicy;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.repository.BillingPolicyRepository;
import RandevuApp.domain.subscription.service.IBillingPolicyDomainService;
import RandevuApp.domain.subscription.service.params.UpdateBillingPolicyParams;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.integration.billing.BillingProviderRegistry;
import RandevuApp.integration.billing.model.BillingProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class BillingPolicyDomainServiceImpl implements IBillingPolicyDomainService {

    private final BillingPolicyRepository billingPolicyRepository;
    private final BillingProperties billingProperties;
    private final BillingProviderRegistry billingProviderRegistry;
    private final Clock clock;

    @Override
    public BillingPolicy getCurrentPolicy() {
        return billingPolicyRepository.findById(BillingPolicy.SINGLETON_ID)
                .orElseGet(this::buildDefaultPolicy);
    }

    @Override
    public BillingPolicy applyUpdate(BillingPolicy policy, UpdateBillingPolicyParams params) {
        if (params == null) {
            throw new InvalidInputException("Billing policy update parameters are required.");
        }

        validateGracePeriodDays(params.gracePeriodDays());
        validateTrialEligibility(params);
        validateActiveBillingProvider(params.activeBillingProvider());
        validatePolicyPlanPrice("defaultOnboardingPlanPriceId", params.defaultOnboardingPlanPrice());
        validatePolicyPlanPrice("fallbackPlanPriceId", params.fallbackPlanPrice());

        policy.setDefaultOnboardingPlanPriceId(
                params.defaultOnboardingPlanPrice() != null ? params.defaultOnboardingPlanPrice().getId() : null
        );
        policy.setFallbackPlanPriceId(
                params.fallbackPlanPrice() != null ? params.fallbackPlanPrice().getId() : null
        );
        policy.setGracePeriodDays(params.gracePeriodDays());
        policy.setTrialEligibilityScope(params.trialEligibilityScope());
        policy.setMaxTrialsPerOwner(params.maxTrialsPerOwner());
        policy.setActiveBillingProvider(params.activeBillingProvider());
        policy.setUpdatedAt(clock.instant());
        return policy;
    }

    @Override
    public BillingPolicy save(BillingPolicy policy) {
        return billingPolicyRepository.saveAndFlush(policy);
    }

    private void validateGracePeriodDays(Integer gracePeriodDays) {
        if (gracePeriodDays == null || gracePeriodDays < 0) {
            throw new InvalidInputException("gracePeriodDays must be zero or greater.");
        }
    }

    private void validateTrialEligibility(UpdateBillingPolicyParams params) {
        if (params.trialEligibilityScope() == null) {
            throw new InvalidInputException("trialEligibilityScope is required.");
        }
        if (params.maxTrialsPerOwner() == null || params.maxTrialsPerOwner() < 1) {
            throw new InvalidInputException("maxTrialsPerOwner must be at least 1.");
        }
    }

    private void validateActiveBillingProvider(BillingProvider activeBillingProvider) {
        if (activeBillingProvider == null) {
            throw new InvalidInputException("activeBillingProvider is required.");
        }
        if (!billingProviderRegistry.isRegistered(activeBillingProvider)) {
            throw new InvalidInputException(
                    "Billing provider '" + activeBillingProvider + "' is not registered in this environment."
            );
        }
    }

    private void validatePolicyPlanPrice(String fieldName, PlanPrice planPrice) {
        if (planPrice == null) {
            return;
        }
        if (planPrice.getPlan() == null || planPrice.getPlan().getStatus() != SubscriptionPlanStatus.PUBLISHED) {
            throw new InvalidInputException(
                    fieldName + " must reference a PlanPrice belonging to a PUBLISHED subscription plan."
            );
        }
        if (!planPrice.isActive()) {
            throw new InvalidInputException(fieldName + " must reference an active PlanPrice.");
        }
        if (planPrice.requiresUpfrontPayment()) {
            throw new InvalidInputException(
                    fieldName + " must reference a zero-price or cardless-trial PlanPrice requiring no immediate upfront payment."
            );
        }
    }

    private BillingPolicy buildDefaultPolicy() {
        BillingProvider configuredProvider = billingProperties.getActiveProvider();
        BillingProvider defaultProvider = (configuredProvider != null
                && billingProviderRegistry.isRegistered(configuredProvider))
                ? configuredProvider
                : BillingProvider.INTERNAL;

        return BillingPolicy.builder()
                .id(BillingPolicy.SINGLETON_ID)
                .defaultOnboardingPlanPriceId(null)
                .fallbackPlanPriceId(null)
                .gracePeriodDays(BillingPolicy.DEFAULT_GRACE_PERIOD_DAYS)
                .trialEligibilityScope(BillingPolicy.DEFAULT_TRIAL_ELIGIBILITY_SCOPE)
                .maxTrialsPerOwner(BillingPolicy.DEFAULT_MAX_TRIALS_PER_OWNER)
                .activeBillingProvider(defaultProvider)
                .updatedAt(null)
                .build();
    }
}
