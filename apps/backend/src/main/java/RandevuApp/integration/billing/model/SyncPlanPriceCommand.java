package RandevuApp.integration.billing.model;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record SyncPlanPriceCommand(
        Long planId,
        String planCode,
        String planName,
        Long planPriceId,
        BillingInterval billingInterval,
        BigDecimal amount,
        String currency,
        int trialDays,
        boolean trialRequiresPaymentMethod,
        String idempotencyKey,
        String discountSignature,
        String existingExternalProductId,
        String existingExternalPriceId
) {
}
