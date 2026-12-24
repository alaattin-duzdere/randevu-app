package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.TaxpayerType;
import RandevuApp.exceptions.client.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TurkishTaxIdValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "10000000146",
            "11111111110",
            "19090909018" // exercises negative (oddSum * 7 - evenSum) modulo case
    })
    void acceptsValidTcknValues(String tckn) {
        assertThat(TurkishTaxIdValidator.isValidTckn(tckn)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "00000000000", // leading zero forbidden
            "01000000146", // leading zero forbidden
            "10000000145", // invalid 11th check digit
            "10000000136", // invalid 10th check digit
            "1000000014",  // 10 digits (too short)
            "100000001460", // 12 digits (too long)
            "1000000014A", // non-digit character
            "١٠٠٠٠٠٠٠١٤٦"  // non-ASCII Arabic-Indic digits
    })
    void rejectsInvalidTcknValues(String tckn) {
        assertThat(TurkishTaxIdValidator.isValidTckn(tckn)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "8760047464", // real corporate VKN (THY)
            "1234567890", // every intermediate v1 == 0
            "0123456789", // leading zero + every intermediate v1 == 9 branch
            "0000000001"  // leading zeros with valid check digit
    })
    void acceptsValidVknValues(String vkn) {
        assertThat(TurkishTaxIdValidator.isValidVkn(vkn)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "8760047465", // invalid check digit
            "0000000000", // invalid check digit (should end with 1)
            "0123456780", // invalid check digit when v1 == 9 branch mishandled
            "876004746",  // 9 digits (too short)
            "87600474640", // 11 digits (too long)
            "876004746X", // non-digit character
            "٨٧٦٠٠٤٧٤٦٤"  // non-ASCII Arabic-Indic digits
    })
    void rejectsInvalidVknValues(String vkn) {
        assertThat(TurkishTaxIdValidator.isValidVkn(vkn)).isFalse();
    }

    @Test
    void validateAndNormalizeEnforcesTypeSpecificRulesAndTrimsWhitespace() {
        assertThat(TurkishTaxIdValidator.validateAndNormalize(TaxpayerType.COMPANY, " 8760047464 "))
                .isEqualTo("8760047464");
        assertThat(TurkishTaxIdValidator.validateAndNormalize(TaxpayerType.INDIVIDUAL, " 10000000146 "))
                .isEqualTo("10000000146");

        assertThatThrownBy(() -> TurkishTaxIdValidator.validateAndNormalize(TaxpayerType.COMPANY, "10000000146"))
                .isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> TurkishTaxIdValidator.validateAndNormalize(TaxpayerType.COMPANY, "8760047465"))
                .isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> TurkishTaxIdValidator.validateAndNormalize(TaxpayerType.INDIVIDUAL, "8760047464"))
                .isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> TurkishTaxIdValidator.validateAndNormalize(TaxpayerType.INDIVIDUAL, "10000000145"))
                .isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> TurkishTaxIdValidator.validateAndNormalize(null, "8760047464"))
                .isInstanceOf(InvalidInputException.class);
    }
}
