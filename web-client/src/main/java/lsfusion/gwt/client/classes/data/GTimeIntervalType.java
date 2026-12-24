package lsfusion.gwt.client.classes.data;

import com.google.gwt.core.client.JsDate;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.form.property.cell.classes.GTimeDTO;

public class GTimeIntervalType extends GIntervalType {

    public static GTimeIntervalType instance = new GTimeIntervalType();

    @Override
    public String getIntervalType() {
        return "TIME";
    }

    @Override
    protected GADateType getTimeSeriesType() {
        return GTimeType.instance;
    }

    // a bound's day is no part of the value: whatever day it has here - the picker's is the current one, or the old
    // value's -, it is put on the one all times are on, for the same times to be the same interval
    @Override
    protected long fromJsDate(JsDate date) {
        return super.fromJsDate(GTimeDTO.fromJsDate(date).toJsDate());
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeTimeIntervalCaption();
    }
}
