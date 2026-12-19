package com.receiptscanner.remote;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.receiptscanner.exception.StorageException;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.storage.ReceiptRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Stores the receipts in MongoDB through the Spring Boot Receipt API.
 * <p>
 * Each method is one HTTP call to the /receipts endpoints: POST to create,
 * GET to read or search, PUT to update, DELETE to delete. The search by
 * store, category or period is done by MongoDB on the server.
 */
public class ApiReceiptRepository implements ReceiptRepository {

    private static final TypeReference<Receipt> ONE = new TypeReference<>() { };
    private static final TypeReference<List<Receipt>> MANY = new TypeReference<>() { };

    private final ApiClient api;

    /**
     * Creates the repository.
     *
     * @param api the client of the Receipt API
     */
    public ApiReceiptRepository(ApiClient api) {
        if (api == null) {
            throw new IllegalArgumentException("An API client is required.");
        }
        this.api = api;
    }

    @Override
    public void save(Receipt receipt) throws StorageException {
        if (receipt == null) {
            throw new IllegalArgumentException("Receipt cannot be null.");
        }
        if (findById(receipt.getId()).isPresent()) {
            api.put("/receipts/" + ApiClient.encode(receipt.getId()), receipt, ONE);   // Update
        } else {
            api.post("/receipts", receipt, ONE);                                     // Create
        }
    }

    @Override
    public List<Receipt> findAll() throws StorageException {
        List<Receipt> all = api.get("/receipts", MANY);
        return all == null ? List.of() : all;
    }

    @Override
    public Optional<Receipt> findById(String id) throws StorageException {
        return Optional.ofNullable(api.get("/receipts/" + ApiClient.encode(id), ONE));
    }

    @Override
    public List<Receipt> search(String store, String category, LocalDate from, LocalDate to)
            throws StorageException {
        List<String> params = new ArrayList<>();
        if (store != null && !store.isBlank()) {
            params.add("store=" + ApiClient.encode(store));
        }
        if (category != null && !category.isBlank()) {
            params.add("category=" + ApiClient.encode(category));
        }
        if (from != null) {
            params.add("from=" + from);
        }
        if (to != null) {
            params.add("to=" + to);
        }
        String query = params.isEmpty() ? "" : "?" + String.join("&", params);
        List<Receipt> found = api.get("/receipts" + query, MANY);
        return found == null ? List.of() : found;
    }

    @Override
    public boolean delete(String id) throws StorageException {
        if (findById(id).isEmpty()) {
            return false;
        }
        api.delete("/receipts/" + ApiClient.encode(id));
        return true;
    }

    @Override
    public int deleteOlderThan(LocalDate date) throws StorageException {
        JsonNode answer = api.delete("/receipts?before=" + date);
        return answer == null ? 0 : answer.path("deleted").asInt();
    }

    @Override
    public String getName() {
        return "MongoDB through the Spring Boot API (" + api.getBaseUrl() + "/receipts)";
    }
}
