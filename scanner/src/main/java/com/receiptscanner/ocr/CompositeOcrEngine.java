package com.receiptscanner.ocr;

import com.receiptscanner.exception.OcrException;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Chooses the right OCR engine for each file, based on the file type.
 * <p>
 * It is itself an {@link OcrEngine}, so the rest of the program uses it like
 * any other engine: images go to Tesseract, .txt files go to the text reader.
 * New engines can be registered without changing the calling code.
 */
public class CompositeOcrEngine implements OcrEngine {

    private final List<OcrEngine> engines = new ArrayList<>();

    /**
     * Creates a composite engine from a list of engines, tried in order.
     *
     * @param engines the engines to use; at least one
     * @throws IllegalArgumentException if no engine is given
     */
    public CompositeOcrEngine(List<OcrEngine> engines) {
        if (engines == null || engines.isEmpty()) {
            throw new IllegalArgumentException("At least one OCR engine is required.");
        }
        this.engines.addAll(engines);
    }

    @Override
    public String extractText(File file) throws OcrException {
        if (file == null || !file.exists()) {
            throw new OcrException("File not found: " + (file == null ? "(none)" : file.getPath()));
        }
        if (file.isDirectory()) {
            throw new OcrException("This is a folder, not a file: " + file.getPath());
        }
        for (OcrEngine engine : engines) {
            if (engine.supports(file)) {
                return engine.extractText(file);
            }
        }
        String name = (file == null) ? "(none)" : file.getName();
        throw new OcrException("Unsupported file type: " + name
                + ". Use an image (png, jpg...) or a .txt receipt.");
    }

    @Override
    public boolean supports(File file) {
        return engines.stream().anyMatch(e -> e.supports(file));
    }

    @Override
    public String getName() {
        return engines.stream().map(OcrEngine::getName)
                .collect(Collectors.joining(" + "));
    }
}
