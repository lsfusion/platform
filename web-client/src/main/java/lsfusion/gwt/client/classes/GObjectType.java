package lsfusion.gwt.client.classes;

import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.classes.data.GDataType;
import lsfusion.gwt.client.classes.data.GLongType;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.object.GCustomObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.classes.controller.LongCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.view.IntegralCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;

import java.io.Serializable;
import java.text.ParseException;

import static lsfusion.gwt.client.form.filter.user.GCompare.*;

public class GObjectType extends GType {
    public static final GObjectType instance = new GObjectType();

    @Override
    public CellRenderer createCellRenderer(GPropertyDraw property) {
        return new IntegralCellRenderer(property);
    }

    @Override
    public GDataType getDataType() {
        return GLongType.instance;
    }

    // an object in a row's key as its value, its id (getDataType): of an object the form has a GCustomObjectValue, of
    // one a key or a row's objects' values name a Long, read back (parseKeyValue, GGroupObjectValue.readObjectValues)
    // to be looked up among the rows the form has (GFormController.readRow)
    @Override
    public PValue convertKeyValue(Serializable value) {
        return PValue.getPValue(value instanceof GCustomObjectValue ? ((GCustomObjectValue) value).id : (Long) value);
    }
    // ... which a key writes as its digits, as the type writes its value (formatString)
    @Override
    public String formatKeyValue(Serializable value) {
        return PValue.getStringValue(convertKeyValue(value));
    }
    // ... and back, the id the server finds the object by (GUnreadObject): its digits exactly, past 2^53 too; another
    // spelling as its data type reads it, coerced as an agent's value of an object is (JSValueConverter)
    @Override
    public Serializable parseKeyValue(String text) throws ParseException {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return getDataType().parseKeyValue(text);
        }
    }

    @Override
    protected int getDefaultCharWidth() {
        return 13;
    }

    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, EditContext editContext) {
        return new LongCellEditor(editManager, editProperty);
    }

    @Override
    public GCompare[] getFilterCompares() {
        return new GCompare[] {EQUALS, GREATER, LESS, GREATER_EQUALS, LESS_EQUALS};
    }

    @Override
    public PValue parseString(String s, String pattern) throws ParseException {
        throw new ParseException("Object class doesn't support conversion from string", 0);
    }

    @Override
    public String formatString(PValue value, String pattern) {
        return PValue.getStringValue(value);
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeObjectCaption();
    }

    @Override
    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        // to be able to filter objects if key0 is known. If return null, the filter input field will be read-only
        return new LongCellEditor(editManager, editProperty);
    }
}
