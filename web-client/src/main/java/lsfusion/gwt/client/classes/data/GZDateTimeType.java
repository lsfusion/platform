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
import lsfusion.gwt.client.view.MainFrame;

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

    // ... and exactly, with the offset of the time zone the form shows it in (MainFrame.timeZone) at its moment: the
    // string names the moment whatever the time zone it is read in - the hour a clock goes back twice has two moments of
    // each time -, in English digits whatever locale the page gives moment
    @Override
    public String formatISOExactString(PValue value) {
        return formatISOOffsetString(PValue.getZDateTimeValue(value).instant, MainFrame.timeZone);
    }
    private static native String formatISOOffsetString(double instant, String timeZone)/*-{
        return (timeZone != null ? $wnd.moment.tz(instant, timeZone) : $wnd.moment(instant)).locale('en').format('YYYY-MM-DDTHH:mm:ss.SSSZ');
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
