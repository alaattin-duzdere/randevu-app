package RandevuApp.domain.subscription.service.impl;

import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.repository.PlanPriceRepository;
import RandevuApp.domain.subscription.service.IPlanPriceDomainService;
import RandevuApp.domain.subscription.service.params.CreatePlanPriceParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanPriceParams;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.exceptions.client.PlanPriceImmutableException;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Collections;
import java.util.Currency;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanPriceDomainServiceImpl implements IPlanPriceDomainService {

    private final PlanPriceRepository planPriceRepository;

    @Override
    public PlanPrice createEntity(SubscriptionPlan plan, CreatePlanPriceParams params) {
        if (plan.getStatus() == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Cannot add plan prices to an ARCHIVED subscription plan.");
        }
        if (params.billingInterval() == null) {
            throw new InvalidInputException("Billing interval is required.");
        }
        BigDecimal normalizedAmount = normalizeAmount(params.amount());
        String normalizedCurrency = normalizeAndValidateCurrency(params.currency(), true);
        int normalizedTrialDays = normalizeTrialDays(params.trialDays());
        boolean requiresPaymentMethod = Boolean.TRUE.equals(params.trialRequiresPaymentMethod());

        return PlanPrice.builder()
                .plan(plan)
                .billingInterval(params.billingInterval())
                .currency(normalizedCurrency)
                .amount(normalizedAmount)
                .trialDays(normalizedTrialDays)
                .trialRequiresPaymentMethod(requiresPaymentMethod)
                .active(true)
                .build();
    }

    @Override
    public PlanPrice applyUpdate(PlanPrice price, UpdatePlanPriceParams params) {
        SubscriptionPlanStatus planStatus = price.getPlan().getStatus();
        if (planStatus == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Cannot modify plan prices on an ARCHIVED subscription plan.");
        }

        if (planStatus == SubscriptionPlanStatus.PUBLISHED) {
            assertNoImmutableMutation(price, params);
            if (params.active() != null) {
                if (params.active() && !price.isActive()) {
                    throw new PlanPriceImmutableException(
                            "Deactivated published plan prices cannot be reactivated; create a new PlanPrice version instead."
                    );
                }
                price.setActive(params.active());
            }
            return price;
        }

        if (params.billingInterval() != null) {
            price.setBillingInterval(params.billingInterval());
        }
        if (params.currency() != null) {
            price.setCurrency(normalizeAndValidateCurrency(params.currency(), false));
        }
        if (params.amount() != null) {
            price.setAmount(normalizeAmount(params.amount()));
        }
        if (params.trialDays() != null) {
            price.setTrialDays(normalizeTrialDays(params.trialDays()));
        }
        if (params.trialRequiresPaymentMethod() != null) {
            price.setTrialRequiresPaymentMethod(params.trialRequiresPaymentMethod());
        }
        if (params.active() != null) {
            price.setActive(params.active());
        }
        return price;
    }

    @Override
    public PlanPrice deactivate(PlanPrice price) {
        if (price.getPlan().getStatus() == SubscriptionPlanStatus.ARCHIVED) {
            throw new ConflictException("Cannot deactivate plan prices on an ARCHIVED subscription plan.");
        }
        price.setActive(false);
        return price;
    }

    @Override
    public PlanPrice save(PlanPrice price) {
        return planPriceRepository.save(price);
    }

    @Override
    public PlanPrice getById(Long priceId) {
        return planPriceRepository.findByIdWithPlan(priceId)
                .orElseThrow(() -> new ResourceNotFoundException("PlanPrice", "id", priceId));
    }

    @Override
    public PlanPrice getByIdAndPlanId(Long priceId, Long planId) {
        return planPriceRepository.findByIdAndPlanId(priceId, planId)
                .orElseThrow(() -> new ResourceNotFoundException("PlanPrice", "id", priceId));
    }

    @Override
    public List<PlanPrice> findAllByPlanId(Long planId) {
        return planPriceRepository.findAllByPlanIdOrderByIdAsc(planId);
    }

    @Override
    public List<PlanPrice> findActiveByPlanId(Long planId) {
        return planPriceRepository.findAllByPlanIdAndActiveTrueOrderByIdAsc(planId);
    }

    @Override
    public List<PlanPrice> findAllByPlanIds(Collection<Long> planIds) {
        if (planIds == null || planIds.isEmpty()) {
            return Collections.emptyList();
        }
        return planPriceRepository.findAllByPlanIdInOrderByIdAsc(planIds);
    }

    @Override
    public List<PlanPrice> findActiveByPlanIds(Collection<Long> planIds) {
        if (planIds == null || planIds.isEmpty()) {
            return Collections.emptyList();
        }
        return planPriceRepository.findAllByPlanIdInAndActiveTrueOrderByIdAsc(planIds);
    }

    private void assertNoImmutableMutation(PlanPrice existing, UpdatePlanPriceParams params) {
        if (params.amount() != null) {
            BigDecimal candidateAmount = normalizeAmount(params.amount());
            if (candidateAmount.compareTo(existing.getAmount()) != 0) {
                throw new PlanPriceImmutableException(
                        "Cannot mutate amount of a published plan price. Create a new PlanPrice version and deactivate the old one."
                );
            }
        }
        if (params.billingInterval() != null && params.billingInterval() != existing.getBillingInterval()) {
            throw new PlanPriceImmutableException(
                    "Cannot mutate billing interval of a published plan price. Create a new PlanPrice version and deactivate the old one."
            );
        }
        if (params.currency() != null) {
            String candidateCurrency = normalizeAndValidateCurrency(params.currency(), false);
            if (!candidateCurrency.equals(existing.getCurrency())) {
                throw new PlanPriceImmutableException(
                        "Cannot mutate currency of a published plan price. Create a new PlanPrice version and deactivate the old one."
                );
            }
        }
        if (params.trialDays() != null && !normalizeTrialDays(params.trialDays()).equals(existing.getTrialDays())) {
            throw new PlanPriceImmutableException(
                    "Cannot mutate trialDays of a published plan price. Create a new PlanPrice version and deactivate the old one."
            );
        }
        if (params.trialRequiresPaymentMethod() != null
                && params.trialRequiresPaymentMethod() != existing.isTrialRequiresPaymentMethod()) {
            throw new PlanPriceImmutableException(
                    "Cannot mutate trialRequiresPaymentMethod of a published plan price. Create a new PlanPrice version and deactivate the old one."
            );
        }
    }

    private String normalizeAndValidateCurrency(String rawCurrency, boolean defaultWhenBlank) {
        if (!defaultWhenBlank && (rawCurrency == null || rawCurrency.isBlank())) {
            throw new InvalidInputException("Currency must not be blank.");
        }
        String normalized = CurrencyCodeUtil.normalizeOrDefault(rawCurrency);
        try {
            Currency.getInstance(normalized);
        } catch (IllegalArgumentException ex) {
            throw new InvalidInputException("Unsupported ISO 4217 currency code: '" + rawCurrency + "'.");
        }
        return normalized;
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidInputException("Plan price amount is required.");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidInputException("Plan price amount must be zero or greater.");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private Integer normalizeTrialDays(Integer trialDays) {
        if (trialDays == null) {
            return 0;
        }
        if (trialDays < 0) {
            throw new InvalidInputException("Trial days must be zero or greater.");
        }
        return trialDays;
    }
}
