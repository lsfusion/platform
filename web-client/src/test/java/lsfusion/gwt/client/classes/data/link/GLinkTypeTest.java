package lsfusion.gwt.client.classes.data.link;

import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.ClientMessages;

// A type of a link to a file is named by its own caption: the link to an XML file and the link to a table file took
// each other's (#2045)
public class GLinkTypeTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    public void testTheXMLAndTheTableLinkNameThemselves() {
        ClientMessages messages = ClientMessages.Instance.get();
        assertEquals(messages.typeXMLFileLinkCaption(), new GXMLLinkType().toString());
        assertEquals(messages.typeTableFileLinkCaption(), new GTableLinkType().toString());
    }
}
