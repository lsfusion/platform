package lsfusion.gwt.client.form.object.table.controller;

import lsfusion.gwt.client.GFormChanges;
import lsfusion.gwt.client.base.Result;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.property.GGroupObjectPropertyReader;
import lsfusion.gwt.client.form.property.PValue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// THE FORM'S CONTROLLER OF A GROUP, settled once where the design says who draws its rows
// (GFormController.groupControllers): the platform's grid or tree, or the rows' part where React draws them - all the
// form sends for the group goes to it, but for what is said apart: what shows its user orders and its user filters
// (GUserOrdersController, GUserFiltersController)
public interface GGroupController {
    GGroupObjectValue getSelectedKey();
    // the current object: of a list's group its current row's key, as getSelectedKey gives it - of a group in PANEL view,
    // which shows it alone, the one the server sets, null for none, kept apart from its key, which is the whole key the
    // form asks for (GPlatformPanelGroupController) -: what the form's state gives of a group with no rows (GFormState)
    default GGroupObjectValue getCurrentObject() {
        return getSelectedKey();
    }
    // the row a key is at, -1 for none: where a row removed before the server answers goes back if the server keeps it
    // (GFormController.asyncAddRemove)
    int getRow(GGroupObjectValue key);
    // the rows it has of the group, each by its key - the group its own, or one of those of the tree it draws -: what
    // the key the page shows of a row names it among (GFormController.readRow). None where there are no rows, of a
    // group in PANEL view
    default void forEachRow(GGroupObject group, Consumer<GGroupObjectValue> row) {
    }
    // ... and the row of a key among them, null for none: what the page's tool and the form's controller name a row by
    // (GFormController.readRow, findRow)
    default GGroupObjectValue findRow(GFormObjects form, GGroupObject group, String key) {
        Result<GGroupObjectValue> found = new Result<>();
        forEachRow(group, row -> {
            if (row.toKeyString(form).equals(key))
                found.set(row);
        });
        return found.result;
    }
    void modifyGroupObject(GGroupObjectValue key, boolean add, int position);
    void updateKeys(GGroupObject group, ArrayList<GGroupObjectValue> keys, GFormChanges fc, int requestIndex);
    void updateCurrentKey(GGroupObjectValue currentKey);
    // the current object as the form changes it, before the server answers - a view's own choice, or a call that
    // chooses a row where another container or the platform draws it -: as the server's, whoever draws the group
    default void changeCurrentKey(GGroupObjectValue currentKey) {
        updateCurrentKey(currentKey);
    }
    // ... and a node of a tree asked to open or close, with the index of its request: shown as asked until the keys of
    // the answer come with that index - nothing to show where the platform draws the tree, which has done it itself
    // (GTreeTable.expandNode), nor where the group is no tree's: a grid's rows and a PANEL group have no nodes
    default void changeExpanded(GGroupObjectValue key, boolean open, long requestIndex) {
    }
    // ... and every node of the group and of the groups below it
    default void changeExpandedAll(boolean open, long requestIndex) {
    }
    // ... and a node and every node under it, opened - a tree's toolbar only opens
    default void changeExpandedUnder(GGroupObjectValue key, long requestIndex) {
    }
    // ... and the group's view filters, the conditions the view that draws its rows states of its own, which the
    // server reports to nobody: shown where a view shows them, on the rows React draws (GReactFormData.GridRowsPart) -
    // a view of the platform's keeps what it states itself
    default void changeViewFilters(List<GPropertyFilter> conditions) {
    }
    // ... and those shown, which a call states (GFormController.changeViewFilters) and the form's state gives
    // (GFormState): none where no call states them, the platform drawing the rows
    default List<GPropertyFilter> getViewFilters() {
        return null;
    }
    // what a reader of the group brings (GGroupObjectPropertyReader): an attribute of its rows or of the group
    void updateAttribute(GGroupObjectPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial);
    // ... and what it has brought for a row - its colors, whether it is selected -, null for none. None where there are
    // no rows, of a group in PANEL view
    default PValue getRowAttributeAt(GGroupObjectPropertyReader reader, GGroupObjectValue key) {
        return null;
    }
}
