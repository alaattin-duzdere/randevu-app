package RandevuApp.domain.subscription.dto;

import RandevuApp.integration.billing.model.BillingInterval;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record UpdatePlanPriceRequest(
        BillingInterval billingInterval,

        String currency,

        @DecimalMin(value = "0.00", message = "Amount must be zero or greater.")
        @Digits(integer = 8, fraction = 2, message = "Amount must have at most 8 integer digits and 2 decimal places.")
        BigDecimal amount,

        @Min(value = 0, message = "Trial days must be zero or greater.")
        Integer trialDays,

        Boolean trialRequiresPaymentMethod,

        Boolean active
) {
}
