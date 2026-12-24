package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.PlanPriceProviderMapping;
import RandevuApp.integration.billing.model.BillingProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlanPriceProviderMappingRepository extends JpaRepository<PlanPriceProviderMapping, Long> {

    Optional<PlanPriceProviderMapping> findByPlanPriceIdAndBillingProviderAndDiscountSignatureIsNull(
            Long planPriceId,
            BillingProvider billingProvider
    );

    Optional<PlanPriceProviderMapping> findFirstByPlanPricePlanIdAndBillingProviderAndDiscountSignatureIsNull(
            Long planId,
            BillingProvider billingProvider
    );

    List<PlanPriceProviderMapping> findAllByPlanPriceIdInOrderByIdAsc(Collection<Long> planPriceIds);
}
