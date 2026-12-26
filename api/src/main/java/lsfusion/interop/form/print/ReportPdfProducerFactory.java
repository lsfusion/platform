package lsfusion.interop.form.print;

import com.lowagie.text.Font;
import net.sf.jasperreports.export.pdf.PdfProducer;
import net.sf.jasperreports.export.pdf.PdfProducerContext;
import net.sf.jasperreports.export.pdf.classic.ClassicPdfProducer;
import net.sf.jasperreports.export.pdf.classic.ClassicPdfProducerFactory;

import java.text.AttributedCharacterIterator.Attribute;
import java.util.Locale;
import java.util.Map;

public class ReportPdfProducerFactory extends ClassicPdfProducerFactory {

    @Override
    public PdfProducer createProducer(PdfProducerContext context) {
        ReportPdfFonts fonts = new ReportPdfFonts(context.getJasperReportsContext());
        return new ClassicPdfProducer(context) {
            @Override
            public Font getFont(Map<Attribute, Object> attributes, Locale locale) {
                return super.getFont(fonts.replaceMissing(attributes, locale), locale);
            }
        };
    }
}
