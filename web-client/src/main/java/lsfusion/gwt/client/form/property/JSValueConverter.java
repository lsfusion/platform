package lsfusion.gwt.client.form.property;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsDate;
import lsfusion.gwt.client.base.AppBaseImage;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GADateType;
import lsfusion.gwt.client.classes.data.GColorType;
import lsfusion.gwt.client.classes.data.GDataType;
import lsfusion.gwt.client.classes.data.GDateTimeType;
import lsfusion.gwt.client.classes.data.GFileType;
import lsfusion.gwt.client.classes.data.GIntegralType;
import lsfusion.gwt.client.classes.data.GIntervalType;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GTimeType;
import lsfusion.gwt.client.classes.data.GZDateTimeType;
import lsfusion.gwt.client.form.property.cell.view.RendererType;

import java.io.Serializable;
import java.text.ParseException;
import java.util.ArrayList;

// A VALUE AS JS HAS IT - a view's or a renderer's function, a React view, a JS action, whoever draws the property -,
// and back: a value of a type given to JS (convertToJSValue), and the kind it is given as (getJSTypeName); what JS
// gives back read as a value of a type (convertFromJSValue), or of none, the server's type projecting it
// (convertFromUnknownJSValue); and the casts between Java's values and JS's own they are made of
public class JSValueConverter {

    public static PValue convertFromJSUndefValue(GPropertyDraw property, JavaScriptObject value) {
        return convertFromJSUndefValue(property.getExternalChangeType(), value);
    }
    public static PValue convertFromJSUndefValue(GType type, JavaScriptObject value) {
        if(GwtClientUtils.isUndefined(value))
            return PValue.UNDEFINED;

        return convertFromJSValue(type, value);
    }
    public static PValue convertFromJSValue(GType type, JavaScriptObject value) {
        if (type != null) // symmetric with convertToJSValue: an object's value is read back as its long id
            type = type.getDataType();
        // have to reverse convertToJSValue as well as convertFileValue (???)
        // NB: null/undefined MUST be tested on the raw JS value via JSNI (isUndefinedOrNull), never with a Java
        // `value == null`: a JS primitive 0 / false / "" carried in a JavaScriptObject reference reads as null under
        // GWT's `== null`, so a pushed 0 (or empty string, or 3-state false) would be silently dropped to NULL
        if(GwtClientUtils.isUndefinedOrNull(value))
            return null;
        if (type instanceof GLogicalType)
            return fromJSLogical((GLogicalType) type, value);
        if(type instanceof GIntegralType)
            return fromJSNumber((GIntegralType) type, value);
        if(type instanceof GJSONType || (type == null && !(value instanceof Serializable))) // if type == null and incorrect value is passed, value will be not serializable and there will be an exception
            return PValue.getPValue(GwtClientUtils.jsonStringify(value));
        if (type instanceof GADateType)
            return fromJSDate((GADateType) type, value);
        // a color and an interval go out as strings of their own (convertToJSValue: their type's formatISOString), and
        // come back as what they are - a string the server is handed for one is no color and no interval to it
        if (type instanceof GColorType)
            return fromOwnString((GDataType) type, value, "a color", "'#rrggbb'");
        if (type instanceof GIntervalType)
            return fromOwnString((GDataType) type, value, "an interval",
                    "'<from> - <to>', the start not after the end, each in ISO - '2026-12-01 - 2026-12-22', of times '09:00 - 18:00' -, or '<from>.<to>', in milliseconds");
        // ... and a value of any other type is a string: what is none, its class on the server would fail to cast
        if (type != null && !GwtClientUtils.isJSString(value))
            throw GwtClientUtils.refusal(describe(value) + " is not a string");

        return PValue.getPValue(toString(value));
    }
    // a logical as JS gives one back: true or false, as it is projected; a number, approximated as a number of another
    // class is (fromJSNumber) - 0 is false, another is true -; or its text, as the type reads it (parseISOString) - true
    // or false, in any case -, an empty one no value, as the server reads a logical's JSON (LogicalClass.parseJSON).
    // What is none of them - another text, an array, an object - is refused: no JS truthiness reads "false" as true
    private static PValue fromJSLogical(GLogicalType type, JavaScriptObject value) {
        if (isBoolean(value) || isFiniteNumber(value))
            return type.fromBoolean(isBoolean(value) ? toBoolean(value) : toDouble(value) != 0);
        try {
            String string = GwtClientUtils.isJSString(value) ? toString(value) : null;
            if (string != null)
                return string.isEmpty() ? null : type.parseISOString(string);
        } catch (ParseException ignored) {
        }
        throw GwtClientUtils.refusal(describe(value) + " is not a logical: a logical is given as true or false, as its text, or as a number, 0 for false");
    }
    // ... and a number: a finite one, approximated as the class holds a number - an integer's 1.25 is 1, as a row's key
    // reads it -, or its text, as the type reads it (parseISOString), an empty one no value, as the server reads a
    // number's JSON (IntegralClass.parseJSON). What is none of them - another text, NaN or an infinity, a logical, an
    // array, an object - is refused: no JS coercion reads true as 1, or "many" as 0
    private static PValue fromJSNumber(GIntegralType type, JavaScriptObject value) {
        if (isFiniteNumber(value))
            return type.fromDoubleValue(toDouble(value));
        String string = GwtClientUtils.isJSString(value) ? toString(value) : null;
        PValue read = string != null && !string.isEmpty() ? type.parseISOString(string) : null;
        if (read != null || "".equals(string))
            return read;
        throw GwtClientUtils.refusal(describe(value) + " is not a number: a number is given as a finite number, or as its text");
    }
    // a date as JS gives one back: a Date, as it is projected, or its ISO string, as the form's state gives it - with its
    // seconds and milliseconds, a ZDATETIME's with its offset -, or in a shorter shape the type reads a call's value in -
    // to the second, to the minute, as a date input of the type has it, of a date and time the date alone
    // (GADateType.parseISOString) -, read strictly: a day its month does not have is no date; what is none, refused with
    // the shapes the type reads (getISORefusal)
    private static PValue fromJSDate(GADateType type, JavaScriptObject value) {
        if (isDate(value))
            return type.fromJsDate(value.<JsDate>cast());
        String string = GwtClientUtils.isJSString(value) ? toString(value) : "";
        try {
            if (!string.isEmpty())
                return type.parseISOString(string);
        } catch (ParseException ignored) {
        }
        throw GwtClientUtils.refusal(GwtClientUtils.jsonStringify(value) + " " + type.getISORefusal(string));
    }
    // ... and a value of a string of its own - a color, an interval -, as its type reads that string (parseISOString), as
    // a row's key is read
    private static PValue fromOwnString(GDataType type, JavaScriptObject value, String what, String shape) {
        try {
            PValue read = GwtClientUtils.isJSString(value) ? type.parseISOString(toString(value)) : null;
            if (read != null)
                return read;
        } catch (ParseException ignored) {
        }
        throw GwtClientUtils.refusal(notTakenBack(value, what, shape));
    }
    private static String notTakenBack(JavaScriptObject value, String what, String shape) {
        return GwtClientUtils.jsonStringify(value) + " is not " + what + ": " + what + " is given in the shape it is projected in, " + shape;
    }

