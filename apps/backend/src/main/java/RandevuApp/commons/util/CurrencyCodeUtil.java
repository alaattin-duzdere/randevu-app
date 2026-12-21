package RandevuApp.commons.util;

import RandevuApp.exceptions.client.InvalidInputException;

import java.util.Locale;
import java.util.regex.Pattern;

public final class CurrencyCodeUtil {

    public static final String DEFAULT_CURRENCY = "TRY";
    private static final Pattern ISO_4217_PATTERN = Pattern.compile("^[A-Z]{3}$");

    private CurrencyCodeUtil() {
        // Utility class
    }

    public static String normalizeOrDefault(String currency) {
        if (currency == null || currency.isBlank()) {
            return DEFAULT_CURRENCY;
        }
        String normalized = currency.trim().toUpperCase(Locale.ROOT);
        if (!ISO_4217_PATTERN.matcher(normalized).matches()) {
            throw new InvalidInputException("Geçersiz para birimi kodu: '" + currency + "'. 3 harfli ISO 4217 kodu bekleniyor (örn. TRY).");
        }
        return normalized;
    }

    public static String normalizeNullable(String currency) {
        if (currency == null || currency.isBlank()) {
            return null;
        }
        return normalizeOrDefault(currency);
    }
}
