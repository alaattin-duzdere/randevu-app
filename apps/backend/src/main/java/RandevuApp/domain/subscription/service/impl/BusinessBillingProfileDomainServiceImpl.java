package RandevuApp.domain.subscription.service.impl;

import RandevuApp.commons.util.ContactFormatUtil;
import RandevuApp.commons.util.DataNormalizationUtil;
import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.subscription.model.BusinessBillingProfile;
import RandevuApp.domain.subscription.model.TaxpayerType;
import RandevuApp.domain.subscription.repository.BusinessBillingProfileRepository;
import RandevuApp.domain.subscription.service.IBusinessBillingProfileDomainService;
import RandevuApp.domain.subscription.service.TurkishTaxIdValidator;
import RandevuApp.domain.subscription.service.params.UpsertBusinessBillingProfileParams;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BusinessBillingProfileDomainServiceImpl implements IBusinessBillingProfileDomainService {

    private static final String DEFAULT_COUNTRY_CODE = "TR";
    private static final Set<String> ISO_COUNTRY_CODES = Set.of(Locale.getISOCountries());

    private final BusinessBillingProfileRepository billingProfileRepository;

    @Override
    public Optional<BusinessBillingProfile> findByBusinessId(Long businessId) {
        return billingProfileRepository.findByBusinessId(businessId);
    }

    @Override
    public BusinessBillingProfile getByBusinessId(Long businessId) {
        return billingProfileRepository.findByBusinessId(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("BusinessBillingProfile", "businessId", businessId));
    }

    @Override
    public BusinessBillingProfile upsert(Business business, UpsertBusinessBillingProfileParams params) {
        if (business == null) {
            throw new InvalidInputException("Business is required.");
        }
        if (params == null) {
            throw new InvalidInputException("Billing profile payload is required.");
        }

        TaxpayerType taxpayerType = params.taxpayerType();
        if (taxpayerType == null) {
            throw new InvalidInputException("Taxpayer type is required.");
        }

        String legalTitle = normalizeRequiredText(params.legalTitle(), "Legal title", 255);
        String taxNumber = TurkishTaxIdValidator.validateAndNormalize(taxpayerType, params.taxNumber());
        String taxOffice = normalizeTaxOffice(taxpayerType, params.taxOffice());
        String billingAddress = normalizeRequiredText(params.billingAddress(), "Billing address", 500);
        String city = normalizeRequiredText(params.city(), "City", 100);
        String district = normalizeRequiredText(params.district(), "District", 100);
        String countryCode = normalizeCountryCode(params.countryCode());
        String invoicingEmail = normalizeEmail(params.invoicingEmail());
        boolean eInvoiceRegistered = Boolean.TRUE.equals(params.eInvoiceRegistered());

        BusinessBillingProfile profile = billingProfileRepository.findByBusinessId(business.getId())
                .orElseGet(() -> BusinessBillingProfile.builder().business(business).build());

        profile.setTaxpayerType(taxpayerType);
        profile.setLegalTitle(legalTitle);
        profile.setTaxNumber(taxNumber);
        profile.setTaxOffice(taxOffice);
        profile.setBillingAddress(billingAddress);
        profile.setCity(city);
        profile.setDistrict(district);
        profile.setCountryCode(countryCode);
        profile.setInvoicingEmail(invoicingEmail);
        profile.setEInvoiceRegistered(eInvoiceRegistered);

        return billingProfileRepository.save(profile);
    }

    private String normalizeTaxOffice(TaxpayerType taxpayerType, String rawTaxOffice) {
        if (rawTaxOffice == null || rawTaxOffice.isBlank()) {
            if (taxpayerType == TaxpayerType.COMPANY) {
                throw new InvalidInputException("Tax office is required for COMPANY billing profiles.");
            }
            return null;
        }
        String trimmed = rawTaxOffice.trim();
        if (trimmed.length() > 120) {
            throw new InvalidInputException("Tax office must be at most 120 characters.");
        }
        return trimmed;
    }

    private String normalizeRequiredText(String value, String fieldLabel, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(fieldLabel + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new InvalidInputException(fieldLabel + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    private String normalizeCountryCode(String rawCountryCode) {
        if (rawCountryCode == null || rawCountryCode.isBlank()) {
            return DEFAULT_COUNTRY_CODE;
        }
        String normalized = rawCountryCode.trim().toUpperCase(Locale.ROOT);
        if (!ISO_COUNTRY_CODES.contains(normalized)) {
            throw new InvalidInputException(
                    "Invalid country code: '" + rawCountryCode + "'. Expected a 2-letter ISO 3166-1 alpha-2 code (e.g., TR)."
            );
        }
        return normalized;
    }

    private String normalizeEmail(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            throw new InvalidInputException("Invoicing email is required.");
        }
        String normalized = DataNormalizationUtil.normalizeEmail(rawEmail);
        if (normalized.length() > 255 || !ContactFormatUtil.isEmail(normalized)) {
            throw new InvalidInputException("Invoicing email must be a valid email address.");
        }
        return normalized;
    }
}
