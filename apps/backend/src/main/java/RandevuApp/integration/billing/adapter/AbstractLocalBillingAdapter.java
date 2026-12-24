package RandevuApp.integration.billing.adapter;

import RandevuApp.exceptions.server.BillingProviderException;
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

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

abstract class AbstractLocalBillingAdapter implements ISubscriptionBillingPort {

    private static final BillingProviderCapabilities LOCAL_CAPABILITIES = BillingProviderCapabilities.builder()
            .supportsHostedCheckout(false)
            .supportsSameIntervalPlanChange(true)
            .supportsCrossIntervalPlanChange(true)
            .supportsCustomerPortal(false)
            .supportsWebhooks(false)
            .requiresExternalCatalogSync(false)
            .build();

    @Override
    public BillingProviderCapabilities getCapabilities() {
        return LOCAL_CAPABILITIES;
    }

    @Override
    public SyncedPlanPriceResult syncPlanPrice(SyncPlanPriceCommand command) {
        String prefix = getProvider().name().toLowerCase(Locale.ROOT);
        String productId = prefix + "-plan-" + command.planId();
        String priceId = command.discountSignature() == null
                ? prefix + "-price-" + command.planPriceId()
                : prefix + "-price-" + command.planPriceId() + "-" + command.discountSignature();
        return new SyncedPlanPriceResult(productId, priceId);
    }

    @Override
    public CheckoutSessionResult createCheckoutSession(CreateCheckoutSessionCommand command) {
        throw new BillingProviderException(
                getProvider() + " billing provider handles subscriptions locally without hosted checkout."
        );
    }

    @Override
    public void changeSubscriptionPlan(ChangeSubscriptionPlanCommand command) {
        // Local subscription changes require no external provider call.
    }

    @Override
    public void cancelSubscription(CancelSubscriptionCommand command) {
        // Local cancellations require no external provider call.
    }

    @Override
    public Optional<String> createCustomerPortalUrl(String externalCustomerId, String returnUrl) {
        return Optional.empty();
    }

    @Override
    public boolean verifyWebhookSignature(WebhookVerificationCommand command) {
        return false;
    }

    @Override
    public NormalizedBillingEvent normalizeWebhookEvent(byte[] rawBody, Map<String, String> headers) {
        throw new BillingProviderException(
                getProvider() + " billing provider does not accept external webhooks."
        );
    }
}
