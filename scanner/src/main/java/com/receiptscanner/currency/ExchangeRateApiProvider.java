package com.receiptscanner.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Exchange rates from ExchangeRate-API's free open endpoint (open.er-api.com).
 * <p>
 * It covers more than 150 currencies, including the Lebanese pound, but only
 * gives the <b>latest</b> rates, so it is used as a second source when the
 * historical source cannot answer. Its terms require the attribution
 * "Rates By Exchange Rate API", shown by the program when it is used.
 * Request: {@code GET /v6/latest/USD}, answer:
 * {@code {"result": "success", "base_code": "USD", "rates": {"EUR": 0.93, ...}}}.
 */
public class ExchangeRateApiProvider extends AbstractHttpRateProvider {

    /** Address of the open endpoint. */
    public static final String DEFAULT_URL = "https://open.er-api.com";

    /** Attribution required by the terms of use of this API. */
    public static final String ATTRIBUTION = "Rates By Exchange Rate API (https://www.exchangerate-api.com)";

    /** Creates the provider with the public address. */
    public ExchangeRateApiProvider() {
        this(DEFAULT_URL);
    }

    /**
     * Creates the provider with another address.
     *
     * @param baseUrl the API address
     */
    public ExchangeRateApiProvider(String baseUrl) {
        super(baseUrl);
    }

    @Override
    protected String buildUrl(String baseUrl, Currency from, Currency to, LocalDate date) {
        // This free endpoint has no historical rates: the date is not part of the URL.
        return baseUrl + "/v6/latest/" + from.name();
    }

    @Override
    protected BigDecimal extractRate(JsonNode json, Currency from, Currency to)
            throws RateUnavailableException {
        if (!"success".equals(json.path("result").asText())) {
            throw new RateUnavailableException(getName() + " returned an error: "
                    + json.path("error-type").asText("unknown error"));
        }
        return positiveNumber(json.path("rates").get(to.name()), "a rate for " + from + " to " + to);
    }

    @Override
    public String getName() {
        return "ExchangeRate-API (latest rate)";
    }
}
