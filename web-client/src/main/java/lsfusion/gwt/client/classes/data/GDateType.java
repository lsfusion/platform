package lsfusion.gwt.client.classes.data;

import com.google.gwt.core.client.JsDate;
import com.google.gwt.i18n.client.DateTimeFormat;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.classes.GDateDTO;
import lsfusion.gwt.client.form.property.cell.classes.controller.DateCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;

import java.text.ParseException;
import java.util.Date;

public class GDateType extends GADateType {

    public static GDateType instance = new GDateType();

    @Override
    public DateTimeFormat getFormat(String pattern) {
        return GwtSharedUtils.getDateFormat(pattern);
    }

    @Override
    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        return new DateCellEditor(this, editManager, editProperty);
    }

    @Override
    protected DateTimeFormat[] getFormats(String pattern) {
        return GwtClientUtils.add(super.getFormats(pattern), new DateTimeFormat[] { GwtSharedUtils.getDefaultDateFormat() }, DateTimeFormat[]::new);
    }

    @Override
    public DateTimeFormat getInputFormat() {
        return DateTimeFormat.getFormat("yyyy-MM-dd");
    }

    @Override
    protected String getISOName() {
        return "a date";
    }

    @Override
    public JsDate toJsDate(PValue value) {
        return PValue.getDateValue(value).toJsDate();
    }

    @Override
    public PValue fromJsDate(JsDate date) {
        return PValue.getPValue(GDateDTO.fromJsDate(date));
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeDateCaption();
    }

    public static Date parseDate(String value, DateTimeFormat... formats) throws ParseException {
        for (DateTimeFormat format : formats) {
            Double time = parseMoment(value, format.getPattern());
            if (time != null)
                return new Date(time.longValue());
            try {
                return format.parseStrict(value);
            } catch (IllegalArgumentException ignore) {
            }
        }
        throw new ParseException("string " + value + "can not be converted to date", 0);
    }

    // a date moment reads strictly, but for a time of 24 hours, which it takes for the next day's start: no time of a day,
    // as the GWT format reads it. The hour as given is the fourth of the parts moment read (parsedDateParts) - by a k
    // pattern, of hours 1..24, its 24 made the day's start, 0, already
    private static native Double parseMoment(String value, String pattern)/*-{
        var date = $wnd.moment(value, $wnd.moment().toMomentFormatString(pattern), true);
        return date.isValid() && date.parsingFlags().parsedDateParts[3] !== 24 ? date.valueOf() : null;
    }-*/;

}
