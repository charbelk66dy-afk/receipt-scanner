package com.receiptscanner.parser;

import com.receiptscanner.exception.ReceiptParseException;
import com.receiptscanner.model.Receipt;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Chooses the right parser for each receipt.
 * <p>
 * Each registered parser is asked {@link ReceiptParser#canParse(String)} in
 * order, and the first one that recognizes the layout does the work.
 * Supporting a new store layout only requires registering a new parser.
 */
public class CompositeReceiptParser implements ReceiptParser {

    private final List<ReceiptParser> parsers = new ArrayList<>();
    private ReceiptParser lastUsed;

    /**
     * Creates the composite parser.
     *
     * @param parsers the parsers to try, most specific first; at least one
     * @throws IllegalArgumentException if no parser is given
     */
    public CompositeReceiptParser(List<ReceiptParser> parsers) {
        if (parsers == null || parsers.isEmpty()) {
            throw new IllegalArgumentException("At least one parser is required.");
        }
        this.parsers.addAll(parsers);
    }

    @Override
    public boolean canParse(String rawText) {
        return parsers.stream().anyMatch(p -> p.canParse(rawText));
    }

    @Override
    public Receipt parse(String rawText) throws ReceiptParseException {
        for (ReceiptParser parser : parsers) {
            if (parser.canParse(rawText)) {
                lastUsed = parser;
                return parser.parse(rawText);
            }
        }
        throw new ReceiptParseException("No parser recognizes this receipt layout.");
    }

    /**
     * Returns the parser that handled the last receipt, to inform the user.
     *
     * @return the last parser used, or {@code null} if none yet
     */
    public ReceiptParser getLastUsed() {
        return lastUsed;
    }

    @Override
    public String getName() {
        return parsers.stream().map(ReceiptParser::getName)
                .collect(Collectors.joining(", "));
    }
}
