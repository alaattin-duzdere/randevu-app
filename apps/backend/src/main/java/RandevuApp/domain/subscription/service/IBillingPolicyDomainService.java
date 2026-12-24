package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.BillingPolicy;
import RandevuApp.domain.subscription.service.params.UpdateBillingPolicyParams;

public interface IBillingPolicyDomainService {

    BillingPolicy getCurrentPolicy();

    BillingPolicy applyUpdate(BillingPolicy policy, UpdateBillingPolicyParams params);

    BillingPolicy save(BillingPolicy policy);
}
