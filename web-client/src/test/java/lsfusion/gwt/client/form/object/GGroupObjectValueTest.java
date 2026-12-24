package lsfusion.gwt.client.form.object;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.classes.GObjectType;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GColorType;
import lsfusion.gwt.client.classes.data.GDateIntervalType;
import lsfusion.gwt.client.classes.data.GDateTimeType;
import lsfusion.gwt.client.classes.data.GDateType;
import lsfusion.gwt.client.classes.data.GDoubleType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GLongType;
import lsfusion.gwt.client.classes.data.GNumericType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GTimeType;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.property.cell.classes.ColorDTO;
import lsfusion.gwt.client.form.property.cell.classes.GDateDTO;
import lsfusion.gwt.client.form.property.cell.classes.GDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GIntervalValue;
import lsfusion.gwt.client.form.property.cell.classes.GNumericDTO;
import lsfusion.gwt.client.form.property.cell.classes.GTimeDTO;

import java.io.Serializable;

// A row's key as the page writes it (toKeyString) and read back within its group (fromKeyString): each object's value
// as its type writes it exactly, in no locale, and reads it back - of a custom class its id, a number as JS writes it, a
// date or a time in ISO with its seconds and milliseconds, a string as it is, a logical, a color and an interval as the
// state gives them -, the parts joined by '|', a '|' or a '%' within a part escaped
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

    // what a key read back gives the object at an index: its value, as its type reads it
    private static Serializable valueAt(GGroupObjectValue key, int index) {
        return key.getValue(index);
    }

    private static final long DAY = 86_400_000;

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
        object(19, GLogicalType.instance);
        object(20, GColorType.instance);
        object(21, GDateIntervalType.instance);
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
                .put(19, true)
                .put(20, new ColorDTO("fa0000"))
                .put(21, new GIntervalValue(DAY, 2 * DAY))
                .toGroupObjectValue();
    }

    public void testARowsKeyWritesEachValueAsItsTypeWritesItExactly() {
        assertEquals("31228|250|5000000000|a%7Cb:c|2026-03-05|1.5|12:30:00.000|2026-03-05T12:30:00.250|12.25|true|#fa0000|" + DAY + "." + 2 * DAY,
                everyClassRow().toKeyString(form));
    }

    // its objects' values, as the form's state gives them, name it as its key does: read back, each by its object's name,
    // as the key's part of it is (GGroupObjectValue.readObjectValues)
    public void testARowsObjectValuesNameItAsItsKeyDoes() {
        GGroupObjectValue row = everyClassRow();
        JavaScriptObject values = row.writeObjectValues(form, GValueFormat.JSON);
        GGroupObjectValue read = GGroupObjectValue.readObjectValues(group.objects, values);
        assertNotNull(read);
        assertEquals(row.toKeyString(form), read.toKeyString(form));
    }

    // ... and reads back to its values
    public void testARowsKeyReadsBackToItsValues() {
        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, everyClassRow().toKeyString(form));
        assertNotNull(read);
        assertEquals(31228L, valueAt(read, 0));
        assertEquals(250, valueAt(read, 1));
        assertEquals(5000000000L, valueAt(read, 2));
        assertEquals("a|b:c", valueAt(read, 3));
        assertEquals(new GDateDTO(2026, 3, 5), valueAt(read, 4));
        assertEquals(1.5, valueAt(read, 5));
        assertEquals(new GTimeDTO(12, 30, 0, 0), valueAt(read, 6));
        assertEquals(new GDateTimeDTO(2026, 3, 5, 12, 30, 0, 250), valueAt(read, 7));
        assertEquals(new GNumericDTO(12.25), valueAt(read, 8));
        assertEquals(true, valueAt(read, 9));
        assertEquals(new ColorDTO("fa0000"), valueAt(read, 10));
        assertEquals(new GIntervalValue(DAY, 2 * DAY), valueAt(read, 11));
    }

    // ... and read as its type reads it, coerced as a paste or an agent's value is: another spelling of a value names
    // its row, an integer's 1.25 the row of 1; a text of no value names none
    public void testAValueIsReadAsItsTypeReadsIt() {
        object(11, GIntegerType.instance);

        assertEquals(250, valueAt(GGroupObjectValue.fromKeyString(group, "250"), 0));
        assertEquals(250, valueAt(GGroupObjectValue.fromKeyString(group, "250.0"), 0));
        assertEquals(250, valueAt(GGroupObjectValue.fromKeyString(group, "+250"), 0));
        assertEquals(1, valueAt(GGroupObjectValue.fromKeyString(group, "1.25"), 0));
        assertNull(GGroupObjectValue.fromKeyString(group, "many"));
    }

    // ... a logical, a color and an interval by their texts - `true`, `#rrggbb`, `<from>.<to>` -, read as their types
    // read them: a logical's true in any case, a color's digits in lower case, as the server sends them; a text of no
    // value names no row, an interval's end bound below zero none either
    public void testALogicalAColorAndAnIntervalAreReadByTheirTexts() {
        object(19, GLogicalType.instance);
        object(20, GColorType.instance);
        object(21, GDateIntervalType.instance);

        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, "TRUE|#FA0000|-5.3000"); // a bound before 1970
        assertNotNull(read);
        assertEquals(true, valueAt(read, 0));
        assertEquals(new ColorDTO("fa0000"), valueAt(read, 1));
        assertEquals(new GIntervalValue(-5, 3000), valueAt(read, 2));
        assertEquals("true|#fa0000|-5.3000", read.toKeyString(form));
        assertNull(GGroupObjectValue.fromKeyString(group, "false|#fa0000|-5.3000")); // no value of a two-state logical
        assertNull(GGroupObjectValue.fromKeyString(group, "true|red|-5.3000"));
        assertNull(GGroupObjectValue.fromKeyString(group, "true|#fa0000|1000-2000"));
        assertNull(GGroupObjectValue.fromKeyString(group, "true|#fa0000|5.-2")); // an end bound no decimal's digits are
    }

    // ... a three-state logical's false too, and no other text: no typo names the false row, as a paste would take it
    public void testAThreeStateLogicalReadsFalseAndNoOtherText() {
        object(19, GLogicalType.threeStateInstance);

        assertEquals(false, valueAt(GGroupObjectValue.fromKeyString(group, "false"), 0));
        assertEquals(false, valueAt(GGroupObjectValue.fromKeyString(group, "FALSE"), 0));
        assertNull(GGroupObjectValue.fromKeyString(group, "flase"));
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
        assertEquals("a|b%c", valueAt(read, 0));
        assertEquals("n", valueAt(read, 1));
        GGroupObjectValue other = GGroupObjectValue.fromKeyString(group, "a%7cb%25c|%6e"); // escapes spelled otherwise
        assertEquals("a|b%c", valueAt(other, 0));
        assertEquals("n", valueAt(other, 1));
        assertEquals("a%b", valueAt(GGroupObjectValue.fromKeyString(group, "a%b|x"), 0)); // a '%' of no escape, as it is
        assertNull(GGroupObjectValue.fromKeyString(group, "a|%")); // a null
        assertNull(GGroupObjectValue.fromKeyString(group, "a|b|c")); // more parts than objects
        GGroupObjectValue literal = GGroupObjectValue.fromKeyString(group, "%257C|"); // '%' then '7C', an empty text
        assertNotNull(literal);
        assertEquals("%7C", valueAt(literal, 0));
        assertEquals("", valueAt(literal, 1));
    }

    // ... a single key too: no key of one object is then another's of several - a tree's `parent` compares them -, and
    // a lone '%' is a null only
    public void testASingleKeyIsEscapedToo() {
        object(13, new GStringType());

        assertEquals("a%7Cb", new GGroupObjectValue(13, "a|b").toKeyString(form));
        assertEquals("n", new GGroupObjectValue(13, "n").toKeyString(form));
        assertEquals("%", new GGroupObjectValue(13, null).toKeyString(form));
        assertEquals("a|b", valueAt(GGroupObjectValue.fromKeyString(group, "a%7Cb"), 0));
        assertEquals("n", valueAt(GGroupObjectValue.fromKeyString(group, "n"), 0));
        assertNull(GGroupObjectValue.fromKeyString(group, "a|b")); // two parts, of one object
        assertNull(GGroupObjectValue.fromKeyString(group, "%")); // a null
    }

    // an object's id read exactly - past 2^53 too, the id the server finds the object by - and written back so in a key
    // of several parts, as the row is looked up (GFormController.readRow) - a key of one id is the JS number it is
    // (writeKey) -; another spelling of it as a number
    public void testAnIdIsReadExactly() {
        object(10, GObjectType.instance);
        object(11, GIntegerType.instance);

        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, "9007199254740993|1");
        assertEquals(9007199254740993L, valueAt(read, 0));
        assertEquals("9007199254740993|1", read.toKeyString(form));
        assertEquals(5L, valueAt(GGroupObjectValue.fromKeyString(group, "5.0|1"), 0));
    }

    // a key read back spells its values canonically again - another spelling of a row's key, the row's own key, which
    // names the row the form has (GFormController.readRow) -, and gives them to the server as a row's it has not read
    // (GUnreadObject)
    public void testAKeyReadBackIsSpelledCanonically() {
        object(10, GObjectType.instance);
        object(11, GIntegerType.instance);
        object(13, new GStringType());

        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, "5.0|+250|a%7cb");
        assertEquals("5|250|a%7Cb", read.toKeyString(form));
        GGroupObjectValue unread = read.toUnread();
        assertTrue(unread.hasUnreadObject());
        assertEquals(5L, ((GUnreadObject) unread.getValue(0)).value);
        assertEquals("a|b", ((GUnreadObject) unread.getValue(2)).value);
    }

    // a single date is written raw, as its ISO string, and read back
    public void testAKeyOfADateIsItsISOString() {
        object(14, GDateType.instance);

        assertEquals("2026-03-05", new GGroupObjectValue(14, date(2026, 3, 5)).toKeyString(form));
        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, "2026-03-05");
        assertNotNull(read);
        assertEquals(new GDateDTO(2026, 3, 5), valueAt(read, 0));
    }

    // a date of a year below 100 keeps its year, which JS's Date takes for one of the 1900s: a key of the year 99 was
    // written, and read back, as of 1999 - another row (no issue: what the test holds)
    public void testAKeyOfAYearBelow100KeepsItsYear() {
        object(14, GDateType.instance);
        object(17, GDateTimeType.instance);

        GGroupObjectValue row = new GGroupObjectValueBuilder().put(14, date(99, 1, 2)).put(17, new GDateTimeDTO(99, 6, 15, 10, 30, 15, 250)).toGroupObjectValue();
        assertEquals("0099-01-02|0099-06-15T10:30:15.250", row.toKeyString(form));
        GGroupObjectValue read = GGroupObjectValue.fromKeyString(group, row.toKeyString(form));
        assertNotNull(read);
        assertEquals(new GDateDTO(99, 1, 2), valueAt(read, 0));
        assertEquals(new GDateTimeDTO(99, 6, 15, 10, 30, 15, 250), valueAt(read, 1));
    }
}
