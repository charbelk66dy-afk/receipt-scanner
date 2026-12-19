package com.receiptscanner.currency;

import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Adds a cache in front of another rate provider (the "decorator" pattern).
 * <p>
 * The cache is checked first; only if the rate is missing is the online
 * provider called, and its answer is stored for next time. Because this
 * class is itself an {@link ExchangeRateProvider}, the rest of the program
 * does not know whether a cache is used or not.
 */
public class CachedRateProvider implements ExchangeRateProvider {

    private final RateCache cache;
    private final ExchangeRateProvider online;
    private final Consumer<String> log;

    /**
     * Creates the provider.
     *
     * @param cache  where rates are remembered
     * @param online the provider used when the cache has no answer
     * @param log    receives progress messages; may be {@code null}
     */
    public CachedRateProvider(RateCache cache, ExchangeRateProvider online, Consumer<String> log) {
        if (cache == null || online == null) {
            throw new IllegalArgumentException("A cache and an online provider are required.");
        }
        this.cache = cache;
        this.online = online;
        this.log = log == null ? message -> { } : log;
    }

    @Override
    public ExchangeRate getRate(Currency from, Currency to, LocalDate date)
            throws RateUnavailableException {
        if (from == to) {
            // Same currency: the rate is 1, no need to ask anyone or cache anything.
            return new ExchangeRate(from, to, date, BigDecimal.ONE, "same currency", "");
        }
        Optional<ExchangeRate> cached = cache.find(from, to, date);
        if (cached.isPresent()) {
            log.accept("[Cache] HIT " + from + " -> " + to + " for " + date
                    + " (retrieved " + cached.get().getRetrievalDate() + ")");
            return cached.get();
        }
        log.accept("[Cache] MISS " + from + " -> " + to + " for " + date + ", asking online sources");
        ExchangeRate rate = online.getRate(from, to, date);
        cache.save(rate);
        log.accept("[Cache] Saved with its source URL and retrieval date");
        return rate;
    }

    @Override
    public String getName() {
        return online.getName() + " (cached in " + cache.getName() + ")";
    }
}
