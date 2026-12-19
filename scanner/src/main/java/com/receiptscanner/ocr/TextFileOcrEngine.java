package com.receiptscanner.ocr;

import com.receiptscanner.exception.OcrException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Set;

/**
 * "OCR" engine that simply reads a text file containing a receipt.
 * <p>
 * It is used for testing and demonstrations: the rest of the program
 * (parsing, review, categorization, reports) can be tested with exact,
 * repeatable input, without depending on the quality of a photo.
 * It also shows that the program does not depend on a specific OCR engine.
 */
public class TextFileOcrEngine extends AbstractOcrEngine {

    private static final Set<String> EXTENSIONS = Set.of("txt");

    @Override
    protected Set<String> getSupportedExtensions() {
        return EXTENSIONS;
    }

    @Override
    protected String readText(File file) throws OcrException {
        try {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new OcrException("Could not read " + file.getName(), e);
        }
    }

    @Override
    public String getName() {
        return "Text file";
    }
}
