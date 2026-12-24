package lsfusion.gwt.client.classes.data;

import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.classes.GClass;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;

import java.io.Serializable;
import java.text.ParseException;

import static lsfusion.gwt.client.form.filter.user.GCompare.*;

public abstract class GDataType extends GType implements GClass {
    @Override
    public GDataType getDataType() {
        return this;
    }

    // a value as its exact text, in no locale, as the form's state gives it - but an interval (GIntervalType.formatJSONString) -:
    // a number as JS writes it, a date or a time in ISO with its seconds and milliseconds, a color or an interval in a
    // shape of its own (GIntegralType, GADateType, GColorType, GIntervalType), any other value as its own text - what a
    // row's key writes of an object's value (GGroupObjectValue.toKeyString)
    public String formatISOString(PValue value) {
        return String.valueOf(PValue.convertFileValueBack(value));
    }
    // ... and back, null where the type does not read such a text - a file, a text search's value -: what a row's key is
    // read back by (GGroupObjectValue.fromKeyString)
    public PValue parseISOString(String value) throws ParseException {
        return null;
    }
    // a value in a row's key as a typed value, made one as a cell's value is (GFormChanges.remapValues)
    @Override
    public PValue convertKeyValue(Serializable value) {
        return PValue.convertFileValue(value);
    }
    // ... which a row's key writes as this exact text - a date or a time not by its DTO's toString, which is no text of
    // it (assert false) -, and reads such a text back as parseISOString reads it
    @Override
    public String formatKeyValue(Serializable value) {
        return formatISOString(convertKeyValue(value));
    }
    @Override
    public Serializable parseKeyValue(String text) throws ParseException {
        return PValue.convertFileValueBack(parseISOString(text));
    }

    @Override
    public boolean hasChildren() {
        return false;
    }

    @Override
    public GCompare[] getFilterCompares() {
        return new GCompare[] {EQUALS, GREATER, LESS, GREATER_EQUALS, LESS_EQUALS};
    }
}
