package com.receiptscanner.parser;

import com.receiptscanner.exception.ReceiptParseException;
import com.receiptscanner.model.Receipt;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Common base of the receipt parsers.
 * <p>
 * It provides the tools that every layout needs: splitting the text into
 * lines, reading amounts written in different styles (95,000 / 4.50 /
 * 1.234,56), reading dates, and correcting the most common OCR mistakes in
 * numbers (the letter O read instead of the digit 0, l or I instead of 1).
 * Subclasses only describe where each value is found in their layout.
 */
public abstract class AbstractReceiptParser implements ReceiptParser {

    /** A date such as 08/11/2026, 8-11-26 or 08.11.2026 (day first). */
    private static final Pattern DATE_DMY =
            Pattern.compile("\\b(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2})\\b");

    /** A date such as 2026-11-08 (year first). */
    private static final Pattern DATE_YMD =
            Pattern.compile("\\b(\\d{4})[/.-](\\d{1,2})[/.-](\\d{1,2})\\b");

    /** A token that looks like a number, possibly with OCR mistakes. */
    private static final Pattern NUMBER_TOKEN = Pattern.compile("[0-9OolI][0-9OolI.,]*");

    @Override
    public final Receipt parse(String rawText) throws ReceiptParseException {
        if (rawText == null || rawText.isBlank()) {
            throw new ReceiptParseException("The receipt text is empty.");
        }
        Receipt receipt = parseLines(splitLines(rawText), rawText);
        if (receipt.getItems().isEmpty() && receipt.getTotalAmount() == null) {
            throw new ReceiptParseException("No items and no total were found: "
                    + "this does not look like a receipt.");
        }
        return receipt;
    }

    /**
     * Extracts the receipt values from the lines of text.
     *
     * @param lines   the non-empty lines, trimmed
     * @param rawText the complete original text
     * @return the receipt, with {@code null} for values that were not found
     */
    protected abstract Receipt parseLines(List<String> lines, String rawText);

    /**
     * Splits the text into trimmed, non-empty lines, removing separator
     * lines such as "-------".
     *
     * @param rawText the OCR text
     * @return the useful lines
     */
    protected List<String> splitLines(String rawText) {
        List<String> lines = new ArrayList<>();
        for (String line : rawText.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.matches("[-=_*.\\s]+")) {
                lines.add(trimmed);
            }
        }
        return lines;
    }

    /**
     * Replaces letters that OCR often confuses with digits, inside a token
     * that is supposed to be a number (O/o becomes 0, l/I becomes 1).
     *
     * @param token a token that should contain only a number
     * @return the token with the likely digits restored
     */
    protected String fixDigits(String token) {
        return token.replace('O', '0').replace('o', '0')
                .replace('l', '1').replace('I', '1');
    }

    /**
     * Reads an amount written in any common style.
     * <ul>
     * <li>"95,000" or "1,250,000": the comma separates thousands</li>
     * <li>"4.50" or "4,50": the separator before 2 digits is the decimal point</li>
     * <li>"1,234.56" or "1.234,56": the last separator is the decimal point</li>
     * </ul>
     *
     * @param token the text of the amount, for example "95,0OO"
     * @return the amount, or {@code null} if the token is not a valid amount
     */
    protected BigDecimal parseAmount(String token) {
        if (token == null) {
            return null;
        }
        String s = fixDigits(token.trim()).replaceAll("[^0-9.,]", "");
        if (s.isEmpty() || !Character.isDigit(s.charAt(0))) {
            return null;
        }
        int lastComma = s.lastIndexOf(',');
        int lastDot = s.lastIndexOf('.');
        String normalized;
        if (lastComma >= 0 && lastDot >= 0) {
            // Both separators: the last one is the decimal point.
            char decimal = lastComma > lastDot ? ',' : '.';
            char thousands = decimal == ',' ? '.' : ',';
            normalized = s.replace(String.valueOf(thousands), "").replace(decimal, '.');
        } else if (lastComma >= 0 || lastDot >= 0) {
            char sep = lastComma >= 0 ? ',' : '.';
            int last = Math.max(lastComma, lastDot);
            int digitsAfter = s.length() - last - 1;
            boolean several = s.indexOf(sep) != last;
            if (digitsAfter == 3 && (sep == ',' || several)) {
                normalized = s.replace(String.valueOf(sep), "");   // thousands
            } else if (!several && digitsAfter <= 2) {
                normalized = s.replace(sep, '.');                  // decimal
            } else {
                return null;                                       // e.g. "23.71/35"
            }
        } else {
            normalized = s;
        }
        try {
            BigDecimal value = new BigDecimal(normalized);
            return value.signum() > 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Returns the last amount found on a line, for example 89,100 in
     * "VAT 11% 89,100" (the percentage is skipped).
     *
     * @param line a line of the receipt
     * @return the amount, or {@code null} if there is none
     */
    protected BigDecimal lastAmountIn(String line) {
        Matcher m = NUMBER_TOKEN.matcher(line.replaceAll("\\d+(\\.\\d+)?\\s*%", " "));
        String last = null;
        while (m.find()) {
            String token = m.group();
            if (token.chars().anyMatch(Character::isDigit)) {
                last = token;
            }
        }
        return parseAmount(last);
    }

    /**
     * Finds the first valid date in the text (day/month/year or year-month-day).
     *
     * @param text the text to search, OCR mistakes allowed
     * @return the date, or {@code null} if no valid date is found
     */
    protected LocalDate findDate(String text) {
        String fixed = text.replaceAll("(?<=\\d)[Ool]|[Ool](?=\\d)", "0");
        Matcher ymd = DATE_YMD.matcher(fixed);
        if (ymd.find()) {
            LocalDate d = toDate(ymd.group(3), ymd.group(2), ymd.group(1));
            if (d != null) {
                return d;
            }
        }
        Matcher dmy = DATE_DMY.matcher(fixed);
        while (dmy.find()) {
            LocalDate d = toDate(dmy.group(1), dmy.group(2), dmy.group(3));
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    /**
     * Builds a date from its parts, or returns {@code null} if it is invalid
     * (for example 31/02) or in the future.
     *
     * @param day   the day
     * @param month the month
     * @param year  the year, with 2 or 4 digits
     * @return the date, or {@code null}
     */
    private LocalDate toDate(String day, String month, String year) {
        try {
            int y = Integer.parseInt(year);
            if (y < 100) {
                y += 2000;
            }
            LocalDate date = LocalDate.of(y, Integer.parseInt(month), Integer.parseInt(day));
            return date.isAfter(LocalDate.now()) ? null : date;
        } catch (DateTimeException | NumberFormatException e) {
            return null;
        }
    }
}
