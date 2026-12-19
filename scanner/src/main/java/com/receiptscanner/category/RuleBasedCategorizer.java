package com.receiptscanner.category;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.receiptscanner.model.Item;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Categorizes items with rules saved in a JSON file (data/rules.json).
 * <ol>
 * <li>Store rules are checked first: everything bought at a pharmacy is Health.</li>
 * <li>Then keyword rules: an item whose name contains MILK is Groceries.
 * Longer keywords are tried first, so "ORANGE JUICE" wins over "ORANGE".</li>
 * </ol>
 * When the user categorizes an unknown item, {@link #learnRule(String, String)}
 * adds the rule and saves the file immediately, so the question is never
 * asked again, even after the program is restarted.
 */
public class RuleBasedCategorizer implements CategorizationStrategy {

    /** Categories always offered to the user, in this order. */
    public static final List<String> DEFAULT_CATEGORIES = List.of(
            "Groceries", "Restaurants", "Transport", "Health",
            "Utilities", "Shopping", "Entertainment", "Other");

    private final Path rulesFile;
    private final ObjectMapper mapper;
    private CategoryRules rules;

    /**
     * Loads the rules from the given file, or creates it with default rules
     * if it does not exist yet.
     *
     * @param rulesFile the JSON file holding the rules
     * @throws IOException if the file exists but cannot be read or is invalid
     */
    public RuleBasedCategorizer(Path rulesFile) throws IOException {
        if (rulesFile == null) {
            throw new IllegalArgumentException("A rules file is required.");
        }
        this.rulesFile = rulesFile;
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        if (Files.exists(rulesFile)) {
            this.rules = mapper.readValue(rulesFile.toFile(), CategoryRules.class);
        } else {
            this.rules = CategoryRules.defaults();
            save();
        }
    }

    @Override
    public Optional<String> categorize(Item item, String storeName) {
        if (item == null) {
            return Optional.empty();
        }
        if (storeName != null) {
            Optional<String> byStore = findMatch(storeName, rules.getStoreRules());
            if (byStore.isPresent()) {
                return byStore;
            }
        }
        return findMatch(item.getName(), rules.getKeywordRules());
    }

    @Override
    public void learnRule(String keyword, String category) {
        if (keyword == null || keyword.isBlank() || category == null || category.isBlank()) {
            throw new IllegalArgumentException("Keyword and category cannot be empty.");
        }
        rules.getKeywordRules().put(keyword.trim().toUpperCase(), category.trim());
        try {
            save();
        } catch (IOException e) {
            throw new UncheckedIOException("The rule was kept for this session but could not "
                    + "be saved to " + rulesFile, e);
        }
    }

    @Override
    public Set<String> getKnownCategories() {
        Set<String> categories = new LinkedHashSet<>(DEFAULT_CATEGORIES);
        categories.addAll(rules.getStoreRules().values());
        categories.addAll(rules.getKeywordRules().values());
        return categories;
    }

    @Override
    public List<String> describeRules() {
        List<String> lines = new ArrayList<>();
        rules.getStoreRules().forEach((word, category) ->
                lines.add(String.format("Store   %-14s -> %s", word, category)));
        rules.getKeywordRules().forEach((word, category) ->
                lines.add(String.format("Keyword %-14s -> %s", word, category)));
        return lines;
    }

    /**
     * Returns the store rules, read-only, for display.
     *
     * @return word in the store name mapped to a category
     */
    public Map<String, String> getStoreRules() {
        return Collections.unmodifiableMap(rules.getStoreRules());
    }

    /**
     * Returns the keyword rules, read-only, for display.
     *
     * @return keyword mapped to a category
     */
    public Map<String, String> getKeywordRules() {
        return Collections.unmodifiableMap(rules.getKeywordRules());
    }

    /**
     * Returns the file where the rules are saved.
     *
     * @return the rules file
     */
    public Path getRulesFile() {
        return rulesFile;
    }

    /**
     * Finds the category of the longest rule key contained in the text as a
     * whole word ("MILK" matches "MILK 1L" but not "MILKSHAKE").
     *
     * @param text  the store or item name
     * @param table the rules to use
     * @return the category, or empty if no rule matches
     */
    private Optional<String> findMatch(String text, Map<String, String> table) {
        String upper = text.toUpperCase();
        return table.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .filter(key -> Pattern.compile("\\b" + Pattern.quote(key) + "\\b")
                        .matcher(upper).find())
                .findFirst()
                .map(table::get);
    }

    /**
     * Writes the rules to the JSON file, creating its folder if needed.
     *
     * @throws IOException if the file cannot be written
     */
    private void save() throws IOException {
        Path parent = rulesFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        mapper.writeValue(rulesFile.toFile(), rules);
    }
}
