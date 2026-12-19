package com.receiptscanner.ui;

import com.receiptscanner.model.Currency;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import com.receiptscanner.util.MoneyFormat;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * The review step: shows the receipt read by OCR as numbered rows and lets
 * the user correct any value, add or delete items, before accepting it.
 * <p>
 * Rows are numbered in this order: 1 store, 2 date, 3 currency, then one row
 * per item, then VAT and total. A receipt can only be accepted once every
 * value is known; if the items and VAT do not add up to the total, the user
 * decides what to do.
 */
public class ReceiptReviewer {

    private static final int ROW_STORE = 1;
    private static final int ROW_DATE = 2;
    private static final int ROW_CURRENCY = 3;
    private static final int FIRST_ITEM_ROW = 4;

    private final ConsoleIO io;

    /**
     * Creates the reviewer.
     *
     * @param io used to read the user's corrections
     */
    public ReceiptReviewer(ConsoleIO io) {
        if (io == null) {
            throw new IllegalArgumentException("A console is required.");
        }
        this.io = io;
    }

    /**
     * Lets the user review and correct a receipt.
     *
     * @param receipt the receipt to review; it is modified in place
     * @return {@code true} if the user accepted it, {@code false} if cancelled
     */
    public boolean review(Receipt receipt) {
        while (true) {
            printTable(receipt);
            List<String> problems = receipt.findProblems();
            String status = problems.isEmpty() ? "" : " (" + problems.size()
                    + (problems.size() == 1 ? " problem" : " problems") + " left)";
            String cmd = io.readLine("Row number to fix" + status
                    + ", a = add item, d = delete item, ok = accept, c = cancel: ").toLowerCase();

            switch (cmd) {
                case "ok":
                    if (tryAccept(receipt)) {
                        return true;
                    }
                    break;
                case "c":
                    if (io.confirm("Discard this receipt?")) {
                        return false;
                    }
                    break;
                case "a":
                    addItem(receipt);
                    break;
                case "d":
                    deleteItem(receipt);
                    break;
                default:
                    editRow(receipt, cmd);
            }
        }
    }

