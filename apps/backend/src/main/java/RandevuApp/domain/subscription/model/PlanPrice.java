package RandevuApp.domain.subscription.model;

import RandevuApp.commons.model.BaseEntity;
import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.integration.billing.model.BillingInterval;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "plan_prices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlanPrice extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_interval", nullable = false, length = 20)
    private BillingInterval billingInterval;

    @Column(name = "currency", nullable = false, length = 3, columnDefinition = "varchar(3) default 'TRY'")
    @Builder.Default
    private String currency = CurrencyCodeUtil.DEFAULT_CURRENCY;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "trial_days", nullable = false)
    @Builder.Default
    private Integer trialDays = 0;

    @Column(name = "trial_requires_payment_method", nullable = false)
    @Builder.Default
    private boolean trialRequiresPaymentMethod = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    public boolean isPaid() {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean requiresUpfrontPayment() {
        if (amount == null) {
            return true;
        }
        if (!isPaid()) {
            return false;
        }
        boolean isCardlessTrial = trialDays != null && trialDays > 0 && !trialRequiresPaymentMethod;
        return !isCardlessTrial;
    }
}
