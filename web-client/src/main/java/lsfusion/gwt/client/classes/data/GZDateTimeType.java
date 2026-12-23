package lsfusion.gwt.client.classes.data;

import com.google.gwt.core.client.JsDate;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.classes.GZDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.ZDateTimeCellEditor;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;

import java.text.ParseException;

public class GZDateTimeType extends GDateTimeType {
    public static GZDateTimeType instance = new GZDateTimeType();

    @Override
    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        return new ZDateTimeCellEditor(this, editManager, editProperty);
    }

    // we want to have string width independent of the timezone
    @Override
    public String getDefaultWidthString(GPropertyDraw propertyDraw) {
        return GDateTimeType.instance.getDefaultWidthString(propertyDraw);
    }

    // ... and exactly as the server writes one in integration (ZDateTimeClass: ISO_INSTANT): its moment in UTC - the
    // string names the moment whatever the time zone it is read in, in the hour a clock goes back twice too -; read back
    // as the moment a string with an offset names, Z among them, or, with none, as a time in the form's time zone
    @Override
    public String formatISOString(PValue value) {
        return formatISOInstant(PValue.getZDateTimeValue(value).instant);
    }
    @Override
    public PValue parseISOString(String value) throws ParseException {
        Double instant = parseISOInstant(value);
        return instant != null ? PValue.getPValue(new GZDateTimeDTO(instant.longValue())) : super.parseISOString(value);
    }

    // ... and why a string is not read so: an offset is read here, so none is dropped - its moment, or a time in the
    // form's time zone
    @Override
    public String getISORefusal(String value) {
        return "is not " + getISOName() + ": a date and time with a time zone is given as a Date, or as its ISO string: its moment, '2026-11-15T07:30:15.250Z',"
                + " or with another offset up to 18 hours, '2026-11-15T10:30:15+03:00', or as the form's time zone has it, " + super.getISOShapes();
    }

    // null for a moment beyond the last one a Date has, as JSON writes an invalid Date: toISOString throws on it
    private static native String formatISOInstant(double instant)/*-{
        return new Date(instant).toJSON();
    }-*/;
    // ... the moment such a string names, null for none: read strictly, as a date is - each field as it is written, none
    // carried into the next, as Date.parse carries February 30 into March, nor a year below 100 into the 1900s, as
    // Date.UTC does -, the offset within the 18 hours an offset has (ZoneOffset, by which the server reads it)
    private static native Double parseISOInstant(String value)/*-{
        var m = /^(\d{4})-(\d\d)-(\d\d)T(\d\d):(\d\d):(\d\d)(?:\.(\d{1,3}))?(?:Z|([+-])(\d\d):(\d\d))$/.exec(value);
        if (!m || m[10] > 59 || m[9] * 60 + +m[10] > 18 * 60)
            return null;
        var date = new Date(0);
        date.setUTCFullYear(m[1], m[2] - 1, m[3]);
        date.setUTCHours(m[4], m[5], m[6], m[7] ? (m[7] + "00").substring(0, 3) : 0);
        if (date.getUTCFullYear() != m[1] || date.getUTCMonth() != m[2] - 1 || date.getUTCDate() != m[3]
                || date.getUTCHours() != m[4] || date.getUTCMinutes() != m[5] || date.getUTCSeconds() != m[6])
            return null;
        return date.getTime() - (m[8] ? (m[8] == '-' ? -1 : 1) * (m[9] * 60 + +m[10]) * 60000 : 0);
    }-*/;

    @Override
    public PValue fromJsDate(JsDate date) {
        return GZDateTimeDTO.fromJsDate(date);
    }

    @Override
    public JsDate toJsDate(PValue value) {
        return PValue.getZDateTimeValue(value).toJsDate();
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeZDateTimeCaption();
    }

}
