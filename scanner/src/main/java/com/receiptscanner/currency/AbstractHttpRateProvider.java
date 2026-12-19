package com.receiptscanner.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Common base of the providers that get their rates from a Web API.
 * <p>
 * It sends the HTTP request, checks the answer and reads the JSON, and it
 * answers directly when both currencies are the same (rate 1). Subclasses
 * only build the URL and say where the rate is in the JSON answer.
 */
public abstract class AbstractHttpRateProvider implements ExchangeRateProvider {

    /** One HTTP client shared by all providers: it is thread-safe and reusable. */
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private static final ObjectMapper JSON = new ObjectMapper();

    private final String baseUrl;

    /**
     * Creates the provider.
     *
     * @param baseUrl the address of the API, without a trailing slash
     */
    protected AbstractHttpRateProvider(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("The API address is required.");
        }
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Override
    public final ExchangeRate getRate(Currency from, Currency to, LocalDate date)
            throws RateUnavailableException {
        if (from == null || to == null || date == null) {
            throw new IllegalArgumentException("Currencies and date are required.");
        }
        if (from == to) {
            return new ExchangeRate(from, to, date, BigDecimal.ONE, "same currency", "");
        }
        String url = buildUrl(baseUrl, from, to, date);
        JsonNode json = fetchJson(url);
        BigDecimal rate = extractRate(json, from, to);
        return new ExchangeRate(from, to, date, rate, getName(), url);
    }

    /**
     * Sends a GET request and reads the JSON answer.
     *
     * @param url the full URL
     * @return the JSON answer
     * @throws RateUnavailableException if the server cannot be reached or refuses
     */
    private JsonNode fetchJson(String url) throws RateUnavailableException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .header("User-Agent", "ReceiptScanner/1.0 (student project)")
                .GET().build();
        try {
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RateUnavailableException(getName() + " answered HTTP "
                        + response.statusCode() + " for " + url);
            }
            return JSON.readTree(response.body());
        } catch (IOException e) {
            throw new RateUnavailableException(getName() + " cannot be reached ("
                    + e.getClass().getSimpleName() + "). Check the internet connection.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RateUnavailableException("The request to " + getName() + " was interrupted.", e);
        }
    }

    /**
     * Reads a positive number from a JSON field.
     *
     * @param node  the JSON field, may be missing
     * @param what  a description used in the error message
     * @return the number
     * @throws RateUnavailableException if the field is missing or not a positive number
     */
    protected BigDecimal positiveNumber(JsonNode node, String what) throws RateUnavailableException {
        if (node == null || !node.isNumber() || node.decimalValue().signum() <= 0) {
            throw new RateUnavailableException(getName() + " did not return " + what + ".");
        }
        return node.decimalValue();
    }

    /**
     * Builds the URL of the request.
     *
     * @param baseUrl the address of the API
     * @param from    the currency converted from
     * @param to      the currency converted to
     * @param date    the date of the receipt
     * @return the full URL
     */
    protected abstract String buildUrl(String baseUrl, Currency from, Currency to, LocalDate date);

    /**
     * Finds the rate in the JSON answer.
     *
     * @param json the answer of the API
     * @param from the currency converted from
     * @param to   the currency converted to
     * @return the rate
     * @throws RateUnavailableException if the answer does not contain the rate
     */
    protected abstract BigDecimal extractRate(JsonNode json, Currency from, Currency to)
            throws RateUnavailableException;
}
