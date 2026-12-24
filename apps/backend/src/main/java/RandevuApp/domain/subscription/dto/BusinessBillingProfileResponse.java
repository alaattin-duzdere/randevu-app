package RandevuApp.domain.subscription.dto;

import RandevuApp.domain.subscription.model.TaxpayerType;

import java.time.Instant;

public record BusinessBillingProfileResponse(
        Long id,
        Long businessId,
        TaxpayerType taxpayerType,
        String legalTitle,
        String taxNumber,
        String taxOffice,
        String billingAddress,
        String city,
        String district,
        String countryCode,
        String invoicingEmail,
        boolean eInvoiceRegistered,
        Instant createdAt,
        Instant updatedAt
) {
}
