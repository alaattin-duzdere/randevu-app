package RandevuApp.integration.billing.model;

public record ChangeSubscriptionPlanCommand(
        String externalSubscriptionId,
        String targetExternalPriceId,
        PlanChangeTiming timing,
        boolean resetRecurrenceCount
) {
}
