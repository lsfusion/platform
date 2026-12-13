package lsfusion.gwt.client.classes.data;

import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.classes.GInputType;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.classes.controller.LogicalCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.view.LogicalCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;

import java.text.ParseException;

public class GLogicalType extends GDataType {
    public static GLogicalType instance = new GLogicalType(false);

    public static GLogicalType threeStateInstance = new GLogicalType(true);

    public boolean threeState;

    public GLogicalType() {
    }

    public GLogicalType(boolean threeState) {
        this.threeState = threeState;
    }

    @Override
    public CellRenderer createCellRenderer(GPropertyDraw property) {
        return new LogicalCellRenderer(property, threeState);
    }

    @Override
    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        return new LogicalCellEditor(editManager, threeState);
    }

    @Override
    public GSize getDefaultWidth(GFont font, GPropertyDraw propertyDraw, boolean globalCaptionIsDrawn) {
        return GSize.CONST(30);
    }

    @Override
    public PValue parseString(String s, String pattern) throws ParseException {
        return threeState && s == null ? null : fromBoolean(Boolean.parseBoolean(s));
    }
    // a logical's value: false is no value of a two-state logical
    public PValue fromBoolean(boolean value) {
        return threeState ? PValue.getPValue((Boolean) value) : PValue.getPValue(value);
    }

    @Override
    public String formatString(PValue value, String pattern) {
        if (threeState && value == null)
            return null;
        return PValue.getBooleanValue(value) ? "true" : "false";
    }

    // a logical's text, as the form's state gives it: true or false, in any case, read as a paste is (parseString) -
    // false no value of a two-state logical; another text, which a paste takes for false, is no logical's, so no typo
    // names the false row, or is written as false (JSValueConverter.convertFromJSValue)
    @Override
    public PValue parseISOString(String value) throws ParseException {
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false"))
            throw new ParseException("'" + value + "' is not a logical's text: true or false", 0);
        return parseString(value, null);
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeLogicalCaption();
    }

    private final static GInputType inputType = new GInputType("checkbox");
    @Override
    public GInputType getValueInputType() {
        return inputType;
    }
}
