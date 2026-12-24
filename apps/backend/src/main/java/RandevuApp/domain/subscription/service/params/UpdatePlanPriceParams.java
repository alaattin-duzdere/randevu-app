package RandevuApp.domain.subscription.service.params;

import RandevuApp.integration.billing.model.BillingInterval;

import java.math.BigDecimal;

public record UpdatePlanPriceParams(
        BillingInterval billingInterval,
        String currency,
        BigDecimal amount,
        Integer trialDays,
        Boolean trialRequiresPaymentMethod,
        Boolean active
) {
}
