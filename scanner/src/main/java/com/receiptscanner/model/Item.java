package com.receiptscanner.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * One line of a receipt: a product with its quantity, unit price and category.
 * <p>
 * Money is stored as {@link BigDecimal} rather than {@code double}, because
 * floating-point numbers cannot represent amounts such as 0.10 exactly and
 * would produce rounding errors when totals are added up.
 * <p>
 * A {@code null} unit price means OCR could not read the price; the user is
 * then asked to correct it during the review step.
 */
public class Item {

    /**
     * Name given by a parser to an item whose name the OCR could not read
     * (for example a name printed in Arabic). The user must rename it.
     */
    public static final String UNREADABLE_NAME = "UNREADABLE ITEM";

    private String name;
    private int quantity;
    private BigDecimal unitPrice;
    private String category;

    /** Empty constructor, required by the JSON/XML libraries. */
    public Item() {
        this.quantity = 1;
    }

    /**
     * Creates an item.
     *
     * @param name      the product name as printed on the receipt
     * @param quantity  the number of units (must be at least 1)
     * @param unitPrice the price of one unit, or {@code null} if unreadable
     */
    public Item(String name, int quantity, BigDecimal unitPrice) {
        setName(name);
        setQuantity(quantity);
        setUnitPrice(unitPrice);
    }

    /**
     * Returns the product name.
     *
     * @return the product name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the product name.
     *
     * @param name a non-empty product name
     * @throws IllegalArgumentException if the name is empty
     */
    public final void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Item name cannot be empty.");
        }
        this.name = name.trim();
    }

    /**
     * Returns the quantity bought.
     *
     * @return the quantity
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Sets the quantity bought.
     *
     * @param quantity a quantity of at least 1
     * @throws IllegalArgumentException if the quantity is less than 1
     */
    public final void setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        this.quantity = quantity;
    }

    /**
     * Returns the price of one unit.
     *
     * @return the unit price, or {@code null} if it could not be read
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Sets the price of one unit.
     *
     * @param unitPrice a positive price, or {@code null} if unknown
     * @throws IllegalArgumentException if the price is zero or negative
     */
    public final void setUnitPrice(BigDecimal unitPrice) {
        if (unitPrice != null && unitPrice.signum() <= 0) {
            throw new IllegalArgumentException("Unit price must be positive.");
        }
        this.unitPrice = unitPrice;
    }

    /**
     * Returns the expense category, for example "Groceries".
     *
     * @return the category, or {@code null} if not categorized yet
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the expense category.
     *
     * @param category the category name
     */
    public void setCategory(String category) {
        this.category = (category == null || category.isBlank()) ? null : category.trim();
    }

    /**
     * Tells whether the price was read correctly.
     *
     * @return {@code true} if the unit price is known
     */
    public boolean hasPrice() {
        return unitPrice != null;
    }

    /**
     * Tells whether the name was read correctly.
     *
     * @return {@code false} if the parser could not read the name
     */
    public boolean hasReadableName() {
        return !UNREADABLE_NAME.equalsIgnoreCase(name);
    }

    /**
     * Computes quantity x unit price.
     * <p>
     * Named without the "get" prefix on purpose, so that it is not saved as a
     * separate field when the item is exported.
     *
     * @return the line total, or zero if the price is unknown
     */
    public BigDecimal lineTotal() {
        if (unitPrice == null) {
            return BigDecimal.ZERO;
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Item)) {
            return false;
        }
        Item other = (Item) o;
        return quantity == other.quantity
                && Objects.equals(name, other.name)
                && Objects.equals(unitPrice, other.unitPrice);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, quantity, unitPrice);
    }

    @Override
    public String toString() {
        String price = (unitPrice == null) ? "???" : unitPrice.toPlainString();
        return String.format("%-20s %3d x %s%s", name, quantity, price,
                category == null ? "" : "  [" + category + "]");
    }
}
