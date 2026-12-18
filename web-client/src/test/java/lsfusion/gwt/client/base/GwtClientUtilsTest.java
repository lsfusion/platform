package lsfusion.gwt.client.base;

import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.view.MainFrame;

// What a filter's value gets of a text pasted into it
public class GwtClientUtilsTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    private String separator;

    @Override
    protected void gwtSetUp() {
        separator = MainFrame.matchSearchSeparator;
        MainFrame.matchSearchSeparator = ","; // the client's setting, as the server gives it
    }

    @Override
    protected void gwtTearDown() {
        MainFrame.matchSearchSeparator = separator;
    }

    // lines pasted - a column's values copied from a grid or a spreadsheet, its last line ended too - are as many
    // values, separated by the separator, each with the separator it holds escaped, as one value pasted has
    public void testPastedLinesAreSeparateValues() {
        assertEquals("milk,bread", GwtClientUtils.escapeSeparator("milk\nbread\n", GCompare.EQUALS, false));
        assertEquals("milk,bread", GwtClientUtils.escapeSeparator("milk\r\n\r\nbread\r\n", GCompare.EQUALS, false));
        assertEquals("1\\,5 l,bread", GwtClientUtils.escapeSeparator("1,5 l\nbread", GCompare.EQUALS, false));
        assertEquals("5\\%,a\\_b", GwtClientUtils.escapeSeparator("5%\na_b", GCompare.CONTAINS, false));

        assertEquals(GwtClientUtils.escapeSeparator("1,5 l", GCompare.MATCH, true), GwtClientUtils.escapeSeparator("1,5 l", GCompare.MATCH, false));
    }

    // a comparison that takes no separated values, '>', takes the lines as they are
    public void testPastedLinesAreOneValueWhereTheComparisonTakesNoSeparator() {
        assertEquals("milk\nbread", GwtClientUtils.escapeSeparator("milk\nbread", GCompare.GREATER, false));
    }

    // a multi-line value, a TEXT's, keeps the lines in one value
    public void testAMultiLineValueKeepsItsLines() {
        assertEquals("milk\nbread", GwtClientUtils.escapeSeparator("milk\nbread", GCompare.EQUALS, true));
    }

    // a value pasted onto the filter, not into its editor, is read so too, and a number is left as it is
    public void testAValuePastedOntoTheFilterIsReadSoToo() {
        assertEquals(PValue.getPValue("milk,bread"), PValue.escapeSeparator(PValue.getPValue("milk\nbread"), GCompare.EQUALS, false));
        assertEquals(PValue.getPValue(5), PValue.escapeSeparator(PValue.getPValue(5), GCompare.EQUALS, false));
    }
}
