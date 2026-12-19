package com.receiptscanner.export;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.util.Mappers;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Exports receipts to JSON and imports them back, with the Jackson library.
 * Each receipt keeps its full structure: store, date, currency, items, VAT, total.
 */
public class JsonExporter extends AbstractExpenseExporter {

    private final ObjectMapper mapper = Mappers.json();

    @Override
    protected void write(List<Receipt> receipts, Path file) throws IOException {
        mapper.writeValue(file.toFile(), receipts);
    }

    @Override
    protected List<Receipt> read(Path file) throws IOException {
        // TypeReference keeps the element type (Receipt), which Java erases at runtime.
        return mapper.readValue(file.toFile(), new TypeReference<List<Receipt>>() { });
    }

    @Override
    public String getFormatName() {
        return "JSON";
    }

    @Override
    public String getFileExtension() {
        return "json";
    }
}
