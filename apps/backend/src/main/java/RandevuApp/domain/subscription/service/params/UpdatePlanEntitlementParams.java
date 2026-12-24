package RandevuApp.domain.subscription.service.params;

public record UpdatePlanEntitlementParams(
        Long limitValue,
        Boolean unlimited,
        Boolean enabled
) {
}
