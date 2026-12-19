package com.receiptscanner.currency;

import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Tries several rate sources in order and returns the first answer.
 * <p>
 * If the first source is down, or does not support a currency, the next one
 * is tried automatically. The sources are interchangeable because they all
 * implement {@link ExchangeRateProvider}; this class is one too.
 */
public class FallbackRateProvider implements ExchangeRateProvider {

    private final List<ExchangeRateProvider> sources;
    private final Consumer<String> log;

    /**
     * Creates the provider.
     *
     * @param sources the sources, in order of preference; at least one
     * @param log     receives progress messages (for example to print them); may be {@code null}
     */
    public FallbackRateProvider(List<ExchangeRateProvider> sources, Consumer<String> log) {
        if (sources == null || sources.isEmpty()) {
            throw new IllegalArgumentException("At least one rate source is required.");
        }
        this.sources = new ArrayList<>(sources);
        this.log = log == null ? message -> { } : log;
    }

    @Override
    public ExchangeRate getRate(Currency from, Currency to, LocalDate date)
            throws RateUnavailableException {
        List<String> failures = new ArrayList<>();
        for (ExchangeRateProvider source : sources) {
            try {
                log.accept("[" + source.getName() + "] Requesting " + from + " -> " + to
                        + " for " + date + " ...");
                ExchangeRate rate = source.getRate(from, to, date);
                log.accept("[" + source.getName() + "] " + rate);
                return rate;
            } catch (RateUnavailableException e) {
                failures.add(e.getMessage());
                log.accept("[" + source.getName() + "] Failed: " + e.getMessage());
            }
        }
        throw new RateUnavailableException("No source could give the rate " + from + " -> " + to
                + " (" + String.join(" | ", failures) + ")");
    }

    @Override
    public String getName() {
        return sources.stream().map(ExchangeRateProvider::getName)
                .collect(Collectors.joining(", then "));
    }
}
