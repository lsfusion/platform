package lsfusion.gwt.client.form.property.cell.classes.view;

import com.google.gwt.dom.client.*;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.property.cell.view.UpdateContext;

public class LogicalCellRenderer extends InputBasedCellRenderer {

    private final boolean threeState;

    public LogicalCellRenderer(GPropertyDraw property, boolean threeState) {
        super(property);
        this.threeState = threeState;
    }

    // drawn as a checkbox whatever the tag, which is the cell's: none when a custom renderer draws the cell, a React
    // component, say, while the platform draws the property's value in a filter
    @Override
    protected boolean isTagInput(RendererType rendererType) {
        return true;
    }

    @Override
    public boolean updateContent(Element element, PValue value, Object extraValue, UpdateContext updateContext) {
        updateInput(getInputElement(element), value, threeState);
        return false;
    }

    public static void updateInput(InputElement input, PValue value, boolean threeState) {
        boolean newValue;
        if(threeState) {
            Boolean value3s = PValue.get3SBooleanValue(value);
            newValue = value3s != null && value3s;
            setIndeterminate(input, value3s == null);
            setDefaultIndeterminate(input, value3s == null);
        } else
            newValue = PValue.getBooleanValue(value);

        input.setChecked(newValue);
        input.setDefaultChecked(newValue);
    }

    private static native void setIndeterminate(InputElement element, boolean indeterminate) /*-{
        element.indeterminate = indeterminate;
    }-*/;

    private static native void setDefaultIndeterminate(InputElement element, boolean indeterminate) /*-{
        element.defaultIndeterminate = indeterminate;
    }-*/;

    private static native boolean isDefaultIndeterminate(InputElement element) /*-{
        return element.defaultIndeterminate;
    }-*/;

    public static void cancelChecked(InputElement input) {
        setIndeterminate(input, isDefaultIndeterminate(input));
        input.setChecked(input.isDefaultChecked());
    }

    //    private String getCBImagePath(Object value) {
//        boolean checked = value != null && (Boolean) value;
//        return GwtClientUtils.getModuleImagePath("checkbox_" + (checked ? "checked" : "unchecked") + ".png");
//    }

    @Override
    public String format(PValue value, RendererType rendererType, String pattern) {
        if(threeState) {
            Boolean value3s = get3sBooleanValue(value);
            return value3s != null ? (value3s ? "TRUE" : "FALSE") : "NULL";
        } else
            return getBooleanValue(value) ? "TRUE" : "FALSE";
    }

    private boolean getBooleanValue(PValue value) {
        return PValue.getBooleanValue(value);
    }

    private Boolean get3sBooleanValue(PValue value) {
        return PValue.get3SBooleanValue(value);
    }
}
