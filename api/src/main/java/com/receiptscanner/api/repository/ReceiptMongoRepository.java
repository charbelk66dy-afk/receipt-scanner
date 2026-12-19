package com.receiptscanner.api.repository;

import com.receiptscanner.api.model.ReceiptDocument;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

/**
 * Database access for the receipts.
 * <p>
 * Spring Data writes the implementation automatically: the basic CRUD
 * methods (save, findById, findAll, deleteById...) come from
 * {@link MongoRepository}, and the queries below are generated from the
 * method names.
 */
public interface ReceiptMongoRepository extends MongoRepository<ReceiptDocument, String> {

    /**
     * Finds the receipts of a store, ignoring case.
     *
     * @param storeName the store name
     * @return the receipts, oldest first
     */
    List<ReceiptDocument> findByStoreNameIgnoreCaseOrderByPurchaseDateAsc(String storeName);

    /**
     * Finds the receipts containing at least one item of a category.
     *
     * @param category the category, for example "Groceries"
     * @return the receipts, oldest first
     */
    @Query(value = "{ 'items.category': { $regex: ?0, $options: 'i' } }",
           sort = "{ 'purchaseDate': 1 }")
    List<ReceiptDocument> findByItemCategory(String category);

    /**
     * Finds the receipts of a period, both dates included.
     *
     * @param from first day
     * @param to   last day
     * @return the receipts, oldest first
     */
    @Query(value = "{ 'purchaseDate': { $gte: ?0, $lte: ?1 } }", sort = "{ 'purchaseDate': 1 }")
    List<ReceiptDocument> findInPeriod(LocalDate from, LocalDate to);

    /**
     * Deletes the receipts purchased before a date.
     *
     * @param date receipts strictly older than this date are deleted
     * @return the number of receipts deleted
     */
    long deleteByPurchaseDateBefore(LocalDate date);
}
