package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.repository.SubscriptionPlanRepository;
import RandevuApp.domain.subscription.service.ISubscriptionPlanDomainService;
import RandevuApp.domain.subscription.service.params.CreateSubscriptionPlanParams;
import RandevuApp.domain.subscription.service.params.UpdateSubscriptionPlanParams;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class SubscriptionPlanDomainServiceImpl implements ISubscriptionPlanDomainService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9][A-Z0-9_-]{0,63}$");

    private final SubscriptionPlanRepository planRepository;

    @Override
    public String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new InvalidInputException("Subscription plan code must not be blank.");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        if (!CODE_PATTERN.matcher(normalized).matches()) {
            throw new InvalidInputException(
                    "Invalid subscription plan code '" + rawCode + "'. Allowed characters: A-Z, 0-9, '-', '_' (max 64)."
            );
        }
        return normalized;
    }

    @Override
    public void validateCodeIsUnique(String normalizedCode) {
        if (planRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("SubscriptionPlan", "code", normalizedCode);
        }
    }

    @Override
    public void validatePublishable(SubscriptionPlan plan, List<PlanPrice> activePrices) {
        if (plan.getStatus() == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Archived subscription plans cannot be published.");
        }
        if (activePrices == null || activePrices.isEmpty()) {
            throw new ConflictException("Subscription plan must have at least one active plan price before publishing.");
        }
    }

    @Override
    public SubscriptionPlan createEntity(CreateSubscriptionPlanParams params) {
        String normalizedCode = normalizeCode(params.code());
        validateCodeIsUnique(normalizedCode);

        if (params.name() == null || params.name().isBlank()) {
            throw new InvalidInputException("Subscription plan name must not be blank.");
        }

        return SubscriptionPlan.builder()
                .code(normalizedCode)
                .name(params.name().trim())
                .description(params.description() != null ? params.description().trim() : null)
                .status(SubscriptionPlanStatus.DRAFT)
                .displayOrder(params.displayOrder() != null ? params.displayOrder() : 0)
                .isPublic(params.isPublic() == null || params.isPublic())
                .build();
    }

    @Override
    public SubscriptionPlan applyUpdate(SubscriptionPlan plan, UpdateSubscriptionPlanParams params) {
        if (plan.getStatus() == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Archived subscription plans cannot be modified.");
        }

        if (params.code() != null) {
            String normalizedCode = normalizeCode(params.code());
            if (!normalizedCode.equals(plan.getCode())) {
                if (plan.getStatus() != SubscriptionPlanStatus.DRAFT) {
                    throw new ConflictException("Subscription plan code cannot be changed after publishing.");
                }
                validateCodeIsUnique(normalizedCode);
                plan.setCode(normalizedCode);
            }
        }

        if (params.name() != null) {
            if (params.name().isBlank()) {
                throw new InvalidInputException("Subscription plan name must not be blank.");
            }
            plan.setName(params.name().trim());
        }

        if (params.description() != null) {
            plan.setDescription(params.description().trim());
        }

        if (params.displayOrder() != null) {
            plan.setDisplayOrder(params.displayOrder());
        }

        if (params.isPublic() != null) {
            plan.setPublic(params.isPublic());
        }

        return plan;
    }

    @Override
    public SubscriptionPlan markPublished(SubscriptionPlan plan) {
        if (plan.getStatus() == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Archived subscription plans cannot be published.");
        }
        plan.setStatus(SubscriptionPlanStatus.PUBLISHED);
        return plan;
    }

    @Override
    public SubscriptionPlan markArchived(SubscriptionPlan plan) {
        if (plan.getStatus() != SubscriptionPlanStatus.PUBLISHED) {
            throw new ConflictException(
                    "Only PUBLISHED subscription plans can be archived. Current status: " + plan.getStatus()
            );
        }
        plan.setStatus(SubscriptionPlanStatus.ARCHIVED);
        return plan;
    }

    @Override
    public SubscriptionPlan save(SubscriptionPlan plan) {
        return planRepository.save(plan);
    }

    @Override
    public SubscriptionPlan getById(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("SubscriptionPlan", "id", planId));
    }

    @Override
    public List<SubscriptionPlan> findAll(SubscriptionPlanStatus statusFilter) {
        if (statusFilter == null) {
            return planRepository.findAllByOrderByDisplayOrderAscIdAsc();
        }
        return planRepository.findAllByStatusOrderByDisplayOrderAscIdAsc(statusFilter);
    }

    @Override
    public List<SubscriptionPlan> findAllPublishedPublic() {
        return planRepository.findAllByStatusAndIsPublicTrueOrderByDisplayOrderAscIdAsc(
                SubscriptionPlanStatus.PUBLISHED
        );
    }
}
