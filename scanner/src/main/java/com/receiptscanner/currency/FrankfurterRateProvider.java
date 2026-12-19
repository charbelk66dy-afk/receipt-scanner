package com.receiptscanner.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Exchange rates from the Frankfurter API (api.frankfurter.dev), a free API
 * of rates published by central banks.
 * <p>
 * Its advantage is that it gives the rate of a <b>specific past date</b>, so
 * each receipt is converted with the rate of the day it was paid.
 * Request: {@code GET /v2/rate/USD/EUR?date=2026-11-08}, answer:
 * {@code {"date": "...", "base": "USD", "quote": "EUR", "rate": 0.93}}.
 */
public class FrankfurterRateProvider extends AbstractHttpRateProvider {

    /** Address of the public API. */
    public static final String DEFAULT_URL = "https://api.frankfurter.dev";

    /** Creates the provider with the public API address. */
    public FrankfurterRateProvider() {
        this(DEFAULT_URL);
    }

    /**
     * Creates the provider with another address (for example a self-hosted copy).
     *
     * @param baseUrl the API address
     */
    public FrankfurterRateProvider(String baseUrl) {
        super(baseUrl);
    }

    @Override
    protected String buildUrl(String baseUrl, Currency from, Currency to, LocalDate date) {
        return baseUrl + "/v2/rate/" + from.name() + "/" + to.name() + "?date=" + date;
    }

    @Override
    protected BigDecimal extractRate(JsonNode json, Currency from, Currency to)
            throws RateUnavailableException {
        return positiveNumber(json.get("rate"), "a rate for " + from + " to " + to);
    }

    @Override
    public String getName() {
        return "Frankfurter API";
    }
}
