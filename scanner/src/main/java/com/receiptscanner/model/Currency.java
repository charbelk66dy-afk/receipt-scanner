package com.receiptscanner.model;

/**
 * The currencies the application can detect on a receipt and convert between.
 * <p>
 * Each constant knows its ISO code and the symbols that may appear on a
 * printed receipt, so that currency detection does not need hard-coded
 * strings elsewhere in the program.
 */
public enum Currency {

    /** United States dollar. */
    USD("US Dollar", "$", "USD", "US$"),
    /** Euro. */
    EUR("Euro", "€", "EUR", "EURO"),
    /** Lebanese pound. */
    LBP("Lebanese Pound", "L.L.", "LBP", "LL", "L.L");

    private final String displayName;
    private final String[] symbols;

    Currency(String displayName, String... symbols) {
        this.displayName = displayName;
        this.symbols = symbols;
    }

    /**
     * Returns a human-readable name, for example "US Dollar".
     *
     * @return the display name of the currency
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns a copy of the symbols and codes that identify this currency.
     *
     * @return the symbols printed on receipts for this currency
     */
    public String[] getSymbols() {
        return symbols.clone();
    }

    /**
     * Finds a currency from its ISO code, ignoring case and spaces.
     *
     * @param code an ISO code such as "usd" or "EUR"
     * @return the matching currency
     * @throws IllegalArgumentException if the code is not supported
     */
    public static Currency fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Currency code is empty.");
        }
        try {
            return Currency.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unsupported currency: " + code
                    + " (supported: USD, EUR, LBP)");
        }
    }
}
