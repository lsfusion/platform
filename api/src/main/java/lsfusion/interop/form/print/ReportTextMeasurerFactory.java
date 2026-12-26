package lsfusion.interop.form.print;

import net.sf.jasperreports.engine.JRCommonText;
import net.sf.jasperreports.engine.JasperReportsContext;
import net.sf.jasperreports.engine.fill.JRMeasuredText;
import net.sf.jasperreports.engine.fill.JRTextMeasurer;
import net.sf.jasperreports.engine.fill.TextMeasurer;
import net.sf.jasperreports.engine.fill.TextMeasurerFactory;
import net.sf.jasperreports.engine.util.JRStyledText;

// a report for PDF is laid out by the fonts it goes to PDF in : Java measures a font it does not find by one of its own, by which a text can
// take fewer lines, and the last ones, with no room for them, are lost
public class ReportTextMeasurerFactory extends TextMeasurerFactory {

    @Override
    public JRTextMeasurer createMeasurer(JasperReportsContext context, JRCommonText element) {
        ReportPdfFonts fonts = new ReportPdfFonts(context);
        return new TextMeasurer(context, element) {
            @Override
            public JRMeasuredText measure(JRStyledText text, int remainingTextStart, int availableStretchHeight, boolean indentFirstLine, boolean canOverflow) {
                return super.measure(fonts.replaceMissing(text), remainingTextStart, availableStretchHeight, indentFirstLine, canOverflow);
            }
        };
    }
}
