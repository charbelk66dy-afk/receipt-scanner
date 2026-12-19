package com.receiptscanner.api.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * An exchange rate cached in the MongoDB collection "rates" (Option A):
 * currency pair, date, rate, the URL it was retrieved from and the date of
 * retrieval. The unique index guarantees one rate per pair and date.
 */
@Document(collection = "rates")
@CompoundIndex(name = "pair_date", def = "{'from': 1, 'to': 1, 'date': 1}", unique = true)
public class ExchangeRateDocument {

    @Id
    private String id;
    private String from;
    private String to;
    private LocalDate date;
    private BigDecimal rate;
    private String provider;
    private String sourceUrl;
    private LocalDate retrievalDate;

    /** Empty constructor, required by Spring Data and Jackson. */
    public ExchangeRateDocument() {
    }

    /**
     * Returns the MongoDB id.
     *
     * @return the id
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the MongoDB id.
     *
     * @param id the id
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Returns the currency converted from.
     *
     * @return the currency code
     */
    public String getFrom() {
        return from;
    }

    /**
     * Sets the currency converted from.
     *
     * @param from the currency code
     */
    public void setFrom(String from) {
        this.from = from;
    }

    /**
     * Returns the currency converted to.
     *
     * @return the currency code
     */
    public String getTo() {
        return to;
    }

    /**
     * Sets the currency converted to.
     *
     * @param to the currency code
     */
    public void setTo(String to) {
        this.to = to;
    }

    /**
     * Returns the date the rate applies to.
     *
     * @return the date
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Sets the date the rate applies to.
     *
     * @param date the date
     */
    public void setDate(LocalDate date) {
        this.date = date;
    }

    /**
     * Returns the rate.
     *
     * @return the rate
     */
    public BigDecimal getRate() {
        return rate;
    }

    /**
     * Sets the rate.
     *
     * @param rate the rate
     */
    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    /**
     * Returns the name of the source.
     *
     * @return the provider
     */
    public String getProvider() {
        return provider;
    }

    /**
     * Sets the name of the source.
     *
     * @param provider the provider
     */
    public void setProvider(String provider) {
        this.provider = provider;
    }

    /**
     * Returns the URL the rate was retrieved from.
     *
     * @return the source URL
     */
    public String getSourceUrl() {
        return sourceUrl;
    }

    /**
     * Sets the URL the rate was retrieved from.
     *
     * @param sourceUrl the source URL
     */
    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    /**
     * Returns the day the rate was retrieved.
     *
     * @return the retrieval date
     */
    public LocalDate getRetrievalDate() {
        return retrievalDate;
    }

    /**
     * Sets the day the rate was retrieved.
     *
     * @param retrievalDate the retrieval date
     */
    public void setRetrievalDate(LocalDate retrievalDate) {
        this.retrievalDate = retrievalDate;
    }
}
