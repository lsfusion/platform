package lsfusion.gwt.client.form.design.view;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.base.GDebugPoint;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.Result;
import lsfusion.gwt.client.base.view.Collapsible;
import lsfusion.gwt.client.classes.GClass;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.filter.GFilterGroupController;
import lsfusion.gwt.client.form.filter.GRegularFilter;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.filter.user.GFilter;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.filter.user.GUserFilter;
import lsfusion.gwt.client.form.filter.user.GUserFiltersController;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.object.table.controller.GListViewController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;
import lsfusion.gwt.client.form.object.table.controller.GTableController;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.property.GGroupObjectPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.property.JSValueConverter;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static lsfusion.gwt.client.base.GwtClientUtils.*;
import static lsfusion.gwt.client.form.design.view.GPropertyProjection.*;
import static lsfusion.gwt.client.form.design.view.GReactFormData.*;

// THE FORM'S STATE - what a script, an agent's of the browser among them, reads of an open form (controller.form.state,
// GFormController.addFormVerbs), whoever draws it, the platform or React. Asked of the form's controller of each group,
// property and filter group (GFormController.getGroupController, ...), of whichever kind each is, which keeps what the
// form sent it, and written by the rules a React view's data is written by (GPropertyProjection, GReactFormData's
// writers), as JSON: a snapshot made per call - a name in it is one the form's controller's methods take. What they
// cannot name is not in it: a property that has no name of its own in its group. One grouped in columns is given by
// column, as a React view is given it (writeColumns). One format whatever is asked: a filter only narrows it - to some
// of the groups, and to a window of their rows
// - its values and its rows' keys are what the controller's calls take back (GReactFormData.readKeyRow, fromJSDate)
public class GFormState {
    private final GFormController form;
    private final GForm model;
    // the filter: the groups taken, null - all of them -, and the window of their rows
    private final ArrayList<GGroupObject> groups;
    private final int offset, count;
    // the tabs and the containers that collapse the state gives (writeComponents): where a property and each of them is
    // names one of them (getPlace)
    private final HashSet<GComponent> given = new HashSet<>();

    private GFormState(GFormController form, ArrayList<GGroupObject> groups, int offset, int count) {
        this.form = form;
        this.model = form.getForm();
        this.groups = groups;
        this.offset = offset;
        this.count = count;
    }

    // the state as a call asks for it: its filter - {groups, offset, count}, each that it gives -, read as every call
    // of the form's controller reads what the author wrote: a field it does not know, a group the form has not, a window
    // that is no whole number are refused. A call that changes the form (WebMCP) needs the filter checked before it
    // makes the change, the state written once it is done
    public static GFormState readFilter(GFormController form, JavaScriptObject filter) {
        checkFilter(filter);
        String errorPrefix = controllerPrefix("form.state()");
        ArrayList<GGroupObject> groups = null;
        if (hasOwnField(filter, "groups")) {
            JavaScriptObject names = getOwnField(filter, "groups");
            groups = new ArrayList<>();
            for (int i = 0, size = jsArrayLength(names); i < size; i++)
                groups.add(readGroup(form.getForm(), errorPrefix, JSValueConverter.toString(jsArrayGet(names, i))));
        }
        return new GFormState(form, groups, readCount(errorPrefix, filter, "offset", 0),
                readCount(errorPrefix, filter, "count", Integer.MAX_VALUE));
    }
    // ... and what is checked of it where there is no form to read it by (WebMCP): all but which groups they are
    public static void checkFilter(JavaScriptObject filter) {
        String errorPrefix = controllerPrefix("form.state()");
        checkAuthorObject(errorPrefix, filter, "the filter", "groups,offset,count");
        if (hasOwnField(filter, "groups")) {
            JavaScriptObject names = getOwnField(filter, "groups");
            boolean named = isJSArray(names);
            for (int i = 0, size = named ? jsArrayLength(names) : 0; i < size; i++)
                named &= isJSString(jsArrayGet(names, i));
            if (!named)
                throw refusal(errorPrefix + "'groups' must be an array of the names of object groups");
        }
        readCount(errorPrefix, filter, "offset", 0);
        readCount(errorPrefix, filter, "count", Integer.MAX_VALUE);
    }

