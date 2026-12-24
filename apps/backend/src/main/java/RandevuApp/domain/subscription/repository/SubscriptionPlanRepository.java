package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

    boolean existsByCodeIgnoreCase(String code);

    Optional<SubscriptionPlan> findByCodeIgnoreCase(String code);

    List<SubscriptionPlan> findAllByOrderByDisplayOrderAscIdAsc();

    List<SubscriptionPlan> findAllByStatusOrderByDisplayOrderAscIdAsc(SubscriptionPlanStatus status);

    List<SubscriptionPlan> findAllByStatusAndIsPublicTrueOrderByDisplayOrderAscIdAsc(SubscriptionPlanStatus status);
}
