package com.receiptscanner.exception;

/**
 * Thrown when the OCR engine cannot read text from an image (missing file, unsupported format, engine failure).
 */
public class OcrException extends ReceiptScannerException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message what went wrong, in plain words
     */
    public OcrException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong, in plain words
     * @param cause   the exception that caused this one
     */
    public OcrException(String message, Throwable cause) {
        super(message, cause);
    }
}
