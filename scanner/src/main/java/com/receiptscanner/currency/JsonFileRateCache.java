package com.receiptscanner.currency;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.receiptscanner.model.Currency;
import com.receiptscanner.util.Mappers;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps the exchange rates in a local JSON file (data/rates.json), with the
 * source URL and the retrieval date of each one.
 * <p>
 * A cache must never stop the program: if the file cannot be read or
 * written, the cache simply behaves as empty and the rates are requested
 * online again.
 */
public class JsonFileRateCache implements RateCache {

    private final Path file;
    private final ObjectMapper mapper = Mappers.json();
    private final Map<String, ExchangeRate> rates = new LinkedHashMap<>();

    /**
     * Opens the cache, loading the file if it exists.
     *
     * @param file the JSON file holding the rates
     */
    public JsonFileRateCache(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("A file is required.");
        }
        this.file = file;
        if (Files.exists(file)) {
            try {
                List<ExchangeRate> loaded = mapper.readValue(file.toFile(),
                        new TypeReference<List<ExchangeRate>>() { });
                loaded.forEach(r -> rates.put(key(r.getFrom(), r.getTo(), r.getDate()), r));
            } catch (IOException e) {
                System.out.println("Warning: " + file + " is unreadable, starting with an empty rate cache.");
            }
        }
    }

    @Override
    public Optional<ExchangeRate> find(Currency from, Currency to, LocalDate date) {
        return Optional.ofNullable(rates.get(key(from, to, date)));
    }

    @Override
    public void save(ExchangeRate rate) {
        rates.put(key(rate.getFrom(), rate.getTo(), rate.getDate()), rate);
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            mapper.writeValue(file.toFile(), new ArrayList<>(rates.values()));
        } catch (IOException e) {
            System.out.println("Warning: the rate could not be saved to " + file + ".");
        }
    }

    @Override
    public String getName() {
        return "Local file " + file;
    }

    /**
     * Builds the key identifying a rate, for example "LBP>USD@2026-11-08".
     *
     * @param from the currency converted from
     * @param to   the currency converted to
     * @param date the date
     * @return the key
     */
    private static String key(Currency from, Currency to, LocalDate date) {
        return from + ">" + to + "@" + date;
    }
}
