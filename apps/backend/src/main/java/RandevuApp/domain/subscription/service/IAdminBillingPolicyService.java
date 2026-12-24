package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.dto.BillingPolicyResponse;
import RandevuApp.domain.subscription.dto.UpdateBillingPolicyRequest;

public interface IAdminBillingPolicyService {

    BillingPolicyResponse getPolicy();

    BillingPolicyResponse updatePolicy(UpdateBillingPolicyRequest request);
}
