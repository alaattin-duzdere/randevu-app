package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.service.IBillingPolicyDomainService;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.integration.billing.port.IActiveBillingProviderResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class BillingPolicyActiveBillingProviderResolver implements IActiveBillingProviderResolver {

    private final IBillingPolicyDomainService billingPolicyDomainService;

    @Override
    @Transactional(readOnly = true)
    public BillingProvider resolveActiveProvider() {
        return billingPolicyDomainService.getCurrentPolicy().getActiveBillingProvider();
    }
}
