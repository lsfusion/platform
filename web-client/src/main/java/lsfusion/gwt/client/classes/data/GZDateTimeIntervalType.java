package lsfusion.gwt.client.classes.data;

import com.google.gwt.core.client.JsDate;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.classes.GZDateTimeDTO;

public class GZDateTimeIntervalType extends GDateTimeIntervalType {

    public static GZDateTimeIntervalType instance = new GZDateTimeIntervalType();

    // we want to have string width independent of the timezone
    @Override
    public String getDefaultWidthString(GPropertyDraw propertyDraw) {
        return GDateTimeIntervalType.instance.getDefaultWidthString(propertyDraw);
    }

    @Override
    public String getIntervalType() {
        return "ZDATETIME";
    }

    // a bound is a moment, shown and picked in the form's time zone, as a ZDATETIME is
    @Override
    protected JsDate toJsDate(long epoch) {
        return new GZDateTimeDTO(epoch).toJsDate();
    }
    @Override
    protected long fromJsDate(JsDate date) {
        return PValue.getZDateTimeValue(GZDateTimeDTO.fromJsDate(date)).instant;
    }

    @Override
    protected GADateType getTimeSeriesType() {
        return GZDateTimeType.instance;
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeZDateTimeIntervalCaption();
    }
}
