package com.receiptscanner.exception;

/**
 * Thrown when no exchange rate can be obtained (no internet, currency not supported by the source, unexpected answer from the API).
 */
public class RateUnavailableException extends ReceiptScannerException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message what went wrong, in plain words
     */
    public RateUnavailableException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong, in plain words
     * @param cause   the exception that caused this one
     */
    public RateUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
