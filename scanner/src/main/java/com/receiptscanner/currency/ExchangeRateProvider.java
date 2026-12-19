package com.receiptscanner.currency;

import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import java.time.LocalDate;

/**
 * A source of exchange rates (Option A abstraction layer).
 * <p>
 * Implementations can call a Web API, scrape a website, read a cache, or
 * combine other providers. The rest of the program only depends on this
 * interface, so sources can be added, removed or reordered freely.
 */
public interface ExchangeRateProvider {

    /**
     * Returns the rate to convert {@code from} into {@code to} on a given date.
     *
     * @param from the currency of the receipt
     * @param to   the reference currency
     * @param date the date of the receipt
     * @return the exchange rate
     * @throws RateUnavailableException if this source cannot give the rate
     */
    ExchangeRate getRate(Currency from, Currency to, LocalDate date)
            throws RateUnavailableException;

    /**
     * Returns a short name shown to the user, for example "Frankfurter".
     *
     * @return the provider name
     */
    String getName();
}
