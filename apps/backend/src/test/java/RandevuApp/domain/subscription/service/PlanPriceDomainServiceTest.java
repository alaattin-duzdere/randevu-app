package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.PlanPrice;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.repository.PlanPriceRepository;
import RandevuApp.domain.subscription.service.impl.PlanPriceDomainServiceImpl;
import RandevuApp.domain.subscription.service.params.UpdatePlanPriceParams;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.PlanPriceImmutableException;
import RandevuApp.integration.billing.model.BillingInterval;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class PlanPriceDomainServiceTest {

    @Mock
    private PlanPriceRepository planPriceRepository;

    @InjectMocks
    private PlanPriceDomainServiceImpl planPriceDomainService;

    @Test
    void rejectsAmountOrIntervalMutationOnPublishedPlanPrice() {
        SubscriptionPlan publishedPlan = SubscriptionPlan.builder()
                .code("PRO")
                .name("Pro")
                .status(SubscriptionPlanStatus.PUBLISHED)
                .build();

        PlanPrice publishedPrice = PlanPrice.builder()
                .plan(publishedPlan)
                .billingInterval(BillingInterval.MONTHLY)
                .currency("TRY")
                .amount(new BigDecimal("499.00"))
                .trialDays(14)
                .trialRequiresPaymentMethod(true)
                .active(true)
                .build();

        UpdatePlanPriceParams mutateAmount = new UpdatePlanPriceParams(
                BillingInterval.MONTHLY,
                "TRY",
                new BigDecimal("599.00"),
                14,
                true,
                true
        );

        assertThatThrownBy(() -> planPriceDomainService.applyUpdate(publishedPrice, mutateAmount))
                .isInstanceOf(PlanPriceImmutableException.class);

        UpdatePlanPriceParams mutateInterval = new UpdatePlanPriceParams(
                BillingInterval.YEARLY,
                "TRY",
                new BigDecimal("499.00"),
                14,
                true,
                true
        );

        assertThatThrownBy(() -> planPriceDomainService.applyUpdate(publishedPrice, mutateInterval))
                .isInstanceOf(PlanPriceImmutableException.class);
    }

    @Test
    void allowsDeactivatingPublishedPlanPriceWithoutMutatingTerms() {
        SubscriptionPlan publishedPlan = SubscriptionPlan.builder()
                .code("PRO")
                .name("Pro")
                .status(SubscriptionPlanStatus.PUBLISHED)
                .build();

        PlanPrice publishedPrice = PlanPrice.builder()
                .plan(publishedPlan)
                .billingInterval(BillingInterval.MONTHLY)
                .currency("TRY")
                .amount(new BigDecimal("499.00"))
                .trialDays(0)
                .trialRequiresPaymentMethod(false)
                .active(true)
                .build();

        planPriceDomainService.deactivate(publishedPrice);

        assertThat(publishedPrice.isActive()).isFalse();
    }

    @Test
    void rejectsDeactivatingPriceOnArchivedPlan() {
        SubscriptionPlan archivedPlan = SubscriptionPlan.builder()
                .code("OLD")
                .name("Old")
                .status(SubscriptionPlanStatus.ARCHIVED)
                .build();

        PlanPrice price = PlanPrice.builder()
                .plan(archivedPlan)
                .billingInterval(BillingInterval.MONTHLY)
                .currency("TRY")
                .amount(new BigDecimal("199.00"))
                .active(true)
                .build();

        assertThatThrownBy(() -> planPriceDomainService.deactivate(price))
                .isInstanceOf(ConflictException.class);
    }
}
