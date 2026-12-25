package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.dto.BusinessBillingProfileResponse;
import RandevuApp.domain.subscription.dto.UpsertBusinessBillingProfileRequest;

public interface IBusinessBillingProfileService {

    BusinessBillingProfileResponse getBillingProfile(Long businessId);

    BusinessBillingProfileResponse upsertBillingProfile(Long businessId, UpsertBusinessBillingProfileRequest request);
}
