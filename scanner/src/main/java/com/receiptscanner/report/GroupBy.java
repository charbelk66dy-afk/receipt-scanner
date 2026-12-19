package com.receiptscanner.report;

import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * How expenses are grouped in a report.
 * <p>
 * Each constant gives its own implementation of {@link #keyOf(Receipt, Item)}:
 * the report calls the same method whatever the grouping, which is
 * polymorphism inside an enum.
 */
public enum GroupBy {

    /** One line per category (Groceries, Health...). */
    CATEGORY("category") {
        @Override
        public String keyOf(Receipt receipt, Item item) {
            return item.getCategory() == null ? "Uncategorized" : item.getCategory();
        }
    },

    /** One line per store. */
    STORE("store") {
        @Override
        public String keyOf(Receipt receipt, Item item) {
            return receipt.getStoreName();
        }
    },

    /** One line per month, for example "2026-11 (Nov)". */
    MONTH("month") {
        @Override
        public String keyOf(Receipt receipt, Item item) {
            return receipt.getPurchaseDate().format(MONTH_FORMAT);
        }

        @Override
        public boolean sortByKey() {
            return true;
        }
    };

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM (MMM)", Locale.ENGLISH);

    private final String label;

    GroupBy(String label) {
        this.label = label;
    }

    /**
     * Returns the group an item belongs to.
     *
     * @param receipt the receipt containing the item
     * @param item    the item
     * @return the name of the group
     */
    public abstract String keyOf(Receipt receipt, Item item);

    /**
     * Tells whether the lines are sorted by name (months in calendar order)
     * rather than by amount (biggest expenses first).
     *
     * @return {@code true} to sort by key
     */
    public boolean sortByKey() {
        return false;
    }

    @Override
    public String toString() {
        return "Per " + label;
    }
}
