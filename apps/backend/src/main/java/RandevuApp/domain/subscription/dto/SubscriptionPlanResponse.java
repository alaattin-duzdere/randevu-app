package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;

import java.time.Instant;
import java.util.List;

public record SubscriptionPlanResponse(
        Long id,
        String code,
        String name,
        String description,
        SubscriptionPlanStatus status,
        Integer displayOrder,
        boolean isPublic,
        List<PlanPriceResponse> prices,
        Instant createdAt,
        Instant updatedAt
) {
}
