package lsfusion.gwt.client.classes.data;

import com.google.gwt.i18n.client.NumberFormat;
import lsfusion.gwt.client.classes.GInputType;

public class GYearType extends GIntegerType {
    public static GYearType instance = new GYearType();

    @Override
    protected NumberFormat getDefaultFormat() {
        return NumberFormat.getFormat("0");
    }

    private final static GInputType inputType = new GInputType("year");
    @Override
    public GInputType getValueInputType() {
        return inputType;
    }
}
