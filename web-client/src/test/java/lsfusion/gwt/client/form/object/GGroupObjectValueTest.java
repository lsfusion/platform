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
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GTimeType;
import lsfusion.gwt.client.form.property.cell.classes.GDateDTO;
import lsfusion.gwt.client.form.property.cell.classes.GDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GTimeDTO;

// A row's key as the page writes it (toKeyString): each object's value as its type writes it exactly, in no locale - of
// a custom class its id, a number as JS writes it, a date or a time in ISO with its seconds and milliseconds, a string as
// it is -, a single value raw, several joined by '|', a built-in one among them as `<length>:<value>`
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

    public void testARowsKeyWritesEachValueAsItsTypeWritesItExactly() {
        object(10, GObjectType.instance);
        object(11, GIntegerType.instance);
        object(12, GLongType.instance);
        object(13, new GStringType());
        object(14, GDateType.instance);
        object(15, GDoubleType.instance);
        object(16, GTimeType.instance);
        object(17, GDateTimeType.instance);
        GGroupObjectValue row = new GGroupObjectValueBuilder()
                .put(10, new GCustomObjectValue(31228, 5L))
                .put(11, 250)
                .put(12, 5000000000L)
                .put(13, "a|b:c")
                .put(14, date(2026, 3, 5))
                .put(15, 1.5)
                .put(16, new GTimeDTO(12, 30, 0, 0))
                .put(17, new GDateTimeDTO(2026, 3, 5, 12, 30, 0, 250))
                .toGroupObjectValue();

        assertEquals("31228|3:250|10:5000000000|5:a|b:c|10:2026-03-05|3:1.5|12:12:30:00.000|23:2026-03-05T12:30:00.250",
                row.toKeyString(form));
    }

    public void testAKeyOfADateIsItsISOString() {
        object(14, GDateType.instance);

        assertEquals("2026-03-05", new GGroupObjectValue(14, date(2026, 3, 5)).toKeyString(form));
    }
}
