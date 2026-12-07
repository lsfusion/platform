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
// date or a time in ISO with its seconds and milliseconds, a string as it is -, a single value raw, several joined by
// '|', a built-in one among them as `<length>:<value>`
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
        assertEquals("31228|3:250|10:5000000000|5:a|b:c|10:2026-03-05|3:1.5|12:12:30:00.000|23:2026-03-05T12:30:00.250|5:12.25",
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

    // ... and only in that text: another of the same value names no row
    public void testAValueIsReadOnlyInTheTextItsTypeWrites() {
        object(11, GIntegerType.instance);

        assertNotNull(GGroupObjectValue.fromKeyString(group, "250"));
        assertNull(GGroupObjectValue.fromKeyString(group, "250.0"));
        assertNull(GGroupObjectValue.fromKeyString(group, "+250"));
    }

    // ... and a number only finite: NaN and an infinity are no value of a number class
    public void testANumberIsReadOnlyFinite() {
        object(15, GDoubleType.instance);

        assertNotNull(GGroupObjectValue.fromKeyString(group, "1.5"));
        assertNull(GGroupObjectValue.fromKeyString(group, "NaN"));
        assertNull(GGroupObjectValue.fromKeyString(group, "Infinity"));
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
