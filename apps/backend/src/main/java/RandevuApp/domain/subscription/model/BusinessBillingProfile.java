package RandevuApp.domain.subscription.model;

import RandevuApp.commons.model.BaseEntity;
import RandevuApp.commons.util.DataNormalizationUtil;
import RandevuApp.domain.business.model.Business;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "business_billing_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessBillingProfile extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Enumerated(EnumType.STRING)
    @Column(name = "taxpayer_type", nullable = false, length = 20)
    private TaxpayerType taxpayerType;

    @Column(name = "legal_title", nullable = false, length = 255)
    private String legalTitle;

    @Column(name = "tax_number", nullable = false, length = 11)
    private String taxNumber;

    @Column(name = "tax_office", length = 120)
    private String taxOffice;

    @Column(name = "billing_address", nullable = false, length = 500)
    private String billingAddress;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "district", nullable = false, length = 100)
    private String district;

    @Column(name = "country_code", nullable = false, length = 2, columnDefinition = "varchar(2) default 'TR'")
    @Builder.Default
    private String countryCode = DataNormalizationUtil.DEFAULT_COUNTRY_CODE;

    @Column(name = "invoicing_email", nullable = false, length = 255)
    private String invoicingEmail;

    @Column(name = "e_invoice_registered", nullable = false)
    @Builder.Default
    private boolean eInvoiceRegistered = false;
}
