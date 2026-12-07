package lsfusion.gwt.client.classes.data;

import lsfusion.gwt.client.classes.GTextBasedType;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;

import java.text.ParseException;

public abstract class GFormatType extends GTextBasedType {

    @Override
    public String getDefaultWidthString(GPropertyDraw propertyDraw) {
        PValue defaultWidthValue = getDefaultWidthValue();
        if(defaultWidthValue != null)
            return formatString(defaultWidthValue, propertyDraw.getPattern());
        return super.getDefaultWidthString(propertyDraw);
    }

    // Override formatString from GType to provide formatted string representation
    @Override
    public abstract String formatString(PValue value, String pattern);

    protected PValue getDefaultWidthValue() {
        return null;
    }

    // a value as a native input of it has it - the input's value - and back: none for a type with no native input
    public String formatInputString(PValue value) {
        throw new UnsupportedOperationException();
    }
    public PValue parseInputString(String value) throws ParseException {
        throw new UnsupportedOperationException();
    }
}
