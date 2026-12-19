package com.receiptscanner.remote;

import com.fasterxml.jackson.core.type.TypeReference;
import com.receiptscanner.currency.ExchangeRate;
import com.receiptscanner.currency.RateCache;
import com.receiptscanner.exception.StorageException;
import com.receiptscanner.model.Currency;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Caches the exchange rates in MongoDB through the Spring Boot Receipt API
 * (the /rates endpoints): before asking the Web, the program checks with
 * GET /rates?from=..&amp;to=..&amp;date=.. whether the rate is already stored,
 * and stores every new rate with POST /rates.
 * <p>
 * A cache must never stop the program: if the server does not answer, the
 * rate is simply requested online.
 */
public class ApiRateCache implements RateCache {

    private static final TypeReference<List<ExchangeRate>> MANY = new TypeReference<>() { };
    private static final TypeReference<ExchangeRate> ONE = new TypeReference<>() { };

    private final ApiClient api;

    /**
     * Creates the cache.
     *
     * @param api the client of the Receipt API
     */
    public ApiRateCache(ApiClient api) {
        if (api == null) {
            throw new IllegalArgumentException("An API client is required.");
        }
        this.api = api;
    }

    @Override
    public Optional<ExchangeRate> find(Currency from, Currency to, LocalDate date) {
        try {
            List<ExchangeRate> found = api.get("/rates?from=" + from + "&to=" + to + "&date=" + date, MANY);
            return found == null || found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
        } catch (StorageException e) {
            System.out.println("Warning: rate cache unavailable (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }

    @Override
    public void save(ExchangeRate rate) {
        try {
            api.post("/rates", rate, ONE);
        } catch (StorageException e) {
            System.out.println("Warning: the rate could not be cached (" + e.getMessage() + ")");
        }
    }

    @Override
    public String getName() {
        return "MongoDB (" + api.getBaseUrl() + "/rates)";
    }
}
