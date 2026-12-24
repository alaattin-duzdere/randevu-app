package RandevuApp.domain.subscription.service;

import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import RandevuApp.domain.subscription.model.TaxpayerType;
import RandevuApp.domain.subscription.repository.BusinessBillingProfileRepository;
import RandevuApp.domain.subscription.service.impl.BusinessBillingProfileDomainServiceImpl;
import RandevuApp.domain.subscription.service.params.UpsertBusinessBillingProfileParams;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessBillingProfileDomainServiceTest {

    @Mock
    private BusinessBillingProfileRepository billingProfileRepository;

    @InjectMocks
    private BusinessBillingProfileDomainServiceImpl domainService;

    @Test
    void createsCompanyProfileWithNormalizedFieldsAndDefaultCountryCode() {
        Business business = Business.builder().name("Salon Alpha").slug("salon-alpha").timeZone("Europe/Istanbul").build();
        when(billingProfileRepository.findByBusinessId(business.getId())).thenReturn(Optional.empty());
        when(billingProfileRepository.save(any(BusinessBillingProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UpsertBusinessBillingProfileParams params = UpsertBusinessBillingProfileParams.builder()
                .taxpayerType(TaxpayerType.COMPANY)
                .legalTitle("  Alpha Güzellik Ltd. Şti.  ")
                .taxNumber(" 8760047464 ")
                .taxOffice("  Kadıköy Vergi Dairesi  ")
                .billingAddress("  Bağdat Cad. No:10  ")
                .city("  İstanbul ")
                .district(" Kadıköy ")
                .countryCode(null)
                .invoicingEmail("  Fatura@Alpha.COM.TR ")
                .eInvoiceRegistered(true)
                .build();

        BusinessBillingProfile saved = domainService.upsert(business, params);

        assertThat(saved.getBusiness()).isSameAs(business);
        assertThat(saved.getTaxpayerType()).isEqualTo(TaxpayerType.COMPANY);
        assertThat(saved.getLegalTitle()).isEqualTo("Alpha Güzellik Ltd. Şti.");
        assertThat(saved.getTaxNumber()).isEqualTo("8760047464");
        assertThat(saved.getTaxOffice()).isEqualTo("Kadıköy Vergi Dairesi");
        assertThat(saved.getBillingAddress()).isEqualTo("Bağdat Cad. No:10");
        assertThat(saved.getCity()).isEqualTo("İstanbul");
        assertThat(saved.getDistrict()).isEqualTo("Kadıköy");
        assertThat(saved.getCountryCode()).isEqualTo("TR");
        assertThat(saved.getInvoicingEmail()).isEqualTo("fatura@alpha.com.tr");
        assertThat(saved.isEInvoiceRegistered()).isTrue();
    }

    @Test
    void updatesExistingProfileInPlaceWhenSwitchingFromCompanyToIndividual() {
        Business business = Business.builder().name("Salon Beta").slug("salon-beta").timeZone("Europe/Istanbul").build();
        BusinessBillingProfile existing = BusinessBillingProfile.builder()
                .business(business)
                .taxpayerType(TaxpayerType.COMPANY)
                .legalTitle("Beta Ltd.")
                .taxNumber("8760047464")
                .taxOffice("Beşiktaş")
                .billingAddress("Old Address")
                .city("İstanbul")
                .district("Beşiktaş")
                .countryCode("TR")
                .invoicingEmail("old@beta.com")
                .eInvoiceRegistered(true)
                .build();

        when(billingProfileRepository.findByBusinessId(business.getId())).thenReturn(Optional.of(existing));
        when(billingProfileRepository.save(any(BusinessBillingProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UpsertBusinessBillingProfileParams params = UpsertBusinessBillingProfileParams.builder()
                .taxpayerType(TaxpayerType.INDIVIDUAL)
                .legalTitle("Ahmet Yılmaz")
                .taxNumber("10000000146")
                .taxOffice("   ")
                .billingAddress("New Address 42")
                .city("Ankara")
                .district("Çankaya")
                .countryCode("tr")
                .invoicingEmail("ahmet@yilmaz.com")
                .eInvoiceRegistered(null)
                .build();

        BusinessBillingProfile updated = domainService.upsert(business, params);

        assertThat(updated).isSameAs(existing);
        assertThat(updated.getTaxpayerType()).isEqualTo(TaxpayerType.INDIVIDUAL);
        assertThat(updated.getTaxNumber()).isEqualTo("10000000146");
        assertThat(updated.getTaxOffice()).isNull();
        assertThat(updated.getCountryCode()).isEqualTo("TR");
        assertThat(updated.isEInvoiceRegistered()).isFalse();
    }

    @Test
    void rejectsCompanyProfileWithoutTaxOffice() {
        Business business = Business.builder().name("Salon Gamma").slug("salon-gamma").timeZone("Europe/Istanbul").build();
        UpsertBusinessBillingProfileParams params = UpsertBusinessBillingProfileParams.builder()
                .taxpayerType(TaxpayerType.COMPANY)
                .legalTitle("Gamma A.Ş.")
                .taxNumber("8760047464")
                .taxOffice("   ")
                .billingAddress("Address 1")
                .city("İzmir")
                .district("Konak")
                .countryCode("TR")
                .invoicingEmail("billing@gamma.com")
                .eInvoiceRegistered(false)
                .build();

        assertThatThrownBy(() -> domainService.upsert(business, params))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("Tax office");
    }

    @Test
    void rejectsInvalidCountryCodeAndInvalidEmail() {
        Business business = Business.builder().name("Salon Delta").slug("salon-delta").timeZone("Europe/Istanbul").build();

        UpsertBusinessBillingProfileParams badCountry = UpsertBusinessBillingProfileParams.builder()
                .taxpayerType(TaxpayerType.INDIVIDUAL)
                .legalTitle("Ayşe Demir")
                .taxNumber("10000000146")
                .billingAddress("Address 1")
                .city("Bursa")
                .district("Nilüfer")
                .countryCode("ZZ")
                .invoicingEmail("ayse@demir.com")
                .build();

        assertThatThrownBy(() -> domainService.upsert(business, badCountry))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("country code");

        UpsertBusinessBillingProfileParams badEmail = UpsertBusinessBillingProfileParams.builder()
                .taxpayerType(TaxpayerType.INDIVIDUAL)
                .legalTitle("Ayşe Demir")
                .taxNumber("10000000146")
                .billingAddress("Address 1")
                .city("Bursa")
                .district("Nilüfer")
                .countryCode("TR")
                .invoicingEmail("not-an-email")
                .build();

        assertThatThrownBy(() -> domainService.upsert(business, badEmail))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("email");
    }

    @Test
    void normalizesUppercaseIEmailSafelyUnderTurkishLocale() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            Business business = Business.builder().name("Salon TR").slug("salon-tr").timeZone("Europe/Istanbul").build();
            when(billingProfileRepository.findByBusinessId(business.getId())).thenReturn(Optional.empty());
            when(billingProfileRepository.save(any(BusinessBillingProfile.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            UpsertBusinessBillingProfileParams params = UpsertBusinessBillingProfileParams.builder()
                    .taxpayerType(TaxpayerType.COMPANY)
                    .legalTitle("TR Ltd.")
                    .taxNumber("8760047464")
                    .taxOffice("Kadıköy")
                    .billingAddress("Address 1")
                    .city("İstanbul")
                    .district("Kadıköy")
                    .invoicingEmail("INFO@ISTANBULSALON.COM")
                    .build();

            BusinessBillingProfile saved = domainService.upsert(business, params);
            assertThat(saved.getInvoicingEmail()).isEqualTo("info@istanbulsalon.com");
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void throwsResourceNotFoundWhenProfileMissing() {
        when(billingProfileRepository.findByBusinessId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> domainService.getByBusinessId(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
