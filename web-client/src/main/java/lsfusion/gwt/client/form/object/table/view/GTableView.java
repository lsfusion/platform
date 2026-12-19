package lsfusion.gwt.client.form.object.table.view;

import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableComponent;
import lsfusion.gwt.client.form.property.GExtraPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// THE VIEW the platform draws a TABLE's rows in (GPlatformTableController.view): a grid's - the list view it shows
// (GListView) -, or a tree (GTreeTable). What the form sends for the table's rows and properties goes to it, a
// property's attribute with the property; what a view does not draw it leaves (the defaults)
public interface GTableView extends TableComponent {

    // keys
    void setCurrentKey(GGroupObjectValue currentKey);
    // ... and the current one as it is set - the row the view is going to be on, set and not shown yet -, null for
    // none, which the form's requests name (GPlatformTableController.getSelectedKey)
    GGroupObjectValue getCurrentKey();
    // ... and its row, -1 for none - none where the view numbers no rows -: the row a new filter condition starts on
    default int getCurrentRow() {
        return -1;
    }
    default void modifyGroupObject(GGroupObjectValue key, boolean add, int position) {
    }
    // ... and the position a key is at there, -1 for none - none where the view takes no rows added or removed
    default int getRow(GGroupObjectValue key) {
        return -1;
    }
    // ... and the rows it has of a group, each by its key (GGroupController.forEachRow)
    void forEachRow(GGroupObject group, Consumer<GGroupObjectValue> row);

    // columns
    void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values); // add or update
    void removeProperty(GPropertyDraw property);
    boolean containsProperty(GPropertyDraw property);
    // A grid can hide a column that the user can still filter by.
    List<Pair<Column, String>> getFilterColumns();
    List<Pair<Column, String>> getOrderColumns();
    void updateOrders(); // the orders the form has for the group changed - a view that shows them reads them there
    void focusProperty(GPropertyDraw propertyDraw);
    // a change of a cell sent, loading until the answer comes (GPropertyController.setLoadingValueAt): its key and its
    // value before - null where the view has no cell for it
    default Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value) {
        return null;
    }

    // rows
    void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values);
    void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values);
    default void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) {
    }
    // ... and what it keeps of them for a row, read back by the row's reader (GGroupObjectPropertyReader.readPlatform):
    // none where the view keeps none - only the grid keeps the rows selected
    PValue getRowBackgroundValue(GGroupObjectValue key);
    PValue getRowForegroundValue(GGroupObjectValue key);
    default PValue getRowSelectValue(GGroupObjectValue key) {
        return null;
    }
    default void updateCustomOptionsValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        //implemented only in GCustom
    }

    // cells: a property's loading - the cells whose changes wait for their answers -, its SHOWIF, and any other reader
    // of it - what the property is drawn with, an attribute of its cells or of its column
    // (GPropertyReader.isColumnAttribute), which a view keeps by the reader and draws what it does from
    void updateLoadings(GPropertyDraw property, NativeHashMap<GGroupObjectValue, PValue> values);
    default void updateShowIfValues(GPropertyDraw property, NativeHashMap<GGroupObjectValue, PValue> values) {
    }
    // ... whether its SHOWIF hides a column of a property grouped in COLUMNS, which the view draws no column of then,
    // read back (GPlatformTableController.isColumnShown): none of a view that keeps no SHOWIF
    default boolean checkShowIf(GPropertyDraw property, GGroupObjectValue columnKey) {
        return false;
    }
    void updateAttribute(GPropertyDraw property, GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values);
    // ... and what it keeps of a cell of a property it shows, read back (GPlatformTableController.getValueAt,
    // getAttributeAt): its value - the server's, the client's own on top -, and what a reader brings, by the key the
    // reader is read over: the cell's, a column's of a reader of the column. Null for none
    PValue getValue(GPropertyDraw property, GGroupObjectValue key);
    PValue getAttribute(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key);
    // ... and the group's view filters as the form has them, which a view of the platform's states itself and keeps:
    // a React component of the group's CUSTOM draws from them (GReactCustom)
    default void changeViewFilters(List<GPropertyFilter> conditions) {
    }
    // ... and those it shows, which the form's state gives (GGroupController.getViewFilters): none where nothing shows
    // them
    default List<GPropertyFilter> getViewFilters() {
        return null;
    }

    // focus
    void focus(FocusUtils.Reason reason);

    default void onClear(){}
    // a property's bindings where the view draws it (GPlatformTableController.getBindingWidget): the widget they are
    // taken with, null where the view takes none - only the grid takes them -, and what one does
    default Widget getBindingWidget(GPropertyDraw property) {
        return null;
    }
    default void onBinding(GPropertyDraw property, Event event) {
    }

    // the view is dropped for good (the form is closing, or the table view is being switched); everything this view
    // registered in a page-lifetime structure (MainFrame's color-theme listener list) has to be unregistered here
    default void destroy(){}

    default boolean isDefaultBoxed() { return true; }
}
