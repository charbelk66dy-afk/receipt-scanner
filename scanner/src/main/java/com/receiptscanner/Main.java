package com.receiptscanner;

import com.receiptscanner.category.CategorizationStrategy;
import com.receiptscanner.category.RuleBasedCategorizer;
import com.receiptscanner.currency.CachedRateProvider;
import com.receiptscanner.currency.CurrencyConverter;
import com.receiptscanner.currency.CurrencyDetector;
import com.receiptscanner.currency.ExchangeRateApiProvider;
import com.receiptscanner.currency.ExchangeRateProvider;
import com.receiptscanner.currency.FallbackRateProvider;
import com.receiptscanner.currency.FrankfurterRateProvider;
import com.receiptscanner.currency.JsonFileRateCache;
import com.receiptscanner.currency.RateCache;
import com.receiptscanner.exception.StorageException;
import com.receiptscanner.export.CsvExporter;
import com.receiptscanner.export.ExpenseExporter;
import com.receiptscanner.export.JsonExporter;
import com.receiptscanner.export.XmlExporter;
import com.receiptscanner.ocr.CompositeOcrEngine;
import com.receiptscanner.ocr.OcrEngine;
import com.receiptscanner.ocr.TesseractOcrEngine;
import com.receiptscanner.ocr.TextFileOcrEngine;
import com.receiptscanner.parser.CompositeReceiptParser;
import com.receiptscanner.parser.GenericReceiptParser;
import com.receiptscanner.parser.ReceiptParser;
import com.receiptscanner.parser.TableReceiptParser;
import com.receiptscanner.remote.ApiClient;
import com.receiptscanner.remote.ApiRateCache;
import com.receiptscanner.remote.ApiReceiptRepository;
import com.receiptscanner.storage.JsonFileReceiptRepository;
import com.receiptscanner.storage.ReceiptRepository;
import com.receiptscanner.ui.ConsoleApp;
import com.receiptscanner.ui.ConsoleIO;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Entry point of the Receipt Scanner application.
 * <p>
 * This is the only place where concrete classes are chosen: every component
 * is created here and handed to {@link ConsoleApp}, which only knows the
 * interfaces. Replacing an implementation (another OCR engine, another
 * storage) means changing one line here.
 */
public class Main {

    /** Folder holding the application data (rules, and receipts/rates when offline). */
    private static final Path DATA_DIR = Path.of("data");

    /** Address of the Spring Boot Receipt API (extra part). */
    private static final String API_URL = "http://localhost:8080";

    /**
     * Builds the application and starts the menu.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        System.out.println("Receipt Scanner v1.0 (OOP1 project)");

        OcrEngine ocr = createOcrEngine();
        ReceiptParser parser = new CompositeReceiptParser(
                List.of(new TableReceiptParser(new CurrencyDetector()),
                        new GenericReceiptParser(new CurrencyDetector())));
        List<ExpenseExporter> exporters =
                List.of(new JsonExporter(), new CsvExporter(), new XmlExporter());

        // Extra part: use MongoDB through the Spring Boot API when it is running,
        // otherwise fall back to local JSON files so the program always works.
        ApiClient api = new ApiClient(API_URL);
        boolean online = api.isAvailable();
        if (online) {
            System.out.println("Connected to the Receipt API at " + API_URL + " (MongoDB).");
        } else {
            System.out.println("Receipt API not running at " + API_URL
                    + ": using local files in the data folder.");
        }

        // Option A: two interchangeable online sources, tried in order, behind a cache.
        ExchangeRateProvider onlineRates = new FallbackRateProvider(
                List.of(new FrankfurterRateProvider(), new ExchangeRateApiProvider()),
                System.out::println);
        RateCache rateCache = online
                ? new ApiRateCache(api)
                : new JsonFileRateCache(DATA_DIR.resolve("rates.json"));
        ExchangeRateProvider rates = new CachedRateProvider(rateCache, onlineRates, System.out::println);
        CurrencyConverter converter = new CurrencyConverter(rates);

        CategorizationStrategy categorizer;
        ReceiptRepository repository;
        try {
            categorizer = new RuleBasedCategorizer(DATA_DIR.resolve("rules.json"));
            repository = online
                    ? new ApiReceiptRepository(api)
                    : new JsonFileReceiptRepository(DATA_DIR.resolve("receipts.json"));
        } catch (IOException | StorageException e) {
            System.out.println("Cannot start: " + e.getMessage());
            System.out.println("Fix or delete the file in the data folder, then restart.");
            return;
        }

        try (Scanner in = new Scanner(System.in)) {
            ConsoleIO io = new ConsoleIO(in);
            new ConsoleApp(ocr, parser, categorizer, repository, exporters, converter, io).run();
        } catch (IllegalStateException e) {
            // The input was closed (for example the Output window was stopped).
            System.out.println("\nInput closed, exiting.");
        }
    }

    /**
     * Builds the OCR engine: Tesseract for images and a text reader for .txt.
     * If the Tesseract language file is missing, only .txt files are accepted.
     *
     * @return the OCR engine to use
     */
    private static OcrEngine createOcrEngine() {
        List<OcrEngine> engines = new ArrayList<>();
        try {
            engines.add(new TesseractOcrEngine());
        } catch (IllegalStateException | UnsatisfiedLinkError e) {
            System.out.println("Warning: image OCR is unavailable (" + e.getMessage()
                    + "). Only .txt receipts can be read.");
        }
        engines.add(new TextFileOcrEngine());
        return new CompositeOcrEngine(engines);
    }
}
