package RandevuApp.domain.service_offering.service.param;

import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.business.model.Business;

import java.math.BigDecimal;

public record CreateServiceOfferingParams(
        String name,
        String description,
        Integer duration,
        BigDecimal price,
        String currency,
        Business business
) {
    public CreateServiceOfferingParams {
        currency = CurrencyCodeUtil.normalizeOrDefault(currency);
    }
}
