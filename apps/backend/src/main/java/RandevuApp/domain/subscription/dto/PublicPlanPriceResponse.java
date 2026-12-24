package RandevuApp.domain.subscription.dto;

import RandevuApp.integration.billing.model.BillingInterval;

import java.math.BigDecimal;

public record PublicPlanPriceResponse(
        Long id,
        BillingInterval billingInterval,
        String currency,
        BigDecimal amount,
        Integer trialDays,
        boolean trialRequiresPaymentMethod,
        boolean active
) {
}
