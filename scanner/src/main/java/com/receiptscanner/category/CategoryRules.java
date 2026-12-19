package com.receiptscanner.category;

import java.util.Map;
import java.util.TreeMap;

/**
 * The categorization rules, as saved in the rules.json file.
 * <ul>
 * <li>store rules: a word in the store name decides the category of every
 * item bought there (CAFE gives Restaurants, PHARMACY gives Health)</li>
 * <li>keyword rules: a word in the item name decides its category
 * (MILK gives Groceries, TAXI gives Transport)</li>
 * </ul>
 * Keys are stored in upper case. {@link TreeMap} keeps them sorted, so the
 * JSON file stays easy to read.
 */
public class CategoryRules {

    private Map<String, String> storeRules = new TreeMap<>();
    private Map<String, String> keywordRules = new TreeMap<>();

    /** Empty constructor, required by Jackson. */
    public CategoryRules() {
    }

    /**
     * Returns the rules based on the store name.
     *
     * @return word in the store name mapped to a category
     */
    public Map<String, String> getStoreRules() {
        return storeRules;
    }

    /**
     * Replaces the store rules (used by Jackson when loading the file).
     *
     * @param storeRules the new store rules
     */
    public void setStoreRules(Map<String, String> storeRules) {
        this.storeRules = normalize(storeRules);
    }

    /**
     * Returns the rules based on a keyword in the item name.
     *
     * @return keyword mapped to a category
     */
    public Map<String, String> getKeywordRules() {
        return keywordRules;
    }

    /**
     * Replaces the keyword rules (used by Jackson when loading the file).
     *
     * @param keywordRules the new keyword rules
     */
    public void setKeywordRules(Map<String, String> keywordRules) {
        this.keywordRules = normalize(keywordRules);
    }

    /**
     * Builds the rules used the first time the program runs.
     *
     * @return a small set of useful default rules
     */
    public static CategoryRules defaults() {
        CategoryRules rules = new CategoryRules();
        rules.storeRules.put("CAFE", "Restaurants");
        rules.storeRules.put("RESTAURANT", "Restaurants");
        rules.storeRules.put("PHARMACY", "Health");
        rules.keywordRules.put("MILK", "Groceries");
        rules.keywordRules.put("BREAD", "Groceries");
        rules.keywordRules.put("EGGS", "Groceries");
        rules.keywordRules.put("PANADOL", "Health");
        rules.keywordRules.put("TAXI", "Transport");
        rules.keywordRules.put("FUEL", "Transport");
        rules.keywordRules.put("ELECTRICITY", "Utilities");
        return rules;
    }

    /**
     * Copies a map with upper-case, trimmed keys, ignoring empty entries.
     *
     * @param source the map read from the file, may be {@code null}
     * @return a sorted, clean copy
     */
    private static Map<String, String> normalize(Map<String, String> source) {
        Map<String, String> clean = new TreeMap<>();
        if (source != null) {
            source.forEach((key, value) -> {
                if (key != null && !key.isBlank() && value != null && !value.isBlank()) {
                    clean.put(key.trim().toUpperCase(), value.trim());
                }
            });
        }
        return clean;
    }
}
