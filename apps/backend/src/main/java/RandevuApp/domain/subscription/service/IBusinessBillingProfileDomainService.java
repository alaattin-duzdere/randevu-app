package RandevuApp.domain.subscription.service;

import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import RandevuApp.domain.subscription.service.params.UpsertBusinessBillingProfileParams;

import java.util.Optional;

public interface IBusinessBillingProfileDomainService {

    Optional<BusinessBillingProfile> findByBusinessId(Long businessId);

    BusinessBillingProfile getByBusinessId(Long businessId);

    BusinessBillingProfile upsert(Business business, UpsertBusinessBillingProfileParams params);
}
