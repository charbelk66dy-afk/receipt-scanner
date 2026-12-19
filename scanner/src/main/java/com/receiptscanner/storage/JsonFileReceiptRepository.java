package com.receiptscanner.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.receiptscanner.exception.StorageException;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.util.Mappers;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps the receipts in a local JSON file (data/receipts.json).
 * <p>
 * The file is read once when the program starts and rewritten after every
 * change, so no receipt is lost if the program is closed. It also serves as
 * a fallback when the MongoDB server is not running.
 */
public class JsonFileReceiptRepository implements ReceiptRepository {

    private final Path file;
    private final ObjectMapper mapper = Mappers.json();
    /** Receipts by id; LinkedHashMap keeps the order in which they were added. */
    private final Map<String, Receipt> receipts = new LinkedHashMap<>();

    /**
     * Opens the repository, loading the file if it exists.
     *
     * @param file the JSON file holding the receipts
     * @throws StorageException if the file exists but cannot be read
     */
    public JsonFileReceiptRepository(Path file) throws StorageException {
        if (file == null) {
            throw new IllegalArgumentException("A file is required.");
        }
        this.file = file;
        if (Files.exists(file)) {
            try {
                List<Receipt> loaded = mapper.readValue(file.toFile(),
                        new TypeReference<List<Receipt>>() { });
                loaded.forEach(r -> receipts.put(r.getId(), r));
            } catch (IOException e) {
                throw new StorageException("Cannot read " + file + ": " + e.getMessage(), e);
            }
        }
    }

    @Override
    public void save(Receipt receipt) throws StorageException {
        if (receipt == null) {
            throw new IllegalArgumentException("Receipt cannot be null.");
        }
        receipts.put(receipt.getId(), receipt);
        flush();
    }

    @Override
    public List<Receipt> findAll() {
        List<Receipt> all = new ArrayList<>(receipts.values());
        all.sort(Comparator.comparing(Receipt::getPurchaseDate,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return all;
    }

    @Override
    public Optional<Receipt> findById(String id) {
        return Optional.ofNullable(receipts.get(id));
    }

    @Override
    public boolean delete(String id) throws StorageException {
        boolean removed = receipts.remove(id) != null;
        if (removed) {
            flush();
        }
        return removed;
    }

    @Override
    public int deleteOlderThan(LocalDate date) throws StorageException {
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be null.");
        }
        int before = receipts.size();
        receipts.values().removeIf(r -> r.getPurchaseDate() != null
                && r.getPurchaseDate().isBefore(date));
        int deleted = before - receipts.size();
        if (deleted > 0) {
            flush();
        }
        return deleted;
    }

    @Override
    public String getName() {
        return "Local file " + file;
    }

    /**
     * Writes all receipts to the file.
     *
     * @throws StorageException if the file cannot be written
     */
    private void flush() throws StorageException {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            mapper.writeValue(file.toFile(), new ArrayList<>(receipts.values()));
        } catch (IOException e) {
            throw new StorageException("Cannot write " + file + ": " + e.getMessage(), e);
        }
    }
}
