package RandevuApp.integration.billing.model;

import lombok.Builder;

@Builder
public record BillingProviderCapabilities(
        boolean supportsHostedCheckout,
        boolean supportsSameIntervalPlanChange,
        boolean supportsCrossIntervalPlanChange,
        boolean supportsCustomerPortal,
        boolean supportsWebhooks,
        boolean requiresExternalCatalogSync
) {
}
