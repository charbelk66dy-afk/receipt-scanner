package com.receiptscanner.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A scanned receipt: store, date, currency, items, VAT and total.
 * <p>
 * The list of items is encapsulated: callers can read it but can only
 * change it through {@link #addItem(Item)}, {@link #removeItem(int)} and
 * {@link #replaceItem(int, Item)}, so the receipt always stays valid.
 * <p>
 * Fields that OCR could not read are left {@code null}; {@link #findProblems()}
 * lists them so the user can correct them before the receipt is saved.
 */
public class Receipt {

    /** Allowed difference between the computed and the printed total. */
    private static final BigDecimal TOLERANCE = new BigDecimal("0.05");

    private String id;
    private String storeName;
    private LocalDate purchaseDate;
    private Currency currency;
    private final List<Item> items = new ArrayList<>();
    private BigDecimal vat = BigDecimal.ZERO;
    private BigDecimal totalAmount;
    private String sourceImage;

    /** Empty constructor, required by the JSON/XML libraries. Generates an id. */
    public Receipt() {
        this.id = UUID.randomUUID().toString();
    }

    /**
     * Returns the unique identifier of the receipt.
     *
     * @return the id
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the identifier (used when loading a saved receipt).
     *
     * @param id a non-empty identifier
     */
    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Receipt id cannot be empty.");
        }
        this.id = id;
    }

    /**
     * Returns the store name.
     *
     * @return the store name, or {@code null} if not read
     */
    public String getStoreName() {
        return storeName;
    }

    /**
     * Sets the store name.
     *
     * @param storeName a non-empty store name
     * @throws IllegalArgumentException if the name is empty
     */
    public void setStoreName(String storeName) {
        if (storeName == null || storeName.isBlank()) {
            throw new IllegalArgumentException("Store name cannot be empty.");
        }
        this.storeName = storeName.trim();
    }

    /**
     * Returns the purchase date.
     *
     * @return the date, or {@code null} if not read
     */
    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    /**
     * Sets the purchase date.
     *
     * @param purchaseDate a date that is not in the future
     * @throws IllegalArgumentException if the date is in the future
     */
    public void setPurchaseDate(LocalDate purchaseDate) {
        if (purchaseDate != null && purchaseDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Purchase date cannot be in the future.");
        }
        this.purchaseDate = purchaseDate;
    }

    /**
     * Returns the currency of the receipt.
     *
     * @return the currency, or {@code null} if not detected
     */
    public Currency getCurrency() {
        return currency;
    }

    /**
     * Sets the currency of the receipt.
     *
     * @param currency the currency
     */
    public void setCurrency(Currency currency) {
        this.currency = currency;
    }

    /**
     * Returns a read-only view of the items.
     *
     * @return the items of the receipt
     */
    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    /**
     * Replaces all items (used when loading a saved receipt).
     *
     * @param newItems the new items
     */
    public void setItems(List<Item> newItems) {
        items.clear();
        if (newItems != null) {
            newItems.forEach(this::addItem);
        }
    }

    /**
     * Adds an item to the receipt.
     *
     * @param item the item to add
     * @throws IllegalArgumentException if the item is {@code null}
     */
    public void addItem(Item item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        items.add(item);
    }

    /**
     * Removes the item at the given position.
     *
     * @param index position starting at 0
     * @throws IndexOutOfBoundsException if the index is invalid
     */
    public void removeItem(int index) {
        items.remove(index);
    }

    /**
     * Replaces the item at the given position (used when the user corrects it).
     *
     * @param index position starting at 0
     * @param item  the corrected item
     */
    public void replaceItem(int index, Item item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        items.set(index, item);
    }

    /**
     * Returns the VAT amount.
     *
     * @return the VAT, zero if none
     */
    public BigDecimal getVat() {
        return vat;
    }

    /**
     * Sets the VAT amount.
     *
     * @param vat a VAT amount that is zero or positive
     * @throws IllegalArgumentException if the VAT is negative
     */
    public void setVat(BigDecimal vat) {
        if (vat != null && vat.signum() < 0) {
            throw new IllegalArgumentException("VAT cannot be negative.");
        }
        this.vat = (vat == null) ? BigDecimal.ZERO : vat;
    }

    /**
     * Returns the total printed on the receipt.
     *
     * @return the total, or {@code null} if not read
     */
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    /**
     * Sets the total amount.
     *
     * @param totalAmount a positive total
     * @throws IllegalArgumentException if the total is zero or negative
     */
    public void setTotalAmount(BigDecimal totalAmount) {
        if (totalAmount != null && totalAmount.signum() <= 0) {
            throw new IllegalArgumentException("Total must be positive.");
        }
        this.totalAmount = totalAmount;
    }

    /**
     * Returns the path of the image this receipt was scanned from.
     *
     * @return the image path
     */
    public String getSourceImage() {
        return sourceImage;
    }

    /**
     * Sets the path of the image this receipt was scanned from.
     *
     * @param sourceImage the image path
     */
    public void setSourceImage(String sourceImage) {
        this.sourceImage = sourceImage;
    }

    /**
     * Adds up the line totals of all items (without VAT).
     *
     * @return the subtotal
     */
    public BigDecimal computeSubtotal() {
        return items.stream()
                .map(Item::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Checks that the items plus the VAT add up to the printed total.
     *
     * @return {@code true} if the totals match within a small tolerance
     */
    public boolean totalsMatch() {
        if (totalAmount == null) {
            return false;
        }
        BigDecimal computed = computeSubtotal().add(vat);
        return computed.subtract(totalAmount).abs().compareTo(TOLERANCE) <= 0;
    }

    /**
     * Lists the fields that are missing or could not be read, so the user
     * can be asked to correct them.
     *
     * @return a list of problems; empty if the receipt is complete
     */
    public List<String> findProblems() {
        List<String> problems = new ArrayList<>();
        if (storeName == null) {
            problems.add("Store name not found");
        }
        if (purchaseDate == null) {
            problems.add("Date not found or not valid");
        }
        if (currency == null) {
            problems.add("Currency not detected");
        }
        if (items.isEmpty()) {
            problems.add("No items found");
        }
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).hasPrice()) {
                problems.add("Price of item " + (i + 1) + " (" + items.get(i).getName()
                        + ") not readable");
            }
            if (!items.get(i).hasReadableName()) {
                problems.add("Name of item " + (i + 1) + " not readable: rename it");
            }
        }
        if (totalAmount == null) {
            problems.add("Total not found");
        }
        return problems;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Receipt)) {
            return false;
        }
        return Objects.equals(id, ((Receipt) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %d items | total %s %s",
                storeName, purchaseDate, items.size(),
                totalAmount == null ? "?" : totalAmount.toPlainString(),
                currency == null ? "" : currency);
    }
}
