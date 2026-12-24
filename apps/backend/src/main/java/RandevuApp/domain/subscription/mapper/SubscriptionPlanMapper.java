package RandevuApp.domain.subscription.mapper;

import RandevuApp.domain.subscription.dto.PlanEntitlementResponse;
import RandevuApp.domain.subscription.dto.PlanPriceProviderMappingResponse;
import RandevuApp.domain.subscription.dto.PlanPriceResponse;
import RandevuApp.domain.subscription.dto.PublicPlanEntitlementResponse;
import RandevuApp.domain.subscription.dto.PublicPlanPriceResponse;
import RandevuApp.domain.subscription.dto.PublicSubscriptionPlanResponse;
import RandevuApp.domain.subscription.dto.SubscriptionPlanResponse;
import RandevuApp.domain.subscription.model.PlanEntitlement;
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
            Map<Long, List<PlanPriceProviderMapping>> mappingsByPriceId,
            List<PlanEntitlement> entitlements
    ) {
        List<PlanPriceResponse> priceResponses = prices.stream()
                .map(price -> toAdminPriceResponse(
                        price,
                        mappingsByPriceId.getOrDefault(price.getId(), Collections.emptyList())
                ))
                .toList();

        List<PlanEntitlementResponse> entitlementResponses = entitlements.stream()
                .map(this::toAdminEntitlementResponse)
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
                entitlementResponses,
                plan.getCreatedAt(),
                plan.getUpdatedAt()
        );
    }

    public PlanEntitlementResponse toAdminEntitlementResponse(PlanEntitlement entitlement) {
        return new PlanEntitlementResponse(
                entitlement.getId(),
                entitlement.getPlan().getId(),
                entitlement.getEntitlementKey(),
                entitlement.getEntitlementKey().getValueType(),
                entitlement.getLimitValue(),
                entitlement.isUnlimited(),
                entitlement.isEnabled(),
                entitlement.getCreatedAt(),
                entitlement.getUpdatedAt()
        );
    }

    public PublicPlanEntitlementResponse toPublicEntitlementResponse(PlanEntitlement entitlement) {
        return new PublicPlanEntitlementResponse(
                entitlement.getEntitlementKey(),
                entitlement.getEntitlementKey().getValueType(),
                entitlement.getLimitValue(),
                entitlement.isUnlimited(),
                entitlement.isEnabled()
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

    public PublicSubscriptionPlanResponse toPublicResponse(
            SubscriptionPlan plan,
            List<PlanPrice> prices,
            List<PlanEntitlement> entitlements
    ) {
        List<PublicPlanPriceResponse> priceResponses = prices.stream()
                .map(this::toPublicPriceResponse)
                .toList();

        List<PublicPlanEntitlementResponse> entitlementResponses = entitlements.stream()
                .map(this::toPublicEntitlementResponse)
                .toList();

        return new PublicSubscriptionPlanResponse(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getDescription(),
                plan.getStatus(),
                plan.getDisplayOrder(),
                priceResponses,
                entitlementResponses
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
