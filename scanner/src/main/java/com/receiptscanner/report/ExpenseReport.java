package com.receiptscanner.report;

import com.receiptscanner.model.Currency;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The result of a report: the total spent per group, in one currency, over
 * a period. It is immutable: once built, it cannot be changed.
 */
public final class ExpenseReport {

    private final GroupBy groupBy;
    private final Currency currency;
    private final LocalDate from;
    private final LocalDate to;
    private final Map<String, BigDecimal> totals;
    private final BigDecimal grandTotal;
    private final int receiptCount;
    private final List<String> notes;

    /**
     * Creates the report.
     *
     * @param groupBy      how the expenses are grouped
     * @param currency     the currency of every amount
     * @param from         first day of the period, or {@code null} for no limit
     * @param to           last day of the period, or {@code null} for no limit
     * @param totals       total per group, already sorted
     * @param grandTotal   the sum of all groups
     * @param receiptCount the number of receipts included
     * @param notes        remarks for the user (rates used, receipts skipped)
     */
    public ExpenseReport(GroupBy groupBy, Currency currency, LocalDate from, LocalDate to,
                         Map<String, BigDecimal> totals, BigDecimal grandTotal,
                         int receiptCount, List<String> notes) {
        this.groupBy = groupBy;
        this.currency = currency;
        this.from = from;
        this.to = to;
        this.totals = Collections.unmodifiableMap(new LinkedHashMap<>(totals));
        this.grandTotal = grandTotal;
        this.receiptCount = receiptCount;
        this.notes = Collections.unmodifiableList(new ArrayList<>(notes));
    }

    /**
     * Returns how the expenses are grouped.
     *
     * @return the grouping
     */
    public GroupBy getGroupBy() {
        return groupBy;
    }

    /**
     * Returns the currency of every amount in the report.
     *
     * @return the reference currency
     */
    public Currency getCurrency() {
        return currency;
    }

    /**
     * Returns the first day of the period.
     *
     * @return the start date, or {@code null} if there is no limit
     */
    public LocalDate getFrom() {
        return from;
    }

    /**
     * Returns the last day of the period.
     *
     * @return the end date, or {@code null} if there is no limit
     */
    public LocalDate getTo() {
        return to;
    }

    /**
     * Returns the total per group, in display order.
     *
     * @return group name mapped to its total (read-only)
     */
    public Map<String, BigDecimal> getTotals() {
        return totals;
    }

    /**
     * Returns the sum of all groups.
     *
     * @return the grand total
     */
    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    /**
     * Returns the number of receipts included in the report.
     *
     * @return the receipt count
     */
    public int getReceiptCount() {
        return receiptCount;
    }

    /**
     * Returns remarks for the user.
     *
     * @return the notes (read-only)
     */
    public List<String> getNotes() {
        return notes;
    }
}
