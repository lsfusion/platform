package lsfusion.gwt.client.form.design.view;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.base.Result;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.filter.GFilterGroupController;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.object.table.controller.GListViewController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.property.GGroupObjectPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.property.JSValueConverter;

import java.util.ArrayList;
import java.util.function.Function;

import static lsfusion.gwt.client.base.GwtClientUtils.*;
import static lsfusion.gwt.client.form.design.view.GPropertyProjection.*;
import static lsfusion.gwt.client.form.design.view.GReactFormData.*;

// THE FORM'S STATE - what a script, an agent's of the browser among them, reads of an open form (controller.form.state,
// GFormController.addFormVerbs), whoever draws it, the platform or React. Asked of the form's controller of each group,
// property and filter group (GFormController.getGroupController, ...), of whichever kind each is, which keeps what the
// form sent it, and written by the rules a React view's data is written by (GPropertyProjection, GReactFormData's
// writers), as JSON: a snapshot made per call - a name in it is one the form's controller's methods take. What they
// cannot name is not in it: a property that has no name of its own in its group, or is grouped in columns. One format
// whatever is asked: a filter only narrows it - to some of the groups, and to a window of their rows
// - its values and its rows' keys are what the controller's calls take back (GReactFormData.readKeyRow, fromJSDate)
public class GFormState {
    private final GFormController form;
    private final GForm model;
    // the filter: the groups taken, null - all of them -, and the window of their rows
    private final ArrayList<GGroupObject> groups;
    private final int offset, count;

    private GFormState(GFormController form, ArrayList<GGroupObject> groups, int offset, int count) {
        this.form = form;
        this.model = form.getForm();
        this.groups = groups;
        this.offset = offset;
        this.count = count;
    }

    // the state as a call asks for it: its filter - {groups, offset, count}, each that it gives -, read as every call
    // of the form's controller reads what the author wrote: a field it does not know, a group the form has not, a window
    // that is no whole number are refused
    public static JavaScriptObject read(GFormController form, JavaScriptObject filter) {
        String errorPrefix = controllerPrefix("form.state()");
        if (isUndefinedOrNull(filter))
            filter = newBareObject();
        checkAuthorObject(errorPrefix, filter, "the filter", "groups,offset,count");
        ArrayList<GGroupObject> groups = null;
        if (hasOwnField(filter, "groups")) {
            JavaScriptObject names = getOwnField(filter, "groups");
            if (!isJSArray(names))
                throw refusal(errorPrefix + "'groups' must be an array of the names of object groups");
            groups = new ArrayList<>();
            for (int i = 0, size = jsArrayLength(names); i < size; i++) {
                JavaScriptObject name = jsArrayGet(names, i);
                groups.add(readGroup(form.getForm(), errorPrefix, isJSString(name) ? JSValueConverter.toString(name) : null));
            }
        }
        return new GFormState(form, groups, readCount(errorPrefix, filter, "offset", 0),
                readCount(errorPrefix, filter, "count", Integer.MAX_VALUE)).write();
    }

