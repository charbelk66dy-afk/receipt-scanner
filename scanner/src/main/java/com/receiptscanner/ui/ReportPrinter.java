package com.receiptscanner.ui;

import com.receiptscanner.report.ExpenseReport;
import com.receiptscanner.util.MoneyFormat;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Prints an expense report in the console as a table with a small bar chart.
 */
public class ReportPrinter {

    private static final int BAR_WIDTH = 25;

    /**
     * Prints the report.
     *
     * @param report the report to print
     */
    public void print(ExpenseReport report) {
        String period = (report.getFrom() == null ? "beginning" : report.getFrom().format(ConsoleIO.DATE_FORMAT))
                + " to " + (report.getTo() == null ? "today" : report.getTo().format(ConsoleIO.DATE_FORMAT));
        System.out.println();
        System.out.println("=== Expenses " + report.getGroupBy().toString().toLowerCase()
                + " in " + report.getCurrency() + " (" + period + ") ===");
        if (report.getTotals().isEmpty()) {
            System.out.println("No receipts in this period.");
            report.getNotes().forEach(n -> System.out.println("Note: " + n));
            return;
        }
        BigDecimal max = report.getTotals().values().stream()
                .max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        for (Map.Entry<String, BigDecimal> e : report.getTotals().entrySet()) {
            System.out.printf("%-20s %14s %6s  %s%n", shorten(e.getKey()),
                    MoneyFormat.format(e.getValue(), report.getCurrency()),
                    percent(e.getValue(), report.getGrandTotal()), bar(e.getValue(), max));
        }
        System.out.println("-------------------------------------------------------------");
        int count = report.getReceiptCount();
        System.out.printf("%-20s %14s  (%d %s)%n", "TOTAL",
                MoneyFormat.withCurrency(report.getGrandTotal(), report.getCurrency()),
                count, count == 1 ? "receipt" : "receipts");
        report.getNotes().forEach(n -> System.out.println("Note: " + n));
    }

    /**
     * Builds the share of a value in the total, for example "42.5%".
     *
     * @param value the value
     * @param total the total
     * @return the percentage as text
     */
    private static String percent(BigDecimal value, BigDecimal total) {
        if (total.signum() == 0) {
            return "";
        }
        return value.multiply(BigDecimal.valueOf(100))
                .divide(total, 1, RoundingMode.HALF_UP) + "%";
    }

    /**
     * Draws a bar proportional to the value.
     *
     * @param value the value
     * @param max   the largest value of the report
     * @return a bar made of '#' characters
     */
    private static String bar(BigDecimal value, BigDecimal max) {
        int length = max.signum() == 0 ? 0 : value.multiply(BigDecimal.valueOf(BAR_WIDTH))
                .divide(max, 0, RoundingMode.HALF_UP).intValue();
        return "#".repeat(Math.max(length, value.signum() > 0 ? 1 : 0));
    }

    /**
     * Cuts a group name that is too long for the table.
     *
     * @param text the name
     * @return the name, at most 20 characters
     */
    private static String shorten(String text) {
        return text.length() <= 20 ? text : text.substring(0, 17) + "...";
    }
}