    // what is keyed by a name of the form's - a property's, a group's, a tree's - is a bare object: `__proto__` is a name
    // too
    public JavaScriptObject write() {
        JavaScriptObject state = newObject();
        writeAddress(state, form);
        // what its detailed tooltip shows (GForm.getTooltip), whatever the user's roles show the user
        // (MainFrame.showDetailedInfo) - an agent reads the code by it: its name and where it is declared - its FORM
        // statement, the one a metacode generates where a metacode makes the form -, with no file where a customization's
        // code declares it - a form opened with its own code is the copy that code declares (FormEntity.getCustomizedForm)
        // -, nowhere for a form the platform makes. Not in its address: the calls take a form by its name, label and window
        setField(state, "debugInfo", GDebugPoint.writeDebugInfo(model.canonicalName, model.creationPath, model.path));

        JavaScriptObject components = newBareObject(); // first: a property's entry names the nearest of them it is in (getPlace)
        writeComponents(components, model.mainContainer, new HashSet<>(Collections.singletonList(model.mainContainer.sID)));
        JavaScriptObject properties = newBareObject();
        for (GPropertyDraw property : model.propertyDraws)
            if (property.groupObject == null && model.isNamed(property))
                setField(properties, property.integrationSID, writePanelEntry(property));
        setField(state, "properties", properties);
        setField(state, "filterGroups", writeFilterGroups(null));
        setField(state, "components", components);

        JavaScriptObject groupNodes = newBareObject(), treeNodes = newBareObject();
        for (GGroupObject group : model.groupObjects)
            if (groups == null || groups.contains(group)) {
                setField(groupNodes, group.getSID(), writeGroup(group));
                if (group.isInTree() && !hasOwnField(treeNodes, group.parent.name))
                    setField(treeNodes, group.parent.name, writeTree(group.parent));
            }
        setField(state, "groups", groupNodes);
        setField(state, "trees", treeNodes);
        return state;
    }

    // WHERE A FORM IS: what the page's tool addresses it by (WebMCP.readContext, FormsController.findForm) - its name; the
    // label it was opened with, '' for none, which names the forms opened with none; the FORMS window it is docked into,
    // if any - and its caption, the one its tab shows; whether it is the current one, and whether a form opened from it
    // blocks it, which its close is refused by. The navigator's state lists the open forms by it too
    public static void writeAddress(JavaScriptObject target, GFormController form) {
        GForm model = form.getForm();
        setField(target, "name", model.canonicalName);
        setField(target, "label", form.formId != null ? form.formId : "");
        emitPresent(target, "window", form.getDockedWindow());
        emitPresent(target, "caption", model.mainContainer.caption);
        setFlag(target, "current", form.isCurrent());
        setFlag(target, "blocked", form.isBlocked());
    }

    // ===== THE COMPONENTS the form's controller's calls take - a tab (activateTab): a container, or a property or a
    // table a tabbed container has as a tab of its own, PROPERTY(...), GRID(...); a container its caption collapses, a
    // popup container (collapseContainer, expandContainer) -, by their names in the design, as those calls find them
    // (GFormController.readComponent): the first component of a name (GComponent.findComponentBySID), a grid's record
    // walked too - FORMS gives two containers one name (FormView.getComponentBySID) -, none with no name, as a
    // drill-down form's are, none a CUSTOM REACT component draws or places, which they refuse.
    // Each as a React view's entry of a component is - a container's caption and image, read with no value of the
    // platform's, which keeps them on the container (setContainerCaption, setContainerImage) -; a tab's `active`,
    // whether its container shows it selected, and `hidden` while its container does not show it - activateTab refuses
    // it then -; a collapsible container's `collapsed`, a popup container's while it is closed; and a container's
    // debugInfo, as its detailed tooltip shows it (GContainer.getTooltip): where the design creates it, its NEW
    // statement - no canonical name: its name is its key here -; and `parent`, where it is (getPlace), none at the
    // form's top. A property's or a table's tab has neither caption nor debugInfo: a property's are in its entry
    private void writeComponents(JavaScriptObject components, GComponent parent, HashSet<String> named) {
        for (GComponent component : parent.getChildren()) {
            if (component.sID != null && named.add(component.sID) && component.getReactPlace() == null) {
                TabbedContainerView tabbedView = form.getTabbedView(component);
                Collapsible collapsible = tabbedView == null && component instanceof GContainer ? form.getCollapsible((GContainer) component) : null;
                if (tabbedView != null || collapsible != null) {
                    JavaScriptObject entry = newObject();
                    if (component instanceof GContainer) {
                        GContainer box = (GContainer) component;
                        for (GPropertyReader reader : present(box.getLabelReaders()))
                            emitAttribute(entry, reader, null, box, GValueFormat.JSON);
                        setField(entry, "debugInfo", GDebugPoint.writeDebugInfo(null, box.creationPath, box.path));
                    }
                    boolean notShown = form.isNotShown(component);
                    if (tabbedView != null) {
                        setField(entry, "active", !notShown);
                        emitHidden(entry, tabbedView.isTabVisible(component));
                    } else
                        setField(entry, "collapsed", notShown);
                    emitPresent(entry, "parent", getPlace(component.getHiddenContainer()));
                    setField(components, component.sID, entry);
                    given.add(component);
                }
            }
            writeComponents(components, component, named);
        }
    }

