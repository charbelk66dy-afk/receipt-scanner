package com.receiptscanner.currency;

import com.receiptscanner.model.Currency;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * An exchange rate: 1 unit of {@code from} is worth {@code rate} units of
 * {@code to}, on a given date.
 * <p>
 * It also records where and when it was retrieved (source URL, provider,
 * retrieval date), as required for the cache, so the same rate is not
 * requested from the Web again.
 */
public class ExchangeRate {

    private Currency from;
    private Currency to;
    private LocalDate date;
    private BigDecimal rate;
    private String provider;
    private String sourceUrl;
    private LocalDate retrievalDate;

    /** Empty constructor, required by Jackson. */
    public ExchangeRate() {
    }

    /**
     * Creates an exchange rate retrieved today.
     *
     * @param from      the currency converted from
     * @param to        the currency converted to
     * @param date      the date the rate applies to
     * @param rate      how many units of {@code to} one unit of {@code from} is worth
     * @param provider  the name of the source, for example "Frankfurter"
     * @param sourceUrl the URL the rate was retrieved from
     */
    public ExchangeRate(Currency from, Currency to, LocalDate date, BigDecimal rate,
                        String provider, String sourceUrl) {
        if (from == null || to == null || date == null) {
            throw new IllegalArgumentException("Currencies and date are required.");
        }
        if (rate == null || rate.signum() <= 0) {
            throw new IllegalArgumentException("The rate must be positive.");
        }
        this.from = from;
        this.to = to;
        this.date = date;
        this.rate = rate;
        this.provider = provider;
        this.sourceUrl = sourceUrl;
        this.retrievalDate = LocalDate.now();
    }

    /**
     * Converts an amount with this rate.
     *
     * @param amount an amount in the {@code from} currency
     * @return the same amount in the {@code to} currency
     */
    public BigDecimal apply(BigDecimal amount) {
        return amount.multiply(rate);
    }

    /**
     * Returns the currency converted from.
     *
     * @return the source currency
     */
    public Currency getFrom() {
        return from;
    }

    /**
     * Sets the currency converted from.
     *
     * @param from the source currency
     */
    public void setFrom(Currency from) {
        this.from = from;
    }

    /**
     * Returns the currency converted to.
     *
     * @return the target currency
     */
    public Currency getTo() {
        return to;
    }

    /**
     * Sets the currency converted to.
     *
     * @param to the target currency
     */
    public void setTo(Currency to) {
        this.to = to;
    }

    /**
     * Returns the date the rate applies to (the date of the receipt).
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
     * @return units of {@code to} for one unit of {@code from}
     */
    public BigDecimal getRate() {
        return rate;
    }

    /**
     * Sets the rate.
     *
     * @param rate a positive rate
     */
    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    /**
     * Returns the name of the source.
     *
     * @return the provider name
     */
    public String getProvider() {
        return provider;
    }

    /**
     * Sets the name of the source.
     *
     * @param provider the provider name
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
     * Returns the day the rate was downloaded.
     *
     * @return the retrieval date
     */
    public LocalDate getRetrievalDate() {
        return retrievalDate;
    }

    /**
     * Sets the day the rate was downloaded.
     *
     * @param retrievalDate the retrieval date
     */
    public void setRetrievalDate(LocalDate retrievalDate) {
        this.retrievalDate = retrievalDate;
    }

    @Override
    public String toString() {
        return "1 " + from + " = " + rate.stripTrailingZeros().toPlainString() + " " + to
                + " on " + date + " (" + provider + ")";
    }
}
