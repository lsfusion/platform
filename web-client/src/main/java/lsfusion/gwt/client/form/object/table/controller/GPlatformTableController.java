package lsfusion.gwt.client.form.object.table.controller;

import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.GFormChanges;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.focus.DefaultFocusReceiver;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.filter.user.controller.GFilterInputController;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.order.user.GUserOrdersController;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.view.GTableView;
import lsfusion.gwt.client.form.property.*;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class GPlatformTableController<P extends GGridProperty, V extends GTableView, B extends GToolbarController<?>> extends GPlatformPropertyController implements GTableController, GGroupController, GUserOrdersController.View {
    // the TABLE it draws, as its toolbar has it (GPlatformToolbarController.table): a list group's grid, or a tree, one
    // for all its groups
    protected final P table;
    // the view it draws the table's rows in - the list view a grid shows now, replaced as its switch asks, or the tree:
    // what the form sends for the table's rows and properties goes to it, each property's attribute with the property
    // (GTableView)
    protected V view;
    // ... and the table's toolbar, of whichever kind it is, which the table gives itself to as it is made, shown and
    // hidden with the rows (update)
    protected final B toolbar;
    // the input of the user filters of the table's groups - the grid's group, or the tree's, one FILTERS box for all of
    // them - the platform wires up, made over the table once it is made and bound to it then, once (bindFilter): what
    // the keys of the table and the table shown or hidden reach, and what the table tells that it has changed, once per
    // delta: the platform's over its panel, or the commands over the conditions a view draws - none where the platform
    // wires none up (GFormController.initializeTable)
    private GFilterInputController filter;
    private OrdersEditor ordersEditor;
    private final List<Runnable> columnsViews = new ArrayList<>();

    protected TableContainer gridView;

    public void initGridView() {

        // we need to wrap into simple panel to make layout independent from property value (make flex-basis 0 for upper components)
        // plus we need this panel to change views
        this.gridView = new TableContainer(formController);

        getFormLayout().addBaseComponent(table, this.gridView, getDefaultFocusReceiver());
    }

    public void changeGridView(GTableView view) {
        gridView.changeTableComponent(view, table.isBoxed(view));
        gridView.updateElementClass(table);
    }

    public GPlatformTableController(GFormController formController, P table, B toolbar) {
        super(formController);
        this.table = table;
        this.toolbar = toolbar;
    }

    protected DefaultFocusReceiver getDefaultFocusReceiver() {
        return (FocusUtils.Reason reason) -> {
            boolean focused = focusFirstWidget(reason);
            if (focused) {
                scrollToTop();
            }
            return focused;
        };
    }

    public void bindFilter(GFilterInputController filter) {
        assert this.filter == null;
        this.filter = filter;
    }
    public void bindOrders(OrdersEditor editor) {
        assert ordersEditor == null;
        ordersEditor = editor;
    }
    public void bindColumns(Runnable update) {
        columnsViews.add(update);
    }
    public GGroupController getGroupController(GGroupObject group) {
        return this;
    }
    public GFilterInputController getFilter() {
        return filter;
    }

    // where the design places no ORDERS, the table's header shows its sortings: the view the table shows now reads
    // them as it draws them, a view switched in later too
    public void updateOrders() {
        view.updateOrders();
    }

    @Override
    public List<Pair<Column, String>> getFilterColumns() {
        return view.getFilterColumns();
    }

    @Override
    public List<Pair<Column, String>> getOrderColumns() {
        return view.getOrderColumns();
    }

    public void quickEditFilter(Event editEvent, GPropertyDraw propertyDraw, GGroupObjectValue columnKey) {
        if (filter != null && filter.hasFiltersContainer()) {
            filter.quickEditFilter(editEvent, propertyDraw, columnKey);
        }
    }

    // Alt+F3 and F3: the controls shown first, so the manual apply mode they bring holds what the key writes
    public void replaceFilter(Event event) {
        if (filter != null && filter.hasFiltersContainer()) {
            filter.setControlsVisible(true);

            filter.addCondition(event, true, false);
        }
    }

    public void addFilter(Event event) {
        if (filter != null && filter.hasFiltersContainer()) {
            filter.setControlsVisible(true);

            filter.addCondition(event, false, true);
        }
    }

    // the table's conditions replaced by these - a pivot's drill-down -, sent at once, whoever draws them
    // (GUserFiltersController.replaceConditions)
    public void replaceFilterConditions(ArrayList<GPropertyFilter> conditions) {
        formController.getUserFiltersController(table.getGroups().get(0)).replaceConditions(conditions);
    }

    public void resetFilters() {
        if (filter != null) {
            filter.resetConditions();
        }
    }

    // eventually is called either on form opening / form tab selection / filter dialog close
    public boolean focusFirstWidget(FocusUtils.Reason reason) {
        if (view != null && GwtClientUtils.isShowing(view.getWidget())) {
            view.focus(reason);
            return true;
        }

        return false;
    }

    // вызов focus() у getFocusHolderElement() грида по какой-то причине приводит к подскролливанию нашего скролла
    // (если грид заключён в скролл и не влезает по высоте) до первого ряда таблицы, скрывая заголовок (видимо вызывается scrollIntoView(), 
    // который, кстати, продолжает вызываться и при последующих изменениях фокуса в IE).
    // поэтому крутим все скроллы-предки вверх при открытии формы.
    // неоднозначное решение, т.к. вовсе необязательно фокусный компонент находится вверху скролла, но пока должно хватать. 
    public void scrollToTop() {
        scrollToTop(table.container);
    }

    private void scrollToTop(GContainer container) {
        if (container != null) {
            Element childElement = getFormLayout().getContainerView(container).getView().getElement().getFirstChildElement();
            if (childElement != null && childElement.getScrollTop() != 0) {
                childElement.setScrollTop(0);
            }
            scrollToTop(container.container);
        }
    }

    // ===== what the form asks of every table's rows (GTableController): the delta applied, its index and its changes
    // given - the view, then what is shown with it: the toolbar, the filters and the orders editor
    public void update(long requestIndex, GFormChanges fc) {
        boolean visible = updateView(fc);

        GwtClientUtils.setGridVisible(gridView, visible);

        toolbar.setVisible(visible);

        for (GGroupObject group : table.getGroups())
            formController.setFiltersVisible(group, visible);

        if (filter != null) {
            filter.update();
            filter.setVisible(visible);
        }
        if (ordersEditor != null) {
            ordersEditor.updateOrders();
            ordersEditor.setVisible(visible);
        }
        columnsViews.forEach(Runnable::run);
    }
    // ... the view updated by a delta, and whether it is shown then
    protected abstract boolean updateView(GFormChanges fc);
    // the form is closing: the view is registered in MainFrame's static color-theme listener list, and from there it
    // keeps the whole form (the view holds this controller, and the controller holds the form controller). onClear is
    // where a custom view lets go of what its own render built - a third-party widget, a listener of its own - and
    // closing the form is the far more common way a view is dropped, so leaving it to the view switch meant the
    // application never got the call at all. Before the platform's own teardown, so what it sees is the state the view
    // switch shows it
    public void destroy() {
        view.onClear();
        view.destroy();
        if (filter != null) // ... and the filter input controller given to it, let go of with it
            filter.destroy();
        if (ordersEditor != null)
            ordersEditor.destroy();
    }

    // ===== the platform's side of the form's controller of the table's properties (GPlatformPropertyController): each
    // into the view, a reader's values with its property
    @Override
    public boolean isPropertyShown(GPropertyDraw property) {
        return view.containsProperty(property);
    }
    @Override
    public boolean isColumnShown(GPropertyDraw property, GGroupObjectValue columnKey) {
        return isPropertyShown(property) && !view.checkShowIf(property, columnKey);
    }

    @Override
    public void focusProperty(GPropertyDraw propertyDraw) {
        view.focusProperty(propertyDraw);
    }

    // its keys: the view it shows now takes them - the grid, as a column's (GTableView.getBindingWidget)
    @Override
    public Widget getBindingWidget(GPropertyDraw property) {
        return view.getBindingWidget(property);
    }
    @Override
    public void onBinding(GPropertyDraw property, Event event) {
        view.onBinding(property, event);
    }

    @Override
    public void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateProperty(property, columnKeys, updateKeys, values);
    }

    @Override
    public Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value) {
        return view.setLoadingValueAt(property, fullCurrentKey, value);
    }

    @Override
    public void removeProperty(GPropertyDraw property) {
        view.removeProperty(property);
    }

    @Override
    public void updateLoadings(GLoadingReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateLoadings(formController.getProperty(reader.propertyID), values);
    }

    @Override
    public void updateShowIfValues(GShowIfReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateShowIfValues(formController.getProperty(reader.propertyID), values);
    }

    @Override
    public void updateAttribute(GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateAttribute(formController.getProperty(reader.propertyID), reader, values);
    }

    // ... and what the view has of a cell (GTableView.getValue): of the row the key names - the current one where it
    // names none -, in the column it names, none where it names no column of the property; no value while the view does
    // not show the property. What a reader brings, the view has at the reader's key (GTableView.getAttribute)
    @Override
    public PValue getValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey) {
        GGroupObjectValue cellKey = isPropertyShown(property) ? getCellKey(property, fullCurrentKey) : null;
        return cellKey != null ? view.getValue(property, cellKey) : null;
    }
    @Override
    public PValue getAttributeAt(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key) {
        return view.getAttribute(property, reader, key);
    }
    // the cell's key by the property's rule (GPropertyDraw.getCellKey), the current row for an empty key alone
    private GGroupObjectValue getCellKey(GPropertyDraw property, GGroupObjectValue fullCurrentKey) {
        return property.getCellKey(fullCurrentKey, fullCurrentKey.isEmpty() ? view.getCurrentKey() : null);
    }

    // ... and of the table's rows, a reader of its groups' (GGroupObjectPropertyReader)
    public void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateRowBackgroundValues(values);
    }

    public void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) {
        view.updateRowSelectValues(values, updateKeys);
    }

    public void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateRowForegroundValues(values);
    }

    public void updateCustomOptionsValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        view.updateCustomOptionsValues(values);
    }

    // ===== the platform's side of the form's controller of a group whose rows it draws (GGroupController, of the grid
    // and the tree): its keys, which each kind lays out its own way, its current one and the rows added and removed into
    // the view, the selected one asked of it - none, a view's null, the empty key, as the form reads them alike -; and
    // a reader of the group by that reader's own update of this controller. A node the tree opened it has shown itself
    // (GGroupController's default)
    public abstract void updateKeys(GGroupObject group, ArrayList<GGroupObjectValue> keys, GFormChanges fc, int requestIndex);
    // ... the current one, the server's or the form's (GGroupController.changeCurrentKey): the one the view chose
    // itself it is on already; another it names as its current one at once (getSelectedKey), and shows it with its
    // next update (GTableView.setCurrentKey)
    public void updateCurrentKey(GGroupObjectValue currentKey) {
        view.setCurrentKey(currentKey);
    }
    public void modifyGroupObject(GGroupObjectValue key, boolean add, int position) {
        view.modifyGroupObject(key, add, position);
    }
    // ... the current one as it is set, shown yet or not (GTableView.getCurrentKey)
    public GGroupObjectValue getSelectedKey() {
        GGroupObjectValue result = view.getCurrentKey();
        return result == null ? GGroupObjectValue.EMPTY : result;
    }
    // ... the row the table is on as its filters read it: the current one's, shown yet or not (GTableView.getCurrentRow)
    public int getSelectedRow() {
        return view.getCurrentRow();
    }
    // ... and the row a key is at (GTableView.getRow)
    public int getRow(GGroupObjectValue key) {
        return view.getRow(key);
    }
    // ... and the rows it has of a group (GTableView.forEachRow)
    @Override
    public void forEachRow(GGroupObject group, Consumer<GGroupObjectValue> row) {
        view.forEachRow(group, row);
    }
    public void updateAttribute(GGroupObjectPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
        reader.updatePlatform(this, values, partial);
    }
    // ... read back from the view by the reader, as it updates it
    @Override
    public PValue getRowAttributeAt(GGroupObjectPropertyReader reader, GGroupObjectValue key) {
        return reader.readPlatform(view, key);
    }
    // ... and its view filters as the form has them (GGroupController.changeViewFilters): the view's to show - and to
    // give back, as it shows them (getViewFilters)
    @Override
    public void changeViewFilters(List<GPropertyFilter> conditions) {
        view.changeViewFilters(conditions);
    }
    @Override
    public List<GPropertyFilter> getViewFilters() {
        return view.getViewFilters();
    }
}
