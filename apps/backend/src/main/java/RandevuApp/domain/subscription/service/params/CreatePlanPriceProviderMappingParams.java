package RandevuApp.domain.subscription.service.params;

import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.integration.billing.model.BillingProvider;
import lombok.Builder;

import java.time.Instant;

@Builder
public record CreatePlanPriceProviderMappingParams(
        PlanPrice planPrice,
        BillingProvider billingProvider,
        String externalProductId,
        String externalPriceId,
        String discountSignature,
        Instant syncedAt
) {
}
