package com.receiptscanner.api.controller;

import com.receiptscanner.api.model.ExchangeRateDocument;
import com.receiptscanner.api.repository.RateMongoRepository;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST endpoints for the exchange-rate cache (Option A):
 * <ul>
 * <li>POST /rates: add a rate, or update the cached one if the new value is more recent</li>
 * <li>GET /rates: list the rates; GET /rates?from=LBP&amp;to=USD&amp;date=2026-11-08
 * checks whether a rate is already cached before asking the Web</li>
 * <li>GET /rates/{id}, PUT /rates/{id}, DELETE /rates/{id}</li>
 * <li>DELETE /rates?before={date}: delete the rates older than a date</li>
 * </ul>
 */
@RestController
@RequestMapping("/rates")
public class RateController {

    private final RateMongoRepository repository;

    /**
     * Creates the controller; Spring injects the repository.
     *
     * @param repository database access for rates
     */
    public RateController(RateMongoRepository repository) {
        this.repository = repository;
    }

    /**
     * Adds a rate to the cache. If the same pair and date is already cached,
     * it is updated only when the new value was retrieved more recently.
     *
     * @param rate the rate sent as JSON
     * @return 201 Created for a new rate, 200 OK if an existing one was kept or updated
     */
    @PostMapping
    public ResponseEntity<ExchangeRateDocument> create(@RequestBody ExchangeRateDocument rate) {
        validate(rate);
        Optional<ExchangeRateDocument> existing =
                repository.findByFromAndToAndDate(rate.getFrom(), rate.getTo(), rate.getDate());
        if (existing.isEmpty()) {
            rate.setId(null);
            ExchangeRateDocument saved = repository.save(rate);
            return ResponseEntity.created(URI.create("/rates/" + saved.getId())).body(saved);
        }
        ExchangeRateDocument old = existing.get();
        boolean newer = old.getRetrievalDate() == null
                || !rate.getRetrievalDate().isBefore(old.getRetrievalDate());
        if (newer) {
            rate.setId(old.getId());
            return ResponseEntity.ok(repository.save(rate));
        }
        return ResponseEntity.ok(old);
    }

    /**
     * Lists the cached rates, or finds one pair and date.
     *
     * @param from currency converted from (optional)
     * @param to   currency converted to (optional)
     * @param date date of the rate (optional)
     * @return the matching rates (an empty list means "not cached")
     */
    @GetMapping
    public List<ExchangeRateDocument> list(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (from != null && to != null && date != null) {
            return repository.findByFromAndToAndDate(from.toUpperCase(), to.toUpperCase(), date)
                    .map(List::of).orElse(List.of());
        }
        return repository.findAll().stream()
                .filter(r -> from == null || from.equalsIgnoreCase(r.getFrom()))
                .filter(r -> to == null || to.equalsIgnoreCase(r.getTo()))
                .filter(r -> date == null || date.equals(r.getDate()))
                .toList();
    }

    /**
     * Returns one cached rate.
     *
     * @param id the rate id
     * @return the rate
     * @throws ResponseStatusException 404 if there is no rate with this id
     */
    @GetMapping("/{id}")
    public ExchangeRateDocument get(@PathVariable String id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    /**
     * Replaces a cached rate.
     *
     * @param id   the rate id
     * @param rate the new content
     * @return the updated rate
     * @throws ResponseStatusException 404 if there is no rate with this id
     */
    @PutMapping("/{id}")
    public ExchangeRateDocument update(@PathVariable String id, @RequestBody ExchangeRateDocument rate) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        validate(rate);
        rate.setId(id);
        return repository.save(rate);
    }

    /**
     * Deletes one cached rate.
     *
     * @param id the rate id
     * @return 204 No Content
     * @throws ResponseStatusException 404 if there is no rate with this id
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Deletes the cached rates of dates before a date chosen by the user.
     *
     * @param before rates strictly older than this date are deleted
     * @return the number of rates deleted, for example {"deleted": 2}
     */
    @DeleteMapping(params = "before")
    public Map<String, Long> deleteOlderThan(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate before) {
        return Map.of("deleted", repository.deleteByDateBefore(before));
    }

    /**
     * Rejects a rate with missing or invalid values (HTTP 400), and
     * normalizes the currency codes to upper case.
     *
     * @param r the rate to check
     */
    private static void validate(ExchangeRateDocument r) {
        if (r == null || r.getFrom() == null || r.getTo() == null || r.getDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "from, to and date are required.");
        }
        if (r.getRate() == null || r.getRate().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rate must be greater than 0.");
        }
        r.setFrom(r.getFrom().toUpperCase());
        r.setTo(r.getTo().toUpperCase());
        if (r.getRetrievalDate() == null) {
            r.setRetrievalDate(LocalDate.now());
        }
    }

    private static ResponseStatusException notFound(String id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No cached rate with id " + id);
    }
}
