package RandevuApp.commons.util;

import RandevuApp.exceptions.client.InvalidInputException;

import java.util.Locale;
import java.util.Set;

public final class DataNormalizationUtil {

    public static final String DEFAULT_COUNTRY_CODE = "TR";
    private static final Set<String> ISO_COUNTRY_CODES = Set.of(Locale.getISOCountries());

    private DataNormalizationUtil() {
        // Utility class
    }

    public static String normalizeEmail(String email) {
        if (email == null) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizePhone(String phone) {
        if (phone == null) return null;
        // Keeps only the '+' sign and digits. Removes spaces, dashes, parentheses.
        String cleaned = phone.replaceAll("[^+\\d]", "");

        // Ensure it starts with '+' for E.164 compliance, in case the
        // frontend only sent digits without the prefix.
        if (!cleaned.isEmpty() && !cleaned.startsWith("+")) {
            cleaned = "+" + cleaned;
        }

        return cleaned;
    }

    public static String normalizeName(String name) {
        if (name == null) return null;
        return name.trim();
    }

    public static String normalizeCountryCodeOrDefault(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return DEFAULT_COUNTRY_CODE;
        }
        String normalized = countryCode.trim().toUpperCase(Locale.ROOT);
        if (!ISO_COUNTRY_CODES.contains(normalized)) {
            throw new InvalidInputException(
                    "Invalid country code: '" + countryCode + "'. Expected a 2-letter ISO 3166-1 alpha-2 code (e.g., TR)."
            );
        }
        return normalized;
    }
}
