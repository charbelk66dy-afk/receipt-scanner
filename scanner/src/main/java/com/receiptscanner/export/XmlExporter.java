package com.receiptscanner.export;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.util.Mappers;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Exports receipts to XML and imports them back, with Jackson's XML module.
 */
public class XmlExporter extends AbstractExpenseExporter {

    private final XmlMapper mapper;

    /** Creates the exporter with an XML mapper that names items {@code <item>}. */
    public XmlExporter() {
        mapper = Mappers.xml();
        mapper.addMixIn(Receipt.class, ReceiptXmlMixIn.class);
    }

    @Override
    protected void write(List<Receipt> receipts, Path file) throws IOException {
        mapper.writeValue(file.toFile(), new ReceiptList(receipts));
    }

    @Override
    protected List<Receipt> read(Path file) throws IOException {
        return mapper.readValue(file.toFile(), ReceiptList.class).getReceipts();
    }

    @Override
    public String getFormatName() {
        return "XML";
    }

    @Override
    public String getFileExtension() {
        return "xml";
    }
}
