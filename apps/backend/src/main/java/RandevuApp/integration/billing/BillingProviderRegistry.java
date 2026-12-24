package RandevuApp.integration.billing;

import RandevuApp.exceptions.server.BillingProviderException;
import RandevuApp.integration.billing.model.BillingProvider;
import RandevuApp.integration.billing.port.ISubscriptionBillingPort;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
public class BillingProviderRegistry {

    private final Map<BillingProvider, ISubscriptionBillingPort> providers;

    public BillingProviderRegistry(List<ISubscriptionBillingPort> ports) {
        EnumMap<BillingProvider, ISubscriptionBillingPort> registry = new EnumMap<>(BillingProvider.class);
        for (ISubscriptionBillingPort port : ports) {
            BillingProvider provider = port.getProvider();
            if (provider == null) {
                throw new IllegalStateException("Billing port returned null BillingProvider: " + port.getClass().getName());
            }
            ISubscriptionBillingPort existing = registry.putIfAbsent(provider, port);
            if (existing != null) {
                throw new IllegalStateException("Duplicate ISubscriptionBillingPort registration for provider: " + provider);
            }
        }
        this.providers = Collections.unmodifiableMap(registry);
    }

    public ISubscriptionBillingPort getRequiredProvider(BillingProvider provider) {
        if (provider == null) {
            throw new BillingProviderException("Billing provider must not be null.");
        }
        ISubscriptionBillingPort port = providers.get(provider);
        if (port == null) {
            throw new BillingProviderException("No billing provider adapter is registered for: " + provider);
        }
        return port;
    }

    public Optional<ISubscriptionBillingPort> findProvider(BillingProvider provider) {
        if (provider == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(providers.get(provider));
    }

    public boolean isRegistered(BillingProvider provider) {
        return provider != null && providers.containsKey(provider);
    }

    public Set<BillingProvider> getRegisteredProviders() {
        return providers.keySet();
    }
}
