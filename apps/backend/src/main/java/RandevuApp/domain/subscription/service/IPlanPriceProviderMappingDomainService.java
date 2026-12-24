package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.PlanPriceProviderMapping;
import RandevuApp.domain.subscription.service.params.CreatePlanPriceProviderMappingParams;
import RandevuApp.integration.billing.model.BillingProvider;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IPlanPriceProviderMappingDomainService {

    PlanPriceProviderMapping createEntity(CreatePlanPriceProviderMappingParams params);

    PlanPriceProviderMapping save(PlanPriceProviderMapping mapping);

    Optional<PlanPriceProviderMapping> findBaseMapping(Long planPriceId, BillingProvider provider);

    Optional<String> findExternalProductId(Long planId, BillingProvider provider);

    List<PlanPriceProviderMapping> findAllByPlanPriceIds(Collection<Long> planPriceIds);
}
