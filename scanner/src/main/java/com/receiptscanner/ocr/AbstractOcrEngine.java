package com.receiptscanner.ocr;

import com.receiptscanner.exception.OcrException;
import java.io.File;
import java.util.Set;

/**
 * Common base of all OCR engines.
 * <p>
 * It performs the checks that every engine needs before reading a file
 * (the file is given, exists, is not a folder, and has a supported type),
 * then delegates the actual reading to {@link #readText(File)}.
 * Subclasses only describe which file types they accept and how they read them.
 */
public abstract class AbstractOcrEngine implements OcrEngine {

    @Override
    public final String extractText(File file) throws OcrException {
        if (file == null) {
            throw new OcrException("No file was given.");
        }
        if (!file.exists()) {
            throw new OcrException("File not found: " + file.getPath());
        }
        if (!file.isFile()) {
            throw new OcrException("This is a folder, not a file: " + file.getPath());
        }
        if (!supports(file)) {
            throw new OcrException(getName() + " cannot read " + file.getName()
                    + ". Supported types: " + getSupportedExtensions());
        }
        String text = readText(file);
        if (text == null || text.isBlank()) {
            throw new OcrException("No text was found in " + file.getName()
                    + ". Try a clearer, well-lit photo.");
        }
        return text;
    }

    @Override
    public boolean supports(File file) {
        if (file == null) {
            return false;
        }
        String name = file.getName().toLowerCase();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && getSupportedExtensions().contains(name.substring(dot + 1));
    }

    /**
     * Returns the file extensions this engine accepts, in lower case and
     * without the dot, for example "png".
     *
     * @return the supported extensions
     */
    protected abstract Set<String> getSupportedExtensions();

    /**
     * Reads the text of a file that has already been checked.
     *
     * @param file an existing file of a supported type
     * @return the text found in the file
     * @throws OcrException if reading fails
     */
    protected abstract String readText(File file) throws OcrException;
}
