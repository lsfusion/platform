package lsfusion.gwt.client.form.object.table.grid.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Element;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;
import lsfusion.gwt.client.form.property.GExtraPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.base.view.ReactRoot;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.view.GAbstractContainerView;
import lsfusion.gwt.client.form.design.view.GReactFormData;
import lsfusion.gwt.client.form.design.view.ReactBaseComponentView;
import lsfusion.gwt.client.form.object.panel.controller.GPlatformRowsPanelController;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.object.table.view.GGridPropertyTable;
import lsfusion.gwt.client.form.property.cell.view.CustomCellRenderer;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// the CUSTOM view of a group's rows whose render function is a React component (ReactRoot.isReactView): what GCustom
// is to a classic render function. The component is given what a React container that draws the group's rows is
// given of the group - its node as `data`, its member as `controller` -, kept as that container's is, by the
// projection's own parts and entries (`state`). The view keeps nothing of the group itself: what the grid tells it,
// as it tells any of its views, it hands on to them, each attribute to the entry of its property by the reader it
// came from; and what it is asked - by the form, by the grid's toolbar, by its filters - it answers from them
public final class GReactCustom extends GPagedListView {
    private final GReactFormData.GroupViewState state;
    private final ReactRoot root;
    // what draws the properties the platform draws in each row, where the group has any (GReactFormData.GroupViewState)
    private GPlatformRowsPanelController rowsPanel;

    public GReactCustom(GFormController form, GPlatformGridController grid, TableContainer tableContainer, String name) {
        super(form, grid, tableContainer);
        state = form.addReactGroupView(grid.groupObject.grid, this::publish, rows -> rowsPanel = form.addRowsPanelController(grid.groupObject, rows));
        root = new ReactRoot(name, state.controller, ReactBaseComponentView.rowsPlacement(form, state, name));
        root.updateData(state.getData());
        Element element = getDrawElement();
        GwtClientUtils.setZeroZIndex(element);
        CustomCellRenderer.setCustomElement(element);
        // drawn while the view is attached - a grid switched to another view detaches it -, and, in a form whose size
        // is fixed as it is shown, before the form is measured. It fills the place of the table, as a classic CUSTOM
        // view does (TableContainer.changeTableComponent), so the component has a box of its own to scroll its rows
        // in. Where a React view places the grid, in that view's tree (ReactRoot.settle)
        form.getFormLayout().mountReactView(root, this, element);
    }
    // ... shrunk to the table's place whatever it draws, which is its size in both directions: what does not fit there
    // goes as the table's overflowHorz / overflowVert say, as in the view of any component - by default the rows a
    // component draws one after another scroll in a box of the view's own (useSeekOnScroll follows it), and nothing it
    // draws covers the page size message below it. The table's focus goes to that element (GPagedListView.
    // getDrawFocusElement), as to the focus element a classic CUSTOM's render sets: the keys that scroll scroll it,
    // as a container scrolls with the focus inside it
    @Override
    protected void addDrawWidget(Widget drawWidget) {
        addFillShrink(drawWidget);
        Element element = drawWidget.getElement();
        GAbstractContainerView.setupOverflow(grid.groupObject.grid, element, true, true);
        element.setTabIndex(-1);
        GwtClientUtils.addClassName(element, "table-focus-element");
        CellRenderer.setFocusElement(element, element);
    }
    // ... and the platform focusing the view - the form shown, a property activated - focuses it
    @Override
    public void focus(FocusUtils.Reason reason) {
        FocusUtils.focus(getDrawElement(), reason);
    }
    // ... and the toolbar replacing the views of the table, which keeps its focus on its box: the view this one
    // replaces leaves it there, and this one passes it on to its element - unless what the component draws has taken
    // it as it was mounted (a window draws the component as it is attached)
    @Override
    public void onRender(Event editEvent) {
        if (FocusUtils.getFocusedElement() == getTableDataFocusElement())
            FocusUtils.focus(getDrawElement(), FocusUtils.Reason.RESTOREFOCUS);
    }
    private void publish(JavaScriptObject data) {
        root.updateData(data);
    }
    // ... and as this view is replaced, the focus its element has goes back to the box: the element goes with the view
    @Override
    public void destroy() {
        if (FocusUtils.getFocusedElement() == getDrawElement())
            FocusUtils.focus(getTableDataFocusElement(), FocusUtils.Reason.RESTOREFOCUS);
        if (rowsPanel != null)
            form.removeRowsPanelController(grid.groupObject);
    }

