package RandevuApp.integration.billing.port;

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

import java.util.Map;
import java.util.Optional;

public interface ISubscriptionBillingPort {

    BillingProvider getProvider();

    BillingProviderCapabilities getCapabilities();

    SyncedPlanPriceResult syncPlanPrice(SyncPlanPriceCommand command);

    CheckoutSessionResult createCheckoutSession(CreateCheckoutSessionCommand command);

    void changeSubscriptionPlan(ChangeSubscriptionPlanCommand command);

    void cancelSubscription(CancelSubscriptionCommand command);

    Optional<String> createCustomerPortalUrl(String externalCustomerId, String returnUrl);

    boolean verifyWebhookSignature(WebhookVerificationCommand command);

    NormalizedBillingEvent normalizeWebhookEvent(byte[] rawBody, Map<String, String> headers);
}
