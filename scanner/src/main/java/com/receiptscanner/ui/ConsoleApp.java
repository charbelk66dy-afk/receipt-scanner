package com.receiptscanner.ui;

import com.receiptscanner.category.CategorizationStrategy;
import com.receiptscanner.currency.CurrencyConverter;
import com.receiptscanner.currency.ExchangeRate;
import com.receiptscanner.currency.ExchangeRateApiProvider;
import com.receiptscanner.exception.ReceiptScannerException;
import com.receiptscanner.exception.RateUnavailableException;
import com.receiptscanner.export.ExpenseExporter;
import com.receiptscanner.model.Currency;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.ocr.OcrEngine;
import com.receiptscanner.parser.ReceiptParser;
import com.receiptscanner.report.ExpenseReport;
import com.receiptscanner.report.GroupBy;
import com.receiptscanner.report.ReportService;
import com.receiptscanner.storage.ReceiptRepository;
import com.receiptscanner.util.Mappers;
import com.receiptscanner.util.MoneyFormat;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The console menu of the application: the user protocol.
 * <p>
 * This class only works with interfaces (OcrEngine, ReceiptParser,
 * CategorizationStrategy, ExpenseExporter, ReceiptRepository,
 * ExchangeRateProvider through the converter); the concrete
 * classes are chosen in {@code Main} and passed in, so any of them can be
 * replaced without modifying the menu.
 */
public class ConsoleApp {

    private final OcrEngine ocr;
    private final ReceiptParser parser;
    private final CategorizationStrategy categorizer;
    private final ReceiptRepository repository;
    private final List<ExpenseExporter> exporters;
    private final CurrencyConverter converter;
    private final ReportService reports;
    private final ConsoleIO io;
    private final ReceiptReviewer reviewer;
    private final CategorizationStep categorization;
    private final ReportPrinter reportPrinter = new ReportPrinter();
    /** Currency in which reports and converted totals are shown; the user can change it. */
    private Currency referenceCurrency = Currency.USD;

    /**
     * Creates the application with all its components.
     *
     * @param ocr         reads text from receipt images
     * @param parser      turns the text into a receipt
     * @param categorizer assigns categories to items
     * @param repository  stores the receipts
     * @param exporters   the available export formats; at least one
     * @param converter   converts amounts into the reference currency (Option A)
     * @param io          reads the user's input
     */
    public ConsoleApp(OcrEngine ocr, ReceiptParser parser, CategorizationStrategy categorizer,
                      ReceiptRepository repository, List<ExpenseExporter> exporters,
                      CurrencyConverter converter, ConsoleIO io) {
        if (ocr == null || parser == null || categorizer == null || repository == null
                || exporters == null || exporters.isEmpty() || converter == null || io == null) {
            throw new IllegalArgumentException("All components of the application are required.");
        }
        this.ocr = ocr;
        this.parser = parser;
        this.categorizer = categorizer;
        this.repository = repository;
        this.exporters = new ArrayList<>(exporters);
        this.converter = converter;
        this.reports = new ReportService(converter);
        this.io = io;
        this.reviewer = new ReceiptReviewer(io);
        this.categorization = new CategorizationStep(categorizer, io);
    }

