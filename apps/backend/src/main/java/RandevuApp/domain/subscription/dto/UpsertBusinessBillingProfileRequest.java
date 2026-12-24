package RandevuApp.domain.subscription.dto;

import RandevuApp.commons.util.ContactFormatUtil;
import RandevuApp.domain.subscription.model.TaxpayerType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpsertBusinessBillingProfileRequest(
        @NotNull(message = "Taxpayer type is required.")
        TaxpayerType taxpayerType,

        @NotBlank(message = "Legal title is required.")
        @Size(max = 255, message = "Legal title must be at most 255 characters.")
        String legalTitle,

        @NotBlank(message = "Tax number is required.")
        @Size(max = 20, message = "Tax number must be at most 20 characters.")
        String taxNumber,

        @Size(max = 120, message = "Tax office must be at most 120 characters.")
        String taxOffice,

        @NotBlank(message = "Billing address is required.")
        @Size(max = 500, message = "Billing address must be at most 500 characters.")
        String billingAddress,

        @NotBlank(message = "City is required.")
        @Size(max = 100, message = "City must be at most 100 characters.")
        String city,

        @NotBlank(message = "District is required.")
        @Size(max = 100, message = "District must be at most 100 characters.")
        String district,

        @Size(max = 10, message = "Country code must be at most 10 characters.")
        String countryCode,

        @NotBlank(message = "Invoicing email is required.")
        @Email(message = "Invoicing email must be a valid email address.", regexp = ContactFormatUtil.EMAIL_REGEX)
        @Size(max = 255, message = "Invoicing email must be at most 255 characters.")
        String invoicingEmail,

        Boolean eInvoiceRegistered
) {
}
