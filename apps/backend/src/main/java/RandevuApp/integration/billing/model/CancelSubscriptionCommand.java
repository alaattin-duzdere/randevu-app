package RandevuApp.integration.billing.model;

public record CancelSubscriptionCommand(
        String externalSubscriptionId,
        boolean cancelAtPeriodEnd
) {
}
