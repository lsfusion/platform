package lsfusion.gwt.client.form.object;

import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.classes.GObjectType;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GDateTimeType;
import lsfusion.gwt.client.classes.data.GDateType;
import lsfusion.gwt.client.classes.data.GDoubleType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GLongType;
import lsfusion.gwt.client.classes.data.GNumericType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GTimeType;
import lsfusion.gwt.client.form.property.cell.classes.GDateDTO;
import lsfusion.gwt.client.form.property.cell.classes.GDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GNumericDTO;
import lsfusion.gwt.client.form.property.cell.classes.GTimeDTO;

import java.io.Serializable;

// A row's key as the page writes it (toKeyString) and read back within its group (fromKeyString): each object's value
// as its type writes it exactly, in no locale, and reads it back - of a custom class its id, a number as JS writes it, a
// date or a time in ISO with its seconds and milliseconds, a string as it is -, the parts joined by '|', a '|' or a '%'
// within a part escaped
public class GGroupObjectValueTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override protected void gwtSetUp() { JsniTestSupport.installDates(); }

    private final GGroupObject group = new GGroupObject();
    private final GForm form = new GForm(); // the group, whose objects' types a key is written by
    {
        form.groupObjects.add(group);
    }

    private void object(int id, GType type) {
        group.objects.add(new GObject(group, "o" + id, id, "o" + id, type));
    }

    // a date whose DTO's toString fails, as its `assert false` makes it where assertions are on - not in these tests (no
    // -ea in gwt.args), and its text there is the ISO one, so the failure is said here
    private static GDateDTO date(int year, int month, int day) {
        return new GDateDTO(year, month, day) {
            @Override
            public String toString() {
                throw new AssertionError("a date's DTO is no text of it");
            }
        };
    }

    // what a key read back gives the object at an index: its value, as the server takes it
    private static Serializable unread(GGroupObjectValue key, int index) {
        return ((GUnreadObject) key.getValue(index)).value;
    }

    // a row of objects of every class a key reads back
    private GGroupObjectValue everyClassRow() {
        object(10, GObjectType.instance);
        object(11, GIntegerType.instance);
        object(12, GLongType.instance);
        object(13, new GStringType());
        object(14, GDateType.instance);
        object(15, GDoubleType.instance);
        object(16, GTimeType.instance);
        object(17, GDateTimeType.instance);
        object(18, new GNumericType());
        return new GGroupObjectValueBuilder()
                .put(10, new GCustomObjectValue(31228, 5L))
                .put(11, 250)
                .put(12, 5000000000L)
                .put(13, "a|b:c")
                .put(14, date(2026, 3, 5))
                .put(15, 1.5)
                .put(16, new GTimeDTO(12, 30, 0, 0))
                .put(17, new GDateTimeDTO(2026, 3, 5, 12, 30, 0, 250))
                .put(18, new GNumericDTO(12.25))
                .toGroupObjectValue();
    }

    public void testARowsKeyWritesEachValueAsItsTypeWritesItExactly() {
        assertEquals("31228|250|5000000000|a%7Cb:c|2026-03-05|1.5|12:30:00.000|2026-03-05T12:30:00.250|12.25",
                everyClassRow().toKeyString(form));
    }

    // ... and reads back to its values
    public void testARowsKeyReadsBackToItsValues() {
        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, everyClassRow().toKeyString(form));
        assertNotNull(read);
        assertEquals(31228L, unread(read, 0));
        assertEquals(250, unread(read, 1));
        assertEquals(5000000000L, unread(read, 2));
        assertEquals("a|b:c", unread(read, 3));
        assertEquals(new GDateDTO(2026, 3, 5), unread(read, 4));
        assertEquals(1.5, unread(read, 5));
        assertEquals(new GTimeDTO(12, 30, 0, 0), unread(read, 6));
        assertEquals(new GDateTimeDTO(2026, 3, 5, 12, 30, 0, 250), unread(read, 7));
        assertEquals(new GNumericDTO(12.25), unread(read, 8));
    }

    // ... and read as its type reads it, coerced as a paste or an agent's value is: another spelling of a value names
    // its row, an integer's 1.25 the row of 1; a text of no value names none
    public void testAValueIsReadAsItsTypeReadsIt() {
        object(11, GIntegerType.instance);

        assertEquals(250, unread(GGroupObjectValue.fromKeyString(group, "250"), 0));
        assertEquals(250, unread(GGroupObjectValue.fromKeyString(group, "250.0"), 0));
        assertEquals(250, unread(GGroupObjectValue.fromKeyString(group, "+250"), 0));
        assertEquals(1, unread(GGroupObjectValue.fromKeyString(group, "1.25"), 0));
        assertNull(GGroupObjectValue.fromKeyString(group, "many"));
    }

    // ... and a number only finite: NaN and an infinity are no value of a number class
    public void testANumberIsReadOnlyFinite() {
        object(15, GDoubleType.instance);

        assertNotNull(GGroupObjectValue.fromKeyString(group, "1.5"));
        assertNull(GGroupObjectValue.fromKeyString(group, "NaN"));
        assertNull(GGroupObjectValue.fromKeyString(group, "Infinity"));
    }

    // a part's '|' and '%' escaped, a lone '%' being a null: the key is cut by '|' alone, and a part decoded as a URL's
    // part is, part for object
    public void testAPartIsEscapedSoTheKeyIsCutByABar() {
        object(13, new GStringType());
        object(20, new GStringType());
        GGroupObjectValue row = new GGroupObjectValueBuilder().put(13, "a|b%c").put(20, "n").toGroupObjectValue();

        assertEquals("a%7Cb%25c|n", row.toKeyString(form));
        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, "a%7Cb%25c|n");
        assertNotNull(read);
        assertEquals("a|b%c", unread(read, 0));
        assertEquals("n", unread(read, 1));
        GGroupObjectValue other = GGroupObjectValue.fromKeyString(group, "a%7cb%25c|%6e"); // escapes spelled otherwise
        assertEquals("a|b%c", unread(other, 0));
        assertEquals("n", unread(other, 1));
        assertEquals("a%b", unread(GGroupObjectValue.fromKeyString(group, "a%b|x"), 0)); // a '%' of no escape, as it is
        assertNull(GGroupObjectValue.fromKeyString(group, "a|%")); // a null
        assertNull(GGroupObjectValue.fromKeyString(group, "a|b|c")); // more parts than objects
        GGroupObjectValue literal = GGroupObjectValue.fromKeyString(group, "%257C|"); // '%' then '7C', an empty text
        assertNotNull(literal);
        assertEquals("%7C", unread(literal, 0));
        assertEquals("", unread(literal, 1));
    }

    // ... a single key too: no key of one object is then another's of several - a tree's `parent` compares them -, and
    // a lone '%' is a null only
    public void testASingleKeyIsEscapedToo() {
        object(13, new GStringType());

        assertEquals("a%7Cb", new GGroupObjectValue(13, "a|b").toKeyString(form));
        assertEquals("n", new GGroupObjectValue(13, "n").toKeyString(form));
        assertEquals("%", new GGroupObjectValue(13, null).toKeyString(form));
        assertEquals("a|b", unread(GGroupObjectValue.fromKeyString(group, "a%7Cb"), 0));
        assertEquals("n", unread(GGroupObjectValue.fromKeyString(group, "n"), 0));
        assertNull(GGroupObjectValue.fromKeyString(group, "a|b")); // two parts, of one object
        assertNull(GGroupObjectValue.fromKeyString(group, "%")); // a null
    }

    // a single date is written raw, as its ISO string, and read back
    public void testAKeyOfADateIsItsISOString() {
        object(14, GDateType.instance);

        assertEquals("2026-03-05", new GGroupObjectValue(14, date(2026, 3, 5)).toKeyString(form));
        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, "2026-03-05");
        assertNotNull(read);
        assertEquals(new GDateDTO(2026, 3, 5), unread(read, 0));
    }
}
