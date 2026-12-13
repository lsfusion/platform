package lsfusion.gwt.client.form.object.panel.controller;

import lsfusion.gwt.client.GFormChanges;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.property.GGroupObjectPropertyReader;
import lsfusion.gwt.client.form.property.PValue;

import java.util.ArrayList;
import java.util.function.Consumer;

// the form's controller of a group in PANEL view - or TOOLBAR, or POPUP -, the platform's: the group shows its current
// object alone, whose properties the form's panel draws (GPlatformFormPanelController), so there are no rows here - no
// keys to show, no current row to move, no nodes to open, none of what a row's readers bring (its background,
// foreground, selection, options) to draw -, and the current key, as the server holds it, is the whole key the form
// asks for (GGroupObjectValue.EMPTY), as it was while a grid with no table stood for such a group. The current object
// it keeps apart, for what gives it - the form's state, and React's nodes of the group, which subscribe to it
// (GReactFormData.GroupNode)
public final class GPlatformPanelGroupController implements GGroupController {
    // the current object, as the server sets it - the one the form is opened with, a SEEK - or a call changes it
    // (changeCurrentKey): null for none - before the server sends one, or where it sends the group on none, a key of
    // nulls (GroupObjectInstance.update)
    private GGroupObjectValue currentObject;
    // ... and what shows it, given it as it subscribes and then each other one
    private final ArrayList<Consumer<GGroupObjectValue>> views = new ArrayList<>();
    public void addView(Consumer<GGroupObjectValue> view) {
        views.add(view);
        view.accept(currentObject);
    }

    public GGroupObjectValue getSelectedKey() {
        return GGroupObjectValue.EMPTY;
    }
    @Override
    public GGroupObjectValue getCurrentObject() {
        return currentObject;
    }
    public int getRow(GGroupObjectValue key) {
        return -1;
    }
    public void modifyGroupObject(GGroupObjectValue key, boolean add, int position) {
        assert false : "a group in PANEL view has no rows to add a row to or remove one from";
    }
    public void updateKeys(GGroupObject group, ArrayList<GGroupObjectValue> keys, GFormChanges fc, int requestIndex) {
    }
    public void updateCurrentKey(GGroupObjectValue currentKey) {
        GGroupObjectValue current = isNone(currentKey) ? null : currentKey;
        if (GwtClientUtils.nullEquals(currentObject, current))
            return;
        currentObject = current;
        for (Consumer<GGroupObjectValue> view : views)
            view.accept(current);
    }
    private static boolean isNone(GGroupObjectValue key) {
        for (int i = 0; i < key.size(); i++)
            if (key.getValue(i) != null)
                return false;
        return true;
    }
    public void updateAttribute(GGroupObjectPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
    }
}
