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

    // a value as its exact text, in no locale, as the form's state gives it: a number as JS writes it, a date or a time in
    // ISO with its seconds and milliseconds (GIntegralType, GADateType), any other value as its own text - what a row's
    // key writes of an object's value (GGroupObjectValue.toKeyString)
    public String formatISOString(PValue value) {
        return String.valueOf(PValue.convertFileValueBack(value));
    }
    // ... and back, null where the type does not read such a text - a boolean, a color, an interval -: what a row's key is
    // read back by (GGroupObjectValue.fromKeyString)
    public PValue parseISOString(String value) throws ParseException {
        return null;
    }
    // a row's key writes a value as this exact text - a date or a time not by its DTO's toString, which is no text of
    // it (assert false) -, and reads it back only in it: one text per value, as exact as the client's value - a number
    // as a double, a time to its milliseconds
    @Override
    public String formatKeyValue(Serializable value) {
        return formatISOString(PValue.convertFileValue(value));
    }
    @Override
    public Serializable parseKeyValue(String text) throws ParseException {
        Serializable read = PValue.convertFileValueBack(parseISOString(text));
        return read != null && formatKeyValue(read).equals(text) ? read : null;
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
