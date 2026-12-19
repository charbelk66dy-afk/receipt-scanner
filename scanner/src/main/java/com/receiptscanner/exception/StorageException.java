package com.receiptscanner.exception;

/**
 * Thrown when receipts cannot be saved, loaded or deleted (file or database unavailable).
 */
public class StorageException extends ReceiptScannerException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message what went wrong, in plain words
     */
    public StorageException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong, in plain words
     * @param cause   the exception that caused this one
     */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
