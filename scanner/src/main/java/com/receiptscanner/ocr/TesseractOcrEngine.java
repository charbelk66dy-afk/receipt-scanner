package com.receiptscanner.ocr;

import com.receiptscanner.exception.OcrException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;
import javax.imageio.ImageIO;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

/**
 * OCR engine based on Tesseract, through the Tess4J library.
 * <p>
 * Before running OCR, the image is converted to grayscale and enlarged when
 * it is small, because Tesseract recognizes characters much better on large,
 * high-contrast images.
 */
public class TesseractOcrEngine extends AbstractOcrEngine {

    /** Folder that contains the language files, relative to the project. */
    public static final String DEFAULT_DATA_PATH = "tessdata";

    /**
     * Images narrower than this are enlarged before OCR. Small phone photos
     * of thermal receipts are read much better at 2400 pixels than at 1200.
     */
    private static final int MIN_WIDTH = 2400;

    /**
     * Page segmentation mode 4: "a single column of text of variable sizes",
     * which matches the layout of a receipt.
     */
    private static final int PAGE_SEG_MODE_SINGLE_COLUMN = 4;

    private static final Set<String> EXTENSIONS =
            Set.of("png", "jpg", "jpeg", "bmp", "tif", "tiff", "gif");

    private final ITesseract tesseract;

    /** Creates an engine that reads English using the "tessdata" folder. */
    public TesseractOcrEngine() {
        this(DEFAULT_DATA_PATH, "eng");
    }

    /**
     * Creates an engine with a specific language folder and language.
     *
     * @param dataPath folder containing the .traineddata files
     * @param language language code, for example "eng"
     * @throws IllegalStateException if the language file is missing
     */
    public TesseractOcrEngine(String dataPath, String language) {
        File languageFile = new File(dataPath, language + ".traineddata");
        if (!languageFile.isFile()) {
            throw new IllegalStateException("Language file not found: "
                    + languageFile.getAbsolutePath()
                    + ". Put " + language + ".traineddata in the " + dataPath + " folder.");
        }
        tesseract = new Tesseract();
        tesseract.setDatapath(dataPath);
        tesseract.setLanguage(language);
        tesseract.setPageSegMode(PAGE_SEG_MODE_SINGLE_COLUMN);
        tesseract.setVariable("user_defined_dpi", "300");
    }

    @Override
    protected Set<String> getSupportedExtensions() {
        return EXTENSIONS;
    }

    @Override
    protected String readText(File file) throws OcrException {
        BufferedImage image;
        try {
            image = ImageIO.read(file);
        } catch (IOException e) {
            throw new OcrException("Could not open the image " + file.getName(), e);
        }
        if (image == null) {
            throw new OcrException(file.getName() + " is not a valid image.");
        }
        try {
            return tesseract.doOCR(prepare(image));
        } catch (TesseractException e) {
            throw new OcrException("Tesseract failed on " + file.getName()
                    + ": " + e.getMessage(), e);
        }
    }

    /**
     * Converts the image to grayscale and enlarges it if it is too small.
     *
     * @param original the image as loaded from disk
     * @return an image better suited for OCR
     */
    private BufferedImage prepare(BufferedImage original) {
        double scale = original.getWidth() < MIN_WIDTH
                ? (double) MIN_WIDTH / original.getWidth() : 1.0;
        int width = (int) Math.round(original.getWidth() * scale);
        int height = (int) Math.round(original.getHeight() * scale);

        BufferedImage gray = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(original, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return gray;
    }

    @Override
    public String getName() {
        return "Tesseract";
    }
}
