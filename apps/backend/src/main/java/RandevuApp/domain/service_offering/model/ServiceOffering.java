package RandevuApp.domain.service_offering.model;

import RandevuApp.commons.model.BaseEntity;
import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.staff.model.StaffService;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "service_offering")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceOffering extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "duration_in_minutes", nullable = false)
    private Integer durationInMinutes;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3, columnDefinition = "varchar(3) default 'TRY'")
    @Builder.Default
    private String currency = CurrencyCodeUtil.DEFAULT_CURRENCY;

    @Column(name = "is_active")
    @Builder.Default
    private boolean active = true;

    @Column(name = "catalog_id", nullable = true)
    private Long catalogId;

    // Bu hizmet hangi işletmeye ait?
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    // Bu hizmeti veren personeller (Ara tablo ilişkisi)
    @OneToMany(mappedBy = "serviceOffering", cascade = CascadeType.ALL)
    private List<StaffService> staffServices;
}
