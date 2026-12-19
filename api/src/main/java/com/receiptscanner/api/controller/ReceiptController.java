package com.receiptscanner.api.controller;

import com.receiptscanner.api.model.ReceiptDocument;
import com.receiptscanner.api.repository.ReceiptMongoRepository;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST endpoints for the receipts (CRUD):
 * <ul>
 * <li>POST /receipts: create a receipt</li>
 * <li>GET /receipts: list the receipts, optionally filtered by
 * ?store=, ?category=, ?from= and ?to= (dates as yyyy-MM-dd)</li>
 * <li>GET /receipts/{id}: one receipt</li>
 * <li>PUT /receipts/{id}: update a receipt (OCR correction, new category)</li>
 * <li>DELETE /receipts/{id}: delete one receipt</li>
 * <li>DELETE /receipts?before={date}: delete the receipts older than a date</li>
 * </ul>
 */
@RestController
@RequestMapping("/receipts")
public class ReceiptController {

    private static final LocalDate FIRST_DAY = LocalDate.of(1900, 1, 1);
    private static final LocalDate LAST_DAY = LocalDate.of(9999, 12, 31);

    private final ReceiptMongoRepository repository;

    /**
     * Creates the controller; Spring injects the repository.
     *
     * @param repository database access for receipts
     */
    public ReceiptController(ReceiptMongoRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a receipt.
     *
     * @param receipt the receipt sent as JSON; an id is generated if missing
     * @return 201 Created with the saved receipt
     */
    @PostMapping
    public ResponseEntity<ReceiptDocument> create(@RequestBody ReceiptDocument receipt) {
        validate(receipt);
        if (receipt.getId() == null || receipt.getId().isBlank()) {
            receipt.setId(UUID.randomUUID().toString());
        } else if (repository.existsById(receipt.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A receipt with id " + receipt.getId() + " already exists: use PUT to update it.");
        }
        ReceiptDocument saved = save(receipt);
        return ResponseEntity.created(URI.create("/receipts/" + saved.getId())).body(saved);
    }

    /**
     * Lists the receipts, optionally filtered by store, category and/or period.
     *
     * @param store    store name, case ignored (optional)
     * @param category category of at least one item, case ignored (optional)
     * @param from     first day of the period (optional)
     * @param to       last day of the period (optional)
     * @return the matching receipts, oldest first
     */
    @GetMapping
    public List<ReceiptDocument> list(
            @RequestParam(required = false) String store,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate start = from == null ? FIRST_DAY : from;
        LocalDate end = to == null ? LAST_DAY : to;

        // One query in MongoDB for the most selective filter, then the others in memory.
        Stream<ReceiptDocument> result;
        if (store != null && !store.isBlank()) {
            result = repository.findByStoreNameIgnoreCaseOrderByPurchaseDateAsc(store.trim()).stream();
        } else if (category != null && !category.isBlank()) {
            result = repository.findByItemCategory("^" + Pattern.quote(category.trim()) + "$").stream();
        } else {
            result = repository.findInPeriod(start, end).stream();
        }
        return result
                .filter(r -> category == null || category.isBlank() || r.getItems().stream()
                        .anyMatch(i -> category.trim().equalsIgnoreCase(i.getCategory())))
                .filter(r -> r.getPurchaseDate() != null
                        && !r.getPurchaseDate().isBefore(start) && !r.getPurchaseDate().isAfter(end))
                .toList();
    }

    /**
     * Returns one receipt.
     *
     * @param id the receipt id
     * @return the receipt
     * @throws ResponseStatusException 404 if there is no receipt with this id
     */
    @GetMapping("/{id}")
    public ReceiptDocument get(@PathVariable String id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    /**
     * Updates a receipt, for example after the user corrected an OCR error
     * or changed a category.
     *
     * @param id      the receipt id
     * @param receipt the new content
     * @return the updated receipt
     * @throws ResponseStatusException 404 if there is no receipt with this id
     */
    @PutMapping("/{id}")
    public ReceiptDocument update(@PathVariable String id, @RequestBody ReceiptDocument receipt) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        validate(receipt);
        receipt.setId(id);   // the id in the URL always wins
        return save(receipt);
    }

    /**
     * Deletes one receipt.
     *
     * @param id the receipt id
     * @return 204 No Content
     * @throws ResponseStatusException 404 if there is no receipt with this id
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Deletes every receipt purchased before a date chosen by the user.
     *
     * @param before receipts strictly older than this date are deleted
     * @return the number of receipts deleted, for example {"deleted": 3}
     */
    @DeleteMapping(params = "before")
    public Map<String, Long> deleteOlderThan(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate before) {
        return Map.of("deleted", repository.deleteByPurchaseDateBefore(before));
    }

    /**
     * Saves a receipt after recomputing its main category and its save time.
     *
     * @param receipt the receipt
     * @return the saved receipt
     */
    private ReceiptDocument save(ReceiptDocument receipt) {
        receipt.updateMainCategory();
        receipt.setSavedAt(LocalDateTime.now());
        return repository.save(receipt);
    }

    /**
     * Rejects a receipt with missing or invalid values (HTTP 400).
     *
     * @param r the receipt to check
     */
    private static void validate(ReceiptDocument r) {
        if (r == null) {
            throw badRequest("The request body is empty.");
        }
        if (r.getStoreName() == null || r.getStoreName().isBlank()) {
            throw badRequest("storeName is required.");
        }
        if (r.getPurchaseDate() == null || r.getPurchaseDate().isAfter(LocalDate.now())) {
            throw badRequest("purchaseDate is required and cannot be in the future.");
        }
        if (r.getCurrency() == null || !r.getCurrency().matches("[A-Z]{3}")) {
            throw badRequest("currency must be a 3-letter code such as USD, EUR or LBP.");
        }
        if (r.getTotalAmount() == null || r.getTotalAmount().signum() <= 0) {
            throw badRequest("totalAmount must be greater than 0.");
        }
        if (r.getItems().isEmpty()) {
            throw badRequest("A receipt needs at least one item.");
        }
        r.getItems().forEach(i -> {
            if (i.getName() == null || i.getName().isBlank() || i.getQuantity() < 1
                    || i.getUnitPrice() == null || i.getUnitPrice().signum() <= 0) {
                throw badRequest("Every item needs a name, a quantity >= 1 and a positive unitPrice.");
            }
        });
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException notFound(String id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No receipt with id " + id);
    }
}
