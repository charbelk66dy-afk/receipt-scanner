package com.receiptscanner.parser;

import com.receiptscanner.exception.ReceiptParseException;
import com.receiptscanner.model.Receipt;

/**
 * Turns the raw OCR text of a receipt into a structured {@link Receipt}.
 * <p>
 * Every store prints its receipts differently, so there is one implementation
 * per layout. The program asks each parser {@link #canParse(String)} and uses
 * the first one that recognizes the text, so a new layout is supported by
 * adding a class, without modifying the existing ones.
 */
public interface ReceiptParser {

    /**
     * Tells whether this parser recognizes the layout of the given text.
     *
     * @param rawText the text produced by OCR
     * @return {@code true} if this parser can handle the text
     */
    boolean canParse(String rawText);

    /**
     * Extracts the store, date, currency, items, VAT and total.
     * <p>
     * Values that cannot be read are left empty instead of stopping the
     * parsing, so the user can correct them during the review step.
     *
     * @param rawText the text produced by OCR
     * @return the receipt, possibly with missing values
     * @throws ReceiptParseException if the text is not a receipt at all
     */
    Receipt parse(String rawText) throws ReceiptParseException;

    /**
     * Returns a short name shown to the user, for example "Generic layout".
     *
     * @return the parser name
     */
    String getName();
}
