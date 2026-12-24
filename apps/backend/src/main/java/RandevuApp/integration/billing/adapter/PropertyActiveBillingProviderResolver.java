package RandevuApp.integration.billing.adapter;

import RandevuApp.config.BillingProperties;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.integration.billing.port.IActiveBillingProviderResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PropertyActiveBillingProviderResolver implements IActiveBillingProviderResolver {

    private final BillingProperties billingProperties;

    @Override
    public BillingProvider resolveActiveProvider() {
        return billingProperties.getActiveProvider();
    }
}
