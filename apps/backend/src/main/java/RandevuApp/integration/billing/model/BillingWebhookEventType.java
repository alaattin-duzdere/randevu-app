package RandevuApp.integration.billing.model;

public enum BillingWebhookEventType {
    SUBSCRIPTION_ACTIVATED,
    RENEWAL_SUCCEEDED,
    RENEWAL_FAILED,
    SUBSCRIPTION_CANCELED,
    SUBSCRIPTION_EXPIRED,
    REFUND_SUCCEEDED,
    UNKNOWN
}
