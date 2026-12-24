package lsfusion.base;

import lsfusion.base.file.RawFileData;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.junit.BeforeClass;
import org.junit.Test;

import javax.print.Doc;
import javax.print.DocFlavor;
import javax.print.DocPrintJob;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.HashPrintServiceAttributeSet;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.Pageable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PrintUtilsTest {
    private final static String PRINTER = "lsFusion PrintUtilsTest";
    private final static int GRAY = 127;
    private final static int WHITE = 255;

    // the page the test printer was given last, at 72 dpi
    private static BufferedImage printed;

    @BeforeClass
    public static void registerPrinter() {
        DocPrintJob job = (DocPrintJob) Proxy.newProxyInstance(PrintUtilsTest.class.getClassLoader(), new Class[]{DocPrintJob.class}, (proxy, method, args) -> {
            if (method.getName().equals("print"))
                print((Pageable) ((Doc) args[0]).getPrintData());
            return null;
        });
        PrintService printer = (PrintService) Proxy.newProxyInstance(PrintUtilsTest.class.getClassLoader(), new Class[]{PrintService.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getName": case "toString": return PRINTER;
                case "createPrintJob": return job;
                case "isDocFlavorSupported": return true;
                case "isAttributeCategorySupported": case "isAttributeValueSupported": return false;
                case "getAttributes": return new HashPrintServiceAttributeSet();
                case "equals": return proxy == args[0];
                case "hashCode": return System.identityHashCode(proxy);
                default: return null;
            }
        });
        PrintServiceLookup.registerService(printer);

        // printFile prints to the machine's default printer when it does not find the one it is given
        assertTrue(Arrays.asList(PrintServiceLookup.lookupPrintServices(DocFlavor.INPUT_STREAM.AUTOSENSE, null)).contains(printer));
    }

    private static void print(Pageable pageable) throws Exception {
        assertEquals(1, pageable.getNumberOfPages());
        printed = new BufferedImage((int) pageable.getPageFormat(0).getWidth(), (int) pageable.getPageFormat(0).getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = printed.createGraphics();
        pageable.getPrintable(0).print(graphics, pageable.getPageFormat(0), 0);
        graphics.dispose();
    }

    // #2078: a scan is not decoded at a resolution the paper does not need, which takes hundreds of megabytes
    @Test
    public void testScanIsSubsampled() throws IOException {
        printStripes(4960, 7016, BufferedImage.TYPE_BYTE_GRAY, PDRectangle.A4);
        assertPrinted(WHITE);
    }

    // #2078: the gray of a black-and-white scan is a pattern of its pixels
    @Test
    public void testBlackAndWhiteScanIsKept() throws IOException {
        printStripes(4960, 7016, BufferedImage.TYPE_BYTE_BINARY, PDRectangle.A4);
        assertPrinted(GRAY);
    }

    @Test
    public void testScanOfNeededResolutionIsKept() throws IOException {
        printStripes(2480, 3508, BufferedImage.TYPE_BYTE_GRAY, PDRectangle.A4);
        assertPrinted(GRAY);
    }

    // takes little memory at any resolution, and a barcode does not survive the subsampling
    @Test
    public void testSmallImageIsKept() throws IOException {
        printStripes(1200, 1200, BufferedImage.TYPE_BYTE_GRAY, new PDRectangle(144, 144));
        assertPrinted(GRAY);
    }

    // white even columns and black odd ones: gray when every pixel is read, white when every second one is
    private static void printStripes(int width, int height, int type, PDRectangle size) throws IOException {
        BufferedImage image = new BufferedImage(width, height, type);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        for (int x = 0; x < width; x += 2)
            graphics.fillRect(x, 0, 1, height);
        graphics.dispose();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(size);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.drawImage(LosslessFactory.createFromImage(document, image), 0, 0, size.getWidth(), size.getHeight());
            }
            document.save(out);
        }

        printed = null;
        PrintUtils.printFile(new RawFileData(out.toByteArray()), null, PRINTER, null, false);
    }

    private static void assertPrinted(int brightness) {
        assertEquals(brightness, new Color(printed.getRGB(printed.getWidth() / 2, printed.getHeight() / 2)).getGreen(), 30);
    }
}
