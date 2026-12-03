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
    public String formatISOExactString(PValue value) {
        return formatISOInstant(PValue.getZDateTimeValue(value).instant);
    }
    @Override
    public PValue parseISOExactString(String value) throws ParseException {
        Double instant = parseISOInstant(value);
        return instant != null ? PValue.getPValue(new GZDateTimeDTO(instant.longValue())) : super.parseISOExactString(value);
    }
    private static native String formatISOInstant(double instant)/*-{
        return new Date(instant).toISOString();
    }-*/;
    private static native Double parseISOInstant(String value)/*-{
        return /^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d{1,3})?(Z|[+-]\d\d:\d\d)$/.test(value) ? Date.parse(value) : null;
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
