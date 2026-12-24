package RandevuApp.domain.subscription.service;

import RandevuApp.config.BillingProperties;
import RandevuApp.domain.subscription.model.BillingPolicy;
import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.model.TrialEligibilityScope;
import RandevuApp.domain.subscription.repository.BillingPolicyRepository;
import RandevuApp.domain.subscription.service.impl.BillingPolicyDomainServiceImpl;
import RandevuApp.domain.subscription.service.params.UpdateBillingPolicyParams;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.integration.billing.BillingProviderRegistry;
import RandevuApp.integration.billing.adapter.InternalBillingAdapter;
import RandevuApp.integration.billing.adapter.ManualBillingAdapter;
import RandevuApp.integration.billing.model.BillingInterval;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.support.FakeSubscriptionBillingPort;
import RandevuApp.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingPolicyDomainServiceTest {

    @Mock
    private BillingPolicyRepository billingPolicyRepository;

    private BillingProperties billingProperties;
    private BillingProviderRegistry billingProviderRegistry;
    private MutableClock clock;
    private BillingPolicyDomainServiceImpl billingPolicyDomainService;

    @BeforeEach
    void setUp() {
        billingProperties = new BillingProperties();
        billingProperties.setActiveProvider(BillingProvider.IYZICO);
        billingProviderRegistry = new BillingProviderRegistry(List.of(
                new InternalBillingAdapter(),
                new ManualBillingAdapter(),
                new FakeSubscriptionBillingPort(BillingProvider.IYZICO)
        ));
        clock = new MutableClock();
        billingPolicyDomainService = new BillingPolicyDomainServiceImpl(
                billingPolicyRepository,
                billingProperties,
                billingProviderRegistry,
                clock
        );
    }

    @Test
    void returnsDefaultPolicySeededFromBillingPropertiesWhenNonePersisted() {
        when(billingPolicyRepository.findById(BillingPolicy.SINGLETON_ID)).thenReturn(Optional.empty());

        BillingPolicy policy = billingPolicyDomainService.getCurrentPolicy();

        assertThat(policy.getId()).isEqualTo(BillingPolicy.SINGLETON_ID);
        assertThat(policy.getDefaultOnboardingPlanPriceId()).isNull();
        assertThat(policy.getFallbackPlanPriceId()).isNull();
        assertThat(policy.getGracePeriodDays()).isEqualTo(0);
        assertThat(policy.getTrialEligibilityScope()).isEqualTo(TrialEligibilityScope.PER_BUSINESS);
        assertThat(policy.getMaxTrialsPerOwner()).isEqualTo(1);
        assertThat(policy.getActiveBillingProvider()).isEqualTo(BillingProvider.IYZICO);
        assertThat(policy.getUpdatedAt()).isNull();
    }

    @Test
    void appliesValidUpdateWithPublishedZeroPriceAndCardlessTrialAndSupportsClearingNullables() {
        Instant updateInstant = Instant.parse("2026-07-01T10:15:00Z");
        clock.setInstant(updateInstant);

        BillingPolicy policy = BillingPolicy.builder()
                .id(BillingPolicy.SINGLETON_ID)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build();

        PlanPrice publishedZeroPrice = planPrice(10L, SubscriptionPlanStatus.PUBLISHED, true, "0.00", 0, false);
        PlanPrice publishedCardlessTrial = planPrice(20L, SubscriptionPlanStatus.PUBLISHED, true, "499.00", 14, false);

        billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .defaultOnboardingPlanPrice(publishedCardlessTrial)
                .fallbackPlanPrice(publishedZeroPrice)
                .gracePeriodDays(7)
                .trialEligibilityScope(TrialEligibilityScope.PER_OWNER)
                .maxTrialsPerOwner(2)
                .activeBillingProvider(BillingProvider.IYZICO)
                .build());

        assertThat(policy.getDefaultOnboardingPlanPriceId()).isEqualTo(20L);
        assertThat(policy.getFallbackPlanPriceId()).isEqualTo(10L);
        assertThat(policy.getGracePeriodDays()).isEqualTo(7);
        assertThat(policy.getTrialEligibilityScope()).isEqualTo(TrialEligibilityScope.PER_OWNER);
        assertThat(policy.getMaxTrialsPerOwner()).isEqualTo(2);
        assertThat(policy.getActiveBillingProvider()).isEqualTo(BillingProvider.IYZICO);
        assertThat(policy.getUpdatedAt()).isEqualTo(updateInstant);

        Instant clearInstant = Instant.parse("2026-07-02T11:00:00Z");
        clock.setInstant(clearInstant);

        billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .defaultOnboardingPlanPrice(null)
                .fallbackPlanPrice(null)
                .gracePeriodDays(0)
                .trialEligibilityScope(TrialEligibilityScope.PER_BUSINESS)
                .maxTrialsPerOwner(1)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build());

        assertThat(policy.getDefaultOnboardingPlanPriceId()).isNull();
        assertThat(policy.getFallbackPlanPriceId()).isNull();
        assertThat(policy.getGracePeriodDays()).isEqualTo(0);
        assertThat(policy.getTrialEligibilityScope()).isEqualTo(TrialEligibilityScope.PER_BUSINESS);
        assertThat(policy.getMaxTrialsPerOwner()).isEqualTo(1);
        assertThat(policy.getActiveBillingProvider()).isEqualTo(BillingProvider.INTERNAL);
        assertThat(policy.getUpdatedAt()).isEqualTo(clearInstant);
    }

    @Test
    void rejectsIneligibleOnboardingAndFallbackPlanPrices() {
        BillingPolicy policy = BillingPolicy.builder()
                .id(BillingPolicy.SINGLETON_ID)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build();

        PlanPrice draftFreePrice = planPrice(1L, SubscriptionPlanStatus.DRAFT, true, "0.00", 0, false);
        PlanPrice archivedFreePrice = planPrice(2L, SubscriptionPlanStatus.ARCHIVED, true, "0.00", 0, false);
        PlanPrice inactiveFreePrice = planPrice(3L, SubscriptionPlanStatus.PUBLISHED, false, "0.00", 0, false);
        PlanPrice paidNoTrialPrice = planPrice(4L, SubscriptionPlanStatus.PUBLISHED, true, "299.00", 0, false);
        PlanPrice paidCardBackedTrialPrice = planPrice(5L, SubscriptionPlanStatus.PUBLISHED, true, "299.00", 14, true);

        for (PlanPrice invalid : List.of(
                draftFreePrice,
                archivedFreePrice,
                inactiveFreePrice,
                paidNoTrialPrice,
                paidCardBackedTrialPrice
        )) {
            assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                    .defaultOnboardingPlanPrice(invalid)
                    .gracePeriodDays(0)
                    .trialEligibilityScope(TrialEligibilityScope.PER_BUSINESS)
                    .maxTrialsPerOwner(1)
                    .activeBillingProvider(BillingProvider.INTERNAL)
                    .build()))
                    .isInstanceOf(InvalidInputException.class);

            assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                    .fallbackPlanPrice(invalid)
                    .gracePeriodDays(0)
                    .trialEligibilityScope(TrialEligibilityScope.PER_BUSINESS)
                    .maxTrialsPerOwner(1)
                    .activeBillingProvider(BillingProvider.INTERNAL)
                    .build()))
                    .isInstanceOf(InvalidInputException.class);
        }
    }

    @Test
    void rejectsInvalidGracePeriodTrialConfigAndUnregisteredProvider() {
        BillingPolicy policy = BillingPolicy.builder()
                .id(BillingPolicy.SINGLETON_ID)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build();

        assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .gracePeriodDays(-1)
                .trialEligibilityScope(TrialEligibilityScope.PER_BUSINESS)
                .maxTrialsPerOwner(1)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build()))
                .isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .gracePeriodDays(0)
                .trialEligibilityScope(null)
                .maxTrialsPerOwner(1)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build()))
                .isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .gracePeriodDays(0)
                .trialEligibilityScope(TrialEligibilityScope.PER_OWNER)
                .maxTrialsPerOwner(0)
                .activeBillingProvider(BillingProvider.INTERNAL)
                .build()))
                .isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .gracePeriodDays(0)
                .trialEligibilityScope(TrialEligibilityScope.PER_BUSINESS)
                .maxTrialsPerOwner(1)
                .activeBillingProvider(null)
                .build()))
                .isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> billingPolicyDomainService.applyUpdate(policy, UpdateBillingPolicyParams.builder()
                .gracePeriodDays(0)
                .trialEligibilityScope(TrialEligibilityScope.PER_BUSINESS)
                .maxTrialsPerOwner(1)
                .activeBillingProvider(BillingProvider.PADDLE)
                .build()))
                .isInstanceOf(InvalidInputException.class);
    }

    private PlanPrice planPrice(
            Long id,
            SubscriptionPlanStatus planStatus,
            boolean active,
            String amount,
            int trialDays,
            boolean trialRequiresPaymentMethod
    ) {
        SubscriptionPlan plan = SubscriptionPlan.builder()
                .code("PLAN_" + id)
                .name("Plan " + id)
                .status(planStatus)
                .build();
        ReflectionTestUtils.setField(plan, "id", id * 10);

        PlanPrice price = PlanPrice.builder()
                .plan(plan)
                .billingInterval(BillingInterval.MONTHLY)
                .currency("TRY")
                .amount(new BigDecimal(amount))
                .trialDays(trialDays)
                .trialRequiresPaymentMethod(trialRequiresPaymentMethod)
                .active(active)
                .build();
        ReflectionTestUtils.setField(price, "id", id);
        return price;
    }
}