    // JS-VALUE STRATEGY SEAM (V1 server-projection; V2 client-typed). Switch point.
    // Returns a PValue, symmetric with convertFromJSValue(type, ...): the form controller's exec/eval/change is
    // type-agnostic (no GType on the client), so for V1 the encoding is type-agnostic canonical
    // (number -> Double, boolean -> Boolean, null/undefined -> null, anything else -> its JSON text: a string in its
    // quotes, a Date as the string of its offset-ISO yyyy-MM-dd'T'HH:mm:ssXXX, an object, an array - so the server
    // tells a string from an object, which for a file parameter are the file's text and its description) and the
    // resolved server type projects it. A future V2 would swap this body for a type-aware
    // convertFromJSValue(fetchedType, ...) with no change to the callers.
    public static PValue convertFromUnknownJSValue(JavaScriptObject value) {
        if (GwtClientUtils.isUndefinedOrNull(value))
            return null;
        if (isBoolean(value))
            return PValue.getPValue((Boolean) toBoolean(value)); // the three-state one: false is a value, not none
        if (isNumber(value))
            return PValue.getPValue(toDouble(value));
        if (isDate(value))
            value = fromString(formatJSDateOffsetISO(value));
        return PValue.getPValue(GwtClientUtils.jsonStringify(value)); // string / object / array
    }
    // PValue -> canonical wire value via convertFileValueBack (DisplayString -> rawString, else unwrap), the same
    // step encodeJSValue makes of a value of a type; for these type-agnostic values it is a plain unwrap today,
    // but keeping it here means a future V2 / new convertFileValueBack semantics land in one place.
    public static Serializable encodeUnknownJSValue(JavaScriptObject value) {
        return PValue.convertFileValueBack(convertFromUnknownJSValue(value));
    }
    // ... and a value of a type, read as convertFromJSValue reads it: a JS function's result
    // (GwtActionDispatcher.JSExecutor.onJSFunctionExecuted), a row's objects' values (GGroupObjectValue.readObjectValues)
    public static Serializable encodeJSValue(GType type, JavaScriptObject value) {
        return PValue.convertFileValueBack(convertFromJSValue(type, value));
    }
    public static ArrayList<Serializable> encodeUnknownJSValues(JavaScriptObject array) {
        ArrayList<Serializable> result = new ArrayList<>();
        int length = GwtClientUtils.jsArrayLength(array);
        for (int i = 0; i < length; i++)
            result.add(encodeUnknownJSValue(GwtClientUtils.jsArrayGet(array, i)));
        return result;
    }
    private static native boolean isBoolean(JavaScriptObject v) /*-{ return typeof v === 'boolean'; }-*/;
    private static native boolean isNumber(JavaScriptObject v) /*-{ return typeof v === 'number'; }-*/;
    private static native boolean isFiniteNumber(JavaScriptObject v) /*-{ return typeof v === 'number' && isFinite(v); }-*/;
    // a value a refusal names, as JSON writes it - but NaN and an infinity, which JSON writes as null
    private static String describe(JavaScriptObject value) {
        return isNumber(value) ? String.valueOf(toDouble(value)) : GwtClientUtils.jsonStringify(value);
    }
    private static native boolean isDate(JavaScriptObject v) /*-{ return Object.prototype.toString.call(v) === '[object Date]'; }-*/;
    // local components + numeric offset (-getTimezoneOffset() so +03:00 stays +03:00; zero -> +00:00, not Z), seconds always
    private static native String formatJSDateOffsetISO(JavaScriptObject d) /*-{
        function p2(n) { return (n < 10 ? '0' : '') + n; }
        var off = -d.getTimezoneOffset();
        var aoff = Math.abs(off);
        var year = d.getFullYear(); // in 4 digits, as ISO writes it: the server reads none of fewer
        return (year >= 0 && year < 1000 ? ('000' + year).slice(-4) : year) + '-' + p2(d.getMonth() + 1) + '-' + p2(d.getDate()) + 'T' +
               p2(d.getHours()) + ':' + p2(d.getMinutes()) + ':' + p2(d.getSeconds()) +
               (off >= 0 ? '+' : '-') + p2(Math.floor(aoff / 60)) + ':' + p2(aoff % 60);
    }-*/;

