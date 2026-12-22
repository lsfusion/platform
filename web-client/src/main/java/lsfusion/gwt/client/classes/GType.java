package lsfusion.gwt.client.classes;

import lsfusion.gwt.client.base.Result;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.classes.data.GDataType;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.design.GFontMetrics;
import lsfusion.gwt.client.form.design.view.CaptionWidget;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;
import lsfusion.gwt.client.form.property.panel.view.ActionOrPropertyValueController;
import lsfusion.gwt.client.form.property.panel.view.PanelRenderer;
import lsfusion.gwt.client.form.property.panel.view.PropertyPanelRenderer;

import java.io.Serializable;
import java.text.ParseException;

public abstract class GType implements Serializable {
    public PanelRenderer createPanelRenderer(GFormController form, ActionOrPropertyValueController controller, GPropertyDraw property, GGroupObjectValue columnKey, GGroupObjectValue rowKey, Result<CaptionWidget> captionContainer) {
        return new PropertyPanelRenderer(form, controller, property, columnKey, rowKey, captionContainer);
    }

    public abstract CellRenderer createCellRenderer(GPropertyDraw property);

    public RequestValueCellEditor createCellEditor(EditManager editManager, GPropertyDraw editProperty, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput) {
        return null;
    }
    // whether the cell can take the type's editor, by the inputs of the two types, whatever DESIGN has set for the cell;
    // where it can not, the value is asked in the input dialog, which draws the editor itself (GFormActionDispatcher)
    public boolean canEditIn(EditContext editContext) {
        return getValueInputType().canEditIn(editContext.getProperty().getRenderType(editContext.getRendererType()).getValueInputType());
    }

    public GSize getValueWidth(GFont font, GPropertyDraw propertyDraw, boolean needNotNull, boolean globalCaptionIsDrawn) {
        if(propertyDraw.charWidth != -1)
            return getDefaultCharWidth(font, propertyDraw);

        return getDefaultWidth(font, propertyDraw, globalCaptionIsDrawn);
    }

    public GSize getDefaultWidth(GFont font, GPropertyDraw propertyDraw, boolean globalCaptionIsDrawn) {
        return getDefaultCharWidth(font, propertyDraw);
    }

    private GSize getDefaultCharWidth(GFont font, GPropertyDraw propertyDraw) {
        return GFontMetrics.getStringWidth(font, propertyDraw.charWidth != -1 ? GFontMetrics.getDefaultWidthString(propertyDraw.charWidth) : getDefaultWidthString(propertyDraw));
    }

    public GSize getValueHeight(GFont font, GPropertyDraw propertyDraw, boolean globalCaptionIsDrawn) {
        if(propertyDraw.charHeight != -1)
            return getDefaultCharHeight(font, propertyDraw);

        return getDefaultHeight(font, propertyDraw, globalCaptionIsDrawn);
    }

    public GSize getDefaultHeight(GFont font, GPropertyDraw propertyDraw, boolean globalCaptionIsDrawn) {
        return getDefaultCharHeight(font, propertyDraw);
    }

    private GSize getDefaultCharHeight(GFont font, GPropertyDraw propertyDraw) {
        return GFontMetrics.getStringHeight(font, propertyDraw.charHeight != -1 ? propertyDraw.charHeight : getDefaultCharHeight());
    }

    protected String getDefaultWidthString(GPropertyDraw propertyDraw) {
        return GFontMetrics.getDefaultWidthString(getDefaultCharWidth());
    }

    protected int getDefaultCharWidth() {
        throw new UnsupportedOperationException();
    }

    public int getDefaultCharHeight() {
        return 1;
    }

    public abstract GCompare[] getFilterCompares();

    // Parse string to PValue (for paste)
    public abstract PValue parseString(String s, String pattern) throws ParseException;

    // Format PValue to string (inverse of parseString, for copy)
    public abstract String formatString(PValue value, String pattern);

    public GEditBindingMap.EditEventFilter getEditEventFilter() {
        return null;
    }

    public boolean isId(){
        return false;
    }

    // the data type a value of this type is stored / rendered / changed as: a data type is its own (GDataType),
    // an object's value is its long id (GObjectType)
    public abstract GDataType getDataType();

    // a value of an object of this type in a row's key as a typed value - of a custom class the object's id -, which a
    // row gives by the object's name, as JS or JSON has a cell's value (GGroupObjectValue.writeObjectValues)
    public abstract PValue convertKeyValue(Serializable value);
    // ... and as the row's key writes it, exactly, in no locale (GGroupObjectValue.toKeyString)
    public abstract String formatKeyValue(Serializable value);
    // ... and back, as the type reads such a text - coerced, as a paste or an agent's value is: an integer's 1.25 as 1 -,
    // null for a text it reads no value of; the key does not say its values' types, its group's objects do
    // (GGroupObjectValue.fromKeyString)
    public abstract Serializable parseKeyValue(String text) throws ParseException;

    public GType getFilterMatchType() {
        return this;
    }

    private final static GInputType inputType = new GInputType("text");
    public GInputType getValueInputType() {
        return inputType;
    }
}
