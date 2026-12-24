package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.PlanPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlanPriceRepository extends JpaRepository<PlanPrice, Long> {

    List<PlanPrice> findAllByPlanIdOrderByIdAsc(Long planId);

    List<PlanPrice> findAllByPlanIdAndActiveTrueOrderByIdAsc(Long planId);

    List<PlanPrice> findAllByPlanIdInOrderByIdAsc(Collection<Long> planIds);

    List<PlanPrice> findAllByPlanIdInAndActiveTrueOrderByIdAsc(Collection<Long> planIds);

    Optional<PlanPrice> findByIdAndPlanId(Long id, Long planId);
}
