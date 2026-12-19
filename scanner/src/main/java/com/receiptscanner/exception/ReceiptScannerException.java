package com.receiptscanner.exception;

/**
 * Base class of all checked exceptions thrown by the application.
 */
public class ReceiptScannerException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message what went wrong, in plain words
     */
    public ReceiptScannerException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong, in plain words
     * @param cause   the exception that caused this one
     */
    public ReceiptScannerException(String message, Throwable cause) {
        super(message, cause);
    }
}
