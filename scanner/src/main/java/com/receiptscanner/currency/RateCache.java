package com.receiptscanner.currency;

import com.receiptscanner.model.Currency;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Remembers exchange rates already retrieved, so they are not requested
 * from the Web again. Implemented by a local file, and by MongoDB through
 * the Spring Boot server.
 */
public interface RateCache {

    /**
     * Looks for a stored rate.
     *
     * @param from the currency converted from
     * @param to   the currency converted to
     * @param date the date of the receipt
     * @return the stored rate, or empty if it was never retrieved
     */
    Optional<ExchangeRate> find(Currency from, Currency to, LocalDate date);

    /**
     * Stores a rate, replacing any older value for the same currencies and date.
     *
     * @param rate the rate to remember
     */
    void save(ExchangeRate rate);

    /**
     * Returns a short description shown to the user.
     *
     * @return the name of this cache
     */
    String getName();
}
