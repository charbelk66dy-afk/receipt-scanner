package com.receiptscanner.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Scanner;

/**
 * Reads validated values typed by the user in the console.
 * <p>
 * Every method keeps asking until the value is valid and explains what is
 * wrong, so a typing mistake never crashes the program. Most methods accept
 * a current value: pressing Enter keeps it, which makes corrections quick.
 */
public class ConsoleIO {

    /** Date format used everywhere in the console: day/month/year. */
    public static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final Scanner in;

    /**
     * Creates a console reader.
     *
     * @param in the scanner reading the keyboard
     */
    public ConsoleIO(Scanner in) {
        if (in == null) {
            throw new IllegalArgumentException("A scanner is required.");
        }
        this.in = in;
    }

    /**
     * Shows a prompt and returns the line typed, trimmed.
     *
     * @param prompt the text shown to the user
     * @return the line typed
     * @throws IllegalStateException if the input was closed
     */
    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) {
            throw new IllegalStateException("Input was closed.");
        }
        return in.nextLine().trim();
    }

    /**
     * Reads a non-empty text; Enter keeps the current value.
     *
     * @param prompt  the text shown to the user
     * @param current the current value, or {@code null} if there is none
     * @return the new or current text
     */
    public String readText(String prompt, String current) {
        while (true) {
            String line = readLine(prompt + withCurrent(current) + ": ");
            if (line.isEmpty() && current != null) {
                return current;
            }
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("  This value cannot be empty.");
        }
    }

    /**
     * Reads a whole number between min and max; Enter keeps the current value.
     *
     * @param prompt  the text shown to the user
     * @param min     the smallest accepted value
     * @param max     the largest accepted value
     * @param current the current value, or {@code null} if there is none
     * @return the number
     */
    public int readInt(String prompt, int min, int max, Integer current) {
        while (true) {
            String line = readLine(prompt + withCurrent(current) + ": ");
            if (line.isEmpty() && current != null) {
                return current;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  Enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  \"" + line + "\" is not a whole number.");
            }
        }
    }

    /**
     * Reads an amount such as 95,000 or 4.50; Enter keeps the current value.
     * Commas are thousands separators and the dot is the decimal point.
     *
     * @param prompt    the text shown to the user
     * @param current   the current value, or {@code null} if there is none
     * @param allowZero whether 0 is accepted (for example for the VAT)
     * @return the amount
     */
    public BigDecimal readAmount(String prompt, BigDecimal current, boolean allowZero) {
        while (true) {
            String shown = current == null ? null : current.toPlainString();
            String line = readLine(prompt + withCurrent(shown) + ": ");
            if (line.isEmpty() && current != null) {
                return current;
            }
            try {
                BigDecimal value = new BigDecimal(line.replace(",", "").replace(" ", ""));
                if (value.signum() > 0 || (allowZero && value.signum() == 0)) {
                    return value;
                }
                System.out.println(allowZero ? "  The amount cannot be negative."
                        : "  The amount must be greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("  \"" + line + "\" is not a valid amount (example: 95,000 or 4.50).");
            }
        }
    }

    /**
     * Reads a date written dd/mm/yyyy that is not in the future;
     * Enter keeps the current value.
     *
     * @param prompt  the text shown to the user
     * @param current the current value, or {@code null} if there is none
     * @return the date
     */
    public LocalDate readDate(String prompt, LocalDate current) {
        while (true) {
            String shown = current == null ? null : current.format(DATE_FORMAT);
            String line = readLine(prompt + " (dd/mm/yyyy)" + withCurrent(shown) + ": ");
            if (line.isEmpty() && current != null) {
                return current;
            }
            try {
                LocalDate date = LocalDate.parse(line, DATE_FORMAT);
                if (!date.isAfter(LocalDate.now())) {
                    return date;
                }
                System.out.println("  The date cannot be in the future.");
            } catch (DateTimeParseException e) {
                System.out.println("  \"" + line + "\" is not a valid date (example: 08/11/2026).");
            }
        }
    }

    /**
     * Reads an optional date written dd/mm/yyyy: pressing Enter means
     * "no date" and returns {@code null}.
     *
     * @param prompt the text shown to the user
     * @return the date, or {@code null} if the user pressed Enter
     */
    public LocalDate readOptionalDate(String prompt) {
        while (true) {
            String line = readLine(prompt + " (dd/mm/yyyy, Enter = no limit): ");
            if (line.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(line, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println("  \"" + line + "\" is not a valid date (example: 08/11/2026).");
            }
        }
    }

    /**
     * Shows a numbered list and returns the option chosen.
     *
     * @param <T>     the type of the options
     * @param title   the question shown above the list
     * @param options the options; at least one
     * @return the chosen option
     */
    public <T> T choose(String title, List<T> options) {
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException("There is nothing to choose from.");
        }
        System.out.println(title);
        for (int i = 0; i < options.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + options.get(i));
        }
        int choice = readInt("Your choice", 1, options.size(), null);
        return options.get(choice - 1);
    }

    /**
     * Asks a yes/no question.
     *
     * @param question the question
     * @return {@code true} for yes, {@code false} for no
     */
    public boolean confirm(String question) {
        while (true) {
            String line = readLine(question + " (y/n): ").toLowerCase();
            if (line.equals("y") || line.equals("yes")) {
                return true;
            }
            if (line.equals("n") || line.equals("no")) {
                return false;
            }
            System.out.println("  Please answer y or n.");
        }
    }

    /**
     * Builds the " [current]" hint shown after a prompt.
     *
     * @param current the current value
     * @return the hint, or an empty string if there is no current value
     */
    private String withCurrent(Object current) {
        return current == null ? "" : " [" + current + "]";
    }
}
