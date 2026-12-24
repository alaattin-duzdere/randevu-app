package RandevuApp.domain.subscription.model;

import RandevuApp.integration.billing.model.BillingProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "billing_policies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillingPolicy {

    public static final Long SINGLETON_ID = 1L;
    public static final int DEFAULT_GRACE_PERIOD_DAYS = 0;
    public static final TrialEligibilityScope DEFAULT_TRIAL_ELIGIBILITY_SCOPE = TrialEligibilityScope.PER_BUSINESS;
    public static final int DEFAULT_MAX_TRIALS_PER_OWNER = 1;

    @Id
    @Builder.Default
    private Long id = SINGLETON_ID;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "default_onboarding_plan_price_id")
    private Long defaultOnboardingPlanPriceId;

    @Column(name = "fallback_plan_price_id")
    private Long fallbackPlanPriceId;

    @Column(name = "grace_period_days", nullable = false)
    @Builder.Default
    private Integer gracePeriodDays = DEFAULT_GRACE_PERIOD_DAYS;

    @Enumerated(EnumType.STRING)
    @Column(name = "trial_eligibility_scope", nullable = false, length = 32)
    @Builder.Default
    private TrialEligibilityScope trialEligibilityScope = DEFAULT_TRIAL_ELIGIBILITY_SCOPE;

    @Column(name = "max_trials_per_owner", nullable = false)
    @Builder.Default
    private Integer maxTrialsPerOwner = DEFAULT_MAX_TRIALS_PER_OWNER;

    @Enumerated(EnumType.STRING)
    @Column(name = "active_billing_provider", nullable = false, length = 32)
    private BillingProvider activeBillingProvider;

    @Column(name = "updated_at")
    private Instant updatedAt;
}