    public static JavaScriptObject convertToJSValue(GType type, GPropertyDraw property, boolean imageToHTML, PValue value) {
        if (type != null) // an object's value is its long id; getDataType projects it as that long, symmetric with the change-input type
            type = type.getDataType();
        if (type instanceof GLogicalType) {
            if(!((GLogicalType) type).threeState)
                return fromBoolean(PValue.getBooleanValue(value));

            if(value != null)
                return fromBoolean(PValue.get3SBooleanValue(value));
        }
        if(value == null)
            return null;
        if(type instanceof GIntegralType)
            return fromDouble(((GIntegralType) type).getDoubleValue(value));
        if(property != null && property.isPredefinedImage()) {
            AppBaseImage imageValue = PValue.getImageValue(value);
            if(imageToHTML)
                return fromString(imageValue.createImageHTML());

            return fromObject(imageValue);
        }
        // a link to the file: a cell of a RenderedClass comes as an image made of the file (FormChanges.getConvertData),
        // whose src it is, a call's result - an image's too - as the path the file is saved under
        if(type instanceof GFileType)
            return fromString(PValue.getValue(value) instanceof AppBaseImage ? PValue.getImageValue(value).getImageElementSrc(true) : GwtClientUtils.getAppDownloadURL(PValue.getStringValue(value)));
        if(type instanceof GJSONType)
            return GwtClientUtils.jsonParse(PValue.getCustomStringValue(value));
        if (type instanceof GADateType)
            return ((GADateType) type).toJsDate(value);
        // a color and an interval as strings of their own, as their types write them (formatISOString) - and read them
        // back (convertFromJSValue). Sacrificed: a custom editor of one, given the old value of a cell of another type
        // as it is (GFormController.edit), no longer gets that value's text - as one of a number or a date never did
        if (type instanceof GColorType || type instanceof GIntervalType)
            return fromString(((GDataType) type).formatISOString(value));

        return fromString(PValue.getCustomStringValue(value));
    }
    // ... and as JSON has it, which the form's state gives (GValueFormat.JSON), by its type first: a logical, a number
    // as JS has them; of a file where the platform draws it, only that there is one, the server sending no more of it
    // then (FormChanges.convertFileValue); a date or a time as its ISO string, exactly - a Date would be written in UTC,
    // not as the form shows it -, a ZDATETIME with its offset, an interval as its bounds' ones; then an image a property's
    // name makes it by its address, the name of one where the server sends the name; the rest as JS has it
    // - a call reads a date back so (fromJSDate)
    public static JavaScriptObject convertToJSONValue(GType type, GPropertyDraw property, PValue value) {
        GType dataType = type != null ? type.getDataType() : null;
        if (value != null && !(dataType instanceof GLogicalType) && !(dataType instanceof GIntegralType)) {
            Object data = PValue.getValue(value);
            if (dataType instanceof GFileType && data instanceof Boolean)
                return fromBoolean(true);
            if (dataType instanceof GADateType)
                return fromString(((GADateType) dataType).formatISOString(value));
            if (dataType instanceof GIntervalType)
                return fromString(((GIntervalType) dataType).formatJSONString(value));
            if (property != null && property.isPredefinedImage())
                return fromString(data instanceof AppBaseImage ? ((AppBaseImage) data).getImageElementSrc(true) : PValue.getStringValue(value));
        }
        return convertToJSValue(type, property, true, value);
    }
    // the KIND the value above was converted BY - read off the SAME switch, so the name and the value cannot drift.
    // Not `typeof` of the result in every case: "date" is the platform's date-and-time family, and "json" says the
    // value was PARSED, so what it lands as is whatever the JSON held. Every remaining case converts to a string (a
    // text, an image src, a file url), which is what "string" says here.
    public static String getJSTypeName(GType type) {
        if (type == null)
            return null;
        type = type.getDataType();
        if (type instanceof GLogicalType)
            return "boolean";
        if (type instanceof GIntegralType)
            return "number";
        if (type instanceof GJSONType)
            return "json";
        if (type instanceof GADateType)
            return "date";
        return "string";
    }
    // ... and as JSON has it (GValueFormat.JSON), where the value is a string of a shape of its own, which a call takes
    // back (convertFromJSValue): named by its kind - a date's other kinds (each an ISO string of its own:
    // GADateType.formatISOString), an interval, a color
    public static String getJSONTypeName(GType type) {
        GType dataType = type != null ? type.getDataType() : null;
        if (dataType instanceof GZDateTimeType)
            return "zdatetime";
        if (dataType instanceof GDateTimeType)
            return "datetime";
        if (dataType instanceof GTimeType)
            return "time";
        if (dataType instanceof GIntervalType)
            return "interval";
        if (dataType instanceof GColorType)
            return "color";
        return getJSTypeName(type);
    }

