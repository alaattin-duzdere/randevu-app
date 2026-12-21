package RandevuApp.domain.service_catalog.model;

import RandevuApp.commons.model.BaseEntity;
import RandevuApp.commons.util.CurrencyCodeUtil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "service_catalogs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceCatalog extends BaseEntity {

    @Column(nullable = false, length = 100, unique = true)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "duration_in_minutes", nullable = false)
    private Integer durationInMinutes;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3, columnDefinition = "varchar(3) default 'TRY'")
    @Builder.Default
    private String currency = CurrencyCodeUtil.DEFAULT_CURRENCY;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
