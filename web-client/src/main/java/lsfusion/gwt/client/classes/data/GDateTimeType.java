package lsfusion.gwt.client.classes.data;

import com.google.gwt.core.client.JsDate;
import com.google.gwt.i18n.client.DateTimeFormat;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.classes.GDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.controller.DateTimeCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;

import static lsfusion.gwt.client.base.GwtSharedUtils.*;

public class GDateTimeType extends GADateType {
    public static GDateTimeType instance = new GDateTimeType();

    @Override
    public com.google.gwt.i18n.client.DateTimeFormat getFormat(String pattern) {
        return getDateTimeFormat(pattern);
    }

    @Override
    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        return new DateTimeCellEditor(this, editManager, editProperty);
    }

    @Override
    protected DateTimeFormat[] getFormats(String pattern) {
        return GwtClientUtils.add(super.getFormats(pattern), new DateTimeFormat[] { getDefaultDateTimeShortFormat(), getDefaultDateTimeFormat() }, DateTimeFormat[]::new);
    }

    @Override
    public DateTimeFormat getInputFormat() {
        return DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm");
    }

    @Override
    protected DateTimeFormat getISOFormat() {
        return DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss.SSS");
    }

    // ... a call's: the state's, to the second, to the minute - the input's -, or the day alone, its start
    @Override
    protected DateTimeFormat[] getISOFormats() {
        return new DateTimeFormat[] {getISOFormat(), DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss"), getInputFormat(), GDateType.instance.getInputFormat()};
    }
    @Override
    protected String getISOName() {
        return "a date and time";
    }
    @Override
    protected String getISOShapes() {
        return super.getISOShapes() + ", the start of that day";
    }

    @Override
    public JsDate toJsDate(PValue value) {
        return PValue.getDateTimeValue(value).toJsDate();
    }

    @Override
    public PValue fromJsDate(JsDate date) {
        return PValue.getPValue(GDateTimeDTO.fromJsDate(date));
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeDateTimeCaption();
    }
}
