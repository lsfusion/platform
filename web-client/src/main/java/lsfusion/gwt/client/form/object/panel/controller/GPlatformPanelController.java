package lsfusion.gwt.client.form.object.panel.controller;

import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.view.ComponentViewWidget;
import lsfusion.gwt.client.form.design.view.ComponentWidget;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GPlatformPropertyController;
import lsfusion.gwt.client.form.property.*;

import java.util.ArrayList;

import static java.lang.Boolean.TRUE;

// a set of property draws shown as panel renderers. What differs between the kinds of panel is not HOW the readers
// are forwarded - that is all here - but what a renderer's key means and where its widget goes, which each subclass
// answers with the placement methods below.
public abstract class GPlatformPanelController extends GPlatformPropertyController {

    protected final NativeSIDMap<GPropertyDraw, GPropertyPanelController> propertyControllers = new NativeSIDMap<>();

    protected GPlatformPanelController(GFormController formController) {
        super(formController);
    }

    // every ATTRIBUTE reader lands here: which property it belongs to and which axis it was read over are the reader's
    // own answers, so this does not repeat them per attribute. The value itself, its loading flag and showIf are NOT
    // attributes and keep their own paths (updateProperty / updateLoadings / updateShowIfValues).
    @Override
    public void updateAttribute(GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        GPropertyDraw property = formController.getProperty(reader.propertyID);
        GPropertyPanelController propertyController = propertyControllers.get(property);
        // not there yet: what the server says of a property with none of its values (GPendingReader), in an answer
        // older than this panel - of a group switched to the view it draws the rows of while a request was on its
        // way. The panel gets it with the property
        if (propertyController == null)
            return;
        propertyController.setAttributeValues(reader, values);

        updatedProperties.put(property, TRUE);
    }

    // ---- how this controller's renderers are keyed and placed ----
    //
    // A property draw has one panel renderer per key, and everything below depends on what a key MEANS for the
    // controller drawing it: which part of a full key identifies a renderer, whether it draws a row, where its widget
    // goes, whether the key order is a layout order, which renderers should exist at all, and which one focus goes to.
    //
    // The FORM's panel keys them by COLUMN - one renderer per column group value, all of them in the property's own
    // panel, in key order. A group's ROWS key them by row - the property is platform-drawn on a grid that a CUSTOM
    // REACT view draws, so there is one renderer per row and React decides where each of them appears.

    // which part of a full key identifies the renderer. Getting this wrong is silent: the lookup simply misses, so the
    // caller records no optimistic value, no loading state and no request to reconcile, and a lost edit reads as a slow
    // server rather than as a bug
    public abstract GGroupObjectValue getRendererKey(GPropertyDraw property, GGroupObjectValue fullCurrentKey);

    // the ROW a renderer draws, or null when it draws its group's current object. It becomes the renderer's row key,
    // which is what makes its full key - and so every value it reads and every change it makes - address that row
    public abstract GGroupObjectValue getRowKey(GGroupObjectValue rendererKey);

    public abstract void addRenderer(GGroupObjectValue rendererKey, GPropertyDraw property, ComponentViewWidget view, int index);

    public abstract void removeRenderer(GGroupObjectValue rendererKey, GPropertyDraw property, ComponentViewWidget view);

    // whether a key that moved to another position has to be rebuilt there. In a panel the position IS the layout, so
    // it does; for rows the order is merely the one they arrived in, and rebuilding on it would drop focus and any edit
    // in progress on every re-sort
    public abstract boolean recreateRendererOnMove(int oldIndex, int newIndex);

    // whether these renderers should exist at all right now. A hidden panel property makes one only to carry a key or
    // mouse binding; a per-row property is the row's actual editor, so it always does
    public abstract boolean shouldCreateRenderers(GPropertyDraw property);

    // the widget the FORM lays out for this property, or null when the renderer made at init is that widget itself
    // (a plain panel property) or when there is nothing for the form to lay out (a per-row property)
    public abstract Widget getFormWidget(GPropertyDraw property);

    // the keys this property should have renderers for, given the column keys the server sent. They ARE those keys
    // unless the property is drawn per row, in which case it is drawn for each of the group's rows in each of them
    public abstract ArrayList<GGroupObjectValue> getRendererKeys(ArrayList<GGroupObjectValue> columnKeys);

    // whether this property has exactly ONE renderer, known in advance and made by initView. Otherwise they come and go
    // with the keys: one per column value when grouped in columns, one per row when drawn per row, and none at all for
    // a hidden property with no binding to carry
    public abstract boolean isSingleRenderer(GPropertyDraw property);

