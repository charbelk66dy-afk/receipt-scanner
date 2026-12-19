package com.receiptscanner.parser;

import com.receiptscanner.currency.CurrencyDetector;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for receipts printed as a table with columns, as most restaurants
 * and supermarkets in Lebanon do. Two column orders are supported:
 * <pre>
 * Descriptions        price   Qty   Total       (price before quantity)
 * TABLIYIT TAWOOK   550,000     2   1,100,000
 *
 * Description   Qty     Price     Total        (quantity before price)
 * Pepsi Diet      1   150,000   150,000
 * ElleVire        2 Def  98,250   196,500      (a unit word may follow the quantity)
 * </pre>
 * The order is taken from the column titles; without titles, the order whose
 * numbers agree (price x quantity = line total) is chosen. The line total is
 * optional, because it is often cut at the edge of the paper. Names the
 * English OCR cannot read (for example Arabic) become "UNREADABLE ITEM", and
 * values the receipt does not print (store, date, currency) stay empty: the
 * user fills them in during the review.
 */
public class TableReceiptParser extends AbstractReceiptParser {

    /** An amount such as 550,000 or 4.50 (OCR may read 0 as O). */
    private static final String AMOUNT = "([0-9OolI][0-9OolI.,]*[0-9Oo])";

    /** Up to three short pieces of OCR noise at the end of a line ("v", "t ot"). */
    private static final String NOISE = "(?:\\s+\\S{1,4}){0,3}\\W*$";

    /** An optional unit word after the quantity ("Def", "pcs", "kg"). */
    private static final String UNIT = "(?:[A-Za-z]{2,4}\\s+)?";

    /** "PEPSI 100,000 2 200,000": name, unit price, quantity, line total (optional). */
    private static final Pattern PRICE_FIRST = Pattern.compile(
            "^[^A-Za-z]*([A-Za-z].*?)\\s+" + AMOUNT + "\\s+(\\d{1,3})(?:\\s+" + AMOUNT + ")?" + NOISE);

    /** "Pepsi Diet 1 150,000 150,000": name, quantity, unit price, line total (optional). */
    private static final Pattern QTY_FIRST = Pattern.compile(
            "^[^A-Za-z]*([A-Za-z].*?)\\s+(\\d{1,3})\\s+" + UNIT + AMOUNT + "(?:\\s+" + AMOUNT + ")?" + NOISE);

    /** "1 Def 170,500 170,500": a row whose name could not be read. */
    private static final Pattern NAMELESS_WITH_QTY = Pattern.compile(
            "^\\W*(\\d{1,3})\\s+" + UNIT + AMOUNT + "\\s+" + AMOUNT + NOISE);

    /** "90,000 90,000": a row with no readable name or quantity (quantity 1). */
    private static final Pattern NAMELESS_PRICE_ONLY = Pattern.compile(
            "^\\W*" + AMOUNT + "\\s+" + AMOUNT + NOISE);

    /**
     * The column titles, for example "Descriptions price Qty Total". OCR
     * often misreads them ("Oty", "pice", "Qtv"), so close spellings are accepted.
     */
    private static final Pattern HEADER_LINE = Pattern.compile(
            ".*\\b([QO0]T[YV]|QUANTITY|PR?ICE|DESCRIPTIONS?)\\b.*", Pattern.CASE_INSENSITIVE);