    // what is keyed by a name of the form's - a property's, a group's, a tree's - is a bare object: `__proto__` is a name
    // too
    private JavaScriptObject write() {
        JavaScriptObject state = newObject();
        writeAddress(state, form);

        JavaScriptObject properties = newBareObject();
        for (GPropertyDraw property : model.propertyDraws)
            if (property.groupObject == null && isNamed(property))
                setField(properties, property.integrationSID, writePanelEntry(property));
        setField(state, "properties", properties);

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

    // WHERE A FORM IS: what the page's tool addresses it by (WebMCP.readForm, FormsController.findForm) - its name; the
    // label it was opened with, '' for none, which names the forms opened with none; the FORMS window it is docked into,
    // if any - and its caption, the one its tab shows. The navigator's state lists the open forms by it too
    public static void writeAddress(JavaScriptObject target, GFormController form) {
        GForm model = form.getForm();
        setField(target, "name", model.canonicalName);
        setField(target, "label", form.formId != null ? form.formId : "");
        emitPresent(target, "window", form.getDockedWindow());
        emitPresent(target, "caption", model.mainContainer.caption);
    }

    // a property the form's controller names - by its name in its group, as readClassicProperty reads one: it has
    // one, with no dot, which the name is split at, and is the one property of that name in its group, not grouped in
    // columns, which a row cannot name a cell of
    private boolean isNamed(GPropertyDraw property) {
        String name = property.integrationSID;
        return name != null && !name.isEmpty() && !name.contains(".") && !property.hasColumnGroupObjects()
                && model.countPropertyDraws(property.groupObject, name) == 1;
    }

    // ===== A PROPERTY of a panel - of the form level, or a group's -: its one cell, every reader of it there, and what
    // the property is; of a group's rows: its column - the readers of the column, and what the property is -, and its
    // cells in the rows, the readers of a cell. An action has no value: a change of it with none runs it
    private JavaScriptObject writePanelEntry(GPropertyDraw property) {
        JavaScriptObject entry = writeCell(property, GGroupObjectValue.EMPTY, present(property.getPresentationReaders()));
        writeFacts(entry, property);
        return entry;
    }
    private JavaScriptObject writeColumn(GPropertyDraw property) {
        JavaScriptObject entry = newObject();
        writeAttributes(entry, property, form.getPropertyController(property), getReaders(property, true), GGroupObjectValue.EMPTY);
        writeFacts(entry, property);
        return entry;
    }
    private void writeFacts(JavaScriptObject entry, GPropertyDraw property) {
        emitPropertyFacts(entry, property);
        if (property.isAction())
            setField(entry, "action", true);
        emitHidden(entry, form.getPropertyController(property).isPropertyShown(property));
    }
    // ... a cell: its value while the form shows the property, what these readers say of it, and whether it can be
    // changed, by READONLYIF where that says nothing
    private JavaScriptObject writeCell(GPropertyDraw property, GGroupObjectValue key, GPropertyReader[] readers) {
        JavaScriptObject cell = newObject();
        GPropertyController controller = form.getPropertyController(property);
        if (controller.isPropertyShown(property) && !property.isAction())
            emitPropertyValue(cell, property, controller.getValueAt(property, key), GValueFormat.JSON);
        writeAttributes(cell, property, controller, readers, key);
        if (!hasOwnField(cell, "readOnly") && !hasOwnField(cell, "disabled"))
            emitEditability(cell, property, null);
        return cell;
    }
    // ... what these readers say of it there (as a React view's entry has it, emitAttributes)
    private static void writeAttributes(JavaScriptObject entry, GPropertyDraw property, GPropertyController controller, GPropertyReader[] readers, GGroupObjectValue key) {
        for (GPropertyReader reader : readers)
            emitAttribute(entry, reader, controller.getAttributeAt(property, reader, key), property, GValueFormat.JSON);
    }
    // ... a property of a group's rows, with the readers of its cells, taken once for all the rows
    private static final class RowsProperty {
        final GPropertyDraw property;
        final GPropertyReader[] cellReaders;

        RowsProperty(GPropertyDraw property) {
            this.property = property;
            cellReaders = getReaders(property, false);
        }
    }

    // ===== A GROUP: its properties; of a group in LIST view, its rows, and of one not in a tree its sortings, its user
    // filters and its toolbar - a tree's are the tree's -; and its filter groups
    private JavaScriptObject writeGroup(GGroupObject group) {
        JavaScriptObject node = newObject();
        ArrayList<RowsProperty> columns = new ArrayList<>();
        JavaScriptObject properties = newBareObject();
        for (GPropertyDraw property : model.propertyDraws)
            if (property.groupObject == group && isNamed(property)) {
                if (property.isList)
                    columns.add(new RowsProperty(property));
                setField(properties, property.integrationSID, property.isList ? writeColumn(property) : writePanelEntry(property));
            }
        setField(node, "properties", properties);

        if (group.viewType.isList()) {
            writeRows(node, group, columns);
            if (!group.isInTree()) {
                writeLists(node, group.grid);
                setField(node, "manual", form.isManualUpdate(group));
                GListViewController views = form.getListViewController(group.grid);
                setField(node, "listViews", writeListViews(views));
                setField(node, "listView", getListViewName(views));
            }
        }

        JavaScriptObject filterGroups = newBareObject();
        for (GRegularFilterGroup filterGroup : model.regularFilterGroups)
            if (filterGroup.groupObject == group && filterGroup.name != null) {
                GFilterGroupController controller = form.getFilterGroupController(filterGroup);
                if (controller != null) // a filter group with no filters has none, nor a view of either kind
                    setField(filterGroups, filterGroup.name, writeFilterGroup(filterGroup, controller.getFilter()));
            }
        setField(node, "filterGroups", filterGroups);
        return node;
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
    // ... a row: its key, as the page shows it, whether it is the current one, the cells of the
    // group's columns, and what the group's readers say of it - its colors, whether it is selected
    private JavaScriptObject writeRow(GGroupController controller, ArrayList<RowsProperty> columns, GGroupObjectPropertyReader[] rowReaders, GGroupObjectValue key, boolean current) {
        JavaScriptObject row = newObject();
        GGroupObjectValue.setKey(row, key);
        setFlag(row, "current", current);
        JavaScriptObject cells = newBareObject();
        for (RowsProperty column : columns)
            setField(cells, column.property.integrationSID, writeCell(column.property, key, column.cellReaders));
        setField(row, "cells", cells);
        for (GGroupObjectPropertyReader reader : rowReaders)
            emitAttribute(row, reader, controller.getRowAttributeAt(reader, key), null, GValueFormat.JSON);
        return row;
    }
    // ... and of a tree's, where it hangs - the row it hangs under, by its group and its key, null at the top -, whether
    // it has children, and whether it is open
    private static void writeTreeRow(JavaScriptObject row, GGroupObject parentGroup, GGroupObjectValue parentKey, boolean hasChildren, boolean expanded) {
        JavaScriptObject parent = null;
        if (parentKey != null) {
            parent = newObject();
            setField(parent, "group", parentGroup.getSID());
            GGroupObjectValue.setKey(parent, parentKey);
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
    // table's model - its first group's -, as a React view's lists give them: no condition a view lists none of
    // (isProjectableCondition) - an action's, which the platform's list holds while it has no value
    // - changeOrders and changeFilters take them back
    private void writeLists(JavaScriptObject node, GGridProperty table) {
        setField(node, "orders", writeOrders(table, form, this::isNamed));
        setField(node, "filters", writeConditions(table, form.getUserFiltersController(table.getGroups().get(0)).getConditions(),
                property -> isNamed(property) && isProjectableCondition(property), GValueFormat.JSON));
    }
}
