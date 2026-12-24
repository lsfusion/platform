package lsfusion.gwt.client.form.property;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.classes.GObjectType;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GDateIntervalType;
import lsfusion.gwt.client.classes.data.GDateTimeIntervalType;
import lsfusion.gwt.client.classes.data.GDateTimeType;
import lsfusion.gwt.client.classes.data.GDoubleType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GJSONTextType;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GLongType;
import lsfusion.gwt.client.classes.data.GNumericType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GTimeIntervalType;
import lsfusion.gwt.client.classes.data.GTimeType;
import lsfusion.gwt.client.classes.data.GXMLType;
import lsfusion.gwt.client.classes.data.GZDateTimeIntervalType;
import lsfusion.gwt.client.classes.data.GZDateTimeType;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.cell.classes.GDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GIntervalValue;
import lsfusion.gwt.client.form.property.cell.classes.GNumericDTO;
import lsfusion.gwt.client.form.property.cell.classes.GTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GZDateTimeDTO;

import java.io.Serializable;

// A value a call gives - a change, a filter's value, a row's objects' values, a custom view's or editor's, a JS
// function's result - read by its type (JSValueConverter.convertFromJSValue): a logical and a number as JS has them, a
// number approximated as the class holds one; or as their texts, as their types read them; anything else refused, and
// no JS coercion reads it - "false" is no true, true no 1, "many" no 0
public class JSValueConverterTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    private static native JavaScriptObject json(String text) /*-{ return JSON.parse(text); }-*/;
    private static native JavaScriptObject nan() /*-{ return NaN; }-*/;
    private static native JavaScriptObject infinity() /*-{ return Infinity; }-*/;

    // the value a call gives, as JSON writes it, read by the type as the value sent to the server
    private static Serializable read(GType type, String value) {
        return JSValueConverter.encodeJSValue(type, json(value));
    }
    // the message of the refusal of the value, null where it is read
    private static String refusal(GType type, JavaScriptObject value) {
        try {
            JSValueConverter.convertFromJSValue(type, value);
            return null;
        } catch (RuntimeException e) {
            return e.getMessage();
        }
    }
    private static String refusal(GType type, String value) {
        return refusal(type, json(value));
    }
    private static void assertRefused(String what, GType type, String value) {
        String refusal = refusal(type, value);
        assertNotNull(value + " is read", refusal);
        assertTrue(refusal, refusal.contains(value + " is not " + what));
    }

    public void testALogicalIsReadAsItIs() {
        assertEquals(true, read(GLogicalType.instance, "true"));
        assertNull(read(GLogicalType.instance, "false")); // no value of a two-state logical
        assertNull(read(GLogicalType.instance, "null"));
        assertEquals(true, read(GLogicalType.threeStateInstance, "true"));
        assertEquals(false, read(GLogicalType.threeStateInstance, "false"));
        assertNull(read(GLogicalType.threeStateInstance, "null"));
    }

    // "false" was written as true - JS truthiness -, and a three-state logical's texts went to the server as texts
    public void testALogicalsTextIsReadAsItsTypeReadsIt() {
        assertNull(read(GLogicalType.instance, "\"false\""));
        assertEquals(true, read(GLogicalType.instance, "\"true\""));
        assertEquals(true, read(GLogicalType.instance, "\"TRUE\""));
        assertEquals(false, read(GLogicalType.threeStateInstance, "\"false\""));
        assertEquals(false, read(GLogicalType.threeStateInstance, "\"False\""));
        assertEquals(true, read(GLogicalType.threeStateInstance, "\"true\""));
        assertNull(read(GLogicalType.instance, "\"\"")); // no value, as the server reads an empty text
        assertNull(read(GLogicalType.threeStateInstance, "\"\""));
    }

    // ... a number approximated: 0 is false, another number true
    public void testANumberIsApproximatedToALogical() {
        assertNull(read(GLogicalType.instance, "0"));
        assertEquals(true, read(GLogicalType.instance, "1"));
        assertEquals(false, read(GLogicalType.threeStateInstance, "0"));
        assertEquals(true, read(GLogicalType.threeStateInstance, "1"));
        assertEquals(true, read(GLogicalType.threeStateInstance, "-2.5"));
    }

    // ... and another text, an array, an object refused - "yes" and [] were true, a three-state's "yes" went as a text
    public void testALogicalOfAnotherKindIsRefused() {
        assertRefused("a logical", GLogicalType.instance, "\"yes\"");
        assertRefused("a logical", GLogicalType.instance, "\"0\"");
        assertRefused("a logical", GLogicalType.instance, "[]");
        assertRefused("a logical", GLogicalType.instance, "{}");
        assertRefused("a logical", GLogicalType.threeStateInstance, "\"yes\"");
        assertTrue(refusal(GLogicalType.instance, nan()).contains("NaN is not a logical"));
    }

    public void testANumberIsReadAsItIs() {
        assertEquals(21, read(GIntegerType.instance, "21"));
        assertEquals(5000000000L, read(GLongType.instance, "5000000000"));
        assertEquals(2.5, read(GDoubleType.instance, "2.5"));
        assertEquals(new GNumericDTO(12.25), read(new GNumericType(), "12.25"));
        assertEquals(31228L, read(GObjectType.instance, "31228")); // an object by its id
        assertNull(read(GIntegerType.instance, "null"));
    }

    // ... approximated as its class holds a number, as a row's key reads one
    public void testANumberIsApproximatedAsItsClassHoldsOne() {
        assertEquals(1, read(GIntegerType.instance, "1.25"));
        assertEquals(1L, read(GLongType.instance, "1.75"));
    }

    // ... its text read as its type reads it: a DOUBLE's and a NUMERIC's text went to the server as a text
    public void testANumbersTextIsReadAsItsTypeReadsIt() {
        assertEquals(21, read(GIntegerType.instance, "\"21\""));
        assertEquals(5000000000L, read(GLongType.instance, "\"5000000000\""));
        assertEquals(2.5, read(GDoubleType.instance, "\"2.5\""));
        assertEquals(new GNumericDTO(12.25), read(new GNumericType(), "\"12.25\""));
        assertEquals(31228L, read(GObjectType.instance, "\"31228\""));
        assertNull(read(GIntegerType.instance, "\"\"")); // no value, as the server reads an empty text
        assertNull(read(GDoubleType.instance, "\"\""));
    }

    // ... and a logical, another text, an array, an object, NaN and an infinity refused: true and [1] were 1, "many", []
    // and NaN 0
    public void testANumberOfAnotherKindIsRefused() {
        assertRefused("a number", GIntegerType.instance, "true");
        assertRefused("a number", GIntegerType.instance, "false");
        assertRefused("a number", GIntegerType.instance, "[1]");
        assertRefused("a number", GIntegerType.instance, "[]");
        assertRefused("a number", GIntegerType.instance, "\"many\"");
        assertRefused("a number", GIntegerType.instance, "\"NaN\"");
        assertRefused("a number", GIntegerType.instance, "{}");
        assertRefused("a number", GDoubleType.instance, "\"many\"");
        assertRefused("a number", GObjectType.instance, "true");
        assertTrue(refusal(GIntegerType.instance, nan()).contains("NaN is not a number"));
        assertTrue(refusal(GDoubleType.instance, infinity()).contains("Infinity is not a number"));
    }

    // A call may give the seconds without milliseconds, or just the day for its start. With no offset a ZDATETIME
    // is read in the form's time zone, here the browser's.
    public void testALocalTimeTakesSecondsAndADateTimeTakesTheDay() {
        JsniTestSupport.installDates();
        GDateTimeDTO local = new GDateTimeDTO(2026, 11, 30, 10, 30, 15, 0);
        assertEquals(local, read(GDateTimeType.instance, "\"2026-11-30T10:30:15\""));
        assertEquals(new GDateTimeDTO(2026, 11, 30, 0, 0, 0, 0), read(GDateTimeType.instance, "\"2026-11-30\""));
        assertEquals(new GTimeDTO(10, 30, 15, 0), read(GTimeType.instance, "\"10:30:15\""));
        assertEquals(new GZDateTimeDTO((long) local.toJsDate().getTime()), read(GZDateTimeType.instance, "\"2026-11-30T10:30:15\""));
    }

    // A local time has no offset to convert from. The refusal shows the same time without it, whatever the offset.
    public void testALocalTimeRefusesAnOffset() {
        JsniTestSupport.installDates();
        for (String offset : new String[] {"Z", "+03:00", "-03:30", "+0300"}) {
            assertRefused("a date and time: a date and time is the form's local one, given with no offset - '2026-11-30T00:00:00', as the form's time zone has it",
                    GDateTimeType.instance, "\"2026-11-30T00:00:00" + offset + "\"");
            assertRefused("a time: a time is the form's local one, given with no offset - '10:30:15', as the form's time zone has it",
                    GTimeType.instance, "\"10:30:15" + offset + "\"");
        }
    }

    // Anything given for a string went to the server as it was, where its class failed to cast it.
    public void testAStringIsReadOnlyFromAString() {
        for (GType type : new GType[]{new GStringType(GExtInt.UNLIMITED, false, false), GXMLType.instance, GJSONTextType.instance}) {
            assertEquals("", read(type, "\"\""));
            assertEquals("5", read(type, "\"5\""));
            assertNull(read(type, "null"));
            for (String value : new String[]{"5", "0", "false", "[]", "{\"text\":\"abc\"}"})
                assertRefused("a string", type, value);
        }
        assertEquals("[{}]", read(GJSONType.instance, "[{}]")); // a JSON is what it is given as
    }

    // The shorter strings are read just as strictly as the state's. A refusal names the forms of the value taken.
    public void testAnInvalidDateOrTimeIsRefusedWithItsFormats() {
        JsniTestSupport.installDates();
        String local = "'2026-11-15T10:30:15.250', '2026-11-15T10:30:15', '2026-11-15T10:30' or '2026-11-15', the start of that day";
        for (String value : new String[] {"\"2026-02-30\"", "\"2026-02-30T10:30:15Z\"", "\"2026-11-30T25:00\"", "\"31.12.2026\""})
            assertRefused("a date and time: a date and time is given as a Date, or as its ISO string, " + local, GDateTimeType.instance, value);
        assertRefused("a time: a time is given as a Date, or as its ISO string, '10:30:15.250', '10:30:15' or '10:30'", GTimeType.instance, "42");
        assertRefused("a date and time: a date and time with a time zone is given as a Date, or as its ISO string: its moment, '2026-11-15T07:30:15.250Z',"
                + " or with another offset up to 18 hours, '2026-11-15T10:30:15+03:00', or as the form's time zone has it, " + local,
                GZDateTimeType.instance, "\"2026-11-30T10:30:15+18:01\"");
    }

    // An interval was given and taken by its bounds in milliseconds alone, which an agent worked out in its head, wrongly.
    // The state gives it by its bounds as it gives a value of their class, and a call takes it back so - a bound in any
    // shape a value of its class is taken in -, and as a view has it.
    public void testAnIntervalIsGivenAndTakenByItsDates() {
        JsniTestSupport.installDates();
        long day = 86_400_000L, first = 20788 * day, last = 20809 * day; // 2026-12-01, 2026-12-22
        GIntervalValue days = new GIntervalValue(first, last);
        assertEquals("2026-12-01 - 2026-12-22", state(GDateIntervalType.instance, days));
        assertEquals(days, read(GDateIntervalType.instance, "\"2026-12-01 - 2026-12-22\""));
        assertEquals(days, read(GDateIntervalType.instance, "\"" + first + "." + last + "\""));
        assertEquals(new GIntervalValue(first, first), read(GDateIntervalType.instance, "\"2026-12-01 - 2026-12-01\""));
        assertEquals("2026-12-01 - 2026-12-22", state(GDateIntervalType.instance, new GIntervalValue(first, last + day - 1))); // the picker's: the end of the day

        assertEquals(days, read(GDateIntervalType.instance, "\"2026-12-01/2026-12-22\"")); // as ISO 8601 has it

        GIntervalValue moments = new GIntervalValue(first + 37_815_250, last);
        assertEquals("2026-12-01T10:30:15.250 - 2026-12-22T00:00:00.000", state(GDateTimeIntervalType.instance, moments));
        assertEquals(moments, read(GDateTimeIntervalType.instance, "\"2026-12-01T10:30:15.250 - 2026-12-22\""));
        // ... a ZDATETIME's as their moments, in UTC
        assertEquals("2026-12-01T10:30:15.250Z - 2026-12-22T00:00:00.000Z", state(GZDateTimeIntervalType.instance, moments));
        assertEquals(moments, read(GZDateTimeIntervalType.instance, "\"2026-12-01T13:30:15.250+03:00 - 2026-12-22T00:00:00Z\""));

        // ... of times, whatever the day they are on; read, on the one the server has them on, 1 January 1990
        assertEquals("09:00:00.000 - 18:00:00.000", state(GTimeIntervalType.instance, new GIntervalValue(9 * 3_600_000, 18 * 3_600_000)));
        assertEquals("09:00:00.000 - 18:00:00.000", state(GTimeIntervalType.instance, new GIntervalValue(first + 9 * 3_600_000, first + 18 * 3_600_000)));
        assertEquals("10:30:15.250 - 18:00:00.000", state(GTimeIntervalType.instance, read(GTimeIntervalType.instance, "\"10:30:15.250 - 18:00\"")));
        long day1990 = 631_152_000_000L;
        assertEquals(new GIntervalValue(day1990 + 9 * 3_600_000, day1990 + 18 * 3_600_000), read(GTimeIntervalType.instance, "\"09:00 - 18:00\""));
    }
    // what the form's state gives for a value (GValueFormat.JSON)
    private static String state(GType type, Serializable value) {
        return JSValueConverter.toString(GValueFormat.JSON.convert(type, null, PValue.convertFileValue(value)));
    }

    // ... and any other text is refused with the shapes: one bound, another separator, bounds that are no dates or the
    // wrong way round
    public void testAnIntervalOfAnotherShapeIsRefused() {
        JsniTestSupport.installDates();
        String shapes = "an interval: an interval is given in the shape it is projected in, '<from> - <to>', the start not after the end, each in ISO";
        for (String value : new String[] {"\"2026-12-01\"", "\"2026/12/01\"", "\"2026-12-01/2026-12-05 - 2026-12-22\"", "\"2026-12-01 - 2026-12-32\"", "\"2026-12-22 - 2026-12-01\"",
                "\"2026-12-01 - \"", "\"/2026-12-22\"", "\"2026-12-01 - 2026-12-05 - 2026-12-22\"", "[\"2026-12-01\",\"2026-12-22\"]"})
            assertRefused(shapes, GDateIntervalType.instance, value);
        assertRefused(shapes, GTimeIntervalType.instance, "\"9 - 18\"");
    }

    // A Date a call gives an eval or an exec is written as its offset ISO string, a year below 1000 in its 4 digits too:
    // the server read '999-01-02' as no date (no issue: what the test holds).
    public void testADateOfAYearBelow1000IsWrittenInFourDigits() {
        JsniTestSupport.installDates();
        String written = (String) JSValueConverter.encodeUnknownJSValue(GwtClientUtils.createJsDate(999, 0, 2, 10, 30, 15, 0));
        assertTrue(written, written.startsWith("\"0999-01-02T10:30:15"));
    }

    // ... a row's handle given for an object, which was no object - its id read as 0 -, the value set to NULL
    public void testARowsHandleIsNoObjectsValue() {
        assertNotNull(refusal(GObjectType.instance, JSValueConverter.fromObject(GGroupObjectValue.EMPTY)));
    }
}
