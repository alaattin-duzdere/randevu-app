package RandevuApp.domain.subscription.service.params;

public record CreateSubscriptionPlanParams(
        String code,
        String name,
        String description,
        Integer displayOrder,
        Boolean isPublic
) {
}
