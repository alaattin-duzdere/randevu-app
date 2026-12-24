package RandevuApp.domain.subscription.mapper;

import RandevuApp.domain.subscription.dto.PlanPriceProviderMappingResponse;
import RandevuApp.domain.subscription.dto.PlanPriceResponse;
import RandevuApp.domain.subscription.dto.PublicPlanPriceResponse;
import RandevuApp.domain.subscription.dto.PublicSubscriptionPlanResponse;
import RandevuApp.domain.subscription.dto.SubscriptionPlanResponse;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.PlanPriceProviderMapping;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class SubscriptionPlanMapper {

    public SubscriptionPlanResponse toAdminResponse(
            SubscriptionPlan plan,
            List<PlanPrice> prices,
            Map<Long, List<PlanPriceProviderMapping>> mappingsByPriceId
    ) {
        List<PlanPriceResponse> priceResponses = prices.stream()
                .map(price -> toAdminPriceResponse(
                        price,
                        mappingsByPriceId.getOrDefault(price.getId(), Collections.emptyList())
                ))
                .toList();

        return new SubscriptionPlanResponse(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getDescription(),
                plan.getStatus(),
                plan.getDisplayOrder(),
                plan.isPublic(),
                priceResponses,
                plan.getCreatedAt(),
                plan.getUpdatedAt()
        );
    }

    public PlanPriceResponse toAdminPriceResponse(
            PlanPrice price,
            List<PlanPriceProviderMapping> mappings
    ) {
        List<PlanPriceProviderMappingResponse> mappingResponses = mappings.stream()
                .map(this::toMappingResponse)
                .toList();

        return new PlanPriceResponse(
                price.getId(),
                price.getPlan().getId(),
                price.getBillingInterval(),
                price.getCurrency(),
                price.getAmount(),
                price.getTrialDays(),
                price.isTrialRequiresPaymentMethod(),
                price.isActive(),
                mappingResponses,
                price.getCreatedAt(),
                price.getUpdatedAt()
        );
    }

    public PlanPriceProviderMappingResponse toMappingResponse(PlanPriceProviderMapping mapping) {
        return new PlanPriceProviderMappingResponse(
                mapping.getId(),
                mapping.getBillingProvider(),
                mapping.getExternalProductId(),
                mapping.getExternalPriceId(),
                mapping.getDiscountSignature(),
                mapping.getSyncedAt()
        );
    }

    public PublicSubscriptionPlanResponse toPublicResponse(SubscriptionPlan plan, List<PlanPrice> prices) {
        List<PublicPlanPriceResponse> priceResponses = prices.stream()
                .map(this::toPublicPriceResponse)
                .toList();

        return new PublicSubscriptionPlanResponse(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getDescription(),
                plan.getStatus(),
                plan.getDisplayOrder(),
                priceResponses
        );
    }

    public PublicPlanPriceResponse toPublicPriceResponse(PlanPrice price) {
        return new PublicPlanPriceResponse(
                price.getId(),
                price.getBillingInterval(),
                price.getCurrency(),
                price.getAmount(),
                price.getTrialDays(),
                price.isTrialRequiresPaymentMethod(),
                price.isActive()
        );
    }
}
