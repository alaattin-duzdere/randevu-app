package RandevuApp.integration.billing.port;

import RandevuApp.integration.billing.model.BillingProvider;

public interface IActiveBillingProviderResolver {

    BillingProvider resolveActiveProvider();
}
