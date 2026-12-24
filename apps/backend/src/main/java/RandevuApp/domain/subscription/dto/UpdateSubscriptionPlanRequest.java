package RandevuApp.domain.subscription.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateSubscriptionPlanRequest(
        @Size(max = 64, message = "Plan code must be at most 64 characters.")
        String code,

        @Size(max = 120, message = "Plan name must be at most 120 characters.")
        String name,

        @Size(max = 1000, message = "Plan description must be at most 1000 characters.")
        String description,

        @Min(value = 0, message = "Display order must be zero or greater.")
        Integer displayOrder,

        Boolean isPublic
) {
}
