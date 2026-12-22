package lsfusion.gwt.client.form.object.table.controller;

import lsfusion.gwt.client.GFormChanges;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.filter.user.controller.GFilterInputController;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGroupObjectUserPreferences;
import lsfusion.gwt.client.form.order.user.GUserOrdersController;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.view.Column;

import java.util.List;

// what draws a TABLE's rows - of a list's group's grid, or of a tree, one for all its groups (GGridController,
// GTreeController) -, whoever draws them, chosen once (GReactFormData.createGridController, createTreeController): the
// platform's table (GPlatformTableController), or the rows React draws (GReactFormData.TablePart). First what the
// filter input controller of the table's FILTERS asks of them (GFilterInputController): the cell a new condition starts
// on - its column, and the row the table is on, -1 for none - and that cell's value; and what the platform's rows ask
// besides: the columns a condition can be on and the focus taken back once they are applied. The conditions themselves
// are the table's user filters' (GUserFiltersController), which send them
public interface GTableController {
    GPropertyDraw getSelectedFilterProperty();
    GGroupObjectValue getSelectedColumnKey();
    // ... the two together: the column a new condition starts on, null for none - found once where the rows a React
    // view draws give it (GReactFormData.TablePart)
    default Column getSelectedFilterColumn() {
        GPropertyDraw property = getSelectedFilterProperty();
        return property != null ? new Column(property, getSelectedColumnKey()) : null;
    }
    int getSelectedRow();
    PValue getSelectedValue(GPropertyDraw property, GGroupObjectValue columnKey);
    // ... that value as a condition on its column takes it: its separator escaped by the comparison it is put in
    default PValue getSelectedFilterValue(Column column, GCompare compare) {
        return PValue.escapeSeparator(getSelectedValue(column.property, column.columnKey), compare);
    }
    List<Pair<Column, String>> getFilterColumns();
    List<Pair<Column, String>> getOrderColumns();

    boolean focusFirstWidget(FocusUtils.Reason reason);

    // ... and the filter input controller itself, given to the rows once it is made over them
    // (GFormController.initializeTable), and told that they have changed, once per delta
    // (GFilterInputController.update): by a table of the platform's, which gives it its keys too, by the projection
    // where React draws the rows
    void bindFilter(GFilterInputController filter);

    // ... and the platform's ORDERS editor, where the design places one, driven with the table as the filter input is
    void bindOrders(OrdersEditor editor);

    interface OrdersEditor extends GUserOrdersController.View {
        void setVisible(boolean visible);
        void destroy();
    }

    // ... and what a React view says of the columns above - of its lists and of its properties' FILTERs
    // (GReactFormData.ListPart, FilterPart) -, any number of them, told as those two are
    void bindColumns(Runnable update);

    // the form's controller of each group - the platform's table itself, or the group's rows' part
    GGroupController getGroupController(GGroupObject group);

    // ===== what the form asks of every table's rows alike, whoever draws them (GFormController.tableControllers): the
    // delta applied, its index and its changes given - a table of the platform's draws it; the rows React draws tell
    // the filters and orders given to them, and a grid's rows the form what the delta changed of their selection, the
    // projection publishing what React draws -; the form closing - what either keeps for the life of the page let go
    // of: a table's views, the filters and orders -; and the user preferences of the table's views, a platform grid's
    // only
    void update(long requestIndex, GFormChanges fc);
    void destroy();
    default void addUserPreferences(List<GGroupObjectUserPreferences> user, List<GGroupObjectUserPreferences> general) {
    }
}
