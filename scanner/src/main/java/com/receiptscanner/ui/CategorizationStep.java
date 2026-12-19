package com.receiptscanner.ui;

import com.receiptscanner.category.CategorizationStrategy;
import com.receiptscanner.model.Item;
import com.receiptscanner.model.Receipt;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Assigns a category to every item of a receipt.
 * <p>
 * Items known by the categorization strategy are categorized automatically.
 * For an unknown item, the user picks a category (or creates one) and the
 * keyword to remember, and the strategy learns the new rule.
 */
public class CategorizationStep {

    private static final String NEW_CATEGORY = "+ New category...";

    private final CategorizationStrategy strategy;
    private final ConsoleIO io;

    /**
     * Creates the step.
     *
     * @param strategy decides the categories and learns new rules
     * @param io       used to ask the user about unknown items
     */
    public CategorizationStep(CategorizationStrategy strategy, ConsoleIO io) {
        if (strategy == null || io == null) {
            throw new IllegalArgumentException("A strategy and a console are required.");
        }
        this.strategy = strategy;
        this.io = io;
    }

    /**
     * Categorizes every item of the receipt, asking the user when needed.
     *
     * @param receipt the receipt; its items get their category set
     */
    public void categorizeAll(Receipt receipt) {
        System.out.println("\nCategorizing " + receipt.getItems().size() + " items...");
        for (Item item : receipt.getItems()) {
            Optional<String> found = strategy.categorize(item, receipt.getStoreName());
            if (found.isPresent()) {
                item.setCategory(found.get());
                System.out.println("  " + item.getName() + " -> " + found.get());
            } else {
                System.out.println("  " + item.getName() + " -> ? no rule matches");
                item.setCategory(askCategory(item));
            }
        }
    }

    /**
     * Asks the user for the category of an unknown item and teaches the rule.
     *
     * @param item the unknown item
     * @return the category chosen
     */
    private String askCategory(Item item) {
        List<String> options = new ArrayList<>(strategy.getKnownCategories());
        options.add(NEW_CATEGORY);
        String category = io.choose("Choose a category for " + item.getName() + ":", options);
        if (category.equals(NEW_CATEGORY)) {
            category = io.readText("Name of the new category", null);
        }
        if (!item.hasReadableName()) {
            // The real name is unknown, so a rule would wrongly match every
            // future unreadable item: no rule is learned.
            System.out.println("  No rule saved: rename the item in the review to teach a rule.");
            return category;
        }
        String keyword = readKeyword(item.getName());
        try {
            strategy.learnRule(keyword, category);
            System.out.println("  Rule saved: " + keyword.toUpperCase() + " -> " + category);
        } catch (UncheckedIOException e) {
            System.out.println("  Warning: " + e.getMessage());
        }
        return category;
    }

    /**
     * Asks for the keyword of the new rule. Rules match whole words of item
     * names, so a keyword that is not a word of this item's name (for example
     * "CEREAL" for "POPPINS") will not match this item again: the user is
     * warned and decides whether to keep it for future items.
     *
     * @param itemName the name of the item being categorized
     * @return the keyword to save
     */
    private String readKeyword(String itemName) {
        String suggestion = suggestKeyword(itemName);
        while (true) {
            String keyword = io.readText("Keyword to remember for next time", suggestion).trim();
            String pattern = "(?i).*\\b" + Pattern.quote(keyword) + "\\b.*";
            if (itemName.matches(pattern)) {
                return keyword;
            }
            System.out.println("  Note: \"" + keyword.toUpperCase() + "\" is not a word of \"" + itemName
                    + "\", so it will not recognize this item next time;");
            System.out.println("  it will only match future items whose name contains it.");
            if (io.confirm("  Save this keyword anyway?")) {
                return keyword;
            }
        }
    }

    /**
     * Suggests the first word of the item name as keyword ("ZAATAR MIX" gives
     * "ZAATAR"), since it is usually the most meaningful one.
     *
     * @param name the item name
     * @return the suggested keyword
     */
    private String suggestKeyword(String name) {
        String first = name.trim().split("\\s+")[0].replaceAll("[^A-Za-z]", "");
        return first.length() >= 3 ? first.toUpperCase() : name.trim().toUpperCase();
    }
}
