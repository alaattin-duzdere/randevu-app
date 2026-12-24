package RandevuApp.domain.subscription.dto;

import RandevuApp.integration.billing.model.BillingInterval;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PlanPriceResponse(
        Long id,
        Long planId,
        BillingInterval billingInterval,
        String currency,
        BigDecimal amount,
        Integer trialDays,
        boolean trialRequiresPaymentMethod,
        boolean active,
        List<PlanPriceProviderMappingResponse> providerMappings,
        Instant createdAt,
        Instant updatedAt
) {
}
