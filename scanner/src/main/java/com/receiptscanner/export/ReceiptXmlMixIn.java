package com.receiptscanner.export;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.receiptscanner.model.Item;
import java.util.List;

/**
 * Jackson "mix-in" that tells the XML mapper how to name the items of a
 * receipt: {@code <items><item>...</item></items>} instead of the default
 * {@code <items><items>...</items></items>}.
 * <p>
 * A mix-in adds annotations to a class from the outside, so the model class
 * {@code Receipt} stays free of any XML-specific code.
 */
abstract class ReceiptXmlMixIn {

    /**
     * Matches {@code Receipt.getItems()} and renames its XML elements.
     *
     * @return the items
     */
    @JacksonXmlElementWrapper(localName = "items")
    @JacksonXmlProperty(localName = "item")
    abstract List<Item> getItems();
}
