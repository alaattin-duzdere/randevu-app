package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.dto.BillingPolicyResponse;
import RandevuApp.domain.subscription.dto.UpdateBillingPolicyRequest;
import RandevuApp.domain.subscription.mapper.BillingPolicyMapper;
import RandevuApp.domain.subscription.model.BillingPolicy;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.service.IAdminBillingPolicyService;
import RandevuApp.domain.subscription.service.IBillingPolicyDomainService;
import RandevuApp.domain.subscription.service.IPlanPriceDomainService;
import RandevuApp.domain.subscription.service.params.UpdateBillingPolicyParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminBillingPolicyServiceImpl implements IAdminBillingPolicyService {

    private final IBillingPolicyDomainService billingPolicyDomainService;
    private final IPlanPriceDomainService planPriceDomainService;
    private final BillingPolicyMapper billingPolicyMapper;

    @Override
    @Transactional(readOnly = true)
    public BillingPolicyResponse getPolicy() {
        return billingPolicyMapper.toResponse(billingPolicyDomainService.getCurrentPolicy());
    }

    @Override
    @Transactional
    public BillingPolicyResponse updatePolicy(UpdateBillingPolicyRequest request) {
        BillingPolicy policy = billingPolicyDomainService.getCurrentPolicy();
        PlanPrice defaultOnboardingPlanPrice = request.defaultOnboardingPlanPriceId() != null
                ? planPriceDomainService.getById(request.defaultOnboardingPlanPriceId())
                : null;
        PlanPrice fallbackPlanPrice = request.fallbackPlanPriceId() != null
                ? planPriceDomainService.getById(request.fallbackPlanPriceId())
                : null;

        UpdateBillingPolicyParams params = UpdateBillingPolicyParams.builder()
                .defaultOnboardingPlanPrice(defaultOnboardingPlanPrice)
                .fallbackPlanPrice(fallbackPlanPrice)
                .gracePeriodDays(request.gracePeriodDays())
                .trialEligibilityScope(request.trialEligibilityScope())
                .maxTrialsPerOwner(request.maxTrialsPerOwner())
                .activeBillingProvider(request.activeBillingProvider())
                .build();

        billingPolicyDomainService.applyUpdate(policy, params);
        BillingPolicy saved = billingPolicyDomainService.save(policy);
        return billingPolicyMapper.toResponse(saved);
    }
}
