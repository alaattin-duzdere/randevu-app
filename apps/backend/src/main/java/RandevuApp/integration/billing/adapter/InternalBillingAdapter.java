package RandevuApp.integration.billing.adapter;

import RandevuApp.integration.billing.model.BillingProvider;
import org.springframework.stereotype.Component;

@Component
public class InternalBillingAdapter extends AbstractLocalBillingAdapter {

    @Override
    public BillingProvider getProvider() {
        return BillingProvider.INTERNAL;
    }
}
