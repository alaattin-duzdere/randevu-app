package RandevuApp.integration.billing.model;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Builder
public record NormalizedBillingEvent(
        BillingProvider provider,
        String externalEventId,
        BillingWebhookEventType eventType,
        String externalSubscriptionId,
        String externalOrderId,
        String externalInvoiceId,
        BigDecimal amount,
        String currency,
        Instant occurredAt,
        String failureReason,
        Map<String, Object> metadata
) {
}
