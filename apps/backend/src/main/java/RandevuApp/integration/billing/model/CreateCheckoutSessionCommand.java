package RandevuApp.integration.billing.model;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CreateCheckoutSessionCommand(
        Long businessId,
        Long subscriptionId,
        Long planPriceId,
        String externalPriceId,
        BigDecimal amount,
        String currency,
        BillingInterval billingInterval,
        int trialDays,
        String billingContactEmail,
        String billingContactName,
        String billingContactPhone,
        String callbackUrl,
        String discountSignature
) {
}
