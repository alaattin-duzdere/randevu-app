package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.TaxpayerType;
import RandevuApp.exceptions.client.InvalidInputException;

public final class TurkishTaxIdValidator {

    private static final int VKN_LENGTH = 10;
    private static final int TCKN_LENGTH = 11;

    private TurkishTaxIdValidator() {
    }

    public static String validateAndNormalize(TaxpayerType taxpayerType, String rawTaxNumber) {
        if (taxpayerType == null) {
            throw new InvalidInputException("Taxpayer type is required.");
        }
        if (rawTaxNumber == null || rawTaxNumber.isBlank()) {
            throw new InvalidInputException("Tax number is required.");
        }

        String normalized = rawTaxNumber.trim();
        return switch (taxpayerType) {
            case COMPANY -> {
                if (!isValidVkn(normalized)) {
                    throw new InvalidInputException("Tax number must be a valid 10-digit VKN for COMPANY billing profiles.");
                }
                yield normalized;
            }
            case INDIVIDUAL -> {
                if (!isValidTckn(normalized)) {
                    throw new InvalidInputException("Tax number must be a valid 11-digit TCKN for INDIVIDUAL billing profiles.");
                }
                yield normalized;
            }
        };
    }

    public static boolean isValidTckn(String value) {
        if (value == null || value.length() != TCKN_LENGTH) {
            return false;
        }

        int[] digits = parseAsciiDigits(value);
        if (digits == null || digits[0] == 0) {
            return false;
        }

        int oddSum = digits[0] + digits[2] + digits[4] + digits[6] + digits[8];
        int evenSum = digits[1] + digits[3] + digits[5] + digits[7];

        int tenthDigit = Math.floorMod(oddSum * 7 - evenSum, 10);
        if (digits[9] != tenthDigit) {
            return false;
        }

        int firstTenSum = oddSum + evenSum + digits[9];
        int eleventhDigit = firstTenSum % 10;
        return digits[10] == eleventhDigit;
    }

    public static boolean isValidVkn(String value) {
        if (value == null || value.length() != VKN_LENGTH) {
            return false;
        }

        int[] digits = parseAsciiDigits(value);
        if (digits == null) {
            return false;
        }

        int sum = 0;
        for (int i = 0; i < 9; i++) {
            int shiftedDigit = (digits[i] + 9 - i) % 10;
            int weightedMod = (shiftedDigit * (1 << (9 - i))) % 9;
            if (shiftedDigit != 0 && weightedMod == 0) {
                weightedMod = 9;
            }
            sum += weightedMod;
        }

        int checkDigit = (10 - (sum % 10)) % 10;
        return digits[9] == checkDigit;
    }

    private static int[] parseAsciiDigits(String value) {
        int[] digits = new int[value.length()];
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') {
                return null;
            }
            digits[i] = c - '0';
        }
        return digits;
    }
}
