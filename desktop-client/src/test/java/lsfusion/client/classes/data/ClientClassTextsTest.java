package lsfusion.client.classes.data;

import lsfusion.client.ClientResourceBundle;
import lsfusion.client.classes.ClientType;
import lsfusion.client.classes.data.link.ClientCustomStaticFormatLinkClass;
import org.junit.Test;

import java.text.ParseException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// A class of the desktop client is named by its own texts: these took the texts of the class next to them (#2045)
public class ClientClassTextsTest {

    // a whole number that cannot be read was said to be no Double
    @Test
    public void aWholeNumberNamesItselfInItsParseError() {
        assertParseError("logics.classes.can.not.be.converted.to.integer", ClientIntegerClass.instance);
        assertParseError("logics.classes.can.not.be.converted.to.long", ClientLongClass.instance);
    }

    // a link to a file with an extension was named as the file itself
    @Test
    public void aLinkToAFileWithAnExtensionIsNamedALink() {
        assertEquals(ClientResourceBundle.getString("logics.classes.static.format.link", "pdf"),
                new ClientCustomStaticFormatLinkClass("", new String[]{"pdf"}, false).toString());
    }

    // the error names the class in the words of the key; how it puts them after what was typed is not this test's
    private static void assertParseError(String key, ClientType type) {
        String error;
        try {
            error = "parsed as " + type.parseString("a");
        } catch (ParseException e) {
            error = e.getMessage();
        }
        assertTrue(error, error.endsWith(ClientResourceBundle.getString(key)));
    }
}
