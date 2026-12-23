package lsfusion.interop.form.print;

import lsfusion.base.BaseUtils;
import net.sf.jasperreports.engine.util.HtmlEditorKitMarkupProcessor;
import net.sf.jasperreports.engine.util.MarkupProcessor;
import net.sf.jasperreports.engine.util.MarkupProcessorFactory;

// the text of a report shows no images : JasperReports skips an <img> of an HTML markup, and the files the platform puts into it are skipped here
public class ReportHTMLMarkupProcessorFactory implements MarkupProcessorFactory {

    @Override
    public MarkupProcessor createMarkupProcessor() {
        MarkupProcessor processor = new HtmlEditorKitMarkupProcessor();
        return markup -> processor.convert(removeInlineFiles(markup));
    }

    private static String removeInlineFiles(String markup) {
        StringBuilder result = new StringBuilder();
        String[] parts = markup.split(BaseUtils.inlineFileSeparator, -1);
        for (int i = 0; i < parts.length; i += 2) // the odd parts are the files
            result.append(parts[i]);
        return result.toString();
    }
}
