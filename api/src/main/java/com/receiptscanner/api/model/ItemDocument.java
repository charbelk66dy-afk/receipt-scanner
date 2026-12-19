package com.receiptscanner.api.model;

import java.math.BigDecimal;

/**
 * One item of a receipt, stored inside the receipt document in MongoDB
 * (an embedded document, not a separate collection).
 */
public class ItemDocument {

    private String name;
    private int quantity;
    private BigDecimal unitPrice;
    private String category;

    /** Empty constructor, required by Spring Data and Jackson. */
    public ItemDocument() {
    }

    /**
     * Returns the product name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the product name.
     *
     * @param name the name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the quantity.
     *
     * @return the quantity
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Sets the quantity.
     *
     * @param quantity the quantity
     */
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /**
     * Returns the price of one unit.
     *
     * @return the unit price
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Sets the price of one unit.
     *
     * @param unitPrice the unit price
     */
    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    /**
     * Returns the expense category.
     *
     * @return the category
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the expense category.
     *
     * @param category the category
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Computes quantity x unit price.
     *
     * @return the line total, zero if the price is unknown
     */
    public BigDecimal lineTotal() {
        return unitPrice == null ? BigDecimal.ZERO : unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