    // the row of the renderers focus goes to, the first of them drawn (GPropertyPanelController.getFocusRenderer): null of
    // renderers with no row of their own (getRowKey)
    public abstract GGroupObjectValue getFocusRow();

    @Override
    public void updateLoadings(GLoadingReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        GPropertyDraw property = formController.getProperty(reader.propertyID);
        propertyControllers.get(property).setLoadings(values);

        updatedProperties.put(property, TRUE);
    }

    @Override
    public void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values) {
        GPropertyPanelController propertyController = propertyControllers.get(property);
        if(!updateKeys) {
            if (propertyController == null) {
                propertyController = new GPropertyPanelController(property, formController, this);

                // null when the form lays nothing out for this property: it is drawn once per row, inside the rows
                ComponentWidget view = propertyController.initView();
                if (view != null)
                    getFormLayout().addBaseComponent(property, view, (FocusUtils.Reason reason) -> focusFirstWidget(reason));

                propertyControllers.put(property, propertyController);
            }
            propertyController.updateKeys(columnKeys);
        }
        propertyController.setPropertyValues(values, updateKeys);

        updatedProperties.put(property, Boolean.TRUE);
    }

    @Override
    public void removeProperty(GPropertyDraw property) {
        GPropertyPanelController propertyController = propertyControllers.remove(property);

        if (propertyController != null && propertyController.hasFormView())
            getFormLayout().removeBaseComponent(property);
    }

    private NativeSIDMap<GPropertyDraw, Boolean> updatedProperties = new NativeSIDMap<>();

    public void update() {
        updatedProperties.foreachKey(property -> propertyControllers.get(property).update());
        updatedProperties.clear();
    }

    // the form is closing: nothing will ask these renderers for anything again, and a renderer left behind stays
    // reachable from MainFrame's static color-theme listener list for the life of the page - EVERY panel renderer,
    // the form panel's and the per-row ones alike
    public void destroy() {
        propertyControllers.foreachValue(GPropertyPanelController::destroyRenderers);
    }

    public boolean isEmpty() {
        return propertyControllers.isEmpty();
    }

    public boolean containsProperty(GPropertyDraw property) {
        return propertyControllers.containsKey(property);
    }

    @Override
    public void updateShowIfValues(GShowIfReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        GPropertyDraw property = formController.getProperty(reader.propertyID);
        GPropertyPanelController propertyController = propertyControllers.get(property);
        if (propertyController == null) // not there yet, as for an attribute (updateAttribute)
            return;
        propertyController.setShowIfs(values);

        updatedProperties.put(property, TRUE); // in grid it is a little bit different (when removing showif, updatedProperties is not flagged), however it's not that important
    }

    public void focusProperty(GPropertyDraw propertyDraw) {
        GPropertyPanelController propertyPanelController = propertyControllers.get(propertyDraw);
        if (propertyPanelController != null) {
            propertyPanelController.focus(FocusUtils.Reason.ACTIVATE);
        }
    }

    public boolean focusFirstWidget(FocusUtils.Reason reason) {
        if (propertyControllers.isEmpty()) {
            return false;
        }

        for (GPropertyDraw property : formController.getPropertyDraws()) {
            GPropertyPanelController propController = propertyControllers.get(property);
            if (propController != null) {
                if (property.isFocusable() && propController.focus(reason)) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value) {
        GPropertyPanelController panelController = propertyControllers.get(property);
        return panelController != null ? panelController.setLoadingValueAt(fullCurrentKey, value) : null;
    }

    @Override
    public PValue getValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey) {
        GPropertyPanelController panelController = propertyControllers.get(property);
        return panelController != null ? panelController.getValueAt(fullCurrentKey) : null;
    }

    @Override
    public PValue getAttributeAt(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key) {
        GPropertyPanelController panelController = propertyControllers.get(property);
        return panelController != null ? panelController.getAttributeAt(reader, key) : null;
    }

    @Override
    public boolean isPropertyShown(GPropertyDraw property) {
        return containsProperty(property);
    }
    @Override
    public boolean isColumnShown(GPropertyDraw property, GGroupObjectValue columnKey) {
        GPropertyPanelController panelController = propertyControllers.get(property);
        return panelController == null || panelController.isColumnShown(columnKey);
    }

    // its bindings: taken on the renderer focus goes to (GPropertyPanelController.getBindingWidget), none while the
    // panel has none of the property
    @Override
    public Widget getBindingWidget(GPropertyDraw property) {
        GPropertyPanelController propertyController = propertyControllers.get(property);
        return propertyController != null ? propertyController.getBindingWidget() : null;
    }
    @Override
    public void onBinding(GPropertyDraw property, Event event) {
        propertyControllers.get(property).onBinding(event);
    }
}
