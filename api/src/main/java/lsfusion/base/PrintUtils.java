package lsfusion.base;

import com.google.common.base.Throwables;
import lsfusion.base.file.RawFileData;
import lsfusion.interop.form.print.ReportGenerator;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.printing.PDFPageable;
import org.apache.pdfbox.printing.PDFPrintable;
import org.apache.pdfbox.printing.Scaling;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.rendering.PageDrawer;
import org.apache.pdfbox.rendering.PageDrawerParameters;

import javax.print.DocFlavor;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.*;
import java.awt.geom.AffineTransform;
import java.awt.print.Book;
import java.awt.print.Pageable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static lsfusion.base.BaseUtils.nullEmpty;

public class PrintUtils {

    private static final int SCAN_DPI = 300;
    // a black-and-white scan shows gray by a pattern of pixels, which reading only some of them turns black or white
    private static final int BLACK_AND_WHITE_SCAN_DPI = 600;
    // the pixels of an A4 page at SCAN_DPI: a smaller image takes little memory, and a barcode in it needs every pixel
    private static final int MIN_SCAN_PIXELS = 2480 * 3508;

    public static void printFile(RawFileData fileData, String filePath, String printerName, String trayName, boolean duplex) {
        try {

            DocFlavor flavor = DocFlavor.INPUT_STREAM.AUTOSENSE;
            PrintRequestAttributeSet attributeSet = new HashPrintRequestAttributeSet();

            Map<String, String> printOptions = new HashMap<>();
            if(printerName != null) {
                String[] splitted = printerName.split(";");
                printerName = nullEmpty(splitted[0]);
                for(int i = 1; i < splitted.length; i++) {
                    String[] entry = splitted[i].split("=");
                    if(entry.length == 2) {
                        printOptions.put(entry[0], entry[1]);
                    }
                }
            }

            PrintService printer = PrintServiceLookup.lookupDefaultPrintService();
            if (printerName != null) {
                for (PrintService printService : PrintServiceLookup.lookupPrintServices(flavor, attributeSet)) {
                    if (printService.getName().equals(printerName)) {
                        printer = printService;
                        break;
                    }
                }
            }

            if (printer != null) {
                File file = null;
                try {
                    if (fileData != null) {
                        file = File.createTempFile("print", ".pdf");
                        fileData.write(file);
                    } else {
                        file = new File(filePath);
                    }

                    try (PDDocument document = PDDocument.load(file)) {
                        PrinterJob job = PrinterJob.getPrinterJob();
                        job.setPageable(getPageable(document));
                        job.setPrintService(printer);

                        HashPrintRequestAttributeSet attrSet = new HashPrintRequestAttributeSet();

                        String sidesValue = printOptions.getOrDefault(ReportGenerator.SIDES_PROPERTY_NAME, duplex ? "two-sided-long-edge" : null);
                        Sides sides = ReportGenerator.SIDES_VALUES.get(sidesValue);
                        if (sides != null) {
                            attrSet.add(sides);
                        }

                        String trayValue = printOptions.getOrDefault(ReportGenerator.TRAY_PROPERTY_NAME, trayName);
                        Media media = getTray(printer, trayValue);
                        if (media != null) {
                            attrSet.add(media);
                        }

                        String sheetCollateValue = printOptions.get(ReportGenerator.SHEET_COLLATE_PROPERTY_NAME);
                        if ("true".equals(sheetCollateValue)) {
                            attrSet.add(SheetCollate.COLLATED);
                        } else if ("false".equals(sheetCollateValue)) {
                            attrSet.add(SheetCollate.UNCOLLATED);
                        }

                        String copiesValue = printOptions.get("copies");
                        if(copiesValue != null) {
                            Integer copies = Integer.parseInt(copiesValue);
                            if(copies > 0) {
                                attrSet.add(new Copies(copies));
                            }
                        }

                        job.print(attrSet);
                    }

                } finally {
                    if (fileData != null) {
                        BaseUtils.safeDelete(file);
                    }
                }
            }
        } catch (PrinterException | IOException e) {
            throw Throwables.propagate(e);
        }
    }

    // PDFBox decodes an image at its full size and copies it for the printer, which for a scan of 600 dpi takes hundreds
    // of megabytes, so only every n-th pixel of a scan is read. Rasterizing the page at a given dpi, which PDFPageable
    // offers, would turn its text into an image too
    private static Pageable getPageable(PDDocument document) {
        PDFRenderer renderer = new PDFRenderer(document) {
            @Override
            protected PageDrawer createPageDrawer(PageDrawerParameters parameters) throws IOException {
                return new PageDrawer(parameters) {
                    @Override
                    protected int getSubsampling(PDImage image, AffineTransform at) {
                        double pixels = (double) image.getWidth() * image.getHeight();
                        if (pixels <= MIN_SCAN_PIXELS)
                            return 1;
                        double dpi = 72 * Math.sqrt(pixels / Math.abs(at.getDeterminant())); // at maps the image to points
                        int scanDpi = image.getBitsPerComponent() == 1 ? BLACK_AND_WHITE_SCAN_DPI : SCAN_DPI;
                        return Math.max(1, (int) Math.round(dpi / scanDpi));
                    }
                };
            }
        };
        PDFPrintable printable = new PDFPrintable(document, Scaling.ACTUAL_SIZE, false, 0, true, renderer);
        printable.setSubsamplingAllowed(true);

        // PDFPageable takes no renderer of ours and is final
        PDFPageable pageable = new PDFPageable(document);
        Book book = new Book();
        for (int i = 0; i < pageable.getNumberOfPages(); i++)
            book.append(printable, pageable.getPageFormat(i));
        return book;
    }

    private static Media getTray(PrintService printer, String trayName) {
        if(trayName != null) {
            Media[] supportedMedia = (Media[]) printer.getSupportedAttributeValues(Media.class, DocFlavor.SERVICE_FORMATTED.PAGEABLE, null);
            if (supportedMedia != null) {
                for (Media media : supportedMedia) {
                    if (media instanceof MediaTray) {
                        if (media.toString().equals(trayName)) {
                            return media;
                        }
                    }
                }
            }
        }
        return null;
    }
}
