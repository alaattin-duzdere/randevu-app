package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.subscription.model.PlanPriceProviderMapping;
import RandevuApp.domain.subscription.repository.PlanPriceProviderMappingRepository;
import RandevuApp.domain.subscription.service.IPlanPriceProviderMappingDomainService;
import RandevuApp.domain.subscription.service.params.CreatePlanPriceProviderMappingParams;
import RandevuApp.integration.billing.model.BillingProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PlanPriceProviderMappingDomainServiceImpl implements IPlanPriceProviderMappingDomainService {

    private final PlanPriceProviderMappingRepository mappingRepository;

    @Override
    public PlanPriceProviderMapping createEntity(CreatePlanPriceProviderMappingParams params) {
        return PlanPriceProviderMapping.builder()
                .planPrice(params.planPrice())
                .billingProvider(params.billingProvider())
                .externalProductId(params.externalProductId())
                .externalPriceId(params.externalPriceId())
                .discountSignature(params.discountSignature())
                .syncedAt(params.syncedAt())
                .build();
    }

    @Override
    public PlanPriceProviderMapping save(PlanPriceProviderMapping mapping) {
        return mappingRepository.save(mapping);
    }

    @Override
    public Optional<PlanPriceProviderMapping> findBaseMapping(Long planPriceId, BillingProvider provider) {
        return mappingRepository.findByPlanPriceIdAndBillingProviderAndDiscountSignatureIsNull(planPriceId, provider);
    }

    @Override
    public Optional<String> findExternalProductId(Long planId, BillingProvider provider) {
        return mappingRepository
                .findFirstByPlanPricePlanIdAndBillingProviderAndDiscountSignatureIsNull(planId, provider)
                .map(PlanPriceProviderMapping::getExternalProductId);
    }

    @Override
    public List<PlanPriceProviderMapping> findAllByPlanPriceIds(Collection<Long> planPriceIds) {
        if (planPriceIds == null || planPriceIds.isEmpty()) {
            return Collections.emptyList();
        }
        return mappingRepository.findAllByPlanPriceIdInOrderByIdAsc(planPriceIds);
    }
}
