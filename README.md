# Receipt Scanner

A Java console app that reads receipt photos with OCR and turns them into categorized, multi-currency expense records. It comes with an optional **Spring Boot + MongoDB REST API** for storage.

Built for the Object-Oriented Programming 1 course (Computer and Communications Engineering). The project is about **5,700 lines of Java across 64 classes**, and it is organized around interfaces and design patterns rather than one large class.

<p align="center">
  <img src="docs/cedar-market.png" width="32%" alt="Cedar Market receipt">
  <img src="docs/city-pharmacy.png" width="32%" alt="City Pharmacy receipt">
  <img src="docs/petit-cafe.png" width="32%" alt="Le Petit Cafe receipt">
</p>

<img src="docs/pipeline.svg" width="100%" alt="Pipeline: receipt photo, OCR, parser, review, categorize, convert currency, save, report and export">

## What it does

1. **Reads the receipt** from a photo with Tesseract OCR, or from a `.txt` file for testing.
2. **Parses** the store, date, items, quantities, unit prices, VAT and total. It fixes common OCR mistakes, like `O` read instead of `0` or `l` instead of `1`.
3. **Lets you review** the result and correct any line before saving.
4. **Categorizes** every item (Groceries, Health, Education, Transport, Restaurants...) with editable store and keyword rules in [`rules.json`](scanner/data/rules.json).
5. **Converts currencies** (LBP, USD, EUR) using live exchange rates. Rates come from two online providers tried in order, then a local cache, so it still works offline.
6. **Saves** receipts to MongoDB through the REST API when it is running, or to local JSON files when it isn't.
7. **Reports and exports:** totals by category, store or month, and export or import as **CSV, JSON or XML**. Old receipts can also be deleted by date.

Money is stored as `BigDecimal` everywhere, and as `Decimal128` in MongoDB, never as `double`, so amounts are never rounded wrongly.

## OOP design

| Concept | Where it's used |
|---|---|
| Interfaces and abstract classes | `OcrEngine`, `ReceiptParser`, `ExpenseExporter`, `ExchangeRateProvider`, `ReceiptRepository`, `RateCache` |
| Strategy | `CategorizationStrategy` → `RuleBasedCategorizer` |
| Composite | `CompositeOcrEngine` and `CompositeReceiptParser` try several implementations in turn |
| Chain of fallbacks | `FallbackRateProvider` (Frankfurter, then ExchangeRate-API) behind `CachedRateProvider` |
| Repository | the same `ReceiptRepository` interface backed by JSON files or by the REST API |
| Template method | `AbstractReceiptParser`, `AbstractExpenseExporter`, `AbstractHttpRateProvider` |
| Custom exceptions | one `ReceiptScannerException` hierarchy for OCR, parsing, storage, rates and export errors |
| Enums with behaviour | `GroupBy` (category, store, month) |

## Project structure

```
receipt-scanner/
├── scanner/                 Console app (Maven)
│   ├── src/main/java/com/receiptscanner/
│   │   ├── ocr/             Tesseract and text-file OCR engines
│   │   ├── parser/          Table and generic receipt parsers
│   │   ├── category/        Rule-based categorization
│   │   ├── currency/        Rate providers, cache, converter
│   │   ├── storage/         JSON file repository
│   │   ├── remote/          Client for the REST API
│   │   ├── report/          Grouped expense reports
│   │   ├── export/          CSV, JSON and XML exporters
│   │   ├── model/           Receipt, Item, Currency
│   │   └── ui/              Console menus and review screens
│   ├── samples/             Sample receipts (images and text)
│   ├── data/                Category rules and local storage
│   └── exports/             Example exported expenses
└── api/                     Spring Boot REST API with MongoDB
    ├── src/main/java/com/receiptscanner/api/
    └── postman/             Postman collection for every endpoint
```

## REST API

| Method | Endpoint | What it does |
|---|---|---|
| `POST` | `/receipts` | Save a receipt |
| `GET` | `/receipts?store=&category=&from=&to=` | Search receipts |
| `GET` | `/receipts/{id}` | Get one receipt |
| `PUT` | `/receipts/{id}` | Update a receipt |
| `DELETE` | `/receipts/{id}` | Delete a receipt |
| `DELETE` | `/receipts?before=YYYY-MM-DD` | Delete receipts older than a date |
| `POST` / `GET` / `PUT` / `DELETE` | `/rates`, `/rates/{id}` | Same operations for cached exchange rates |

All endpoints are in [`api/postman/ReceiptAPI.postman_collection.json`](api/postman/ReceiptAPI.postman_collection.json).

## Run it

**Requirements:** Java 21 and Maven. MongoDB is only needed for the API.

**1. Download the OCR language file.** Put [`eng.traineddata`](https://github.com/tesseract-ocr/tessdata/raw/main/eng.traineddata) in `scanner/tessdata/`. It isn't in the repo because it's 23 MB.

**2. Start the console app:**
```bash
cd scanner
mvn package
mvn exec:java
```
Choose **1) Scan a receipt** and try `samples/cedar-market.png`, or `samples/cedar-market-ocr-errors.txt` to see the OCR fixes.

**3. Optional: start the API** (needs MongoDB on `localhost:27017`):
```bash
cd api
mvn spring-boot:run
```
When the API is running on port 8080, the console app detects it and stores everything in MongoDB. Otherwise it uses local files.

## Tech

Java 21 · Maven · Tess4J (Tesseract) · Jackson (JSON and XML) · OpenCSV · Spring Boot · Spring Data MongoDB

Exchange rates are provided by [Frankfurter](https://frankfurter.dev) and [ExchangeRate-API](https://www.exchangerate-api.com).
