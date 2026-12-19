package com.receiptscanner.report;

import com.receiptscanner.currency.CurrencyConverter;
import com.receiptscanner.currency.ExchangeRate;
import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.model.Currency;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.util.MoneyFormat;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds expense reports: total spending per category, per store or per
 * month, over a period chosen by the user, in a reference currency.
 * <p>
 * Every receipt is converted with the exchange rate of its own date, so
 * receipts in LBP, USD and EUR can be added together. The VAT of a receipt
 * is shared among its items in proportion to their price, so the totals of
 * a report always add up to the totals printed on the receipts.
 */
public class ReportService {

    private final CurrencyConverter converter;

    /**
     * Creates the service.
     *
     * @param converter converts receipt amounts into the reference currency
     */
    public ReportService(CurrencyConverter converter) {
        if (converter == null) {
            throw new IllegalArgumentException("A currency converter is required.");
        }
        this.converter = converter;
    }

    /**
     * Builds a report.
     *
     * @param receipts  all the saved receipts
     * @param groupBy   how to group the expenses
     * @param from      first day of the period, or {@code null} for no limit
     * @param to        last day of the period, or {@code null} for no limit
     * @param reference the currency of the report
     * @return the report; receipts whose rate is unavailable are skipped and listed in the notes
     */
    public ExpenseReport build(List<Receipt> receipts, GroupBy groupBy, LocalDate from,
                               LocalDate to, Currency reference) {
        if (groupBy == null || reference == null) {
            throw new IllegalArgumentException("A grouping and a reference currency are required.");
        }
        Map<String, BigDecimal> totals = new HashMap<>();
        List<String> notes = new ArrayList<>();
        Set<String> sourcesUsed = new LinkedHashSet<>();
        int included = 0;

        for (Receipt receipt : receipts) {
            if (!inPeriod(receipt.getPurchaseDate(), from, to)) {
                continue;
            }
            ExchangeRate rate;
            try {
                rate = converter.rateFor(receipt, reference);
            } catch (RateUnavailableException e) {
                notes.add("Skipped " + receipt.getStoreName() + " ("
                        + MoneyFormat.withCurrency(receipt.getTotalAmount(), receipt.getCurrency())
                        + "): " + e.getMessage());
                continue;
            }
            if (receipt.getCurrency() != reference) {
                sourcesUsed.add(rate.getProvider());
            }
            included++;
            for (Item item : receipt.getItems()) {
                BigDecimal amount = rate.apply(shareOfTotal(receipt, item));
                totals.merge(groupBy.keyOf(receipt, item), amount, BigDecimal::add);
            }
        }

        // The grand total is summed before rounding, so it is the same for every report type.
        BigDecimal grandTotal = totals.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        Map<String, BigDecimal> sorted = sort(totals, groupBy);
        if (!sourcesUsed.isEmpty()) {
            notes.add(0, "Converted to " + reference + " with the rate of each receipt's date ("
                    + String.join(", ", sourcesUsed) + ").");
        }
        return new ExpenseReport(groupBy, reference, from, to, sorted, grandTotal, included, notes);
    }

    /**
     * Returns the part of the receipt total that belongs to an item: its line
     * total plus its share of VAT (and of any discount).
     *
     * @param receipt the receipt
     * @param item    one of its items
     * @return the item's share of the receipt total, in the receipt currency
     */
    private BigDecimal shareOfTotal(Receipt receipt, Item item) {
        BigDecimal subtotal = receipt.computeSubtotal();
        if (subtotal.signum() == 0 || receipt.getTotalAmount() == null) {
            return item.lineTotal();
        }
        return item.lineTotal().multiply(receipt.getTotalAmount())
                .divide(subtotal, MathContext.DECIMAL64);
    }

    /**
     * Tells whether a date is inside the period (both ends included).
     *
     * @param date the date to check
     * @param from start of the period, or {@code null}
     * @param to   end of the period, or {@code null}
     * @return {@code true} if the date is inside
     */
    private static boolean inPeriod(LocalDate date, LocalDate from, LocalDate to) {
        return date != null
                && (from == null || !date.isBefore(from))
                && (to == null || !date.isAfter(to));
    }

    /**
     * Rounds the totals and orders them: by month for monthly reports, by
     * amount (largest first) otherwise.
     *
     * @param totals  the raw totals
     * @param groupBy the grouping
     * @return the rounded totals, in display order
     */
    private static Map<String, BigDecimal> sort(Map<String, BigDecimal> totals, GroupBy groupBy) {
        Map<String, BigDecimal> sorted = new LinkedHashMap<>();
        totals.entrySet().stream()
                .sorted(groupBy.sortByKey()
                        ? Map.Entry.comparingByKey()
                        : Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> sorted.put(e.getKey(), e.getValue().setScale(2, RoundingMode.HALF_UP)));
        return sorted;
    }
}
