package com.receiptscanner.exception;

/**
 * Thrown when the raw OCR text cannot be turned into a receipt, for example when no parser recognizes the layout.
 */
public class ReceiptParseException extends ReceiptScannerException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message what went wrong, in plain words
     */
    public ReceiptParseException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong, in plain words
     * @param cause   the exception that caused this one
     */
    public ReceiptParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
