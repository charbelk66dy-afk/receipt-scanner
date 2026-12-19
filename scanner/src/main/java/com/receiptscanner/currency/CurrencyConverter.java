package com.receiptscanner.currency;

import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import com.receiptscanner.model.Receipt;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Converts amounts into a reference currency, using the exchange rate of the
 * date of each receipt.
 */
public class CurrencyConverter {

    private final ExchangeRateProvider provider;

    /**
     * Creates the converter.
     *
     * @param provider where the exchange rates come from
     */
    public CurrencyConverter(ExchangeRateProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("A rate provider is required.");
        }
        this.provider = provider;
    }

    /**
     * Returns the rate to convert a receipt's currency into the reference currency.
     *
     * @param receipt   the receipt (its currency and date are used)
     * @param reference the reference currency
     * @return the exchange rate
     * @throws RateUnavailableException if no source can give the rate
     */
    public ExchangeRate rateFor(Receipt receipt, Currency reference) throws RateUnavailableException {
        if (receipt.getCurrency() == null || receipt.getPurchaseDate() == null) {
            throw new RateUnavailableException("The receipt has no currency or no date.");
        }
        return provider.getRate(receipt.getCurrency(), reference, receipt.getPurchaseDate());
    }

    /**
     * Converts an amount.
     *
     * @param amount the amount
     * @param from   its currency
     * @param to     the reference currency
     * @param date   the date whose rate is used
     * @return the converted amount, rounded to 2 decimals
     * @throws RateUnavailableException if no source can give the rate
     */
    public BigDecimal convert(BigDecimal amount, Currency from, Currency to, LocalDate date)
            throws RateUnavailableException {
        return provider.getRate(from, to, date).apply(amount).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Converts the total of a receipt.
     *
     * @param receipt   the receipt
     * @param reference the reference currency
     * @return the total in the reference currency, rounded to 2 decimals
     * @throws RateUnavailableException if no source can give the rate
     */
    public BigDecimal convertTotal(Receipt receipt, Currency reference) throws RateUnavailableException {
        return rateFor(receipt, reference).apply(receipt.getTotalAmount())
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Describes where the rates come from.
     *
     * @return the provider description
     */
    public String getSourceName() {
        return provider.getName();
    }
}
