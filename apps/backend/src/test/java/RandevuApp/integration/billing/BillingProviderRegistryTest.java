package RandevuApp.integration.billing;

import RandevuApp.exceptions.server.BillingProviderException;
import RandevuApp.integration.billing.adapter.InternalBillingAdapter;
import RandevuApp.integration.billing.adapter.ManualBillingAdapter;
import RandevuApp.integration.billing.model.BillingInterval;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.integration.billing.model.SyncPlanPriceCommand;
import RandevuApp.integration.billing.model.SyncedPlanPriceResult;
import RandevuApp.integration.billing.port.ISubscriptionBillingPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillingProviderRegistryTest {

    @Test
    void registersAndResolvesLocalInternalAndManualAdapters() {
        InternalBillingAdapter internalAdapter = new InternalBillingAdapter();
        ManualBillingAdapter manualAdapter = new ManualBillingAdapter();
        BillingProviderRegistry registry = new BillingProviderRegistry(List.of(internalAdapter, manualAdapter));

        assertThat(registry.isRegistered(BillingProvider.INTERNAL)).isTrue();
        assertThat(registry.isRegistered(BillingProvider.MANUAL)).isTrue();
        assertThat(registry.isRegistered(BillingProvider.IYZICO)).isFalse();
        assertThat(registry.getRequiredProvider(BillingProvider.INTERNAL)).isSameAs(internalAdapter);
        assertThat(registry.getRequiredProvider(BillingProvider.MANUAL)).isSameAs(manualAdapter);
        assertThat(registry.findProvider(BillingProvider.IYZICO)).isEmpty();
    }

    @Test
    void throwsBillingProviderExceptionWhenProviderIsUnregistered() {
        BillingProviderRegistry registry = new BillingProviderRegistry(List.of(new InternalBillingAdapter()));

        assertThatThrownBy(() -> registry.getRequiredProvider(BillingProvider.IYZICO))
                .isInstanceOf(BillingProviderException.class)
                .hasMessageContaining("IYZICO");
    }

    @Test
    void rejectsDuplicateAdaptersForSameBillingProvider() {
        List<ISubscriptionBillingPort> duplicates = List.of(
                new InternalBillingAdapter(),
                new InternalBillingAdapter()
        );

        assertThatThrownBy(() -> new BillingProviderRegistry(duplicates))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("INTERNAL");
    }

    @Test
    void localAdaptersSyncDeterministicallyWithoutExternalCalls() {
        InternalBillingAdapter internalAdapter = new InternalBillingAdapter();
        ManualBillingAdapter manualAdapter = new ManualBillingAdapter();

        SyncPlanPriceCommand command = SyncPlanPriceCommand.builder()
                .planId(10L)
                .planCode("STARTER")
                .planName("Starter Plan")
                .planPriceId(25L)
                .billingInterval(BillingInterval.MONTHLY)
                .amount(BigDecimal.ZERO)
                .currency("TRY")
                .trialDays(14)
                .trialRequiresPaymentMethod(false)
                .idempotencyKey("plan-price-sync:INTERNAL:25:base")
                .build();

        SyncedPlanPriceResult internalResult = internalAdapter.syncPlanPrice(command);
        SyncedPlanPriceResult manualResult = manualAdapter.syncPlanPrice(command);

        assertThat(internalAdapter.getCapabilities().requiresExternalCatalogSync()).isFalse();
        assertThat(manualAdapter.getCapabilities().requiresExternalCatalogSync()).isFalse();
        assertThat(internalResult.externalProductId()).isEqualTo("internal-plan-10");
        assertThat(internalResult.externalPriceId()).isEqualTo("internal-price-25");
        assertThat(manualResult.externalProductId()).isEqualTo("manual-plan-10");
        assertThat(manualResult.externalPriceId()).isEqualTo("manual-price-25");
    }
}
