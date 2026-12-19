package com.receiptscanner.exception;

/**
 * Thrown when expenses cannot be exported or imported (file not writable, invalid format).
 */
public class ExportException extends ReceiptScannerException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message what went wrong, in plain words
     */
    public ExportException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong, in plain words
     * @param cause   the exception that caused this one
     */
    public ExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
