package RandevuApp.support;

import RandevuApp.exceptions.server.BillingProviderException;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.integration.billing.model.BillingProviderCapabilities;
import RandevuApp.integration.billing.model.CancelSubscriptionCommand;
import RandevuApp.integration.billing.model.ChangeSubscriptionPlanCommand;
import RandevuApp.integration.billing.model.CheckoutSessionResult;
import RandevuApp.integration.billing.model.CreateCheckoutSessionCommand;
import RandevuApp.integration.billing.model.NormalizedBillingEvent;
import RandevuApp.integration.billing.model.SyncPlanPriceCommand;
import RandevuApp.integration.billing.model.SyncedPlanPriceResult;
import RandevuApp.integration.billing.model.WebhookVerificationCommand;
import RandevuApp.integration.billing.port.ISubscriptionBillingPort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class FakeSubscriptionBillingPort implements ISubscriptionBillingPort {

    private static final BillingProviderCapabilities CAPABILITIES = BillingProviderCapabilities.builder()
            .supportsHostedCheckout(true)
            .supportsSameIntervalPlanChange(true)
            .supportsCrossIntervalPlanChange(false)
            .supportsCustomerPortal(false)
            .supportsWebhooks(true)
            .requiresExternalCatalogSync(true)
            .build();

    private final BillingProvider provider;
    private final List<SyncPlanPriceCommand> syncCalls = new CopyOnWriteArrayList<>();
    private final Map<String, SyncedPlanPriceResult> syncedMappings = new ConcurrentHashMap<>();
    private final Set<Long> failingPlanPriceIds = ConcurrentHashMap.newKeySet();
    private volatile String globalSyncFailureMessage;

    public FakeSubscriptionBillingPort() {
        this(BillingProvider.IYZICO);
    }

    public FakeSubscriptionBillingPort(BillingProvider provider) {
        this.provider = provider;
    }

    @Override
    public BillingProvider getProvider() {
        return provider;
    }

    @Override
    public BillingProviderCapabilities getCapabilities() {
        return CAPABILITIES;
    }

    @Override
    public SyncedPlanPriceResult syncPlanPrice(SyncPlanPriceCommand command) {
        syncCalls.add(command);

        if (globalSyncFailureMessage != null) {
            throw new BillingProviderException(globalSyncFailureMessage);
        }
        if (failingPlanPriceIds.contains(command.planPriceId())) {
            throw new BillingProviderException("Simulated provider failure syncing planPriceId=" + command.planPriceId());
        }

        String key = command.planPriceId() + ":" + (command.discountSignature() != null ? command.discountSignature() : "BASE");
        return syncedMappings.computeIfAbsent(key, ignored -> {
            String productId = command.existingExternalProductId() != null
                    ? command.existingExternalProductId()
                    : "fake-" + provider.name().toLowerCase() + "-product-" + command.planId();
            String priceId = command.discountSignature() == null
                    ? "fake-" + provider.name().toLowerCase() + "-price-" + command.planPriceId()
                    : "fake-" + provider.name().toLowerCase() + "-price-" + command.planPriceId() + "-" + command.discountSignature();
            return new SyncedPlanPriceResult(productId, priceId);
        });
    }

    @Override
    public CheckoutSessionResult createCheckoutSession(CreateCheckoutSessionCommand command) {
        return new CheckoutSessionResult(
                "https://fake-billing.local/checkout/" + command.subscriptionId(),
                "<form>fake-checkout</form>",
                "fake-session-" + command.subscriptionId(),
                "fake-customer-" + command.businessId(),
                "fake-sub-" + command.subscriptionId()
        );
    }

    @Override
    public void changeSubscriptionPlan(ChangeSubscriptionPlanCommand command) {
        // Deterministic no-op for in-memory fake
    }

    @Override
    public void cancelSubscription(CancelSubscriptionCommand command) {
        // Deterministic no-op for in-memory fake
    }

    @Override
    public Optional<String> createCustomerPortalUrl(String externalCustomerId, String returnUrl) {
        return Optional.empty();
    }

    @Override
    public boolean verifyWebhookSignature(WebhookVerificationCommand command) {
        return true;
    }

    @Override
    public NormalizedBillingEvent normalizeWebhookEvent(byte[] rawBody, Map<String, String> headers) {
        throw new BillingProviderException("Webhook normalization not configured in fake port.");
    }

    public void failSyncForPlanPriceId(Long planPriceId) {
        failingPlanPriceIds.add(planPriceId);
    }

    public void failAllSyncs(String message) {
        this.globalSyncFailureMessage = message;
    }

    public void clearFailures() {
        failingPlanPriceIds.clear();
        globalSyncFailureMessage = null;
    }

    public List<SyncPlanPriceCommand> getSyncCalls() {
        return Collections.unmodifiableList(new ArrayList<>(syncCalls));
    }

    public int getSyncCallCount() {
        return syncCalls.size();
    }

    public void reset() {
        syncCalls.clear();
        syncedMappings.clear();
        clearFailures();
    }
}
