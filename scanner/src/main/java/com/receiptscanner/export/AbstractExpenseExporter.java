package com.receiptscanner.export;

import com.receiptscanner.exception.ExportException;
import com.receiptscanner.model.Receipt;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Common base of all exporters.
 * <p>
 * It handles the steps that are the same for every format (checking the
 * input, adding the file extension, creating the folder, turning I/O errors
 * into {@link ExportException}) and leaves only the format-specific part to
 * the subclasses: {@link #write(List, Path)} and {@link #read(Path)}.
 * This is the "template method" pattern.
 */
public abstract class AbstractExpenseExporter implements ExpenseExporter {

    @Override
    public final Path export(List<Receipt> receipts, Path target) throws ExportException {
        if (receipts == null || receipts.isEmpty()) {
            throw new ExportException("There are no expenses to export.");
        }
        if (target == null) {
            throw new ExportException("No destination file was given.");
        }
        Path file = withExtension(target);
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            write(receipts, file);
            return file;
        } catch (IOException e) {
            throw new ExportException("Could not write " + getFormatName()
                    + " file " + file + ": " + e.getMessage(), e);
        }
    }

    @Override
    public final List<Receipt> importFrom(Path source) throws ExportException {
        if (source == null || !Files.isRegularFile(source)) {
            throw new ExportException("File not found: " + source);
        }
        try {
            return read(source);
        } catch (IOException | RuntimeException e) {
            throw new ExportException("Could not read " + getFormatName()
                    + " file " + source + ": " + e.getMessage(), e);
        }
    }

    /**
     * Adds the format's extension to the file name if it is missing.
     *
     * @param target the file chosen by the user
     * @return the file with the right extension
     */
    protected Path withExtension(Path target) {
        String ext = "." + getFileExtension();
        String name = target.getFileName().toString();
        return name.toLowerCase().endsWith(ext) ? target : target.resolveSibling(name + ext);
    }

    /**
     * Writes the receipts in this format.
     *
     * @param receipts the receipts (never empty)
     * @param file     the destination file, with the right extension
     * @throws IOException if writing fails
     */
    protected abstract void write(List<Receipt> receipts, Path file) throws IOException;

    /**
     * Reads receipts written in this format.
     *
     * @param file an existing file
     * @return the receipts read
     * @throws IOException if reading fails
     */
    protected abstract List<Receipt> read(Path file) throws IOException;
}
