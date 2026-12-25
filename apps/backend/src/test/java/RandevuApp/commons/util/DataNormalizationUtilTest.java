package RandevuApp.commons.util;

import RandevuApp.exceptions.client.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DataNormalizationUtilTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void returnsDefaultTrWhenCountryCodeIsNullOrBlank(String input) {
        assertThat(DataNormalizationUtil.normalizeCountryCodeOrDefault(input))
                .isEqualTo(DataNormalizationUtil.DEFAULT_COUNTRY_CODE);
    }

    @Test
    void trimsAndUppercasesValidIsoCountryCodesUsingRootLocale() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertThat(DataNormalizationUtil.normalizeCountryCodeOrDefault(" tr ")).isEqualTo("TR");
            assertThat(DataNormalizationUtil.normalizeCountryCodeOrDefault("it")).isEqualTo("IT");
            assertThat(DataNormalizationUtil.normalizeCountryCodeOrDefault("us")).isEqualTo("US");
            assertThat(DataNormalizationUtil.normalizeCountryCodeOrDefault("DE")).isEqualTo("DE");
        } finally {
            Locale.setDefault(previous);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"TUR", "ZZ", "12", "T", "T1"})
    void rejectsInvalidCountryCodes(String invalidCode) {
        assertThatThrownBy(() -> DataNormalizationUtil.normalizeCountryCodeOrDefault(invalidCode))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("country code");
    }

    @Test
    void normalizesEmailSafelyUnderTurkishLocale() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertThat(DataNormalizationUtil.normalizeEmail("  INFO@ISTANBUL.COM  "))
                    .isEqualTo("info@istanbul.com");
        } finally {
            Locale.setDefault(previous);
        }
    }
}
