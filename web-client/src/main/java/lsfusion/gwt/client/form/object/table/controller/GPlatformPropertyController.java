package lsfusion.gwt.client.form.object.table.controller;

import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.view.GFormLayout;
import lsfusion.gwt.client.form.design.view.GReactFormData;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.*;

import java.util.ArrayList;

public abstract class GPlatformPropertyController implements GReactFormData.PlatformProperty {

    protected final GFormController formController;

    public GPlatformPropertyController(GFormController formController) {
        this.formController = formController;
    }

    protected GFormLayout getFormLayout() {
        return formController.formLayout;
    }

    // what a reader of a property brings (GExtraPropertyReader.updatePlatform): its loading, its SHOWIF, and any
    // other - an attribute of it, kept by its reader
    public abstract void updateLoadings(GLoadingReader reader, NativeHashMap<GGroupObjectValue, PValue> values);
    public abstract void updateShowIfValues(GShowIfReader reader, NativeHashMap<GGroupObjectValue, PValue> values);
    public abstract void updateAttribute(GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values);

    public abstract boolean isPropertyShown(GPropertyDraw property);
    public abstract void focusProperty(GPropertyDraw propertyDraw);

    public abstract void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values);
    public abstract void removeProperty(GPropertyDraw property);

    public abstract Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value);
    // ... and what it has of a cell - its value, the server's with the client's own on top, and what a reader brings -,
    // null for none: what React's rows answer of a platform-drawn column's cell (GReactFormData.PlatformPropertyEntry),
    // and what a call's pick of a selection is made against (GFormController.classicChangeProperty)
    public abstract PValue getValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey);
    public abstract PValue getAttributeAt(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue fullCurrentKey);

    // ===== the platform's side of the form's controller of a property (GPropertyController): its values into its
    // view, for the columns the grids show now; any reader of it by that reader's own update of this controller; its
    // drop - its view goes, if it made one: a drop is sent without checking that the property was ever sent for an
    // update
    public void updateValue(GPropertyDraw property, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
        updateProperty(property, GPropertyDraw.getColumnKeys(property, formController.getCurrentGridObjects()), partial, values);
    }
    public void updateOther(GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
        reader.updatePlatform(this, values);
    }
    public void updateLabel(GExtraLabelReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
        reader.updatePlatform(this, values);
    }
    public void dropProperty(GPropertyDraw property) {
        if (isPropertyShown(property))
            removeProperty(property);
    }
}
