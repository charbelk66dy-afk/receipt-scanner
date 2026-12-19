package com.receiptscanner.api.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A scanned receipt, stored in the MongoDB collection "receipts".
 * <p>
 * Fields: id, storeName, purchaseDate, items, vat, totalAmount, currency and
 * category (the category on which most of the receipt was spent), plus the
 * image it was scanned from and when it was saved.
 */
@Document(collection = "receipts")
public class ReceiptDocument {

    @Id
    private String id;
    @Indexed
    private String storeName;
    @Indexed
    private LocalDate purchaseDate;
    private String currency;
    private List<ItemDocument> items = new ArrayList<>();
    private BigDecimal vat = BigDecimal.ZERO;
    private BigDecimal totalAmount;
    private String category;
    private String sourceImage;
    private LocalDateTime savedAt;

    /** Empty constructor, required by Spring Data and Jackson. */
    public ReceiptDocument() {
    }

    /**
     * Recomputes the main category of the receipt: the category of the
     * items on which the most money was spent.
     */
    public void updateMainCategory() {
        Map<String, BigDecimal> perCategory = new HashMap<>();
        for (ItemDocument item : items) {
            if (item.getCategory() != null) {
                perCategory.merge(item.getCategory(), item.lineTotal(), BigDecimal::add);
            }
        }
        category = perCategory.entrySet().stream()
                .max(Comparator.comparing(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    /**
     * Returns the id (the same id as in the console application).
     *
     * @return the id
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the id.
     *
     * @param id the id
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Returns the store name.
     *
     * @return the store name
     */
    public String getStoreName() {
        return storeName;
    }

    /**
     * Sets the store name.
     *
     * @param storeName the store name
     */
    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }

    /**
     * Returns the purchase date.
     *
     * @return the date
     */
    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    /**
     * Sets the purchase date.
     *
     * @param purchaseDate the date
     */
    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    /**
     * Returns the currency code, for example "LBP".
     *
     * @return the currency
     */
    public String getCurrency() {
        return currency;
    }

    /**
     * Sets the currency code.
     *
     * @param currency the currency
     */
    public void setCurrency(String currency) {
        this.currency = currency;
    }

    /**
     * Returns the items.
     *
     * @return the items
     */
    public List<ItemDocument> getItems() {
        return items;
    }

    /**
     * Sets the items.
     *
     * @param items the items
     */
    public void setItems(List<ItemDocument> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }

    /**
     * Returns the VAT.
     *
     * @return the VAT
     */
    public BigDecimal getVat() {
        return vat;
    }

    /**
     * Sets the VAT.
     *
     * @param vat the VAT
     */
    public void setVat(BigDecimal vat) {
        this.vat = vat == null ? BigDecimal.ZERO : vat;
    }

    /**
     * Returns the total amount.
     *
     * @return the total
     */
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    /**
     * Sets the total amount.
     *
     * @param totalAmount the total
     */
    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    /**
     * Returns the main category of the receipt.
     *
     * @return the category
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the main category (normally computed by {@link #updateMainCategory()}).
     *
     * @param category the category
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Returns the image the receipt was scanned from.
     *
     * @return the image path
     */
    public String getSourceImage() {
        return sourceImage;
    }

    /**
     * Sets the image the receipt was scanned from.
     *
     * @param sourceImage the image path
     */
    public void setSourceImage(String sourceImage) {
        this.sourceImage = sourceImage;
    }

    /**
     * Returns when the receipt was last saved.
     *
     * @return the date and time
     */
    public LocalDateTime getSavedAt() {
        return savedAt;
    }

    /**
     * Sets when the receipt was last saved.
     *
     * @param savedAt the date and time
     */
    public void setSavedAt(LocalDateTime savedAt) {
        this.savedAt = savedAt;
    }
}