    /**
     * Prints the receipt as numbered rows, marking the values that are missing.
     *
     * @param r the receipt
     */
    public void printTable(Receipt r) {
        Currency cur = r.getCurrency();
        System.out.println();
        System.out.println(" #  FIELD     VALUE");
        System.out.println("------------------------------------------------------");
        row(ROW_STORE, "Store", r.getStoreName(), r.getStoreName() == null);
        row(ROW_DATE, "Date", r.getPurchaseDate() == null ? null
                : r.getPurchaseDate().format(ConsoleIO.DATE_FORMAT), r.getPurchaseDate() == null);
        row(ROW_CURRENCY, "Currency", cur == null ? null : cur + " (" + cur.getDisplayName() + ")",
                cur == null);

        List<Item> items = r.getItems();
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            String value = String.format("%-18s %3d x %s", it.getName(), it.getQuantity(),
                    MoneyFormat.format(it.getUnitPrice(), cur));
            row(FIRST_ITEM_ROW + i, "Item", value, !it.hasPrice() || !it.hasReadableName());
        }
        int vatRow = FIRST_ITEM_ROW + items.size();
        row(vatRow, "VAT", MoneyFormat.format(r.getVat(), cur), false);
        row(vatRow + 1, "Total", r.getTotalAmount() == null ? null
                : MoneyFormat.withCurrency(r.getTotalAmount(), cur), r.getTotalAmount() == null);
        System.out.println("------------------------------------------------------");
        System.out.println("    Items + VAT = "
                + MoneyFormat.withCurrency(r.computeSubtotal().add(r.getVat()), cur));
    }

    /**
     * Prints one numbered row.
     *
     * @param number  the row number
     * @param field   the field name
     * @param value   the value, or {@code null} if missing
     * @param problem whether to mark the row as needing a correction
     */
    private void row(int number, String field, String value, boolean problem) {
        System.out.printf("%2d  %-9s %s%s%n", number, field,
                value == null ? "???" : value, problem ? "   << please fix" : "");
    }

    /**
     * Edits the row whose number the user typed.
     *
     * @param r     the receipt
     * @param input what the user typed
     */
    private void editRow(Receipt r, String input) {
        int number;
        try {
            number = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("  Unknown command \"" + input + "\".");
            return;
        }
        int itemCount = r.getItems().size();
        int vatRow = FIRST_ITEM_ROW + itemCount;
        try {
            if (number == ROW_STORE) {
                r.setStoreName(io.readText("Store name", r.getStoreName()));
            } else if (number == ROW_DATE) {
                r.setPurchaseDate(io.readDate("Date", r.getPurchaseDate()));
            } else if (number == ROW_CURRENCY) {
                r.setCurrency(io.choose("Currency of the receipt:", Arrays.asList(Currency.values())));
            } else if (number >= FIRST_ITEM_ROW && number < vatRow) {
                int index = number - FIRST_ITEM_ROW;
                r.replaceItem(index, readItem(r.getItems().get(index)));
            } else if (number == vatRow) {
                r.setVat(io.readAmount("VAT", r.getVat(), true));
            } else if (number == vatRow + 1) {
                r.setTotalAmount(io.readAmount("Total", r.getTotalAmount(), false));
            } else {
                System.out.println("  There is no row " + number + ".");
                return;
            }
            System.out.println("  Updated.");
        } catch (IllegalArgumentException e) {
            // A setter of the model refused the value.
            System.out.println("  Not changed: " + e.getMessage());
        }
    }

    /**
     * Asks for the name, quantity and price of an item; Enter keeps each value.
     *
     * @param current the item being corrected, or {@code null} for a new item
     * @return the new item
     */
    private Item readItem(Item current) {
        String name = io.readText("  Name", current == null ? null : current.getName());
        int qty = io.readInt("  Quantity", 1, 999, current == null ? null : current.getQuantity());
        BigDecimal price = io.readAmount("  Unit price",
                current == null ? null : current.getUnitPrice(), false);
        Item item = new Item(name, qty, price);
        if (current != null) {
            item.setCategory(current.getCategory());
        }
        return item;
    }

    /**
     * Adds an item that OCR missed.
     *
     * @param r the receipt
     */
    private void addItem(Receipt r) {
        System.out.println("New item:");
        r.addItem(readItem(null));
        System.out.println("  Item added.");
    }

    /**
     * Deletes an item read by mistake (for example a line that is not a product).
     *
     * @param r the receipt
     */
    private void deleteItem(Receipt r) {
        int count = r.getItems().size();
        if (count == 0) {
            System.out.println("  There are no items to delete.");
            return;
        }
        int row = io.readInt("Row of the item to delete", FIRST_ITEM_ROW,
                FIRST_ITEM_ROW + count - 1, null);
        Item removed = r.getItems().get(row - FIRST_ITEM_ROW);
        if (io.confirm("Delete " + removed.getName() + "?")) {
            r.removeItem(row - FIRST_ITEM_ROW);
            System.out.println("  Item deleted.");
        }
    }

    /**
     * Accepts the receipt if it is complete; if the totals do not match,
     * lets the user choose what to do.
     *
     * @param r the receipt
     * @return {@code true} if the receipt is accepted
     */
    private boolean tryAccept(Receipt r) {
        List<String> problems = r.findProblems();
        if (!problems.isEmpty()) {
            System.out.println("  The receipt cannot be saved yet:");
            problems.forEach(p -> System.out.println("   - " + p));
            return false;
        }
        if (r.totalsMatch()) {
            System.out.println("  Check passed: items + VAT = total ("
                    + MoneyFormat.withCurrency(r.getTotalAmount(), r.getCurrency()) + ").");
            return true;
        }
        BigDecimal computed = r.computeSubtotal().add(r.getVat());
        System.out.println("  Warning: items + VAT = "
                + MoneyFormat.withCurrency(computed, r.getCurrency())
                + " but the receipt total is "
                + MoneyFormat.withCurrency(r.getTotalAmount(), r.getCurrency()) + ".");
        String choice = io.choose("What do you want to do?", List.of(
                "Go back and correct the values",
                "Replace the total with " + MoneyFormat.format(computed, r.getCurrency()),
                "Keep the printed total (for example a discount was applied)"));
        if (choice.startsWith("Replace")) {
            r.setTotalAmount(computed);
            return true;
        }
        return choice.startsWith("Keep");
    }
}
