package com.receiptscanner.currency;

import com.receiptscanner.model.Currency;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detects the currency of a receipt from its text, using the symbols and
 * codes printed on it ($, USD, €, EUR, L.L., LBP...).
 * <p>
 * The line containing the total is checked first, because it is the most
 * reliable place; if it has no currency mark, the whole receipt is scanned
 * and the currency that appears most often wins.
 */
public class CurrencyDetector {

    private final Map<Currency, Pattern> patterns = new EnumMap<>(Currency.class);

    /** Creates a detector for USD, EUR and LBP. */
    public CurrencyDetector() {
        // \b = word boundary, so "LL" inside "SMALL" or "ROLL" is not taken for LBP.
        patterns.put(Currency.USD, Pattern.compile("\\$|\\bUSD\\b|\\bUS\\s?DOLLARS?\\b"));
        patterns.put(Currency.EUR, Pattern.compile("€|\\bEUR(O|OS)?\\b"));
        patterns.put(Currency.LBP, Pattern.compile("\\bL\\.\\s?L\\.?|\\bLL\\b|\\bLBP\\b|\\bL\\.L\\b"));
    }

    /**
     * Finds the currency of a receipt.
     *
     * @param rawText the receipt text produced by OCR
     * @return the detected currency, or an empty Optional if none is found
     */
    public Optional<Currency> detect(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return Optional.empty();
        }
        String text = rawText.toUpperCase();

        // 1) The total line is the most reliable place.
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("TOTAL") || trimmed.startsWith("GRAND TOTAL")) {
                Optional<Currency> found = mostFrequent(trimmed);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        // 2) Otherwise, the currency that appears most often in the receipt.
        return mostFrequent(text);
    }

    /**
     * Returns the currency whose marks appear most often in the text.
     *
     * @param text upper-case text
     * @return the most frequent currency, or empty if none appears
     */
    private Optional<Currency> mostFrequent(String text) {
        Currency best = null;
        int bestCount = 0;
        for (Map.Entry<Currency, Pattern> entry : patterns.entrySet()) {
            int count = 0;
            Matcher m = entry.getValue().matcher(text);
            while (m.find()) {
                count++;
            }
            if (count > bestCount) {
                best = entry.getKey();
                bestCount = count;
            }
        }
        return Optional.ofNullable(best);
    }
}
