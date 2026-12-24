package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.model.EntitlementKey;
import RandevuApp.domain.subscription.model.EntitlementValueType;
import RandevuApp.domain.subscription.model.PlanEntitlement;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.repository.PlanEntitlementRepository;
import RandevuApp.domain.subscription.service.IPlanEntitlementDomainService;
import RandevuApp.domain.subscription.service.params.CreatePlanEntitlementParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanEntitlementParams;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanEntitlementDomainServiceImpl implements IPlanEntitlementDomainService {

    private final PlanEntitlementRepository planEntitlementRepository;

    @Override
    public PlanEntitlement createEntity(SubscriptionPlan plan, CreatePlanEntitlementParams params) {
        assertPlanMutable(plan);

        if (params.entitlementKey() == null) {
            throw new InvalidInputException("Entitlement key is required.");
        }

        NormalizedEntitlementConfig config = normalizeAndValidate(
                params.entitlementKey(),
                params.limitValue(),
                params.unlimited(),
                params.enabled()
        );

        if (plan.getId() != null
                && planEntitlementRepository.existsByPlanIdAndEntitlementKey(plan.getId(), params.entitlementKey())) {
            throw new ConflictException("PlanEntitlement", "entitlementKey", params.entitlementKey().name());
        }

        return PlanEntitlement.builder()
                .plan(plan)
                .entitlementKey(params.entitlementKey())
                .limitValue(config.limitValue())
                .unlimited(config.unlimited())
                .enabled(config.enabled())
                .build();
    }

    @Override
    public PlanEntitlement applyUpdate(PlanEntitlement entitlement, UpdatePlanEntitlementParams params) {
        assertPlanMutable(entitlement.getPlan());

        NormalizedEntitlementConfig config = normalizeAndValidate(
                entitlement.getEntitlementKey(),
                params.limitValue(),
                params.unlimited(),
                params.enabled()
        );

        entitlement.setLimitValue(config.limitValue());
        entitlement.setUnlimited(config.unlimited());
        entitlement.setEnabled(config.enabled());
        return entitlement;
    }

    @Override
    public PlanEntitlement save(PlanEntitlement entitlement) {
        return planEntitlementRepository.saveAndFlush(entitlement);
    }

    @Override
    public void delete(PlanEntitlement entitlement) {
        assertPlanMutable(entitlement.getPlan());
        entitlement.setDeleted(true);
        planEntitlementRepository.saveAndFlush(entitlement);
    }

    @Override
    public PlanEntitlement getByIdAndPlanId(Long entitlementId, Long planId) {
        return planEntitlementRepository.findByIdAndPlanId(entitlementId, planId)
                .orElseThrow(() -> new ResourceNotFoundException("PlanEntitlement", "id", entitlementId));
    }

    @Override
    public List<PlanEntitlement> findAllByPlanId(Long planId) {
        return planEntitlementRepository.findAllByPlanIdOrderByIdAsc(planId);
    }

    @Override
    public List<PlanEntitlement> findAllByPlanIds(Collection<Long> planIds) {
        if (planIds == null || planIds.isEmpty()) {
            return Collections.emptyList();
        }
        return planEntitlementRepository.findAllByPlanIdInOrderByIdAsc(planIds);
    }

    private void assertPlanMutable(SubscriptionPlan plan) {
        if (plan.getStatus() == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Cannot modify entitlements on an ARCHIVED subscription plan.");
        }
    }

    private NormalizedEntitlementConfig normalizeAndValidate(
            EntitlementKey key,
            Long limitValue,
            Boolean rawUnlimited,
            Boolean rawEnabled
    ) {
        boolean unlimited = Boolean.TRUE.equals(rawUnlimited);
        boolean enabled = rawEnabled == null || rawEnabled;

        if (limitValue != null && limitValue < 0) {
            throw new InvalidInputException("Entitlement limitValue must be zero or greater.");
        }

        if (!enabled) {
            assertNoNumericSettings("Disabled", limitValue, unlimited);
            return new NormalizedEntitlementConfig(null, false, false);
        }

        if (key.getValueType() == EntitlementValueType.BOOLEAN) {
            assertNoNumericSettings("Boolean", limitValue, unlimited);
            return new NormalizedEntitlementConfig(null, false, true);
        }

        if (unlimited) {
            if (limitValue != null) {
                throw new InvalidInputException("Unlimited entitlement must not specify a limitValue.");
            }
            return new NormalizedEntitlementConfig(null, true, true);
        }

        if (limitValue == null) {
            throw new InvalidInputException(
                    "Numeric entitlement '" + key.name() + "' requires a limitValue when enabled and not unlimited."
            );
        }

        return new NormalizedEntitlementConfig(limitValue, false, true);
    }

    private void assertNoNumericSettings(String label, Long limitValue, boolean unlimited) {
        if (unlimited) {
            throw new InvalidInputException(label + " entitlement cannot be marked as unlimited.");
        }
        if (limitValue != null) {
            throw new InvalidInputException(label + " entitlement must not specify a limitValue.");
        }
    }

    private record NormalizedEntitlementConfig(Long limitValue, boolean unlimited, boolean enabled) {
    }
}
