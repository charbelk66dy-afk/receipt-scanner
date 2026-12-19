package com.receiptscanner.category;

import com.receiptscanner.model.Item;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Decides the expense category of an item (Groceries, Health, Transport...).
 * <p>
 * Different strategies can be plugged in: rules based on keywords and store
 * names, product information retrieved online, and so on. When a strategy
 * does not know an item, the user chooses the category and the strategy
 * learns the new rule so the question is not asked again.
 */
public interface CategorizationStrategy {

    /**
     * Finds the category of an item.
     *
     * @param item      the item to categorize
     * @param storeName the store the item was bought from (may help decide)
     * @return the category, or an empty Optional if no rule matches
     */
    Optional<String> categorize(Item item, String storeName);

    /**
     * Remembers a new rule chosen by the user.
     *
     * @param keyword  the word that identifies the item, for example "ZAATAR"
     * @param category the category to assign, for example "Groceries"
     */
    void learnRule(String keyword, String category);

    /**
     * Returns every category this strategy knows, to offer them to the user.
     *
     * @return the known categories
     */
    Set<String> getKnownCategories();

    /**
     * Describes the rules in use, one line per rule, to show them to the user.
     *
     * @return a readable description of each rule
     */
    List<String> describeRules();
}
