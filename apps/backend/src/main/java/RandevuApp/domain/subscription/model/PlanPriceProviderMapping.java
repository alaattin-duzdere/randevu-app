package RandevuApp.domain.subscription.model;

import RandevuApp.integration.billing.model.BillingProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "plan_price_provider_mappings",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_plan_price_provider_discount",
                columnNames = {"plan_price_id", "billing_provider", "discount_signature"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlanPriceProviderMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_price_id", nullable = false)
    private PlanPrice planPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_provider", nullable = false, length = 32)
    private BillingProvider billingProvider;

    @Column(name = "external_product_id", nullable = false, length = 128)
    private String externalProductId;

    @Column(name = "external_price_id", nullable = false, length = 128)
    private String externalPriceId;

    @Column(name = "discount_signature", length = 128)
    private String discountSignature;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;
}
