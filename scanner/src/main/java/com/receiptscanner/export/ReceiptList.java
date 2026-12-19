package com.receiptscanner.export;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import com.receiptscanner.model.Receipt;
import java.util.ArrayList;
import java.util.List;

/**
 * Wrapper used only for XML, so the file has a clear structure:
 * <pre>
 * &lt;receipts&gt;
 *   &lt;receipt&gt;...&lt;/receipt&gt;
 *   &lt;receipt&gt;...&lt;/receipt&gt;
 * &lt;/receipts&gt;
 * </pre>
 * The XML annotations stay here, so the model classes do not depend on XML.
 */
@JacksonXmlRootElement(localName = "receipts")
public class ReceiptList {

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "receipt")
    private List<Receipt> receipts = new ArrayList<>();

    /** Empty constructor, required by Jackson. */
    public ReceiptList() {
    }

    /**
     * Creates a wrapper around a list of receipts.
     *
     * @param receipts the receipts
     */
    public ReceiptList(List<Receipt> receipts) {
        setReceipts(receipts);
    }

    /**
     * Returns the receipts.
     *
     * @return the receipts
     */
    public List<Receipt> getReceipts() {
        return receipts;
    }

    /**
     * Replaces the receipts.
     *
     * @param receipts the receipts, may be {@code null}
     */
    public final void setReceipts(List<Receipt> receipts) {
        this.receipts = receipts == null ? new ArrayList<>() : new ArrayList<>(receipts);
    }
}
