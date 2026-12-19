package com.receiptscanner.api.repository;

import com.receiptscanner.api.model.ExchangeRateDocument;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Database access for the cached exchange rates. The queries are generated
 * by Spring Data from the method names.
 */
public interface RateMongoRepository extends MongoRepository<ExchangeRateDocument, String> {

    /**
     * Finds the cached rate of a currency pair on a date.
     *
     * @param from the currency converted from
     * @param to   the currency converted to
     * @param date the date
     * @return the rate, or empty if it is not cached
     */
    Optional<ExchangeRateDocument> findByFromAndToAndDate(String from, String to, LocalDate date);

    /**
     * Deletes the cached rates of dates before the given date.
     *
     * @param date rates strictly older than this date are deleted
     * @return the number of rates deleted
     */
    long deleteByDateBefore(LocalDate date);
}
