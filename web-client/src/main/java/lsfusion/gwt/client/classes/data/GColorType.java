package lsfusion.gwt.client.classes.data;

import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.classes.GInputType;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.classes.ColorDTO;
import lsfusion.gwt.client.form.property.cell.classes.controller.ColorCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.view.ColorCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;

import java.text.ParseException;

public class GColorType extends GDataType {
    public static GColorType instance = new GColorType();

    @Override
    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        return new ColorCellEditor(editManager, editProperty);
    }

    @Override
    public CellRenderer createCellRenderer(GPropertyDraw property) {
        return new ColorCellRenderer(property);
    }

    private final static GInputType inputType = new GInputType("color");
    @Override
    public GInputType getValueInputType() {
        return inputType;
    }

    @Override
    public GSize getDefaultWidth(GFont font, GPropertyDraw propertyDraw, boolean globalCaptionIsDrawn) {
        return GSize.CONST(40);
    }

    @Override
    public PValue parseString(String s, String pattern) throws ParseException {
        try {
            return PValue.getPValue(new ColorDTO(s.substring(s.length() - 6)));
        } catch (Exception e) {
            throw new ParseException("error parsing color", 0);
        }
    }

    @Override
    public String formatString(PValue value, String pattern) {
        ColorDTO color = PValue.getValue(value);
        return color != null ? "#" + color.value : null;
    }

    // a color's text, as it is shown: "#rrggbb" - what the form's state gives (JSValueConverter.convertToJSValue) and a
    // row's key writes
    @Override
    public String formatISOString(PValue value) {
        return formatString(value, null);
    }
    // ... and back, its digits in lower case, as the server sends them (StaticConverters): what a row's key and an
    // agent's color are read by
    @Override
    public PValue parseISOString(String value) {
        return value.matches("#[0-9a-fA-F]{6}") ? PValue.getPValue(new ColorDTO(value.substring(1).toLowerCase())) : null;
    }

    @Override
    public String toString() {
        return ClientMessages.Instance.get().typeColorCaption();
    }
}
