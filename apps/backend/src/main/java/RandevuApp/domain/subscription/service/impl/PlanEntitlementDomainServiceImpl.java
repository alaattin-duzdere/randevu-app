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

        boolean unlimited = Boolean.TRUE.equals(params.unlimited());
        boolean enabled = params.enabled() == null || params.enabled();
        validateConfiguration(params.entitlementKey(), params.limitValue(), unlimited, enabled);

        if (plan.getId() != null
                && planEntitlementRepository.existsByPlanIdAndEntitlementKey(plan.getId(), params.entitlementKey())) {
            throw new ConflictException("PlanEntitlement", "entitlementKey", params.entitlementKey().name());
        }

        return PlanEntitlement.builder()
                .plan(plan)
                .entitlementKey(params.entitlementKey())
                .limitValue(params.limitValue())
                .unlimited(unlimited)
                .enabled(enabled)
                .build();
    }

    @Override
    public PlanEntitlement applyUpdate(PlanEntitlement entitlement, UpdatePlanEntitlementParams params) {
        assertPlanMutable(entitlement.getPlan());

        boolean unlimited = Boolean.TRUE.equals(params.unlimited());
        boolean enabled = params.enabled() == null || params.enabled();
        validateConfiguration(entitlement.getEntitlementKey(), params.limitValue(), unlimited, enabled);

        entitlement.setLimitValue(params.limitValue());
        entitlement.setUnlimited(unlimited);
        entitlement.setEnabled(enabled);
        return entitlement;
    }

    @Override
    public void validateRemovable(PlanEntitlement entitlement) {
        assertPlanMutable(entitlement.getPlan());
    }

    @Override
    public PlanEntitlement save(PlanEntitlement entitlement) {
        return planEntitlementRepository.save(entitlement);
    }

    @Override
    public void delete(PlanEntitlement entitlement) {
        planEntitlementRepository.delete(entitlement);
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

    private void validateConfiguration(
            EntitlementKey key,
            Long limitValue,
            boolean unlimited,
            boolean enabled
    ) {
        if (limitValue != null && limitValue < 0) {
            throw new InvalidInputException("Entitlement limitValue must be zero or greater.");
        }

        if (!enabled) {
            if (unlimited) {
                throw new InvalidInputException("Disabled entitlement cannot be marked as unlimited.");
            }
            if (limitValue != null) {
                throw new InvalidInputException("Disabled entitlement must not specify a limitValue.");
            }
            return;
        }

        if (key.getValueType() == EntitlementValueType.BOOLEAN) {
            if (unlimited) {
                throw new InvalidInputException("Boolean entitlement cannot be marked as unlimited.");
            }
            if (limitValue != null) {
                throw new InvalidInputException("Boolean entitlement must not specify a limitValue.");
            }
            return;
        }

        if (unlimited) {
            if (limitValue != null) {
                throw new InvalidInputException("Unlimited entitlement must not specify a limitValue.");
            }
            return;
        }

        if (limitValue == null) {
            throw new InvalidInputException(
                    "Numeric entitlement '" + key.name() + "' requires a limitValue when enabled and not unlimited."
            );
        }
    }
}