    private GGroupController getRows() {
        return state.getTableController().getGroupController(grid.groupObject);
    }
    private GPropertyController getEntry(GPropertyDraw property) {
        return state.getPropertyController(property);
    }

    // ===== what the view is told of the group: its rows, the current one, a row added or removed before the answer,
    // its sortings where no ORDERS is placed, its view filters and what a reader of the group brings
    @Override
    public void setKeys(ArrayList<GGroupObjectValue> keys) {
        getRows().updateKeys(grid.groupObject, keys, null, 0);
    }
    @Override
    public void setCurrentKey(GGroupObjectValue currentKey) {
        getRows().updateCurrentKey(currentKey);
    }
    @Override
    public void modifyGroupObject(GGroupObjectValue key, boolean add, int position) {
        getRows().modifyGroupObject(key, add, position);
    }
    @Override
    public void updateOrders() {
        state.updateOrders();
    }
    @Override
    public void changeViewFilters(List<GPropertyFilter> conditions) {
        getRows().changeViewFilters(conditions);
    }
    @Override
    public List<GPropertyFilter> getViewFilters() {
        return getRows().getViewFilters();
    }
    @Override
    public void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        getRows().updateAttribute(grid.groupObject.rowBackgroundReader, values, false);
    }
    @Override
    public void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        getRows().updateAttribute(grid.groupObject.rowForegroundReader, values, false);
    }
    @Override
    public void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) {
        getRows().updateAttribute(grid.groupObject.rowSelectReader, values, updateKeys);
    }
    @Override
    public void updateCustomOptionsValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        getRows().updateAttribute(grid.groupObject.customOptionsReader, values, false);
    }

    // ===== ... of a property: its values, its drop, a change of a cell sent
    @Override
    public void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values) {
        getEntry(property).updateValue(property, values, updateKeys);
    }
    @Override
    public void removeProperty(GPropertyDraw property) {
        getEntry(property).dropProperty(property);
    }
    @Override
    public Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value) {
        return getEntry(property).setLoadingValueAt(property, fullCurrentKey, value);
    }
    // ... and what a reader of it brings, handed on by the reader, which says what kind it is
    // (GExtraPropertyReader.update): whole, as the form sends every one but its loading, which is the cells whose
    // changes are answered
    @Override
    public void updateLoadings(GPropertyDraw property, NativeHashMap<GGroupObjectValue, PValue> values) {
        property.loadingReader.update(getEntry(property), values, true);
    }
    @Override
    public void updateAttribute(GPropertyDraw property, GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        reader.update(getEntry(property), values, false);
    }
    // ... and what they have, read back - the entries' and the rows' part's, which keep it
    @Override
    public PValue getValue(GPropertyDraw property, GGroupObjectValue key) {
        return getEntry(property).getValueAt(property, key);
    }
    @Override
    public PValue getAttribute(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key) {
        return getEntry(property).getAttributeAt(property, reader, key);
    }
    @Override
    public boolean checkShowIf(GPropertyDraw property, GGroupObjectValue columnKey) {
        return !getEntry(property).isColumnShown(property, columnKey);
    }
    @Override
    public PValue getRowBackgroundValue(GGroupObjectValue key) {
        return getRows().getRowAttributeAt(grid.groupObject.rowBackgroundReader, key);
    }
    @Override
    public PValue getRowForegroundValue(GGroupObjectValue key) {
        return getRows().getRowAttributeAt(grid.groupObject.rowForegroundReader, key);
    }
    @Override
    public PValue getRowSelectValue(GGroupObjectValue key) {
        return getRows().getRowAttributeAt(grid.groupObject.rowSelectReader, key);
    }
    // ... and, the delta over, what it changed of the selection told the form (GroupViewState.updateSelection) - not
    // of a delta answering a request made before the view was set, which skips the view's update
    // (GPlatformGridController.updateView) - and nothing to draw: the component draws from what `state` publishes
    @Override
    public void update(Boolean updateState) {
        state.updateSelection();
        updateShown(updateState);
    }

    // ===== what the view is asked: by the form, of the group's rows and of a property's keys and focus - an editor
    // the platform draws in the current row takes the focus, the table where the component draws the property ...
    @Override
    public GGroupObjectValue getCurrentKey() {
        return getRows().getSelectedKey();
    }
    @Override
    public int getCurrentRow() {
        return getRow(getCurrentKey());
    }
    @Override
    public int getRow(GGroupObjectValue key) {
        return getRows().getRow(key);
    }
    @Override
    public void forEachRow(GGroupObject group, Consumer<GGroupObjectValue> row) {
        getRows().forEachRow(group, row);
    }
    @Override
    public boolean containsProperty(GPropertyDraw property) {
        return getEntry(property).isPropertyShown(property);
    }
    @Override
    public Widget getBindingWidget(GPropertyDraw property) {
        return getEntry(property).getBindingWidget(property);
    }
    @Override
    public void onBinding(GPropertyDraw property, Event event) {
        getEntry(property).onBinding(property, event);
    }
    // ... and a property activated: one the platform draws in the current row takes the focus there; one the component
    // draws, made the current column - one the form shows now, which the grid's keys do not skip, as in a view that
    // draws the group's rows (GReactFormData's activateColumn) -: the focus goes to the table. Then the column is made
    // the current one, the component's handler told first (properties.onActivate), which moves the focus on to the
    // column's cell - in the order the platform's grid takes (DataGrid.focusColumn), so that the blur of the field the
    // focus leaves does not take the form's active property back from the column
    @Override
    public void focusProperty(GPropertyDraw property) {
        GPropertyController entry = getEntry(property);
        if (!property.explicitCustom && state.hasShownColumn(property) && GGridPropertyTable.isFocusable(property))
            super.focusProperty(property);
        entry.focusProperty(property);
    }
    // ... and by the grid, its toolbar and its filters, of its rows and columns
    @Override
    protected int getRowCount() {
        return state.getRowCount();
    }
    @Override
    public boolean isNoColumns() {
        return !state.hasShownProperty();
    }
    @Override
    public GPropertyDraw getCurrentProperty() {
        return state.getTableController().getSelectedFilterProperty();
    }
    @Override
    public GGroupObjectValue getCurrentColumnKey() {
        return state.getTableController().getSelectedColumnKey();
    }
    @Override
    public List<Pair<Column, String>> getFilterColumns() {
        return state.getTableController().getFilterColumns();
    }
    @Override
    public List<Pair<Column, String>> getOrderColumns() {
        return state.getTableController().getOrderColumns();
    }
    @Override
    public PValue getSelectedValue(GPropertyDraw property, GGroupObjectValue columnKey) {
        return state.getTableController().getSelectedValue(property, columnKey);
    }

    // the form's keys and mouse bindings over what the component draws, which has no cell of the platform's
    @Override
    public void onBrowserEvent(Element target, EventHandler eventHandler) {
        form.onPropertyBrowserEvent(eventHandler, null, false, getTableDataFocusElement(),
                handler -> {}, handler -> {}, handler -> {}, handler -> {}, handler -> {}, false, true, true);
    }

    @Override
    protected Element getRendererAreaElement() {
        return getElement();
    }
}
