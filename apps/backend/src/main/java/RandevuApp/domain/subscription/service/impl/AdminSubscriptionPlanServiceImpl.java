package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.dto.CreatePlanEntitlementRequest;
import RandevuApp.domain.subscription.dto.CreatePlanPriceRequest;
import RandevuApp.domain.subscription.dto.CreateSubscriptionPlanRequest;
import RandevuApp.domain.subscription.dto.PlanEntitlementResponse;
import RandevuApp.domain.subscription.dto.PlanPriceResponse;
import RandevuApp.domain.subscription.dto.SubscriptionPlanResponse;
import RandevuApp.domain.subscription.dto.UpdatePlanEntitlementRequest;
import RandevuApp.domain.subscription.dto.UpdatePlanPriceRequest;
import RandevuApp.domain.subscription.dto.UpdateSubscriptionPlanRequest;
import RandevuApp.domain.subscription.mapper.SubscriptionPlanMapper;
import RandevuApp.domain.subscription.model.PlanEntitlement;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.PlanPriceProviderMapping;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.service.IAdminSubscriptionPlanService;
import RandevuApp.domain.subscription.service.IPlanEntitlementDomainService;
import RandevuApp.domain.subscription.service.IPlanPriceDomainService;
import RandevuApp.domain.subscription.service.IPlanPriceProviderMappingDomainService;
import RandevuApp.domain.subscription.service.ISubscriptionPlanDomainService;
import RandevuApp.domain.subscription.service.params.CreatePlanEntitlementParams;
import RandevuApp.domain.subscription.service.params.CreatePlanPriceParams;
import RandevuApp.domain.subscription.service.params.CreatePlanPriceProviderMappingParams;
import RandevuApp.domain.subscription.service.params.CreateSubscriptionPlanParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanEntitlementParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanPriceParams;
import RandevuApp.domain.subscription.service.params.UpdateSubscriptionPlanParams;
import RandevuApp.integration.billing.BillingProviderRegistry;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.integration.billing.model.SyncPlanPriceCommand;
import RandevuApp.integration.billing.model.SyncedPlanPriceResult;
import RandevuApp.integration.billing.port.IActiveBillingProviderResolver;
import RandevuApp.integration.billing.port.ISubscriptionBillingPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminSubscriptionPlanServiceImpl implements IAdminSubscriptionPlanService {

    private final ISubscriptionPlanDomainService planDomainService;
    private final IPlanPriceDomainService planPriceDomainService;
    private final IPlanEntitlementDomainService planEntitlementDomainService;
    private final IPlanPriceProviderMappingDomainService mappingDomainService;
    private final IActiveBillingProviderResolver activeBillingProviderResolver;
    private final BillingProviderRegistry billingProviderRegistry;
    private final SubscriptionPlanMapper mapper;
    private final Clock clock;

    @Override
    @Transactional
    public SubscriptionPlanResponse createPlan(CreateSubscriptionPlanRequest request) {
        CreateSubscriptionPlanParams params = new CreateSubscriptionPlanParams(
                request.code(),
                request.name(),
                request.description(),
                request.displayOrder(),
                request.isPublic()
        );
        SubscriptionPlan plan = planDomainService.createEntity(params);
        SubscriptionPlan saved = planDomainService.save(plan);
        return mapper.toAdminResponse(saved, Collections.emptyList(), Collections.emptyMap(), Collections.emptyList());
    }

    @Override
    @Transactional
    public SubscriptionPlanResponse updatePlan(Long planId, UpdateSubscriptionPlanRequest request) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        UpdateSubscriptionPlanParams params = new UpdateSubscriptionPlanParams(
                request.code(),
                request.name(),
                request.description(),
                request.displayOrder(),
                request.isPublic()
        );
        planDomainService.applyUpdate(plan, params);
        SubscriptionPlan saved = planDomainService.save(plan);
        return buildAdminPlanResponse(saved);
    }

    @Override
    @Transactional
    public SubscriptionPlanResponse publishPlan(Long planId) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        List<PlanPrice> activePrices = planPriceDomainService.findActiveByPlanId(planId);
        planDomainService.validatePublishable(plan, activePrices);

        List<PlanPrice> activePaidPrices = activePrices.stream()
                .filter(PlanPrice::isPaid)
                .toList();
        syncPaidPricesIfRequired(plan, activePaidPrices);

        planDomainService.markPublished(plan);
        SubscriptionPlan saved = planDomainService.save(plan);
        return buildAdminPlanResponse(saved);
    }

    @Override
    @Transactional
    public SubscriptionPlanResponse archivePlan(Long planId) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        planDomainService.markArchived(plan);
        SubscriptionPlan saved = planDomainService.save(plan);
        return buildAdminPlanResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionPlanResponse getPlan(Long planId) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        return buildAdminPlanResponse(plan);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> listPlans(SubscriptionPlanStatus statusFilter) {
        List<SubscriptionPlan> plans = planDomainService.findAll(statusFilter);
        List<Long> planIds = plans.stream().map(SubscriptionPlan::getId).toList();
        List<PlanPrice> allPrices = planPriceDomainService.findAllByPlanIds(planIds);
        List<PlanEntitlement> allEntitlements = planEntitlementDomainService.findAllByPlanIds(planIds);

        Map<Long, List<PlanPrice>> pricesByPlanId = allPrices.stream()
                .collect(Collectors.groupingBy(price -> price.getPlan().getId()));
        Map<Long, List<PlanPriceProviderMapping>> mappingsByPriceId = loadMappingsByPriceId(allPrices);
        Map<Long, List<PlanEntitlement>> entitlementsByPlanId = allEntitlements.stream()
                .collect(Collectors.groupingBy(entitlement -> entitlement.getPlan().getId()));

        return plans.stream()
                .map(plan -> mapper.toAdminResponse(
                        plan,
                        pricesByPlanId.getOrDefault(plan.getId(), Collections.emptyList()),
                        mappingsByPriceId,
                        entitlementsByPlanId.getOrDefault(plan.getId(), Collections.emptyList())
                ))
                .toList();
    }

    @Override
    @Transactional
    public PlanPriceResponse createPlanPrice(Long planId, CreatePlanPriceRequest request) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        CreatePlanPriceParams params = new CreatePlanPriceParams(
                request.billingInterval(),
                request.currency(),
                request.amount(),
                request.trialDays(),
                request.trialRequiresPaymentMethod()
        );
        PlanPrice price = planPriceDomainService.createEntity(plan, params);
        PlanPrice saved = planPriceDomainService.save(price);

        if (plan.getStatus() == SubscriptionPlanStatus.PUBLISHED && saved.isActive() && saved.isPaid()) {
            syncPaidPricesIfRequired(plan, List.of(saved));
        }

        List<PlanPriceProviderMapping> mappings = mappingDomainService.findAllByPlanPriceIds(List.of(saved.getId()));
        return mapper.toAdminPriceResponse(saved, mappings);
    }

    @Override
    @Transactional
    public PlanPriceResponse updatePlanPrice(Long planId, Long priceId, UpdatePlanPriceRequest request) {
        planDomainService.getById(planId);
        PlanPrice price = planPriceDomainService.getByIdAndPlanId(priceId, planId);
        UpdatePlanPriceParams params = new UpdatePlanPriceParams(
                request.billingInterval(),
                request.currency(),
                request.amount(),
                request.trialDays(),
                request.trialRequiresPaymentMethod(),
                request.active()
        );
        planPriceDomainService.applyUpdate(price, params);
        PlanPrice saved = planPriceDomainService.save(price);
        List<PlanPriceProviderMapping> mappings = mappingDomainService.findAllByPlanPriceIds(List.of(saved.getId()));
        return mapper.toAdminPriceResponse(saved, mappings);
    }

    @Override
    @Transactional
    public PlanPriceResponse deactivatePlanPrice(Long planId, Long priceId) {
        planDomainService.getById(planId);
        PlanPrice price = planPriceDomainService.getByIdAndPlanId(priceId, planId);
        planPriceDomainService.deactivate(price);
        PlanPrice saved = planPriceDomainService.save(price);
        List<PlanPriceProviderMapping> mappings = mappingDomainService.findAllByPlanPriceIds(List.of(saved.getId()));
        return mapper.toAdminPriceResponse(saved, mappings);
    }

    @Override
    @Transactional
    public PlanEntitlementResponse addPlanEntitlement(Long planId, CreatePlanEntitlementRequest request) {
        SubscriptionPlan plan = planDomainService.getById(planId);
        CreatePlanEntitlementParams params = new CreatePlanEntitlementParams(
                request.entitlementKey(),
                request.limitValue(),
                request.unlimited(),
                request.enabled()
        );
        PlanEntitlement entitlement = planEntitlementDomainService.createEntity(plan, params);
        PlanEntitlement saved = planEntitlementDomainService.save(entitlement);
        return mapper.toAdminEntitlementResponse(saved);
    }

    @Override
    @Transactional
    public PlanEntitlementResponse updatePlanEntitlement(
            Long planId,
            Long entitlementId,
            UpdatePlanEntitlementRequest request
    ) {
        planDomainService.getById(planId);
        PlanEntitlement entitlement = planEntitlementDomainService.getByIdAndPlanId(entitlementId, planId);
        UpdatePlanEntitlementParams params = new UpdatePlanEntitlementParams(
                request.limitValue(),
                request.unlimited(),
                request.enabled()
        );
        planEntitlementDomainService.applyUpdate(entitlement, params);
        PlanEntitlement saved = planEntitlementDomainService.save(entitlement);
        return mapper.toAdminEntitlementResponse(saved);
    }

    @Override
    @Transactional
    public void removePlanEntitlement(Long planId, Long entitlementId) {
        planDomainService.getById(planId);
        PlanEntitlement entitlement = planEntitlementDomainService.getByIdAndPlanId(entitlementId, planId);
        planEntitlementDomainService.validateRemovable(entitlement);
        planEntitlementDomainService.delete(entitlement);
    }

    private void syncPaidPricesIfRequired(SubscriptionPlan plan, List<PlanPrice> paidPrices) {
        if (paidPrices.isEmpty()) {
            return;
        }
        BillingProvider activeProvider = activeBillingProviderResolver.resolveActiveProvider();
        ISubscriptionBillingPort billingPort = billingProviderRegistry.getRequiredProvider(activeProvider);
        if (!billingPort.getCapabilities().requiresExternalCatalogSync()) {
            return;
        }

        String existingExternalProductId = mappingDomainService
                .findExternalProductId(plan.getId(), activeProvider)
                .orElse(null);

        for (PlanPrice paidPrice : paidPrices) {
            if (mappingDomainService.findBaseMapping(paidPrice.getId(), activeProvider).isPresent()) {
                continue;
            }

            SyncPlanPriceCommand command = SyncPlanPriceCommand.builder()
                    .planId(plan.getId())
                    .planCode(plan.getCode())
                    .planName(plan.getName())
                    .planPriceId(paidPrice.getId())
                    .billingInterval(paidPrice.getBillingInterval())
                    .amount(paidPrice.getAmount())
                    .currency(paidPrice.getCurrency())
                    .trialDays(paidPrice.getTrialDays())
                    .trialRequiresPaymentMethod(paidPrice.isTrialRequiresPaymentMethod())
                    .idempotencyKey("plan-price-sync:" + activeProvider.name() + ":" + paidPrice.getId() + ":base")
                    .existingExternalProductId(existingExternalProductId)
                    .build();

            SyncedPlanPriceResult syncResult = billingPort.syncPlanPrice(command);
            existingExternalProductId = syncResult.externalProductId();

            CreatePlanPriceProviderMappingParams mappingParams = CreatePlanPriceProviderMappingParams.builder()
                    .planPrice(paidPrice)
                    .billingProvider(activeProvider)
                    .externalProductId(syncResult.externalProductId())
                    .externalPriceId(syncResult.externalPriceId())
                    .discountSignature(null)
                    .syncedAt(clock.instant())
                    .build();

            mappingDomainService.save(mappingDomainService.createEntity(mappingParams));
        }
    }

    private SubscriptionPlanResponse buildAdminPlanResponse(SubscriptionPlan plan) {
        List<PlanPrice> prices = planPriceDomainService.findAllByPlanId(plan.getId());
        Map<Long, List<PlanPriceProviderMapping>> mappingsByPriceId = loadMappingsByPriceId(prices);
        List<PlanEntitlement> entitlements = planEntitlementDomainService.findAllByPlanId(plan.getId());
        return mapper.toAdminResponse(plan, prices, mappingsByPriceId, entitlements);
    }

    private Map<Long, List<PlanPriceProviderMapping>> loadMappingsByPriceId(List<PlanPrice> prices) {
        if (prices.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> priceIds = prices.stream().map(PlanPrice::getId).toList();
        return mappingDomainService.findAllByPlanPriceIds(priceIds).stream()
                .collect(Collectors.groupingBy(mapping -> mapping.getPlanPrice().getId()));
    }
}