    /** Shows the main menu until the user chooses to exit. */
    public void run() {
        System.out.println("OCR engine : " + ocr.getName());
        System.out.println("Parsers    : " + parser.getName());
        System.out.println("Storage    : " + repository.getName());
        System.out.println("Rates      : " + converter.getSourceName());
        while (true) {
            System.out.println();
            System.out.println("=== Main menu === (reference currency: " + referenceCurrency + ")");
            System.out.println("1) Scan a receipt");
            System.out.println("2) Show / search saved receipts");
            System.out.println("3) Edit a saved receipt");
            System.out.println("4) Expense reports");
            System.out.println("5) Export expenses");
            System.out.println("6) Import expenses from a file");
            System.out.println("7) Show category rules");
            System.out.println("8) Change reference currency");
            System.out.println("9) Delete receipts older than a date");
            System.out.println("0) Exit");
            int choice = io.readInt("Choose an option", 0, 9, null);
            try {
                switch (choice) {
                    case 1 -> scanReceipt();
                    case 2 -> showReceipts();
                    case 3 -> editReceipt();
                    case 4 -> showReport();
                    case 5 -> exportExpenses();
                    case 6 -> importExpenses();
                    case 7 -> showRules();
                    case 8 -> changeReferenceCurrency();
                    case 9 -> deleteOldReceipts();
                    default -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                }
            } catch (ReceiptScannerException e) {
                // Any expected error (file, OCR, parsing, storage, export) lands here.
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Full scanning workflow: image, OCR, parsing, review, categorization, save.
     *
     * @throws ReceiptScannerException if a step fails
     */
    private void scanReceipt() throws ReceiptScannerException {
        String path = io.readLine("Receipt image path (or .txt): ").replace("\"", "");
        if (path.isEmpty()) {
            System.out.println("No file given.");
            return;
        }
        System.out.println("[" + ocr.getName() + "] Reading " + path + " ...");
        String text = ocr.extractText(new File(path));
        Receipt receipt = parser.parse(text);
        receipt.setSourceImage(path);

        if (!reviewer.review(receipt)) {
            System.out.println("Receipt discarded.");
            return;
        }
        categorization.categorizeAll(receipt);
        showConvertedTotal(receipt);
        repository.save(receipt);
        System.out.println("Receipt saved: " + receipt.getStoreName() + ", "
                + receipt.getPurchaseDate().format(ConsoleIO.DATE_FORMAT) + ", "
                + MoneyFormat.withCurrency(receipt.getTotalAmount(), receipt.getCurrency()));
    }

    /**
     * Shows the total of a receipt in the reference currency (Option A).
     * A missing rate is not an error: the receipt is still saved.
     *
     * @param receipt the receipt
     */
    private void showConvertedTotal(Receipt receipt) {
        System.out.println();
        System.out.println("Currency: " + receipt.getCurrency() + "   Reference currency: " + referenceCurrency);
        if (receipt.getCurrency() == referenceCurrency) {
            return;
        }
        try {
            ExchangeRate rate = converter.rateFor(receipt, referenceCurrency);
            BigDecimal converted = rate.apply(receipt.getTotalAmount());
            System.out.println("Total: " + MoneyFormat.withCurrency(receipt.getTotalAmount(), receipt.getCurrency())
                    + " = " + MoneyFormat.withCurrency(converted, referenceCurrency));
            printAttributionIfNeeded(rate);
        } catch (RateUnavailableException e) {
            System.out.println("The total could not be converted now: " + e.getMessage());
            System.out.println("The receipt is saved anyway; it will be converted in the reports.");
        }
    }

    /**
     * Lists the saved receipts, optionally filtered by store, category or
     * period, and lets the user open one to see its items.
     *
     * @throws ReceiptScannerException if the receipts cannot be loaded
     */
    private void showReceipts() throws ReceiptScannerException {
        String filter = io.choose("Which receipts?", List.of(
                "All receipts", "By store", "By category", "By period"));
        List<Receipt> all;
        switch (filter) {
            case "By store" -> all = repository.search(io.readText("Store name", null), null, null, null);
            case "By category" -> all = repository.search(null, io.readText("Category", null), null, null);
            case "By period" -> all = repository.search(null, null,
                    io.readOptionalDate("From"), io.readOptionalDate("To"));
            default -> all = repository.findAll();
        }
        if (all.isEmpty()) {
            System.out.println("No receipts found.");
            return;
        }
        // Convert first, so messages from the rate sources do not cut the table.
        List<String> converted = new ArrayList<>();
        for (Receipt r : all) {
            try {
                converted.add(MoneyFormat.format(converter.convertTotal(r, referenceCurrency),
                        referenceCurrency));
            } catch (RateUnavailableException e) {
                converted.add("?");
            }
        }
        System.out.println();
        System.out.printf(" #  %-10s  %-20s %5s  %18s  %14s%n", "DATE", "STORE", "ITEMS", "TOTAL",
                "IN " + referenceCurrency);
        System.out.println("------------------------------------------------------------------------------");
        for (int i = 0; i < all.size(); i++) {
            Receipt r = all.get(i);
            System.out.printf("%2d  %-10s  %-20s %5d  %18s  %14s%n", i + 1,
                    r.getPurchaseDate().format(ConsoleIO.DATE_FORMAT), shorten(r.getStoreName(), 20),
                    r.getItems().size(), MoneyFormat.withCurrency(r.getTotalAmount(), r.getCurrency()),
                    converted.get(i));
        }
        String line = io.readLine("Receipt number to see its items, or Enter to go back: ");
        if (line.isEmpty()) {
            return;
        }
        try {
            int n = Integer.parseInt(line);
            if (n < 1 || n > all.size()) {
                System.out.println("There is no receipt " + n + ".");
                return;
            }
            printDetails(all.get(n - 1));
        } catch (NumberFormatException e) {
            System.out.println("\"" + line + "\" is not a number.");
        }
    }

    /**
     * Lets the user correct a saved receipt (an OCR error noticed later, or
     * a category to change) and saves the new version, which is an update
     * (PUT) when the receipts are stored in MongoDB.
     *
     * @throws ReceiptScannerException if the receipt cannot be loaded or saved
     */
    private void editReceipt() throws ReceiptScannerException {
        List<Receipt> all = repository.findAll();
        if (all.isEmpty()) {
            System.out.println("No receipts saved yet. Choose 1 to scan one.");
            return;
        }
        for (int i = 0; i < all.size(); i++) {
            Receipt r = all.get(i);
            System.out.printf("%2d) %s  %-20s %s%n", i + 1, r.getPurchaseDate().format(ConsoleIO.DATE_FORMAT),
                    shorten(r.getStoreName(), 20), MoneyFormat.withCurrency(r.getTotalAmount(), r.getCurrency()));
        }
        int n = io.readInt("Receipt to edit", 1, all.size(), null);
        // Work on a copy: if the user cancels, the saved receipt stays untouched.
        Receipt copy = Mappers.json().convertValue(all.get(n - 1), Receipt.class);

        if (!reviewer.review(copy)) {
            System.out.println("No changes saved.");
            return;
        }
        changeCategories(copy);
        repository.save(copy);
        System.out.println("Receipt updated: " + copy.getStoreName() + ", "
                + MoneyFormat.withCurrency(copy.getTotalAmount(), copy.getCurrency()));
    }

    /**
     * Lets the user change the category of items of a receipt. Items without
     * a category (for example new items) are categorized first.
     *
     * @param receipt the receipt being edited
     */
    private void changeCategories(Receipt receipt) {
        if (receipt.getItems().stream().anyMatch(i -> i.getCategory() == null)) {
            categorization.categorizeAll(receipt);
        }
        while (true) {
            List<Item> items = receipt.getItems();
            System.out.println();
            for (int i = 0; i < items.size(); i++) {
                System.out.printf("  %d) %-20s [%s]%n", i + 1, shorten(items.get(i).getName(), 20),
                        items.get(i).getCategory());
            }
            String line = io.readLine("Item number to change its category, or Enter to finish: ");
            if (line.isEmpty()) {
                return;
            }
            try {
                int n = Integer.parseInt(line);
                if (n < 1 || n > items.size()) {
                    System.out.println("  There is no item " + n + ".");
                    continue;
                }
                List<String> options = new ArrayList<>(categorizer.getKnownCategories());
                items.get(n - 1).setCategory(io.choose("New category for " + items.get(n - 1).getName() + ":",
                        options));
            } catch (NumberFormatException e) {
                System.out.println("  \"" + line + "\" is not a number.");
            }
        }
    }

    /**
     * Prints the items of one receipt with their categories.
     *
     * @param r the receipt
     */
    private void printDetails(Receipt r) {
        System.out.println();
        System.out.println(r.getStoreName() + " - " + r.getPurchaseDate().format(ConsoleIO.DATE_FORMAT));
        for (Item it : r.getItems()) {
            System.out.printf("  %-20s %3d x %12s = %12s  [%s]%n", shorten(it.getName(), 20),
                    it.getQuantity(), MoneyFormat.format(it.getUnitPrice(), r.getCurrency()),
                    MoneyFormat.format(it.lineTotal(), r.getCurrency()),
                    it.getCategory() == null ? "-" : it.getCategory());
        }
        System.out.println("  VAT   " + MoneyFormat.withCurrency(r.getVat(), r.getCurrency()));
        System.out.println("  TOTAL " + MoneyFormat.withCurrency(r.getTotalAmount(), r.getCurrency()));
    }

    /**
     * Builds and prints a report chosen by the user: per category, store or
     * month, over a period, in the reference currency.
     *
     * @throws ReceiptScannerException if the receipts cannot be loaded
     */
    private void showReport() throws ReceiptScannerException {
        List<Receipt> all = repository.findAll();
        if (all.isEmpty()) {
            System.out.println("No receipts saved yet. Choose 1 to scan one.");
            return;
        }
        GroupBy groupBy = io.choose("Report type:", Arrays.asList(GroupBy.values()));
        LocalDate from = io.readOptionalDate("From");
        LocalDate to = io.readOptionalDate("To");
        if (from != null && to != null && to.isBefore(from)) {
            System.out.println("The end date is before the start date: dates swapped.");
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        System.out.println("Preparing the report in " + referenceCurrency + " ...");
        ExpenseReport report = reports.build(all, groupBy, from, to, referenceCurrency);
        reportPrinter.print(report);
        if (report.getNotes().stream().anyMatch(n -> n.contains("ExchangeRate-API"))) {
            System.out.println(ExchangeRateApiProvider.ATTRIBUTION);
        }
    }

    /** Lets the user choose the currency used for reports and conversions. */
    private void changeReferenceCurrency() {
        referenceCurrency = io.choose("Reference currency (now " + referenceCurrency + "):",
                Arrays.asList(Currency.values()));
        System.out.println("Reports will now be shown in " + referenceCurrency + ".");
    }

    /**
     * Prints the attribution required by ExchangeRate-API's terms when one of its rates is used.
     *
     * @param rate the rate that was used
     */
    private static void printAttributionIfNeeded(ExchangeRate rate) {
        if (rate.getProvider() != null && rate.getProvider().startsWith("ExchangeRate-API")) {
            System.out.println(ExchangeRateApiProvider.ATTRIBUTION);
        }
    }

    /**
     * Exports all saved receipts in the format chosen by the user.
     *
     * @throws ReceiptScannerException if the export fails
     */
    private void exportExpenses() throws ReceiptScannerException {
        List<Receipt> all = repository.findAll();
        if (all.isEmpty()) {
            System.out.println("Nothing to export yet.");
            return;
        }
        ExpenseExporter exporter = io.choose("Export format:", exportersAsText())
                .exporter();
        String name = io.readText("File name", "exports/expenses");
        Path written = exporter.export(all, Path.of(name));
        System.out.println(all.size() + " receipts exported to " + written.toAbsolutePath());
    }

    /**
     * Reads receipts from a JSON, CSV or XML file and adds them to the storage.
     * A receipt with the same id as a saved one replaces it.
     *
     * @throws ReceiptScannerException if the file cannot be read or saved
     */
    private void importExpenses() throws ReceiptScannerException {
        String name = io.readText("File to import (.json, .csv or .xml)", null).replace("\"", "");
        ExpenseExporter format = exporters.stream()
                .filter(e -> name.toLowerCase().endsWith("." + e.getFileExtension()))
                .findFirst().orElse(null);
        if (format == null) {
            System.out.println("Unknown file type. Use a .json, .csv or .xml file.");
            return;
        }
        List<Receipt> imported = format.importFrom(Path.of(name));
        if (imported.isEmpty()) {
            System.out.println("No receipts were found in " + name + ".");
            return;
        }
        for (Receipt r : imported) {
            repository.save(r);
        }
        System.out.println(imported.size() + " receipts imported from " + format.getFormatName() + ".");
    }

    /** Prints the categorization rules currently in use. */
    private void showRules() {
        System.out.println();
        System.out.println("Category rules (store rules are checked first):");
        categorizer.describeRules().forEach(line -> System.out.println("  " + line));
    }

    /**
     * Deletes the receipts purchased before a date chosen by the user.
     *
     * @throws ReceiptScannerException if they cannot be deleted
     */
    private void deleteOldReceipts() throws ReceiptScannerException {
        LocalDate date = io.readDate("Delete receipts older than", null);
        if (io.confirm("Delete every receipt before " + date.format(ConsoleIO.DATE_FORMAT) + "?")) {
            int deleted = repository.deleteOlderThan(date);
            System.out.println(deleted + (deleted == 1 ? " receipt" : " receipts") + " deleted.");
        }
    }

    /**
     * Wraps the exporters so the menu shows readable names.
     *
     * @return one choice per exporter
     */
    private List<ExporterChoice> exportersAsText() {
        List<ExporterChoice> list = new ArrayList<>();
        exporters.forEach(e -> list.add(new ExporterChoice(e)));
        return list;
    }

    /**
     * Cuts a text that is too long for a table column.
     *
     * @param text the text
     * @param max  the maximum length
     * @return the text, shortened with "..." if needed
     */
    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    /**
     * An exporter shown in a menu by its format name, for example
     * "JSON (.json)".
     *
     * @param exporter the exporter
     */
    private record ExporterChoice(ExpenseExporter exporter) {
        @Override
        public String toString() {
            return exporter.getFormatName() + " (." + exporter.getFileExtension() + ")";
        }
    }
}
