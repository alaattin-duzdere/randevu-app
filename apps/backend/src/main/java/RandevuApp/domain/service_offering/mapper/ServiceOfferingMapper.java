package RandevuApp.domain.service_offering.mapper;

import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.service_offering.dto.ServiceOfferingResponse;
import RandevuApp.domain.service_offering.model.ServiceOffering;
import org.springframework.stereotype.Component;

@Component
public class ServiceOfferingMapper {

    public ServiceOfferingResponse entityToResponse(ServiceOffering serviceOffering) {
        return ServiceOfferingResponse.builder()
                .id(serviceOffering.getId())
                .businessId(serviceOffering.getBusiness().getId())
                .name(serviceOffering.getName())
                .description(serviceOffering.getDescription())
                .durationInMinutes(serviceOffering.getDurationInMinutes())
                .price(serviceOffering.getPrice())
                .currency(CurrencyCodeUtil.normalizeOrDefault(serviceOffering.getCurrency()))
                .active(serviceOffering.isActive())
                .build();
    }
}
