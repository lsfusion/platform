package lsfusion.interop.form.print;

import com.lowagie.text.Font;
import net.sf.jasperreports.engine.export.AbstractPdfTextRenderer;
import net.sf.jasperreports.engine.util.JRStyledText;
import net.sf.jasperreports.export.pdf.PdfProducer;
import net.sf.jasperreports.export.pdf.PdfProducerContext;
import net.sf.jasperreports.export.pdf.PdfTextRendererContext;
import net.sf.jasperreports.export.pdf.classic.ClassicPdfProducer;
import net.sf.jasperreports.export.pdf.classic.ClassicPdfProducerFactory;

import java.text.AttributedCharacterIterator.Attribute;
import java.util.Collections;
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

            @Override
            public AbstractPdfTextRenderer getTextRenderer(PdfTextRendererContext textContext) { // a text with tabs or indents is broken into lines by its fonts
                JRStyledText text = textContext.getStyledText();
                JRStyledText replaced = fonts.replaceMissing(text);
                if (replaced != text) { // the exporter goes on with the text it has given, so the runs are changed in that one
                    text.getRuns().forEach(run -> run.attributes = Collections.emptyMap());
                    replaced.getRuns().forEach(text::addRun);
                }
                return super.getTextRenderer(textContext);
            }
        };
    }
}
