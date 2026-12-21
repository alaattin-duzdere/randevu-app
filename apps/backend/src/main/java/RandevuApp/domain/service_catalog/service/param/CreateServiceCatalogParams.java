package RandevuApp.domain.service_catalog.service.param;

import RandevuApp.commons.util.CurrencyCodeUtil;

import java.math.BigDecimal;

public record CreateServiceCatalogParams(
        String name,
        String description,
        Integer duration,
        BigDecimal price,
        String currency
) {
    public CreateServiceCatalogParams {
        currency = CurrencyCodeUtil.normalizeOrDefault(currency);
    }
}
