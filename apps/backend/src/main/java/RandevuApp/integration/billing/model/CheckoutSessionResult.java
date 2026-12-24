package RandevuApp.integration.billing.model;

public record CheckoutSessionResult(
        String checkoutUrl,
        String checkoutFormContent,
        String externalSessionToken,
        String externalCustomerId,
        String externalSubscriptionId
) {
}
