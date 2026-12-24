package RandevuApp.config;

import RandevuApp.integration.billing.model.BillingProvider;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.billing")
public class BillingProperties {

    private BillingProvider activeProvider = BillingProvider.INTERNAL;
}
