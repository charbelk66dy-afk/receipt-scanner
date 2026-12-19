package com.receiptscanner.export;

import com.receiptscanner.exception.ExportException;
import com.receiptscanner.model.Receipt;
import java.nio.file.Path;
import java.util.List;

/**
 * Saves receipts to a file in a given format, and reads them back.
 * <p>
 * Each format (JSON, CSV, XML...) has its own implementation, so adding a
 * format means adding a class, without touching the rest of the program.
 */
public interface ExpenseExporter {

    /**
     * Writes the receipts to the given file.
     *
     * @param receipts the receipts to export
     * @param target   the destination file; the extension is added if missing
     * @return the path of the file actually written
     * @throws ExportException if the file cannot be written
     */
    Path export(List<Receipt> receipts, Path target) throws ExportException;

    /**
     * Reads receipts back from a file written by {@link #export}.
     *
     * @param source the file to read
     * @return the receipts found in the file
     * @throws ExportException if the file is missing or not in this format
     */
    List<Receipt> importFrom(Path source) throws ExportException;

    /**
     * Returns the name of the format, for example "JSON".
     *
     * @return the format name
     */
    String getFormatName();

    /**
     * Returns the file extension of the format, without the dot.
     *
     * @return the extension, for example "json"
     */
    String getFileExtension();
}
