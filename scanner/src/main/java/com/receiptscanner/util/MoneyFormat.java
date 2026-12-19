package com.receiptscanner.util;

import com.receiptscanner.model.Currency;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formats amounts for display: 899,100 for Lebanese pounds (no decimals)
 * and 20.24 for dollars and euros.
 * <p>
 * This is a utility class: it only has static methods and keeps no state,
 * so it cannot be instantiated.
 */
public final class MoneyFormat {

    private static final DecimalFormatSymbols SYMBOLS = DecimalFormatSymbols.getInstance(Locale.US);

    private MoneyFormat() {
        // utility class, no instances
    }

    /**
     * Formats an amount without its currency, for example "95,000" or "4.50".
     *
     * @param amount   the amount, may be {@code null}
     * @param currency the currency, decides the number of decimals; may be {@code null}
     * @return the formatted amount, or "???" if the amount is unknown
     */
    public static String format(BigDecimal amount, Currency currency) {
        if (amount == null) {
            return "???";
        }
        int decimals = decimalsOf(currency);
        DecimalFormat df = new DecimalFormat(decimals == 0 ? "#,##0" : "#,##0.00", SYMBOLS);
        return df.format(amount.setScale(decimals, RoundingMode.HALF_UP));
    }

    /**
     * Formats an amount followed by its currency code, for example "899,100 LBP".
     *
     * @param amount   the amount, may be {@code null}
     * @param currency the currency, may be {@code null}
     * @return the formatted amount with its currency
     */
    public static String withCurrency(BigDecimal amount, Currency currency) {
        return format(amount, currency) + (currency == null ? "" : " " + currency.name());
    }

    /**
     * Returns the number of decimals used to show amounts in a currency.
     *
     * @param currency the currency, may be {@code null}
     * @return 0 for LBP, 2 otherwise
     */
    public static int decimalsOf(Currency currency) {
        return currency == Currency.LBP ? 0 : 2;
    }
}
