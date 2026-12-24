package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.EntitlementKey;
import RandevuApp.domain.subscription.model.PlanEntitlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlanEntitlementRepository extends JpaRepository<PlanEntitlement, Long> {

    boolean existsByPlanIdAndEntitlementKey(Long planId, EntitlementKey entitlementKey);

    Optional<PlanEntitlement> findByIdAndPlanId(Long id, Long planId);

    List<PlanEntitlement> findAllByPlanIdOrderByIdAsc(Long planId);

    List<PlanEntitlement> findAllByPlanIdInOrderByIdAsc(Collection<Long> planIds);
}
