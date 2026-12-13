package lsfusion.gwt.client.form.property;

import com.google.gwt.dom.client.DivElement;
import com.google.gwt.dom.client.Document;
import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.classes.GActionType;
import lsfusion.gwt.client.classes.GClass;
import lsfusion.gwt.client.view.MainFrame;

// What the tooltip of a property or an action shows of it with the detailed info on
public class GPropertyDrawTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    // a property of this statement
    private static GPropertyDraw property(String script) {
        GPropertyDraw property = new GPropertyDraw();
        property.interfacesCaptions = new String[0];
        property.interfacesTypes = new GClass[0];
        property.script = script;
        return property;
    }
    // ... and an action
    private static GPropertyDraw action(String script) {
        GPropertyDraw action = property(script);
        action.valueType = GActionType.instance;
        return action;
    }

    // as the page shows it : the tooltip is HTML
    private static DivElement tooltip(GPropertyDraw property) {
        DivElement tooltip = Document.get().createDivElement();
        boolean showDetailedInfo = MainFrame.showDetailedInfo;
        MainFrame.showDetailedInfo = true;
        try {
            tooltip.setInnerHTML(property.getTooltip("Note"));
        } finally {
            MainFrame.showDetailedInfo = showDetailedInfo;
        }
        return tooltip;
    }

    private static int lineBreaks(DivElement tooltip) {
        return tooltip.getElementsByTagName("br").getLength();
    }

    // the statement of a property went into the tooltip's HTML as it was : a tag in it was built, an entity decoded, and
    // its lines ran into one
    public void testThePropertysStatementIsShownAsText() {
        String statement = "note 'Note' (Item i) = '<u>&copy;</u> ' + name(i) IF price(i) < limit() AND NOT hidden(i);";
        DivElement tooltip = tooltip(property(statement));
        assertTrue(tooltip.getInnerText(), tooltip.getInnerText().contains(statement));
        assertEquals(0, tooltip.getElementsByTagName("u").getLength());

        assertEquals(lineBreaks(tooltip) + 2, lineBreaks(tooltip(property("note 'Note' (Item i) =\n    name(i)\r\n    IF price(i) < limit();"))));
    }

    // an action's tooltip shows its statement too, as a property's - as text, line by line -, as the form's state gives
    // it (GFormState.writeDebugInfo)
    public void testTheActionsStatementIsShownAsText() {
        String statement = "touch 'Touch' (Item i) { note() <- '<u>&copy;</u> ' + name(i); }";
        DivElement tooltip = tooltip(action(statement));
        assertTrue(tooltip.getInnerText(), tooltip.getInnerText().contains(statement));
        assertEquals(0, tooltip.getElementsByTagName("u").getLength());

        assertEquals(lineBreaks(tooltip) + 2, lineBreaks(tooltip(action("touch 'Touch' (Item i) {\n    note() <- name(i);\r\n}"))));
    }
}
