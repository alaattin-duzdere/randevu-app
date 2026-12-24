package RandevuApp.domain.subscription.service.impl;

import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.business.service.IBusinessDomainService;
import RandevuApp.domain.subscription.dto.BusinessBillingProfileResponse;
import RandevuApp.domain.subscription.dto.UpsertBusinessBillingProfileRequest;
import RandevuApp.domain.subscription.mapper.BusinessBillingProfileMapper;
import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import RandevuApp.domain.subscription.service.IBusinessBillingProfileDomainService;
import RandevuApp.domain.subscription.service.IBusinessBillingProfileService;
import RandevuApp.domain.subscription.service.params.UpsertBusinessBillingProfileParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BusinessBillingProfileServiceImpl implements IBusinessBillingProfileService {

    private final IBusinessDomainService businessDomainService;
    private final IBusinessBillingProfileDomainService billingProfileDomainService;
    private final BusinessBillingProfileMapper billingProfileMapper;

    @Override
    @Transactional(readOnly = true)
    public BusinessBillingProfileResponse getBillingProfile(Long businessId) {
        businessDomainService.getById(businessId);
        BusinessBillingProfile profile = billingProfileDomainService.getByBusinessId(businessId);
        return billingProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    public BusinessBillingProfileResponse upsertBillingProfile(
            Long businessId,
            UpsertBusinessBillingProfileRequest request
    ) {
        Business business = businessDomainService.getById(businessId);
        UpsertBusinessBillingProfileParams params = UpsertBusinessBillingProfileParams.builder()
                .taxpayerType(request.taxpayerType())
                .legalTitle(request.legalTitle())
                .taxNumber(request.taxNumber())
                .taxOffice(request.taxOffice())
                .billingAddress(request.billingAddress())
                .city(request.city())
                .district(request.district())
                .countryCode(request.countryCode())
                .invoicingEmail(request.invoicingEmail())
                .eInvoiceRegistered(request.eInvoiceRegistered())
                .build();

        BusinessBillingProfile saved = billingProfileDomainService.upsert(business, params);
        return billingProfileMapper.toResponse(saved);
    }
}
