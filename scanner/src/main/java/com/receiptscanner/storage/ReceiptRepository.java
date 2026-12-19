package com.receiptscanner.storage;

import com.receiptscanner.exception.StorageException;
import com.receiptscanner.model.Receipt;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Stores the scanned receipts.
 * <p>
 * The program only uses this interface, so the receipts can be kept in a
 * local JSON file or in MongoDB (through the Spring Boot server) without
 * changing the rest of the code.
 */
public interface ReceiptRepository {

    /**
     * Saves a receipt: adds it if its id is new, replaces it otherwise.
     *
     * @param receipt the receipt to save
     * @throws StorageException if it cannot be saved
     */
    void save(Receipt receipt) throws StorageException;

    /**
     * Returns every saved receipt, oldest purchase first.
     *
     * @return the receipts
     * @throws StorageException if they cannot be loaded
     */
    List<Receipt> findAll() throws StorageException;

    /**
     * Finds a receipt by its id.
     *
     * @param id the receipt id
     * @return the receipt, or empty if there is none with this id
     * @throws StorageException if the receipts cannot be loaded
     */
    Optional<Receipt> findById(String id) throws StorageException;

    /**
     * Finds the receipts matching the given filters; a {@code null} filter is ignored.
     * <p>
     * This default version filters {@link #findAll()} in memory; a database
     * implementation can override it to let the database do the search.
     *
     * @param store    store name, case ignored
     * @param category category of at least one item, case ignored
     * @param from     first day of the period
     * @param to       last day of the period
     * @return the matching receipts
     * @throws StorageException if the receipts cannot be loaded
     */
    default List<Receipt> search(String store, String category, LocalDate from, LocalDate to)
            throws StorageException {
        return findAll().stream()
                .filter(r -> store == null || store.isBlank() || store.trim().equalsIgnoreCase(r.getStoreName()))
                .filter(r -> category == null || category.isBlank() || r.getItems().stream()
                        .anyMatch(i -> category.trim().equalsIgnoreCase(i.getCategory())))
                .filter(r -> from == null || (r.getPurchaseDate() != null && !r.getPurchaseDate().isBefore(from)))
                .filter(r -> to == null || (r.getPurchaseDate() != null && !r.getPurchaseDate().isAfter(to)))
                .toList();
    }

    /**
     * Deletes a receipt.
     *
     * @param id the receipt id
     * @return {@code true} if a receipt was deleted
     * @throws StorageException if it cannot be deleted
     */
    boolean delete(String id) throws StorageException;

    /**
     * Deletes every receipt purchased before the given date.
     *
     * @param date receipts strictly older than this date are deleted
     * @return the number of receipts deleted
     * @throws StorageException if they cannot be deleted
     */
    int deleteOlderThan(LocalDate date) throws StorageException;

    /**
     * Returns a short description shown to the user, for example
     * "Local file data/receipts.json".
     *
     * @return the name of this storage
     */
    String getName();
}
