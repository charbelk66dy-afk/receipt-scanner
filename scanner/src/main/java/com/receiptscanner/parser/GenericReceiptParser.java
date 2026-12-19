package com.receiptscanner.parser;

import com.receiptscanner.currency.CurrencyDetector;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for the most common receipt layout:
 * <pre>
 * STORE NAME
 * address
 * Date: 08/11/2026 14:32
 * MILK 1L        2 x 95,000
 * BREAD          1 x 60,000
 * SUBTOTAL          155,000
 * VAT 11%            17,050
 * TOTAL L.L.        172,050
 * </pre>
 * Item lines are "name quantity x unit-price". A line "name price" without a
 * quantity is also accepted, with a quantity of 1.
 */
public class GenericReceiptParser extends AbstractReceiptParser {

    /** "MILK 1L 2 x 95,000": name, quantity, x (or X, *, @), unit price. */
    private static final Pattern ITEM_WITH_QTY =
            Pattern.compile("^(.+?)\\s+(\\d{1,3})\\s*[xX×*@]\\s*(\\S+)\\s*$");

    /** "ORANGE JUICE 5.00": name followed by a price only. */
    private static final Pattern ITEM_PRICE_ONLY =
            Pattern.compile("^([A-Za-z].*?)\\s+([0-9OolI][0-9OolI.,]*[0-9Oo])\\s*$");

    /** Lines that contain amounts but are not items. */
    private static final Pattern NOT_AN_ITEM = Pattern.compile(
            "^(SUB\\s*TOTAL|TOTAL|GRAND TOTAL|VAT|TVA|TAX|CASH|CHANGE|CARD|PAID|"
            + "BALANCE|DATE|TIME|TEL|PHONE|INVOICE|RECEIPT NO|TABLE).*",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern TOTAL_LINE =
            Pattern.compile("^(GRAND\\s+)?TOTAL\\b.*", Pattern.CASE_INSENSITIVE);

    private static final Pattern VAT_LINE =
            Pattern.compile("^(VAT|TVA|TAX)\\b.*", Pattern.CASE_INSENSITIVE);

    private final CurrencyDetector currencyDetector;

    /**
     * Creates the parser.
     *
     * @param currencyDetector used to find the currency of the receipt
     */
    public GenericReceiptParser(CurrencyDetector currencyDetector) {
        if (currencyDetector == null) {
            throw new IllegalArgumentException("A currency detector is required.");
        }
        this.currencyDetector = currencyDetector;
    }

    @Override
    public boolean canParse(String rawText) {
        if (rawText == null) {
            return false;
        }
        for (String line : splitLines(rawText)) {
            if (ITEM_WITH_QTY.matcher(line).matches() || TOTAL_LINE.matcher(line).matches()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected Receipt parseLines(List<String> lines, String rawText) {
        Receipt receipt = new Receipt();
        if (!lines.isEmpty()) {
            receipt.setStoreName(lines.get(0));
        }
        receipt.setPurchaseDate(findDate(rawText));
        currencyDetector.detect(rawText).ifPresent(receipt::setCurrency);

        // Items come after the header (store, address, date): an address such
        // as "Main Road 12" must not be read as an item costing 12.
        int firstItemLine = firstLineAfterHeader(lines);

        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (TOTAL_LINE.matcher(line).matches()) {
                receipt.setTotalAmount(lastAmountIn(line));
            } else if (VAT_LINE.matcher(line).matches()) {
                receipt.setVat(lastAmountIn(line));
            } else if (i >= firstItemLine && !NOT_AN_ITEM.matcher(line).matches()) {
                Item item = toItem(line);
                if (item != null) {
                    receipt.addItem(item);
                }
            }
        }
        return receipt;
    }

    /**
     * Finds where the items start: just after the line holding the date, or,
     * if there is no date, at the first line written as "name qty x price".
     *
     * @param lines the lines of the receipt
     * @return the index of the first line that may contain an item
     */
    private int firstLineAfterHeader(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (findDate(lines.get(i)) != null) {
                return i + 1;
            }
        }
        for (int i = 1; i < lines.size(); i++) {
            if (ITEM_WITH_QTY.matcher(lines.get(i)).matches()) {
                return i;
            }
        }
        return 1;
    }

    /**
     * Turns a line into an item, if it looks like one.
     *
     * @param line a line of the receipt
     * @return the item (its price may be {@code null} if unreadable),
     *         or {@code null} if the line is not an item
     */
    private Item toItem(String line) {
        Matcher withQty = ITEM_WITH_QTY.matcher(line);
        if (withQty.matches()) {
            String name = cleanName(withQty.group(1));
            int quantity = Integer.parseInt(withQty.group(2));
            BigDecimal price = parseAmount(withQty.group(3));
            return (name.isEmpty() || quantity < 1) ? null : new Item(name, quantity, price);
        }
        Matcher priceOnly = ITEM_PRICE_ONLY.matcher(line);
        if (priceOnly.matches()) {
            BigDecimal price = parseAmount(priceOnly.group(2));
            String name = cleanName(priceOnly.group(1));
            if (price != null && !name.isEmpty()) {
                return new Item(name, 1, price);
            }
        }
        return null;
    }

    /**
     * Removes dots, colons and extra spaces around an item name.
     *
     * @param raw the name as read
     * @return the cleaned name
     */
    private String cleanName(String raw) {
        return raw.replaceAll("[.:]+$", "").replaceAll("\\s{2,}", " ").trim();
    }

    @Override
    public String getName() {
        return "Generic layout (name qty x price)";
    }
}
