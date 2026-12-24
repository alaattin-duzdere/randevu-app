package RandevuApp.domain.subscription.dto;

import RandevuApp.integration.billing.model.BillingProvider;

import java.time.Instant;

public record PlanPriceProviderMappingResponse(
        Long id,
        BillingProvider billingProvider,
        String externalProductId,
        String externalPriceId,
        String discountSignature,
        Instant syncedAt
) {
}
