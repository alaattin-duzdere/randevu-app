package RandevuApp.domain.subscription.repository;

import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BusinessBillingProfileRepository extends JpaRepository<BusinessBillingProfile, Long> {

    Optional<BusinessBillingProfile> findByBusinessId(Long businessId);

    boolean existsByBusinessId(Long businessId);
}
