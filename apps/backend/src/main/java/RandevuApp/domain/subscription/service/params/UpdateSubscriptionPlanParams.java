package RandevuApp.domain.subscription.service.params;

public record UpdateSubscriptionPlanParams(
        String code,
        String name,
        String description,
        Integer displayOrder,
        Boolean isPublic
) {
}
