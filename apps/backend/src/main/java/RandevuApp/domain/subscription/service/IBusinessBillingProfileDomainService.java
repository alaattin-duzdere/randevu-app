package RandevuApp.domain.subscription.service;

import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import RandevuApp.domain.subscription.service.params.UpsertBusinessBillingProfileParams;

public interface IBusinessBillingProfileDomainService {

    BusinessBillingProfile getByBusinessId(Long businessId);

    BusinessBillingProfile upsert(Business business, UpsertBusinessBillingProfileParams params);
}
