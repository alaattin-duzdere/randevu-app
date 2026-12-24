package RandevuApp.domain.subscription.mapper;

import RandevuApp.domain.subscription.dto.BusinessBillingProfileResponse;
import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import org.springframework.stereotype.Component;

@Component
public class BusinessBillingProfileMapper {

    public BusinessBillingProfileResponse toResponse(BusinessBillingProfile profile) {
        return new BusinessBillingProfileResponse(
                profile.getId(),
                profile.getBusiness().getId(),
                profile.getTaxpayerType(),
                profile.getLegalTitle(),
                profile.getTaxNumber(),
                profile.getTaxOffice(),
                profile.getBillingAddress(),
                profile.getCity(),
                profile.getDistrict(),
                profile.getCountryCode(),
                profile.getInvoicingEmail(),
                profile.isEInvoiceRegistered(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
