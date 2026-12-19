package com.receiptscanner.ocr;

import com.receiptscanner.exception.OcrException;
import java.io.File;

/**
 * Turns a receipt image into raw text.
 * <p>
 * The rest of the program only depends on this interface, so the OCR engine
 * (Tesseract, a cloud OCR service, a text file used for testing...) can be
 * replaced without changing any other class.
 */
public interface OcrEngine {

    /**
     * Reads the text printed on the given image.
     *
     * @param image the receipt image
     * @return the raw text, line by line
     * @throws OcrException if the file is missing, not supported or unreadable
     */
    String extractText(File image) throws OcrException;

    /**
     * Tells whether this engine can read the given file, judging by its type.
     *
     * @param file the file to check
     * @return {@code true} if the file type is supported
     */
    boolean supports(File file);

    /**
     * Returns a short name shown to the user, for example "Tesseract".
     *
     * @return the engine name
     */
    String getName();
}
