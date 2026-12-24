package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.PlanPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlanPriceRepository extends JpaRepository<PlanPrice, Long> {

    @Query("SELECT pp FROM PlanPrice pp JOIN FETCH pp.plan WHERE pp.id = :id")
    Optional<PlanPrice> findByIdWithPlan(@Param("id") Long id);

    List<PlanPrice> findAllByPlanIdOrderByIdAsc(Long planId);

    List<PlanPrice> findAllByPlanIdAndActiveTrueOrderByIdAsc(Long planId);

    List<PlanPrice> findAllByPlanIdInOrderByIdAsc(Collection<Long> planIds);

    List<PlanPrice> findAllByPlanIdInAndActiveTrueOrderByIdAsc(Collection<Long> planIds);

    Optional<PlanPrice> findByIdAndPlanId(Long id, Long planId);
}
