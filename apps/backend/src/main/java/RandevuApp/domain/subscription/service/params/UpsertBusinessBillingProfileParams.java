package RandevuApp.domain.subscription.service.params;

import RandevuApp.domain.subscription.model.TaxpayerType;
import lombok.Builder;

@Builder
public record UpsertBusinessBillingProfileParams(
        TaxpayerType taxpayerType,
        String legalTitle,
        String taxNumber,
        String taxOffice,
        String billingAddress,
        String city,
        String district,
        String countryCode,
        String invoicingEmail,
        Boolean eInvoiceRegistered
) {
}
