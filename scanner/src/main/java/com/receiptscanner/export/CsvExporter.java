package com.receiptscanner.export;

import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;
import com.receiptscanner.model.Currency;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exports receipts to CSV with the OpenCSV library, one row per item, so the
 * file opens directly in Excel and can be sorted or filtered.
 * <p>
 * The receipt columns (id, store, date...) are repeated on each of its item
 * rows; when importing, rows with the same receipt id are grouped back into
 * one receipt.
 */
public class CsvExporter extends AbstractExpenseExporter {

    private static final String[] HEADER = {
        "receipt_id", "store", "date", "currency", "item", "quantity",
        "unit_price", "line_total", "category", "vat", "receipt_total"
    };

    @Override
    protected void write(List<Receipt> receipts, Path file) throws IOException {
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
             CSVWriter csv = new CSVWriter(out)) {
            csv.writeNext(HEADER);
            for (Receipt r : receipts) {
                for (Item item : r.getItems()) {
                    csv.writeNext(new String[] {
                        r.getId(),
                        r.getStoreName(),
                        String.valueOf(r.getPurchaseDate()),
                        r.getCurrency() == null ? "" : r.getCurrency().name(),
                        item.getName(),
                        String.valueOf(item.getQuantity()),
                        plain(item.getUnitPrice()),
                        plain(item.lineTotal()),
                        item.getCategory() == null ? "" : item.getCategory(),
                        plain(r.getVat()),
                        plain(r.getTotalAmount())
                    });
                }
            }
        }
    }

    @Override
    protected List<Receipt> read(Path file) throws IOException {
        Map<String, Receipt> byId = new LinkedHashMap<>();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVReader csv = new CSVReader(in)) {
            String[] header = csv.readNext();
            if (header == null || !Arrays.equals(header, HEADER)) {
                throw new IOException("This is not a receipt CSV file (unexpected header).");
            }
            String[] row;
            int line = 1;
            while ((row = csv.readNext()) != null) {
                line++;
                if (row.length != HEADER.length) {
                    throw new IOException("Line " + line + " has " + row.length
                            + " columns instead of " + HEADER.length + ".");
                }
                Receipt receipt = byId.get(row[0]);
                if (receipt == null) {
                    receipt = new Receipt();
                    receipt.setId(row[0]);
                    receipt.setStoreName(row[1]);
                    receipt.setPurchaseDate(LocalDate.parse(row[2]));
                    receipt.setCurrency(row[3].isEmpty() ? null : Currency.fromCode(row[3]));
                    receipt.setVat(new BigDecimal(row[9]));
                    receipt.setTotalAmount(new BigDecimal(row[10]));
                    byId.put(row[0], receipt);
                }
                Item item = new Item(row[4], Integer.parseInt(row[5]), new BigDecimal(row[6]));
                item.setCategory(row[8]);
                receipt.addItem(item);
            }
        } catch (CsvValidationException e) {
            throw new IOException("Invalid CSV: " + e.getMessage(), e);
        }
        return new ArrayList<>(byId.values());
    }

    /**
     * Writes an amount without scientific notation, or an empty cell if unknown.
     *
     * @param value the amount
     * @return the text for the cell
     */
    private static String plain(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    @Override
    public String getFormatName() {
        return "CSV";
    }

    @Override
    public String getFileExtension() {
        return "csv";
    }
}