    // a footer is converted by its type alone: a property named image names an image by its value, not by its footer,
    // which the server sends as it is (FormChanges.getConvertData)
    public static JavaScriptObject convertToJSValue(GPropertyDraw property, PValue value, RendererType rendererType, boolean imageToHTML) {
        return convertToJSValue(property.getRenderType(rendererType), rendererType != RendererType.FOOTER ? property : null, imageToHTML, value);
    }

    // ===== the casts between Java's values and JS's own
    public static native JavaScriptObject fromString(String string) /*-{
        return string;
    }-*/;
    public static native String toString(JavaScriptObject string) /*-{
        return string;
    }-*/;
    private static native JavaScriptObject fromDouble(double d) /*-{
        return d;
    }-*/;
    public static native int toInt(JavaScriptObject d) /*-{
        return d;
    }-*/;
    private static native double toDouble(JavaScriptObject d) /*-{
        return d;
    }-*/;
    public static native JavaScriptObject fromBoolean(boolean b) /*-{
        return b;
    }-*/;
    private static native boolean toBoolean(JavaScriptObject b) /*-{
        return b;
    }-*/;
    public static native <T> JavaScriptObject fromObject(T object) /*-{
        return object;
    }-*/;
    public static native <T> T toObject(JavaScriptObject object) /*-{
        return object;
    }-*/;
}