    private static final Pattern QTY_TITLE = Pattern.compile("\\b([QO0]T[YV]|QUANTITY)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PRICE_TITLE = Pattern.compile("\\bPR?ICE\\b", Pattern.CASE_INSENSITIVE);

    /** "TOTAL 560,000" but not "Total items count: 2". */
    private static final Pattern TOTAL_LINE =
            Pattern.compile("^\\W*(GRAND\\s+)?TOTAL\\b(?!\\s+ITEMS?).*", Pattern.CASE_INSENSITIVE);

    /** A total written as a currency followed by an amount: "L.L 985,500". */
    private static final Pattern CURRENCY_TOTAL_LINE = Pattern.compile(
            "^\\W*(L\\.?\\s?L\\.?|LBP|USD|EUR|\\$|€)\\s*" + AMOUNT + NOISE, Pattern.CASE_INSENSITIVE);

    private static final Pattern VAT_LINE =
            Pattern.compile("^\\W*(VAT|TVA|TAX)\\b.*", Pattern.CASE_INSENSITIVE);

    /** Lines below the items that hold amounts but are not items. */
    private static final Pattern NOT_AN_ITEM = Pattern.compile(
            "^\\W*(TOTAL|DISCOUNT|NET|CASH|CHANGE|PAID|BALANCE|SUBTOTAL)\\b.*", Pattern.CASE_INSENSITIVE);

    /** Header lines that are never the store name. */
    private static final Pattern NOT_A_STORE = Pattern.compile(
            "^\\W*([T1Il]ABLE|TIME|DATE|CASHIER|WAITER|ORDER|INVOICE|SALE|CUSTOMER|USER|TEL|PHONE)\\b.*"
            + "|^[\\d\\s:/.\\-APMapm]*$",
            Pattern.CASE_INSENSITIVE);

    private final CurrencyDetector currencyDetector;

    /**
     * Creates the parser.
     *
     * @param currencyDetector used to find the currency of the receipt
     */
    public TableReceiptParser(CurrencyDetector currencyDetector) {
        if (currencyDetector == null) {
            throw new IllegalArgumentException("A currency detector is required.");
        }
        this.currencyDetector = currencyDetector;
    }

    /**
     * Accepts a receipt that has column titles (Qty, Price), or at least one
     * row whose numbers agree: price x quantity = line total.
     *
     * @param rawText the text read by the OCR
     * @return {@code true} if this parser recognizes the layout
     */
    @Override
    public boolean canParse(String rawText) {
        if (rawText == null) {
            return false;
        }
        for (String line : splitLines(rawText)) {
            if (HEADER_LINE.matcher(line).matches()
                    || checkedItem(line, PRICE_FIRST, true) != null
                    || checkedItem(line, QTY_FIRST, false) != null
                    || hasFourColumns(line)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected Receipt parseLines(List<String> lines, String rawText) {
        Receipt receipt = new Receipt();
        receipt.setPurchaseDate(findDate(rawText));
        currencyDetector.detect(rawText).ifPresent(receipt::setCurrency);

        int header = headerIndex(lines);
        Boolean qtyFirst = header < 0 ? null : quantityComesFirst(lines.get(header));
        String store = findStoreName(lines, header < 0 ? lines.size() : header);
        if (store != null) {
            receipt.setStoreName(store);
        }

        BigDecimal currencyTotal = null;
        for (int i = header + 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (TOTAL_LINE.matcher(line).matches()) {
                receipt.setTotalAmount(lastAmountIn(line));
            } else if (VAT_LINE.matcher(line).matches()) {
                receipt.setVat(lastAmountIn(line));
            } else if (CURRENCY_TOTAL_LINE.matcher(line).matches()) {
                Matcher m = CURRENCY_TOTAL_LINE.matcher(line);
                m.matches();
                currencyTotal = parseAmount(m.group(2));   // not lastAmountIn: noise may follow
            } else if (!NOT_AN_ITEM.matcher(line).matches()) {
                Item item = toItem(line, qtyFirst);
                if (item != null) {
                    receipt.addItem(item);
                }
            }
        }
        if (receipt.getTotalAmount() == null && currencyTotal != null) {
            receipt.setTotalAmount(currencyTotal);
        }
        return receipt;
    }

    /**
     * Finds the line with the column titles.
     *
     * @param lines the lines of the receipt
     * @return its index, or -1 if there is none
     */
    private int headerIndex(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (HEADER_LINE.matcher(lines.get(i)).matches()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Reads the column order from the titles.
     *
     * @param header the line with the column titles
     * @return {@code true} if Qty comes before Price, {@code false} if after,
     *         {@code null} if the titles do not say
     */
    private static Boolean quantityComesFirst(String header) {
        Matcher qty = QTY_TITLE.matcher(header);
        Matcher price = PRICE_TITLE.matcher(header);
        if (qty.find() && price.find()) {
            return qty.start() < price.start();
        }
        return null;
    }

    /**
     * Looks for the store name above the items, skipping lines such as
     * "Table : 1", "Customer: CASH POS" or a time.
     *
     * @param lines the lines of the receipt
     * @param end   index of the first line that is no longer in the header
     * @return the store name, or {@code null} if the receipt does not print one
     */
    private String findStoreName(List<String> lines, int end) {
        for (int i = 0; i < end; i++) {
            String line = lines.get(i).replaceAll("[^A-Za-z0-9&'.\\- ]", "").replaceAll("\\s{2,}", " ").trim();
            if (looksLikeWords(line)
                    && !NOT_A_STORE.matcher(line).matches()
                    && findDate(line) == null && toItem(line, null) == null) {
                return line;
            }
        }
        return null;
    }

    /**
     * Tells whether a line is made of real words, and not of OCR noise read
     * from a dashed separator line.
     *
     * @param line a line of the receipt
     * @return {@code true} if most characters are letters and one word has 5 letters or more
     */
    private static boolean looksLikeWords(String line) {
        String compact = line.replaceAll("\\s", "");
        long letters = compact.chars().filter(Character::isLetter).count();
        return letters * 10 >= compact.length() * 7 && line.matches(".*[A-Za-z]{5,}.*");
    }

    /**
     * Turns a line into an item, if it looks like one.
     *
     * @param line     a line of the receipt
     * @param qtyFirst the column order from the titles, or {@code null} if unknown
     * @return the item (its price may be {@code null} if unreadable),
     *         or {@code null} if the line is not an item
     */
    private Item toItem(String line, Boolean qtyFirst) {
        if (TOTAL_LINE.matcher(line).matches() || VAT_LINE.matcher(line).matches()) {
            return null;
        }
        Pattern preferred = Boolean.TRUE.equals(qtyFirst) ? QTY_FIRST : PRICE_FIRST;
        Pattern other = preferred == QTY_FIRST ? PRICE_FIRST : QTY_FIRST;

        // The preferred order wins if its numbers agree; then the other order;
        // then the preferred order even if the line total is missing or unreadable.
        Item item = checkedItem(line, preferred, preferred == PRICE_FIRST);
        if (item == null && qtyFirst == null) {
            item = checkedItem(line, other, other == PRICE_FIRST);
        }
        if (item == null) {
            item = matchItem(line, preferred, preferred == PRICE_FIRST, false);
        }
        if (item == null) {
            item = namelessItem(line);
        }
        return item;
    }

    /**
     * Tells whether a line has the four columns name, price, quantity and
     * line total, even if the OCR damaged the line total (e.g. "1.10000").
     *
     * @param line a line of the receipt
     * @return {@code true} if the line looks like a table row
     */
    private boolean hasFourColumns(String line) {
        Matcher m = PRICE_FIRST.matcher(line.trim());
        return m.matches() && m.group(4) != null && parseAmount(m.group(2)) != null;
    }

    /**
     * Reads a row and keeps it only if price x quantity = line total.
     */
    private Item checkedItem(String line, Pattern pattern, boolean priceFirst) {
        return matchItem(line, pattern, priceFirst, true);
    }

    /**
     * Reads a row with one of the two column orders.
     *
     * @param line       a line of the receipt
     * @param pattern    PRICE_FIRST or QTY_FIRST
     * @param priceFirst {@code true} for PRICE_FIRST (groups: name, price, qty, total)
     * @param strict     if {@code true}, the line total must equal price x quantity
     * @return the item, or {@code null} if the line does not match
     */
    private Item matchItem(String line, Pattern pattern, boolean priceFirst, boolean strict) {
        Matcher m = pattern.matcher(line.trim());
        if (!m.matches()) {
            return null;
        }
        String name = m.group(1).replaceAll("[.:]+$", "").replaceAll("\\s{2,}", " ").trim();
        BigDecimal price = parseAmount(priceFirst ? m.group(2) : m.group(3));
        int quantity = Integer.parseInt(priceFirst ? m.group(3) : m.group(2));
        BigDecimal lineTotal = m.group(4) == null ? null : parseAmount(m.group(4));
        if (name.isEmpty() || quantity < 1 || NOT_AN_ITEM.matcher(name).matches()) {
            return null;
        }
        if (strict && !agrees(price, quantity, lineTotal)) {
            return null;
        }
        return new Item(name.toUpperCase(Locale.ROOT), quantity, price);
    }

    /**
     * Reads a row whose name the OCR could not read (for example Arabic text),
     * keeping it only if its numbers agree, so noise is not taken for an item.
     *
     * @param line a line of the receipt
     * @return the item named UNREADABLE ITEM, or {@code null}
     */
    private Item namelessItem(String line) {
        Matcher m = NAMELESS_WITH_QTY.matcher(line.trim());
        if (m.matches()) {
            int quantity = Integer.parseInt(m.group(1));
            BigDecimal price = parseAmount(m.group(2));
            if (quantity >= 1 && agrees(price, quantity, parseAmount(m.group(3)))) {
                return new Item(Item.UNREADABLE_NAME, quantity, price);
            }
        }
        m = NAMELESS_PRICE_ONLY.matcher(line.trim());
        if (m.matches()) {
            BigDecimal price = parseAmount(m.group(1));
            if (agrees(price, 1, parseAmount(m.group(2)))) {
                return new Item(Item.UNREADABLE_NAME, 1, price);
            }
        }
        return null;
    }

    /**
     * Checks that the numbers of a row agree.
     *
     * @return {@code true} if price x quantity = line total
     */
    private static boolean agrees(BigDecimal price, int quantity, BigDecimal lineTotal) {
        return price != null && lineTotal != null
                && price.multiply(BigDecimal.valueOf(quantity)).compareTo(lineTotal) == 0;
    }

    @Override
    public String getName() {
        return "Table layout (name, price, qty, total in any order)";
    }
}
