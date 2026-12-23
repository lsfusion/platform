package lsfusion.gwt.client.form.property.cell.classes.view;

import com.google.gwt.dom.client.Element;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.view.RenderContext;

public class HTMLLinkCellRenderer extends HTMLBasedCellRenderer {
    public HTMLLinkCellRenderer(GPropertyDraw property) {
        super(property);
    }

    @Override
    public boolean renderContent(Element element, RenderContext renderContext) {
        return true;
    }

    @Override
    protected String getContentHTMLValue(PValue value) {
        String url = PValue.getLinkStringValue(value);
        return url != null ? "<iframe src=\"" + SafeHtmlUtils.htmlEscape(url) + "\" style=\"width:100%; height:100%;\" >Unfortunately this content could not be displayed</iframe>" : null;
    }
}