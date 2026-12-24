package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.BillingPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingPolicyRepository extends JpaRepository<BillingPolicy, Long> {
}