    // ===== A PROPERTY of a panel - of the form level, or a group's -: its one cell, every reader of it there, and what
    // the property is; of a group's rows: its column - the readers of the column, whether it can be changed where
    // READONLYIF says nothing, and what the property is -, and its cells in the rows, the readers of a cell. Of one
    // grouped in COLUMNS, each column's cell and each column's readers (writeColumns). An action has no value: a change
    // of it with none runs it
    private JavaScriptObject writePanelEntry(GPropertyDraw property) {
        JavaScriptObject entry = newObject();
        GPropertyReader[] readers = present(property.getPresentationReaders());
        writeColumns(entry, property, form.getColumnKeys(property), (cell, columnKey) -> writeCell(cell, property, GGroupObjectValue.EMPTY, columnKey, readers));
        setField(entry, "kind", "panel");
        writeFacts(entry, property, getPlace(property.getDrawComponent()));
        return entry;
    }
    private JavaScriptObject writeColumn(RowsProperty column) {
        JavaScriptObject entry = newObject();
        GPropertyDraw property = column.property;
        GPropertyController controller = form.getPropertyController(property);
        GPropertyReader[] readers = getReaders(property, true);
        writeColumns(entry, property, column.columnKeys, (target, columnKey) -> emitCellAttributes(target, property, readers,
                reader -> controller.getAttributeAt(property, reader, columnKey), GValueFormat.JSON));
        setField(entry, "kind", "column");
        writeFacts(entry, property, column.place);
        emitFocusable(entry, property);
        return entry;
    }
    // ... what it says by column, as a React view's entry says it (GPropertyProjection.emitColumns): of a property
    // grouped in COLUMNS, by each the form has of it - those a call names it by -, `hidden` where the form does not show
    // it - the platform draws no such column, a React view lists none -; and whether the server holds the values of such a
    // property back, which it sends once for all its columns (GPendingReader), so said by its entry, as a React view's
    // is (GReactFormData.ReactPropertyEntry.emitHeldBack)
    private void writeColumns(JavaScriptObject entry, GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, BiConsumer<JavaScriptObject, GGroupObjectValue> write) {
        GPropertyController controller = form.getPropertyController(property);
        if (property.hasColumnGroupObjects())
            emitHeldBack(entry, property, controller);
        emitColumns(entry, property, columnKeys, model, GValueFormat.JSON, (column, columnKey) -> {
            emitHidden(column, controller.isColumnShown(property, columnKey));
            write.accept(column, columnKey);
        });
    }
    private static void emitHeldBack(JavaScriptObject target, GPropertyDraw property, GPropertyController controller) {
        emitAttribute(target, property.pendingReader, controller.getAttributeAt(property, property.pendingReader, GGroupObjectValue.EMPTY), property, GValueFormat.JSON);
    }
    // ... what the property is, what a change of it does - the agent changes it, one grouped in COLUMNS by its column
    // (GReactFormData.readClassicProperty), the same in every column - as a React view's entry says it, and of an action
    // that asks a value the kind of it too, which the agent's change gives it - a view's call cannot
    // (PropertyMember.exec) -, where it is (`component`, getPlace), and its debug info
    private void writeFacts(JavaScriptObject entry, GPropertyDraw property, String place) {
        emitPropertyFacts(entry, property, GValueFormat.JSON);
        emitChangeFacts(entry, property, GValueFormat.JSON);
        if (property.isAction())
            emitPresent(entry, "changeType", GValueFormat.JSON.getTypeName(property.getExternalChangeType()));
        emitHidden(entry, form.getPropertyController(property).isPropertyShown(property));
        emitPresent(entry, "component", place);
        setField(entry, "debugInfo", writeDebugInfo(property));
    }
    // ... what its detailed tooltip shows (GPropertyDraw.getTooltip), each field that it has - an action's shows no table
    // or signature
    private static JavaScriptObject writeDebugInfo(GPropertyDraw property) {
        JavaScriptObject info = GDebugPoint.writeDebugInfo(property.canonicalName, property.creationPath, property.path);
        JavaScriptObject objects = emptyArray();
        for (String object : property.interfacesCaptions)
            push(objects, object);
        setField(info, "objects", objects);
        emitPresent(info, "sid", property.propertyFormName);
        GDebugPoint.emit(info, "formDeclaration", GDebugPoint.readFull(property.formPath));
        if (!property.isAction()) {
            emitPresent(info, "table", property.tableName);
            emitPresent(info, "class", toCaption(property.returnClass));
            JavaScriptObject params = emptyArray();
            for (GClass param : property.interfacesTypes)
                push(params, toCaption(param));
            setField(info, "params", params);
        }
        emitPresent(info, "script", property.script);
        return info;
    }
    private static String toCaption(GClass valueClass) {
        return valueClass != null ? valueClass.toString() : null;
    }
    // ... where a component is - what draws a property (GPropertyDraw.getDrawComponent), an entry of `components` -:
    // the name of the nearest entry of `components` it is or is in (given), up from it, null where it is in none. What
    // hides it from the user, and so a property's values the server holds back (pending,
    // FormInstance.fillChangedReader), is up from there, as `active` and `collapsed` say: what the agent shows, the outer
    // first. A container `components` does not give - one with no name, not the first of its name - is passed by
    private String getPlace(GComponent component) {
        for (; component != null; component = component.getHiddenContainer())
            if (given.contains(component))
                return component.sID;
        return null;
    }
    // ... a cell, of a row and a column: its value while the form shows the property, and the column of one grouped in
    // COLUMNS - none of one shown as echo symbols (a password), which the user does not see either -, what these readers
    // say of it, and whether it can be changed, by READONLYIF where that says nothing. That
    // the server holds the property's values back is said by the cell too, beside the value: read alone, a value held
    // back is taken for the form's - no value for an empty cell
    private void writeCell(JavaScriptObject cell, GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey, GPropertyReader[] readers) {
        GPropertyController controller = form.getPropertyController(property);
        GGroupObjectValue key = GGroupObjectValue.getFullKey(rowKey, columnKey);
        if (controller.isColumnShown(property, columnKey) && !property.echoSymbols)
            emitPropertyValue(cell, property, controller.getValueAt(property, key), GValueFormat.JSON);
        emitHeldBack(cell, property, controller);
        emitCellAttributes(cell, property, readers, reader -> controller.getAttributeAt(property, reader, key), GValueFormat.JSON);
    }
    // ... a property of a group's rows, with the readers of its cells, its columns and where it is, taken once for all
    // the rows
    private static final class RowsProperty {
        final GPropertyDraw property;
        final GPropertyReader[] cellReaders;
        final ArrayList<GGroupObjectValue> columnKeys;
        final String place;

        RowsProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, String place) {
            this.property = property;
            cellReaders = getReaders(property, false);
            this.columnKeys = columnKeys;
            this.place = place;
        }
    }

    // ===== A GROUP: its properties; of a group in LIST view, its rows and the FILTERs of its properties, and of one
    // not in a tree its sortings, its user filters and its toolbar - its update mode, whether the server holds changes
    // back, its views -, and its view filters where a view draws its rows, which states them; of a tree's the tree's
    // name, whose they are; of a group in PANEL view, its current object; and its filter groups
    private JavaScriptObject writeGroup(GGroupObject group) {
        JavaScriptObject node = newObject();
        ArrayList<RowsProperty> columns = new ArrayList<>();
        String rowsPlace = null;
        JavaScriptObject properties = newBareObject();
        for (GPropertyDraw property : model.propertyDraws)
            if (property.groupObject == group && model.isNamed(property)) {
                JavaScriptObject entry;
                if (property.isList) {
                    if (columns.isEmpty()) // the columns are all drawn where the group's rows are: worked out once
                        rowsPlace = getPlace(property.getDrawComponent());
                    RowsProperty column = new RowsProperty(property, form.getColumnKeys(property), rowsPlace);
                    columns.add(column);
                    entry = writeColumn(column);
                } else
                    entry = writePanelEntry(property);
                setField(properties, property.integrationSID, entry);
            }
        setField(node, "properties", properties);

        if (group.viewType.isList()) {
            writeRows(node, group, columns);
            setField(node, "filter", writePropertyFilters(group));
            if (group.isInTree())
                setField(node, "tree", group.parent.name);
            else {
                writeLists(node, group.grid);
                setField(node, "manual", form.isManualUpdate(group));
                setField(node, "updatePending", form.isUpdatePending(group));
                GListViewController views = form.getListViewController(group.grid);
                setField(node, "listViews", writeListViews(views));
                setField(node, "listView", getListViewName(views));
                List<GPropertyFilter> viewFilters = form.getGroupController(group).getViewFilters();
                if (viewFilters != null)
                    setField(node, "viewFilters", writeConditions(group.grid, viewFilters, property -> true, GValueFormat.JSON, model));
            }
        } else { // ... of one in PANEL view, which shows its current object alone: that object, as a row is named
            GGroupObjectValue current = form.getGroupController(group).getCurrentObject();
            setField(node, "current", current != null ? GValueFormat.JSON.writeRowKey(current, model) : null);
        }
        setField(node, "filterGroups", writeFilterGroups(group));
        return node;
    }
    // ... the FILTERs of its properties - FILTER(<property>) - its table's user filters keep (one the design removes
    // is none), each as a React view's is (writeFilter), by its property's name: what changeFilter takes
    private JavaScriptObject writePropertyFilters(GGroupObject group) {
        JavaScriptObject filters = newBareObject();
        GUserFiltersController userFilters = form.getUserFiltersController(group);
        List<Pair<Column, String>> columns = form.getTableController(group.getDrawComponent()).getFilterColumns();
        for (GFilter filter : group.getDrawComponent().filters)
            if (filter.property.groupObject == group && model.isNamed(filter.property)) {
                GUserFilter slot = userFilters.getSlotEntry(filter);
                if (slot != null)
                    setField(filters, filter.property.integrationSID, writeFilter(slot, getColumnCaption(slot.condition.column, columns), GValueFormat.JSON, model));
            }
        return filters;
    }
    // ... and its filter groups - or the form level's (null): of filters on no object -, by their names, as a view's
    // entry of one is, and each filter's condition as the form's code writes it, by the index of its caption - none of
    // a filter no code declares
    private JavaScriptObject writeFilterGroups(GGroupObject group) {
        JavaScriptObject filterGroups = newBareObject();
        for (GRegularFilterGroup filterGroup : model.regularFilterGroups)
            if (filterGroup.groupObject == group && filterGroup.name != null) {
                GFilterGroupController controller = form.getFilterGroupController(filterGroup);
                if (controller != null) { // a filter group with no filters has none, nor a view of either kind
                    JavaScriptObject entry = writeFilterGroup(filterGroup, controller.getFilter());
                    JavaScriptObject conditions = emptyArray();
                    for (GRegularFilter filter : filterGroup.filters)
                        push(conditions, filter.script);
                    setField(entry, "conditions", conditions);
                    setField(filterGroups, filterGroup.name, entry);
                }
            }
        return filterGroups;
    }

    // ... its rows - of a tree's group, its nodes as they hang, in the tree's order (GTreeController.forEachTreeRow) -,
    // those in the window, how many there are, and the current one, wherever it is: of a tree's group, where the current
    // node is it or under it
    private void writeRows(JavaScriptObject node, GGroupObject group, ArrayList<RowsProperty> columns) {
        GGroupController controller = form.getGroupController(group);
        GGroupObjectPropertyReader[] rowReaders = getRowReaders(group);
        GGroupObjectValue selected = controller.getSelectedKey();
        GGroupObjectValue currentKey = selected != null ? group.getRowKey(selected) : null;
        JavaScriptObject rows = emptyArray();
        Result<JavaScriptObject> current = new Result<>();
        Result<Integer> index = new Result<>(0);
        // a row, written where it is the current one or in the window, null where it is neither
        Function<GGroupObjectValue, JavaScriptObject> write = key -> {
            boolean isCurrent = key.equals(currentKey);
            boolean inWindow = index.result >= offset && index.result - offset < count;
            index.set(index.result + 1);
            if (!isCurrent && !inWindow)
                return null;
            JavaScriptObject row = writeRow(controller, columns, rowReaders, key, isCurrent);
            if (isCurrent)
                current.set(row);
            if (inWindow)
                push(rows, row);
            return row;
        };
        if (group.isInTree())
            form.getTreeController(group.parent).forEachTreeRow(group, (key, parentGroup, parentKey, hasChildren, expanded) -> {
                JavaScriptObject row = write.apply(key);
                if (row != null)
                    writeTreeRow(row, parentGroup, parentKey, hasChildren, expanded);
            });
        else
            controller.forEachRow(group, write::apply);
        setField(node, "current", current.result);
        setField(node, "rowCount", (Double) (double) index.result);
        setField(node, "rows", rows);
    }
    // ... a row: what names it (writeRowKey), whether it is the current one, the cells of the group's columns - of a
    // property grouped in COLUMNS, a cell per column, by the column's key, as a React view's row has them -,
    // and what the group's readers say of it - its colors, whether it is selected
    private JavaScriptObject writeRow(GGroupController controller, ArrayList<RowsProperty> columns, GGroupObjectPropertyReader[] rowReaders, GGroupObjectValue key, boolean current) {
        JavaScriptObject row = GValueFormat.JSON.writeRowKey(key, model);
        setFlag(row, "current", current);
        JavaScriptObject cells = newBareObject();
        for (RowsProperty column : columns) {
            JavaScriptObject cell;
            if (!column.property.hasColumnGroupObjects()) {
                cell = newObject();
                writeCell(cell, column.property, key, GGroupObjectValue.EMPTY, column.cellReaders);
            } else
                cell = getColumnCells(column.columnKeys, model, (columnCell, columnKey) ->
                        writeCell(columnCell, column.property, key, columnKey, column.cellReaders));
            setField(cells, column.property.integrationSID, cell);
        }
        setField(row, "cells", cells);
        for (GGroupObjectPropertyReader reader : rowReaders)
            emitAttribute(row, reader, controller.getRowAttributeAt(reader, key), null, GValueFormat.JSON);
        return row;
    }
    // ... and of a tree's, where it hangs - the row it hangs under, by its group and as a row is named (writeRowKey): the
    // window may leave it out, and of a tree of one group the row's own objects' values are not its -, null at the
    // top -, whether it has children, and whether it is open
    private void writeTreeRow(JavaScriptObject row, GGroupObject parentGroup, GGroupObjectValue parentKey, boolean hasChildren, boolean expanded) {
        JavaScriptObject parent = null;
        if (parentKey != null) {
            parent = GValueFormat.JSON.writeRowKey(parentKey, model);
            setField(parent, "group", parentGroup.getSID());
        }
        setField(row, "parent", parent);
        setField(row, "hasChildren", hasChildren);
        setField(row, "expanded", expanded);
    }

    // ===== A TREE: what the platform has one of for all its groups - its sortings, its user filters -, and its groups'
    // names, top down
    private JavaScriptObject writeTree(GTreeGroup tree) {
        JavaScriptObject node = newObject();
        JavaScriptObject groupNames = emptyArray();
        for (GGroupObject group : tree.groups)
            push(groupNames, group.getSID());
        setField(node, "groups", groupNames);
        writeLists(node, tree);
        return node;
    }

    // ... of a table - a list group's grid, or a tree -: its sortings and its user filters, the working list of the
    // table's model - its first group's -, as a React view's lists give them, on the properties the lists name
    // (hasListName, canListCondition) - no condition on an action, which the platform's list holds while it has no
    // value -; what a sorting or a condition can be on (orderProperties, filterProperties), the apply mode, whether
    // any conditions wait for an apply (filtersManual, filtersPending) and whether the platform's filter controls are
    // shown (filterControlsVisible)
    // - changeOrders, changeFilters and changeFilterControlsVisible take them back
    private void writeLists(JavaScriptObject node, GGridProperty table) {
        GGroupObject group = table.getGroups().get(0);
        GUserFiltersController userFilters = form.getUserFiltersController(group);
        GTableController rows = form.getTableController(table);
        Predicate<GPropertyDraw> sorted = property -> hasListName(model, property), filtered = property -> canListCondition(model, property);
        setField(node, "orders", writeOrders(table, form.getUserOrdersController(group), sorted, model));
        setField(node, "orderProperties", getOrderProperties(model, table, sorted, rows.getOrderColumns(), GValueFormat.JSON));
        setField(node, "filters", writeConditions(table, userFilters.getConditions(), filtered, GValueFormat.JSON, model));
        setField(node, "filterProperties", getFilterProperties(model, table, filtered, rows.getFilterColumns(), GValueFormat.JSON));
        setField(node, "filtersManual", userFilters.isManual());
        setField(node, "filtersPending", userFilters.isPending());
        setField(node, "filterControlsVisible", form.isFilterControlsVisible(table));
    }
}
