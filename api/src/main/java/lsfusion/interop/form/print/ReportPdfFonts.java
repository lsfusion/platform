package lsfusion.interop.form.print;

import net.sf.jasperreports.engine.JasperReportsContext;
import net.sf.jasperreports.engine.base.JRBaseFont;
import net.sf.jasperreports.engine.fonts.FontUtil;
import net.sf.jasperreports.engine.util.JRStyledText;
import net.sf.jasperreports.engine.util.Pair;

import java.awt.font.TextAttribute;
import java.text.AttributedCharacterIterator.Attribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// the fonts a report goes to PDF in : one that is not among the report fonts (ReportFontExtensionsRegistry) gives way to the report font the
// template names for PDF, DejaVu Sans by default. JasperReports leaves that name to the PDF library, which knows the fonts of the system and
// not the platform's : without it there the print fails, with it the text loses its bold and italic and the letters outside its encoding
public class ReportPdfFonts {

    private final FontUtil fontUtil;
    private final Map<Pair<String, Locale>, Boolean> reportFonts = new HashMap<>(); // looking for a font can go through all the fonts of the system

    public ReportPdfFonts(JasperReportsContext context) {
        fontUtil = FontUtil.getInstance(context);
    }

    private boolean isReportFont(String fontName, Locale locale) {
        return reportFonts.computeIfAbsent(new Pair<>(fontName, locale), font -> fontUtil.getFontInfo(fontName, locale) != null);
    }

    private boolean isMissing(Map<Attribute, Object> attributes, Locale locale) {
        String fontName = (String) attributes.get(TextAttribute.FAMILY);
        return fontName != null && !isReportFont(fontName, locale);
    }

    public Map<Attribute, Object> replaceMissing(Map<Attribute, Object> attributes, Locale locale) {
        if (isMissing(attributes, locale)) {
            String pdfFontName = new JRBaseFont(attributes).getPdfFontName();
            if (isReportFont(pdfFontName, locale)) { // one as Helvetica, which PDF itself has, stays JasperReports' to find
                attributes = new HashMap<>(attributes); // the texts of an element share the map
                attributes.put(TextAttribute.FAMILY, pdfFontName);
            }
        }
        return attributes;
    }

    public JRStyledText replaceMissing(JRStyledText text) {
        Locale locale = text.getLocale();
        if (text.getRuns().stream().noneMatch(run -> isMissing(run.attributes, locale)))
            return text;

        List<JRStyledText.Run> runs = new ArrayList<>(); // each with all the attributes of its part : a run of a markup has only those it changes
        text.consumeText((start, end, attributes, part) -> runs.add(new JRStyledText.Run(replaceMissing(attributes, locale), start, end)));
        Map<Attribute, Object> globalAttributes = replaceMissing(text.getGlobalAttributes(), locale);
        if (text.getRuns().size() > 1) // JasperReports measures a text of one run in another way, so a markup keeps the run of the whole text
            runs.add(new JRStyledText.Run(globalAttributes, 0, text.length()));
        return new JRStyledText(locale, text.getText(), globalAttributes, runs);
    }
}
