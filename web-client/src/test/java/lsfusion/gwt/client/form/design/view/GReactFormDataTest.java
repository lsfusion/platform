package lsfusion.gwt.client.form.design.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.GFormChanges;
import lsfusion.gwt.client.GFormChangesTest;
import lsfusion.gwt.client.base.AppFileImage;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.GFlexAlignment;
import lsfusion.gwt.client.classes.GActionType;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GCSVType;
import lsfusion.gwt.client.classes.data.GColorType;
import lsfusion.gwt.client.classes.data.GCustomStaticFormatFileType;
import lsfusion.gwt.client.classes.data.GDateIntervalType;
import lsfusion.gwt.client.classes.data.GDateType;
import lsfusion.gwt.client.classes.data.GImageType;
import lsfusion.gwt.client.classes.data.GDoubleType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GLongType;
import lsfusion.gwt.client.classes.data.GNumericType;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GPDFType;
import lsfusion.gwt.client.classes.data.GRenderedType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.form.GUpdateMode;
import lsfusion.gwt.client.form.controller.ExecCallback;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.controller.GFormControllerTest;
import lsfusion.gwt.client.form.controller.GController;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.event.GChangeSelection;
import lsfusion.gwt.client.form.event.GInputBindingEvent;
import lsfusion.gwt.client.form.event.GKeyInputEvent;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.form.property.async.GAsyncInput;
import lsfusion.gwt.client.form.property.cell.classes.controller.suggest.GCompletionType;
import lsfusion.gwt.client.form.property.async.GAsyncOpenForm;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GAsyncNoWaitExec;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.filter.GFilterGroupController;
import lsfusion.gwt.client.form.filter.GRegularFilter;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.filter.user.GFilter;
import lsfusion.gwt.client.form.filter.user.GFilterControls;
import lsfusion.gwt.client.form.object.table.GOrders;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.filter.user.GUserFiltersController;
import lsfusion.gwt.client.form.filter.user.GPropertyFilterDTO;
import lsfusion.gwt.client.form.filter.user.controller.GFilterInputController;
import lsfusion.gwt.client.form.filter.user.controller.GFilterControlsController;
import lsfusion.gwt.client.form.filter.user.controller.GFilterControlsToggle;
import lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterRows;
import lsfusion.gwt.client.form.filter.user.view.GFiltersHandler;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.GObject;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.object.table.GToolbar;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTableController;
import lsfusion.gwt.client.form.object.table.controller.GComponentController;
import lsfusion.gwt.client.form.object.panel.controller.GPlatformPanelGroupController;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.object.table.controller.GGridToolbarController;
import lsfusion.gwt.client.form.object.table.controller.GListViewController;
import lsfusion.gwt.client.form.object.table.controller.GTableController;
import lsfusion.gwt.client.form.object.table.controller.GToolbarController;
import lsfusion.gwt.client.form.order.user.GUserOrdersController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;
import lsfusion.gwt.client.form.object.table.grid.GGrid;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.grid.controller.GGridController;
import lsfusion.gwt.client.form.object.table.grid.controller.GGridSelectionController;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GStatisticsType;
import lsfusion.gwt.client.form.object.table.grid.view.GGridSelection;
import lsfusion.gwt.client.form.object.table.grid.view.GGridTable;
import lsfusion.gwt.client.form.object.table.grid.view.GListViewType;
import lsfusion.gwt.client.form.property.JSValueConverter;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGroupObjectUserPreferences;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.object.table.tree.controller.GTreeController;
import lsfusion.gwt.client.form.property.GCaptionReader;
import lsfusion.gwt.client.form.property.GClassViewType;
import lsfusion.gwt.client.form.property.GBackgroundReader;
import lsfusion.gwt.client.form.property.GComponentLabelReader;
import lsfusion.gwt.client.form.property.GComponentReader;
import lsfusion.gwt.client.form.property.GCustomOptionsReader;
import lsfusion.gwt.client.form.property.GExtraLabelReader;
import lsfusion.gwt.client.form.property.GExtraPropReader;
import lsfusion.gwt.client.form.property.GExtraPropertyReader;
import lsfusion.gwt.client.form.property.GGroupObjectPropertyReader;
import lsfusion.gwt.client.form.property.GLoadingReader;
import lsfusion.gwt.client.form.property.GPendingReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GSelect;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.GReadOnlyReader;
import lsfusion.gwt.client.form.property.GPropertyEditType;
import lsfusion.gwt.client.form.property.GRowBackgroundReader;
import lsfusion.gwt.client.form.property.GRowForegroundReader;
import lsfusion.gwt.client.form.property.GRowSelectReader;
import lsfusion.gwt.client.form.property.GShowIfReader;
import lsfusion.gwt.client.form.property.GExtInt;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GAsyncInput;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.property.cell.classes.ColorDTO;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.gwt.client.view.MainFrame;
import lsfusion.interop.form.design.ReactProjectionNames;
import lsfusion.gwt.client.form.object.table.view.GTableView;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static lsfusion.gwt.client.base.jsni.JsniTestSupport.batch;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.call;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.field;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.objects;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.own;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.parse;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.then;

/** Runs in compiled JavaScript: reference identity and JS object keys are part of the contract. */
public class GReactFormDataTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override protected void gwtSetUp() { JsniTestSupport.installMapDelete(); }

    // the user filters of each group as the form has them - what a table's model sent last, or what the server reported
    // -: the transport of the tables' models, as the form is (GFormController.changeFilters, getFilterDTOs)
    private static final class FormFilters {
        final GForm form;
        final LinkedHashMap<GGroupObject, ArrayList<GPropertyFilterDTO>> lists = new LinkedHashMap<>();
        Controllers controllers; // the model of each group's user filters, once made

        FormFilters(GForm form) {
            this.form = form;
        }
        // a table's list, split into its groups' lists, each the form's now
        void change(List<GGroupObject> groups, ArrayList<GPropertyFilter> conditions) {
            NativeSIDMap<GGroupObject, ArrayList<GPropertyFilter>> split = GPropertyFilter.getGroupConditions(groups, conditions);
            for (GGroupObject group : groups)
                lists.put(group, dtos(split.get(group)));
        }
        ArrayList<GPropertyFilterDTO> getDTOs(GGroupObject group) {
            return lists.containsKey(group) ? lists.get(group) : new ArrayList<>();
        }
        ArrayList<GPropertyFilter> get(GGroupObject group) {
            return GPropertyFilter.getConditions(form, group, getDTOs(group));
        }
        // ... and the server reporting a group's: other ones than the form has are the form's now, and the model of its
        // table takes them (GFormController.applyFilterChanges)
        void report(GGroupObject group, ArrayList<GPropertyFilterDTO> filters) {
            if (!filters.equals(lists.get(group))) {
                lists.put(group, filters);
                controllers.userFilters.get(group).updateFilters(group, GPropertyFilter.getConditions(form, group, filters));
            }
        }
    }
    private interface Transport extends GUserOrdersController.Transport, GUserFiltersController.Transport {
    }

    private static String batchRefusal(String surface) {
        return "controller." + surface + ": a batch is running, which carries changes only: make this call before the batch or after it";
    }

    private static class Fixture {
        final GForm form = new GForm();
        final GContainer a = container(1), b = container(2), c = container(3);
        final GGroupObject group = new GGroupObject();
        final GGroupObjectValue one = new GGroupObjectValue(10, 1);
        final GGroupObjectValue two = new GGroupObjectValue(10, 2);
        final GPropertyDraw price, quantity, panel, single, nativeProperty, unnamed, plain;
        final GContainer box = container(4);
        final GReactFormData projection;
        final Controllers controllers;
        final GReactFormData.ViewState sa, sb, sc;
        final JavaScriptObject[] snapshots = new JavaScriptObject[3];
        final int[] publications = new int[3];
        Runnable onPublish;
        java.util.function.Consumer<Boolean> asyncView; // what the form shows its asynchronous requests on, given to it
        // the platform's controller of a group and of a property, as far as the form hands it on
        final RecordingTableController platform = new RecordingTableController();
        // ... and of the components, recording into the platform's log
        final RecordingComponentController platformComponents = new RecordingComponentController(platform);
        int placements;
        GGroupObject outer; // a group GWT draws the rows of, with one panel property in b - only in Fixture.withOuter()
        GPropertyDraw outerPanel, outerName; // ... and a list property, which GWT draws with the rows
        GPropertyDraw note; // a panel property of the group in a, beside its rows - only in Fixture.withNote()
        GPropertyDraw remark; // a second panel property of the group in b - only in withRemark()
        GPropertyDraw status, tags; // selections a view draws, of the group in a - only in a test that adds them
        // properties of the group the platform draws - one named `platform`, one with no name, one grouped in columns
        // named `columns` - only in withPlatformProperties()
        GPropertyDraw platformNamed, platformUnnamed, platformInColumns;
        // a group the platform draws the rows of, and properties of the group in a grouped in COLUMNS by it - a list one
        // with a caption and a SHOWIF by column, and a panel one - only in withColumns()
        GGroupObject kinds;
        GPropertyDraw perKind, kindLimit;
        // each group's rows as the form has them (GFormController.currentGridObjects): what a property's columns are of
        final NativeSIDMap<GGroupObject, ArrayList<GGroupObjectValue>> gridObjects = new NativeSIDMap<>();
        LinkedHashMap<Column, Boolean> sorted; // the sortings a table's orders.change() handed the form
        List<GGroupObject> sortedGroups; // ... for which groups
        int sortedCalls; // ... and how many times
        final FormFilters formFilters = new FormFilters(form);
        // FILTERS(g) as a plain box in a, beside the rows
        void filtersBesideRows() {
            GContainer filters = container(5); filters.react = false; filters.custom = null;
            filters.container = a; a.children.add(filters);
            group.grid.filtersContainer = filters;
        }
        // ... or FILTERS(g) { custom = ... } in c: the conditions drawn by a view of their own, the rows in a
        void filtersApart() {
            group.grid.filtersContainer = c;
        }
        GGroupObjectValue chosen, changed; // what a member handed the form: the row its group's change(row) chose, and
                                           // the cell a property member changed
        final ArrayList<String> edits = new ArrayList<>(); // ... and every edit it was handed, in order
        PValue changedTo; // ... and the value it changed that cell to
        // ... and the value of every change, in order, and what its cell was shown as meanwhile
        final ArrayList<PValue> sent = new ArrayList<>(), shownAs = new ArrayList<>();
        final ArrayList<String> filtersCalls = new ArrayList<>(); // ... and the calls a filters member made, in order
        ArrayList<GPropertyFilter> stated; // ... and the last list of conditions it stated
        final ArrayList<String> toolbarCalls = new ArrayList<>(); // ... and what a toolbar member asked, in order
        final HashMap<GGroupObject, Boolean> manualUpdates = new HashMap<>(); // ... and each group's update mode it set
        final HashMap<GGroupObject, Boolean> pendingUpdates = new HashMap<>(); // ... and whether the server holds its changes back
        final JavaScriptObject statisticsPromise = JavaScriptObject.createObject();
        final ArrayList<String> lookups = new ArrayList<>(); // ... and what a property member looked up, in order
        final JavaScriptObject lookupPromise = JavaScriptObject.createObject(); // ... and what it answers them with
        // ... and what it answers a change with, and a batch: the Promise of the request
        final JavaScriptObject changePromise = JavaScriptObject.createObject(), batchPromise = JavaScriptObject.createObject();
        final JavaScriptObject requestPromise = JavaScriptObject.createObject();
        GReactFormData.Verbs verbs; // ... all of it, the form as far as the projection asks it
        Transport transport;
        GReactFormData.Bindings bindings;
        // ... and the widget of each React view it was asked for, what the keys of what the view draws are taken with -
        // one per view, made as it is first asked for (viewWidget)
        final LinkedHashMap<GComponent, Widget> viewWidgets = new LinkedHashMap<>();
        // the React views of components that are not containers, each made after the containers', as the layout makes
        // them (GFormLayout.addReactView) - only in a test that asks (ownView) -, and what each was last given
        final ArrayList<GComponent> ownViews = new ArrayList<>();
        final LinkedHashMap<GComponent, GReactFormData.ViewState> ownStates = new LinkedHashMap<>();
        final LinkedHashMap<GComponent, JavaScriptObject> ownSnapshots = new LinkedHashMap<>();
        // the group's filter input controller where the toolbar has its button - only in a test that asks
        PanelDouble filter;
        // ... and the platform's table whose views the toolbar switches - only in a test that asks
        ListViewDouble views;

        // the scene, and what a test adds to it before the projection is built: each addition is a method of its own
        Fixture() { this(f -> { }); }
        // ... whose group's object is of a string class: rows keyed by strings, as `__proto__`, as two of one hash
        void keyByStrings() {
            group.objects.get(0).type = new GStringType();
        }
        Fixture(java.util.function.Consumer<Fixture> addition) {
            form.mainContainer = container(0);
            form.mainContainer.react = false;
            form.mainContainer.main = true;
            for (GContainer scope : Arrays.asList(a, b, c)) {
                scope.container = form.mainContainer;
                form.mainContainer.children.add(scope);
            }
            group.ID = 10; group.nativeSID = "g10"; group.sID = "items"; group.viewType = GClassViewType.LIST;
            group.grid = new GGrid(); group.grid.ID = 11; group.grid.nativeSID = "c11"; group.grid.sID = "grid"; group.grid.container = a;
            group.grid.groupObject = group;
            group.grid.orders = orders(group.grid);
            a.children.add(group.grid);
            group.objects.add(new GObject(group, "item", 10, "item", GIntegerType.instance));
            group.rowSelectReader = new GRowSelectReader(10);
            form.groupObjects.add(group);
            price = property(20, "price", group, true, a);
            quantity = property(21, "quantity", group, true, a);
            panel = property(22, "panel", group, false, b);
            single = property(23, "single", null, false, a);
            nativeProperty = property(24, "native", null, false, b);
            nativeProperty.platformDrawn = true;
            nativeProperty.caption = "Native";
            nativeProperty.captionReader = new GCaptionReader(24, -1);
            unnamed = property(31, "unnamed", null, false, b);
            unnamed.integrationSID = null; // React draws it, and carries it by no name
            // the platform draws it: React has nothing of it
            plain = property(30, "plain", null, false, form.mainContainer);
            plain.captionReader = new GCaptionReader(30, -1);
            box.react = false; box.custom = null; box.caption = "Box"; // a container React draws in a
            box.container = a; a.children.add(box);
            price.captionReader = new GCaptionReader(20, 10);
            price.caption = "Price";
            addition.accept(this);
            transport = new Transport() {
                public void changeOrders(List<GGroupObject> groups, Function<GGroupObject, LinkedHashMap<Column, Boolean>> orders) {
                    sortedGroups = groups; sortedCalls++; sorted = orders.apply(group);
                }
                public long changeFilters(List<GGroupObject> groups, ArrayList<GPropertyFilter> conditions) {
                    filtersCalls.add("changeFilters " + sids(groups) + describe(conditions)); stated = conditions;
                    formFilters.change(groups, conditions);
                    return 0;
                }
                public ArrayList<GPropertyFilterDTO> getFilterDTOs(GGroupObject group) {
                    return formFilters.getDTOs(group);
                }
            };
            projection = new GReactFormData(form, component -> {
                placements++;
                return component.getReactPlace();
            }, verbs = new GReactFormData.Verbs() { // the form, as far as a member asks it: what it is handed is kept
                public JavaScriptObject changeCurrentObject(GGroupObject group, GGroupObjectValue key, GChangeSelection selection, NativeHashMap<GGroupObjectValue, PValue> selectionRows) { chosen = key; edits.add("current " + key.toKeyString(form) + describe(selection) + describeRows(selectionRows, form)); return batching ? batchPromise : requestPromise; }
                public JavaScriptObject scrollCurrentObject(GGroupObject group, boolean toEnd, GChangeSelection selection) { edits.add((toEnd ? "end" : "home") + describe(selection)); return batching ? batchPromise : requestPromise; }
                public JavaScriptObject selectAllRows(GGroupObject group, NativeHashMap<GGroupObjectValue, PValue> selectionRows, ArrayList<GGridTable.ColumnSelection> selection) {
                    edits.add("selectAll" + describeRows(selectionRows, form) + describeColumns(selection, form));
                    return batching ? batchPromise : requestPromise;
                }
                public JavaScriptObject changeActiveProperty(GGroupObject group, GPropertyDraw property, ArrayList<GGridTable.ColumnSelection> selection) {
                    edits.add("column " + property.integrationSID + describeColumns(selection, form));
                    return batching ? batchPromise : requestPromise;
                }
                public void updateGridSelection(GPropertyDraw gone, GPropertyDraw current, GGroupObjectValue columnKey,
                                                ArrayList<GGridTable.ColumnSelection> changes) {
                    assertEquals(current == null, columnKey == null);
                    if (gone != null || !changes.isEmpty())
                        edits.add("gone " + (gone != null ? gone.integrationSID : "none") + " current "
                                + (current != null ? current.integrationSID
                                        + (columnKey.isEmpty() ? "" : "@" + columnKey.toKeyString(form)) : "none")
                                + describeColumns(changes, form));
                }
                public JavaScriptObject copySelection(String surface, ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys) { edits.add("copy" + names(properties, columnKeys, form)); return requestPromise; }
                public JavaScriptObject copyText(String surface, String text) { edits.add("copy '" + text + "'"); return requestPromise; }
                public JavaScriptObject pasteSelection(String surface, ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys, List<List<String>> table, List<List<String>> patterns, boolean groupChange) {
                    edits.add("paste" + names(properties, columnKeys, form) + " " + table + " by " + patterns + (groupChange ? " into every cell" : ""));
                    return requestPromise;
                }
                public JavaScriptObject changeProperty(GPropertyDraw property, GGroupObjectValue key, String actionSID, PValue value, PValue shownValue) {
                    changed = key;
                    changedTo = value;
                    edits.add("cell " + property.integrationSID + (actionSID.equals(GEditBindingMap.CHANGE) ? "" : " " + actionSID) + "@" + key.toKeyString(form));
                    sent.add(value);
                    shownAs.add(shownValue);
                    return batching ? batchPromise : changePromise; // a change made in a batch: the batch's
                }
                public JavaScriptObject getPropertyValues(String surface, GPropertyDraw property, GGroupObjectValue key, String value, String actionSID, int increaseValuesNeededCount) {
                    if (batching)
                        return GController.rejectedControllerPromise(batchRefusal(surface));
                    lookups.add("lookup " + surface + " " + property.integrationSID + "@" + key.toKeyString(form) + " " + value + " " + actionSID + " " + increaseValuesNeededCount);
                    return lookupPromise;
                }
                public JavaScriptObject getStatistics(String surface, GGroupObject group, GStatisticsType type, GPropertyDraw property, GGroupObjectValue columnKey, GValueFormat format) {
                    if (batching)
                        return GController.rejectedControllerPromise(batchRefusal(surface));
                    toolbarCalls.add(type.name().toLowerCase() + " " + group.sID + (property != null ? " " + property.integrationSID : "") + (columnKey.isEmpty() ? "" : "@" + columnKey.toKeyString(form))); return statisticsPromise;
                }
                public JavaScriptObject runTableReport(String surface, GGridProperty table) {
                    if (batching)
                        return GController.rejectedControllerPromise(batchRefusal(surface));
                    toolbarCalls.add(table.match(grid -> "export " + grid.groupObject.ID, tree -> "export tree " + tree.groups.get(0).ID));
                    return requestPromise;
                }
                // ... the update mode kept, and what shows the group's toolbar told, as the form does - a mode the group
                // has changes nothing
                public JavaScriptObject changeUpdateMode(GGroupObject group, GUpdateMode updateMode) {
                    if (updateMode != GUpdateMode.FORCE) {
                        boolean manual = updateMode == GUpdateMode.MANUAL;
                        if (isManualUpdate(group) == manual)
                            return batching ? batchPromise : requestPromise;
                        manualUpdates.put(group, manual);
                        controllers.toolbars.get(group).showUpdateMode(manual);
                    }
                    toolbarCalls.add("updateMode " + group.sID + " " + updateMode);
                    return batching ? batchPromise : requestPromise;
                }
                public JavaScriptObject changeListView(GListViewController views, GListViewType view) {
                    if (view != views.getListView())
                        views.changeListView(view, requestIndex -> {});
                    return batching ? batchPromise : requestPromise;
                }
                // as the form keeps it: as the server starts the group, until a toolbar changes it
                public boolean isManualUpdate(GGroupObject group) {
                    Boolean manual = manualUpdates.get(group);
                    return manual != null ? manual : group.enableManualUpdate;
                }
                // ... as the server says it, with the delta that changes it
                public boolean isUpdatePending(GGroupObject group) {
                    return Boolean.TRUE.equals(pendingUpdates.get(group));
                }
                public JavaScriptObject expandCurrent(GGroupObject group, GGroupObjectValue key) { return batching ? batchPromise : requestPromise; }
                public JavaScriptObject expandNode(GGroupObject group, GGroupObjectValue key) { return batching ? batchPromise : requestPromise; }
                public JavaScriptObject collapseNode(GGroupObject group, GGroupObjectValue key) { return batching ? batchPromise : requestPromise; }
                public JavaScriptObject expandAll(GGroupObject group) { return batching ? batchPromise : requestPromise; }
                public JavaScriptObject collapseAll(GGroupObject group) { return batching ? batchPromise : requestPromise; }
                public JavaScriptObject expandNodes(List<GGroupObject> groups, Runnable expand) {
                    return getPromise(groups, expand);
                }
                public JavaScriptObject changeUserOrders(List<GGroupObject> groups, Runnable change) {
                    return getPromise(groups, change);
                }
                private JavaScriptObject getPromise(List<GGroupObject> groups, Runnable change) {
                    assertEquals(Collections.singletonList(group), groups);
                    change.run();
                    return batching ? batchPromise : requestPromise;
                }
                public ArrayList<GGroupObjectValue> getColumnKeys(GPropertyDraw property) {
                    return GPropertyDraw.getColumnKeys(property, gridObjects);
                }
                public JavaScriptObject changeUserFilters(List<GGroupObject> groups, Runnable change) {
                    return getPromise(groups, change);
                }
                public JavaScriptObject changeRegularFilter(GRegularFilterGroup filterGroup, GRegularFilter filter) {
                    edits.add("regularFilter " + filterGroup.sID + " " + (filter != null ? filter.caption : "none"));
                    controllers.filterGroups.get(filterGroup).showFilter(filter);
                    return batching ? batchPromise : requestPromise;
                }
                // ... and a group's view filters, a view's with no page size: what draws its rows told, as the form does
                public JavaScriptObject changeViewFilters(GGroupObject group, List<GPropertyFilter> conditions, Integer pageSize) {
                    assertNull(pageSize);
                    filtersCalls.add("changeViewFilters " + group.sID + describe(new ArrayList<>(conditions)));
                    controllers.groups.get(group).changeViewFilters(conditions);
                    return batching ? batchPromise : requestPromise;
                }
                // ... a row by its key, as the form looks one up among the rows its group's controller has
                public GGroupObjectValue findRow(GGroupObject group, String key) {
                    return controllers.groups.get(group).findRow(form, group, key);
                }
                // ... and a batch: what it is handed while the batch runs comes between the batch and its sending - a
                // batch begun inside it a part of it, as the form's is
                boolean batching;
                public JavaScriptObject batch(Runnable run) {
                    if (batching) {
                        run.run();
                        return batchPromise;
                    }
                    edits.add("batch");
                    batching = true;
                    try {
                        run.run();
                    } finally {
                        batching = false;
                        edits.add("sent");
                    }
                    return batchPromise;
                }
            }, bindings = new GReactFormData.Bindings() {
                public Widget getViewWidget(GComponent scope) { return viewWidget(scope); }
                public void pressProperty(GPropertyDraw property, GGroupObjectValue columnKey, Event event) { edits.add("press " + property.integrationSID + (columnKey.isEmpty() ? "" : "@" + columnKey.toKeyString(form))); }
                public void setAsyncView(java.util.function.Consumer<Boolean> view) { asyncView = view; }
                public void published() { }
            });
            sa = projection.addView(a, data -> publish(0, data));
            sb = projection.addView(b, data -> publish(1, data));
            sc = projection.addView(c, data -> publish(2, data));
            for (GComponent component : ownViews)
                ownStates.put(component, projection.addView(component, data -> ownSnapshots.put(component, data)));
            controllers = new Controllers(projection, form, transport, platform, platformComponents, filter, views);
            formFilters.controllers = controllers;
            GFormChanges initial = new GFormChanges();
            initial.objects.put(group, one);
            initial.gridObjects.put(group, rows(one, two));
            put(initial, price, one, 10); put(initial, price, two, 20);
            put(initial, quantity, one, 1); put(initial, quantity, two, 2);
            put(initial, panel, GGroupObjectValue.EMPTY, 30);
            put(initial, single, GGroupObjectValue.EMPTY, 40);
            put(initial, nativeProperty, GGroupObjectValue.EMPTY, 50);
            apply(initial);
        }
        // TOOLBARSYSTEM(g) in scope, with the buttons a list's toolbar has
        void toolbarIn(GContainer scope) {
            GToolbar toolbar = new GToolbar();
            toolbar.ID = 12; toolbar.sID = "TOOLBARSYSTEM(items)"; toolbar.container = scope; scope.children.add(toolbar);
            toolbar.visible = true; toolbar.showCountQuantity = true; toolbar.showCalculateSum = true;
            toolbar.showCalculateStatistics = true; toolbar.showPrintGroupXls = true; toolbar.showManualUpdate = true;
            group.grid.toolbar = toolbar;
        }
        // the widget of the view that draws what scope holds, as the form gives it (Bindings.getViewWidget)
        Widget viewWidget(GComponent scope) {
            return viewWidgets.computeIfAbsent(scope, view -> new Label());
        }
        // FILTERGROUP(stock) in scope: two filters, the first with a key, NONULL as a test says - the fixture reports
        // no filter selected
        GRegularFilterGroup filterGroupIn(GContainer scope, boolean noNull) {
            GRegularFilterGroup filterGroup = new GRegularFilterGroup();
            filterGroup.ID = 14; filterGroup.sID = "FILTERGROUP(stock)"; filterGroup.name = "stock";
            filterGroup.groupObject = group; filterGroup.noNull = noNull;
            filterGroup.container = scope; scope.children.add(filterGroup);
            GRegularFilter inStock = new GRegularFilter(); inStock.ID = 41; inStock.caption = "In stock";
            inStock.bindingEvents.add(new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(121)), null)); // F10
            GRegularFilter outOfStock = new GRegularFilter(); outOfStock.ID = 42; outOfStock.caption = "Out of stock";
            filterGroup.filters.add(inStock); filterGroup.filters.add(outOfStock);
            form.regularFilterGroups.add(filterGroup);
            return filterGroup;
        }
        // ORDERS(g), normally on no form, placed in scope
        void ordersIn(GContainer scope) {
            scope.add(group.grid.orders);
        }
        // FILTERCONTROLS(g) in scope
        void filterControlsIn(GContainer scope) {
            GFilterControls controls = new GFilterControls();
            controls.ID = 13; controls.sID = "FILTERCONTROLS(items)"; controls.container = scope; scope.children.add(controls);
            group.grid.filterControls = controls;
        }
        // FILTER(<property>) in scope: the user filter declared on a property of the group, its table's
        GFilter filterIn(GContainer scope, GPropertyDraw property) {
            return GReactFormDataTest.filterIn(scope, property, group.grid);
        }
        // a component that is not a container drawn by a React component of its own - `custom = 'Own'` -, its view
        // made with the containers' (ownViews): placed by the react container it stands in, if any, as the server says
        // of a component with a view of its own there (FormView.isPlatformDrawn)
        void ownView(GComponent component) {
            component.custom = "Own"; component.react = true;
            component.platformDrawn = component.getReactPlace() != null;
            ownViews.add(component);
        }
        JavaScriptObject ownData(GComponent component) { return ownSnapshots.get(component); }
        // the additions a test asks for
        static Fixture withOuter() { return new Fixture(Fixture::addOuter); }
        static Fixture withNote() { return new Fixture(f -> f.note = f.property(25, "note", f.group, false, f.a)); }
        static Fixture withRemark() { return new Fixture(f -> f.remark = f.property(26, "remark", f.group, false, f.b)); }
        static Fixture withPlatformProperties() { return new Fixture(Fixture::addPlatformProperties); }
        static Fixture withColumns() { return new Fixture(Fixture::addColumns); }
        void addColumns() {
            kinds = new GGroupObject();
            kinds.ID = 90; kinds.nativeSID = "g90"; kinds.sID = "kinds"; kinds.viewType = GClassViewType.LIST;
            kinds.grid = new GGrid(); kinds.grid.ID = 93; kinds.grid.nativeSID = "c93"; kinds.grid.sID = "kindsGrid";
            kinds.grid.groupObject = kinds;
            kinds.grid.orders = orders(kinds.grid);
            kinds.grid.container = form.mainContainer;
            form.mainContainer.children.add(kinds.grid);
            kinds.objects.add(new GObject(kinds, "kind", 90, "kind", GIntegerType.instance));
            form.groupObjects.add(kinds);
            perKind = property(91, "perKind", group, true, a);
            perKind.showIfReader = new GShowIfReader(91, 10);
            perKind.backgroundReader = new GBackgroundReader(91, 10);
            kindLimit = property(92, "kindLimit", group, false, a);
            for (GPropertyDraw property : Arrays.asList(perKind, kindLimit)) {
                property.columnGroupObjects = new ArrayList<>(Arrays.asList(kinds));
                property.captionReader = new GCaptionReader(property.ID, 10);
                property.hasDynamicCaption = true;
                property.cellType = property.valueType; // as the server sends both
                keyed(property, 118, false); // ... and a change that asks no value, which exec() runs
            }
        }
        // the columns' rows, and a value of each property in each cell: the list one's 100 * row + kind, the panel
        // one's the kind, its captions 'Kind <kind>'
        GFormChanges kindsDelta(int... kindIds) {
            GFormChanges delta = new GFormChanges();
            ArrayList<GGroupObjectValue> kindKeys = new ArrayList<>();
            for (int kind : kindIds) {
                GGroupObjectValue kindKey = kind(kind);
                kindKeys.add(kindKey);
                for (GGroupObjectValue row : Arrays.asList(one, two))
                    put(delta, perKind, GGroupObjectValue.getFullKey(row, kindKey), 100 * (row == one ? 1 : 2) + kind);
                put(delta, perKind.captionReader, kindKey, "Kind " + kind);
                put(delta, kindLimit, kindKey, kind);
                put(delta, kindLimit.captionReader, kindKey, "Limit " + kind);
            }
            delta.gridObjects.put(kinds, kindKeys);
            return delta;
        }
        static GGroupObjectValue kind(int kind) { return new GGroupObjectValue(90, kind); }
        // properties of the group in the main container, which the platform draws
        void addPlatformProperties() {
            platformNamed = property(37, "platform", group, false, form.mainContainer);
            platformUnnamed = property(38, "nameless", group, false, form.mainContainer);
            platformUnnamed.integrationSID = null;
            platformInColumns = property(39, "columns", group, false, form.mainContainer);
            platformInColumns.columnGroupObjects = new ArrayList<>(Arrays.asList(group));
        }
        // the group's rows drawn by the platform, its grid in the main container - its columns with it
        void rowsByThePlatform() {
            a.children.remove(group.grid);
            group.grid.container = form.mainContainer;
            form.mainContainer.children.add(group.grid);
        }
        // a group GWT draws the rows of, its grid in the main container, with one panel property in b
        void addOuter() {
            outer = new GGroupObject();
            outer.ID = 50; outer.nativeSID = "g50"; outer.sID = "outer"; outer.viewType = GClassViewType.LIST;
            outer.grid = new GGrid(); outer.grid.ID = 51; outer.grid.nativeSID = "c51"; outer.grid.sID = "outerGrid";
            outer.grid.groupObject = outer;
            outer.grid.orders = orders(outer.grid);
            outer.grid.container = form.mainContainer;
            form.mainContainer.children.add(outer.grid);
            outer.objects.add(new GObject(outer, "o", 50, "o", GIntegerType.instance));
            form.groupObjects.add(outer);
            outerPanel = property(52, "outerPanel", outer, false, b);
            outerName = property(53, "outerName", outer, true, form.mainContainer);
        }
        // as a view does: the snapshot is taken, then acted on (ReactRoot.updateData)
        void publish(int index, JavaScriptObject data) {
            snapshots[index] = data; publications[index]++;
            if (onPublish != null) onPublish.run();
        }
        // a property of the form
        GPropertyDraw property(int id, String name, GGroupObject group, boolean list, GContainer scope) {
            return GReactFormDataTest.property(form, id, name, group, list, scope);
        }
        // a selection a view draws, of the group in a: its cell the options (PropertyDrawEntity.getSelectProperty), the
        // value they are of a string, a pick sent as the change of the cell - or, where an explicit change takes the
        // option's view, as that view
        GPropertyDraw selection(int id, String name, boolean list, GSelect select) {
            GPropertyDraw property = property(id, name, group, list, a);
            property.select = select;
            property.cellType = GJSONType.instance;
            property.valueType = new GStringType(GExtInt.UNLIMITED, false, false);
            property.differentValue = true;
            property.externalChangeType = select.changeValue ? new GStringType(GExtInt.UNLIMITED, false, false) : GJSONType.instance;
            return property;
        }
        // a platform-drawn panel property React places: the design names it PROPERTY(<name>), its integration name is
        // <name>
        GPropertyDraw platformPanel(int id, String name, GGroupObject group, GContainer scope) {
            GPropertyDraw property = property(id, name, group, false, scope);
            property.platformDrawn = true;
            property.sID = "PROPERTY(" + name + ")";
            property.caption = name.toUpperCase();
            property.captionReader = new GCaptionReader(id, -1);
            return property;
        }
        JavaScriptObject data() { return snapshots[0]; }
        JavaScriptObject node() { return field(data(), "items"); }
        JavaScriptObject row(String key) { return field(field(node(), "byKey"), key); }
        // a delta, as the form hands it over: a group's rows and current object, a drop, the values before the extra
        // readers, then each table's update - published once it is applied (GFormController.applyRemoteChanges)
        void apply(GFormChanges changes) {
            projection.change(() -> {
                changes.gridObjects.foreachEntry(gridObjects::put); // before anything reads them (GFormController.applyChanges)
                changes.gridObjects.foreachEntry((group, rows) -> controller(group).updateKeys(group, rows, changes, 0));
                changes.objects.foreachEntry((group, key) -> controller(group).updateCurrentKey(key));
                changes.dropProperties.forEach(controllers::drop);
                updatePropertyChanges(changes, false);
                updatePropertyChanges(changes, true);
                controllers.gridRows.values().forEach(table -> table.update(0, changes));
            });
        }
        private void updatePropertyChanges(GFormChanges changes, boolean extras) {
            changes.properties.foreachEntry((reader, values) -> {
                if ((reader instanceof GExtraPropertyReader) == extras)
                    controllers.update(reader, values, changes.updateProperties.contains(reader));
            });
        }
        // the form's controller of a group (GFormController.groupControllers): the part React draws the rows as - for
        // any other group, the platform's grid, not built here - and of a property
        GGroupController controller(GGroupObject group) {
            return controllers.groups.get(group);
        }
        // ... and what shows the group's sortings
        GUserOrdersController userOrdersController() {
            return controllers.userOrders.get(group);
        }
        // ... and the model of the group's user filters
        GUserFiltersController userFilters() {
            return controllers.userFilters.get(group);
        }
        // the server reporting the group's sortings, or its user filters, as the form takes them
        // (GFormController.applyOrderChanges, applyFilterChanges): other ones than the form has are the form's now,
        // and what shows them is told
        void reportOrders(LinkedHashMap<Column, Boolean> orders) {
            userOrdersController().updateOrders(group, orders);
        }
        void reportFilters(ArrayList<GPropertyFilterDTO> filters) {
            formFilters.report(group, filters);
        }
        GPropertyController controller(GPropertyDraw property) {
            return controllers.properties.get(property);
        }
        // the row a view names through the group's member - the row, its handle, its key - as the member reads it
        GGroupObjectValue choose(JavaScriptObject row) {
            chosen = null;
            assertSame(requestPromise, callChange(field(sa.controller, "items"), row));
            return chosen;
        }
        // the client's own value for a cell, where the form sets it (GFormController.setLoadingValueAt): the property's
        // controller
        void setValue(GPropertyDraw property, GGroupObjectValue key, int value) {
            controller(property).setLoadingValueAt(property, key, PValue.getPValue(value));
        }
    }

    // a tree of two groups drawn in one react container: categories, and the items under them, keyed by the whole path
    // the form, as far as a member of a tree's projection asks it: what it is asked, logged in order, each request
    // numbered as the form numbers them - and what it showed before the answer, published as the form publishes it
    private static final class TreeVerbs implements GReactFormData.Verbs, GReactFormData.Bindings, Transport {
        final ArrayList<String> asked = new ArrayList<>();
        GReactFormData projection;
        Controllers controllers; // the form's controllers, a group's told of a request
        long requestIndex;

        TreeVerbs(GForm form) {
            filters = new FormFilters(form);
        }

        // as the form does: the request numbered and sent, the group's controller told of the current object at once
        // (GFormController.changeGroupObject) - published by the member's call that asked it
        public JavaScriptObject scrollCurrentObject(GGroupObject group, boolean toEnd, GChangeSelection selection) { return null; }
        public JavaScriptObject selectAllRows(GGroupObject group, NativeHashMap<GGroupObjectValue, PValue> selectionRows, ArrayList<GGridTable.ColumnSelection> selection) { return null; }
        public JavaScriptObject changeActiveProperty(GGroupObject group, GPropertyDraw property, ArrayList<GGridTable.ColumnSelection> selection) { return null; }
        public void updateGridSelection(GPropertyDraw gone, GPropertyDraw current, GGroupObjectValue columnKey,
                                        ArrayList<GGridTable.ColumnSelection> changes) { }
        public JavaScriptObject copySelection(String surface, ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys) { return null; }
        public JavaScriptObject copyText(String surface, String text) { return null; }
        public JavaScriptObject pasteSelection(String surface, ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys, List<List<String>> table, List<List<String>> patterns, boolean groupChange) { return null; }
        public JavaScriptObject changeCurrentObject(GGroupObject group, GGroupObjectValue key, GChangeSelection selection, NativeHashMap<GGroupObjectValue, PValue> selectionRows) {
            ask("current " + group.getSID() + " " + key.toKeyString(filters.form));
            controllers.groups.get(group).changeCurrentKey(key);
            return batching ? batchPromise : requestPromise;
        }
        public JavaScriptObject changeProperty(GPropertyDraw property, GGroupObjectValue key, String actionSID, PValue value, PValue shownValue) { return null; }
        public JavaScriptObject getPropertyValues(String surface, GPropertyDraw property, GGroupObjectValue key, String value, String actionSID, int increaseValuesNeededCount) { return null; }
        public JavaScriptObject getStatistics(String surface, GGroupObject group, GStatisticsType type, GPropertyDraw property, GGroupObjectValue columnKey, GValueFormat format) { return null; }
        public JavaScriptObject runTableReport(String surface, GGridProperty table) {
            if (batching)
                return GController.rejectedControllerPromise(batchRefusal(surface));
            table.match(grid -> null, tree -> asked.add("export tree " + tree.groups.get(0).ID));
            return requestPromise;
        }
        public JavaScriptObject changeUpdateMode(GGroupObject group, GUpdateMode updateMode) { return batching ? batchPromise : requestPromise; }
        public JavaScriptObject changeListView(GListViewController views, GListViewType view) {
            if (view != views.getListView())
                views.changeListView(view, requestIndex -> {});
            return batching ? batchPromise : requestPromise;
        }
        public boolean isManualUpdate(GGroupObject group) { return group.enableManualUpdate; }
        public boolean isUpdatePending(GGroupObject group) { return false; }
        public JavaScriptObject changeRegularFilter(GRegularFilterGroup filterGroup, GRegularFilter filter) { return batching ? batchPromise : requestPromise; }
        public JavaScriptObject changeViewFilters(GGroupObject group, List<GPropertyFilter> conditions, Integer pageSize) { return null; }
        public Widget getViewWidget(GComponent scope) { return null; }
        public void pressProperty(GPropertyDraw property, GGroupObjectValue columnKey, Event event) { }
        // as the form does: the request numbered and sent, the group's controller told of it
        public JavaScriptObject expandNode(GGroupObject group, GGroupObjectValue key) {
            controllers.groups.get(group).changeExpanded(key, true, ask("expand " + group.getSID() + " " + key.toKeyString(filters.form)));
            return batching ? batchPromise : requestPromise;
        }
        public JavaScriptObject collapseNode(GGroupObject group, GGroupObjectValue key) {
            controllers.groups.get(group).changeExpanded(key, false, ask("collapse " + group.getSID() + " " + key.toKeyString(filters.form)));
            return batching ? batchPromise : requestPromise;
        }
        public JavaScriptObject expandAll(GGroupObject group) {
            controllers.groups.get(group).changeExpandedAll(true, ask("expand all " + group.getSID()));
            return batching ? batchPromise : requestPromise;
        }
        public JavaScriptObject collapseAll(GGroupObject group) {
            controllers.groups.get(group).changeExpandedAll(false, ask("collapse all " + group.getSID()));
            return batching ? batchPromise : requestPromise;
        }
        public JavaScriptObject expandCurrent(GGroupObject group, GGroupObjectValue key) {
            controllers.groups.get(group).changeExpandedUnder(key, ask("expand current " + group.getSID() + " " + key.toKeyString(filters.form)));
            return batching ? batchPromise : requestPromise;
        }
        final ArrayList<String> sorted = new ArrayList<>(); // what an orders member handed the form, in order
        public void changeOrders(List<GGroupObject> groups, Function<GGroupObject, LinkedHashMap<Column, Boolean>> orders) {
            StringBuilder sent = new StringBuilder(sids(groups));
            for (GGroupObject group : groups)
                sent.append(describeOrders(orders.apply(group)));
            sorted.add(sent.toString());
        }
        public JavaScriptObject changeUserOrders(List<GGroupObject> groups, Runnable change) {
            return getPromise(groups, change);
        }
        public ArrayList<GGroupObjectValue> getColumnKeys(GPropertyDraw property) {
            return GGroupObjectValue.SINGLE_EMPTY_KEY_LIST; // none of this tree's properties is in COLUMNS
        }
        final ArrayList<String> filtered = new ArrayList<>(); // what a filters member handed the form, in order
        // ... each group's the form's now, as the form has them
        final FormFilters filters;
        public long changeFilters(List<GGroupObject> groups, ArrayList<GPropertyFilter> conditions) {
            filtered.add(sids(groups) + describe(conditions));
            filters.change(groups, conditions);
            return 0;
        }
        public ArrayList<GPropertyFilterDTO> getFilterDTOs(GGroupObject group) {
            return filters.getDTOs(group);
        }
        private JavaScriptObject getPromise(List<GGroupObject> groups, Runnable change) {
            assertEquals(filters.form.groupObjects, groups);
            change.run();
            return batching ? batchPromise : requestPromise;
        }
        public JavaScriptObject changeUserFilters(List<GGroupObject> groups, Runnable change) {
            return getPromise(groups, change);
        }
        public JavaScriptObject expandNodes(List<GGroupObject> groups, Runnable expand) {
            return getPromise(groups, expand);
        }
        long ask(String request) {
            asked.add(request);
            return batching ? requestIndex + 1 : ++requestIndex;
        }
        // ... and a batch, as the form runs one: what is asked in it under the index of its one request - none when
        // nothing is asked -, a batch begun inside it a part of it. Published by the member's call that runs it
        boolean batching;
        final JavaScriptObject batchPromise = JavaScriptObject.createObject();
        final JavaScriptObject requestPromise = JavaScriptObject.createObject();
        public GGroupObjectValue findRow(GGroupObject group, String key) {
            return controllers.groups.get(group).findRow(filters.form, group, key);
        }
        public JavaScriptObject batch(Runnable run) {
            if (batching) {
                run.run();
                return batchPromise;
            }
            asked.add("batch");
            int begun = asked.size();
            batching = true;
            try {
                run.run();
            } finally {
                batching = false;
                if (asked.size() > begun)
                    requestIndex++;
                asked.add("sent");
            }
            return batchPromise;
        }
        public void setAsyncView(java.util.function.Consumer<Boolean> asyncView) { }
        public void published() { }
    }
    private static final class TreeFixture {
        final GForm form = new GForm();
        final GContainer a = container(1);
        final GTreeGroup tree = new GTreeGroup();
        final GGroupObject cat = new GGroupObject(), item = new GGroupObject();
        final GGroupObjectValue c1 = new GGroupObjectValue(60, 1), c2 = new GGroupObjectValue(60, 2);
        final GGroupObjectValue i15 = itemKey(1, 5), i16 = itemKey(1, 6), i27 = itemKey(2, 7);
        final GReactFormData projection;
        final GReactFormData.ViewState sa; // the container the tree is drawn in: its controller
        final Controllers controllers;
        // the platform's controller of a group and of a property, as far as the form hands it on
        final RecordingTableController platform = new RecordingTableController();
        // ... and of the components, recording into the platform's log
        final RecordingComponentController platformComponents = new RecordingComponentController(platform);
        final TreeVerbs verbs = new TreeVerbs(form);
        // the tree's filter input controller where its toolbar has the button - only in a test that asks
        PanelDouble filter;
        JavaScriptObject data;
        int publications;
        // a second react container beside a, where a test puts a part of the tree in one (b()): its state
        GContainer b;
        GReactFormData.ViewState sb;

        TreeFixture() {
            this(f -> { });
        }
        // ... and what a test changes of the form before the projection is made of it
        TreeFixture(java.util.function.Consumer<TreeFixture> addition) {
            form.mainContainer = container(0);
            form.mainContainer.react = false;
            form.mainContainer.main = true;
            a.container = form.mainContainer;
            form.mainContainer.children.add(a);
            tree.ID = 62; tree.nativeSID = "c62"; tree.sID = "tree"; tree.name = "t";
            tree.orders = orders(tree);
            tree.container = a;
            a.children.add(tree);
            group(cat, 60, "cat");
            group(item, 61, "item");
            item.upTreeGroups.add(cat);
            addition.accept(this);
            projection = new GReactFormData(form, GComponent::getReactPlace, verbs, verbs);
            verbs.projection = projection;
            sa = projection.addView(a, d -> { data = d; publications++; });
            if (b != null)
                sb = projection.addView(b, d -> { });
            controllers = new Controllers(projection, form, verbs, platform, platformComponents, filter, null);
            verbs.controllers = controllers;
            verbs.filters.controllers = controllers;
        }
        // a react container beside a, made the first time a test asks for it
        GContainer b() {
            if (b == null) {
                b = container(2);
                b.container = form.mainContainer;
                form.mainContainer.children.add(b);
            }
            return b;
        }
        // TOOLBARSYSTEM(TREE tree) in scope, shown - its flags say nothing of a tree's buttons
        void toolbarIn(GContainer scope) {
            GToolbar toolbar = new GToolbar();
            toolbar.ID = 66; toolbar.sID = "TOOLBARSYSTEM(TREE tree)"; toolbar.container = scope; scope.children.add(toolbar);
            toolbar.visible = true;
            tree.toolbar = toolbar;
        }
        // FILTERS(TREE tree) in scope, a plain box
        void filtersIn(GContainer scope) {
            GContainer filters = container(5); filters.react = false; filters.custom = null;
            filters.container = scope; scope.children.add(filters);
            tree.filtersContainer = filters;
        }
        // FILTERCONTROLS(TREE tree) in scope
        void filterControlsIn(GContainer scope) {
            GFilterControls controls = new GFilterControls();
            controls.ID = 67; controls.sID = "FILTERCONTROLS(TREE tree)"; controls.container = scope; scope.children.add(controls);
            tree.filterControls = controls;
        }
        // FILTER(<property>) in scope: the user filter declared on a property of a group of the tree, the tree's
        GFilter filterIn(GContainer scope, GPropertyDraw property) {
            return GReactFormDataTest.filterIn(scope, property, tree);
        }
        // the tree drawn by the platform, outside the react container
        void treeByThePlatform() {
            a.children.remove(tree);
            tree.container = form.mainContainer;
            form.mainContainer.children.add(tree);
        }
        void group(GGroupObject group, int id, String sid) {
            group.ID = id; group.nativeSID = "g" + id; group.sID = sid; group.viewType = GClassViewType.LIST;
            group.parent = tree;
            tree.groups.add(group);
            group.objects.add(new GObject(group, sid, id, sid, GIntegerType.instance));
            form.groupObjects.add(group);
        }
        static GGroupObjectValue itemKey(int category, int item) {
            return new GGroupObjectValue(2, new int[]{60, 61}, new Serializable[]{category, item});
        }
        // a column of a group of the tree, drawn with its rows
        GPropertyDraw column(int id, String name, GGroupObject group) {
            return property(form, id, name, group, true, a);
        }
        // both groups with their parents, as the server sends a tree it re-read: a category is a root, and an item's
        // parent is empty - the path above it is in its own key
        GFormChanges page() {
            GFormChanges changes = new GFormChanges();
            changes.gridObjects.put(cat, rows(c1, c2));
            changes.parentObjects.put(cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
            changes.gridObjects.put(item, rows(i15, i16, i27));
            changes.parentObjects.put(item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
            return changes;
        }
        JavaScriptObject row(GGroupObject group, GGroupObjectValue key) {
            return field(field(field(data, group.getSID()), "byKey"), key.toKeyString(form));
        }
        // a delta, as the form hands it over: a group's rows - and its hierarchy with them - and its current object to
        // the group's controller, a drop and a reader to the controller of the owner
        void apply(GFormChanges changes) {
            answer(changes, 0);
        }
        // ... the answer to a request: its keys come with its index, as the form hands them on - a change, published once
        // it is applied
        void answer(GFormChanges changes, int requestIndex) {
            projection.change(() -> {
                changes.gridObjects.foreachEntry((group, rows) -> controllers.groups.get(group).updateKeys(group, rows, changes, requestIndex));
                changes.objects.foreachEntry((group, key) -> controllers.groups.get(group).updateCurrentKey(key));
                changes.dropProperties.forEach(controllers::drop);
                changes.properties.foreachEntry((reader, values) -> controllers.update(reader, values, changes.updateProperties.contains(reader)));
                controllers.treeRows.values().forEach(table -> table.update(requestIndex, changes));
            });
        }
        // the server reporting a group's user filters, as the form takes them (FormFilters.report)
        void report(GGroupObject group, ArrayList<GPropertyFilterDTO> filters) {
            verbs.filters.report(group, filters);
        }
    }

    // the platform's toolbar, as far as the projection makes one, where it makes none of its own - of a group or of a
    // tree, as the form makes them -: how many filter buttons it was given, and what the button was told to show, in
    // order. A double: the platform's buttons need the page's scripts
    private static abstract class ToolbarDouble<R extends GTableController> implements GToolbarController<R> {
        int filterToggles;
        final ArrayList<Boolean> controlsShown = new ArrayList<>();
        public void addFilterToggle(GFilterInputController filter) { filterToggles++; }
        public void showFilterControls(boolean shown) { controlsShown.add(shown); }
        public void setVisible(boolean visible) { }
    }
    // ... a group's: the rows given to it
    private static final class GridToolbarDouble extends ToolbarDouble<GGridController> implements GGridToolbarController {
        final ArrayList<GGridController> gridRows = new ArrayList<>();
        final ArrayList<Boolean> manualShown = new ArrayList<>(); // the update modes it was shown, in order
        public void addRows(GGridController rows) { gridRows.add(rows); }
        public void showView(GListViewType view) { }
        public void updateState(boolean pending) { }
        public void showUpdateMode(boolean manual) { manualShown.add(manual); }
    }
    // ... and a tree's: the tree's rows given to it
    private static final class TreeToolbarDouble extends ToolbarDouble<GTreeController> {
        final ArrayList<GTreeController> treeRows = new ArrayList<>();
        public void addRows(GTreeController rows) { treeRows.add(rows); }
    }
    // the platform's panel - a filter input controller of a group or of a tree -, as far as its toolbar, its controls
    // and the projection ask it: whether its controls are shown, and the toggle, which tells the toolbar, as the panel
    // does; how many times it was told that what draws the rows has changed; and what it was asked, in order, the
    // FILTERS box and the mode it answers with
    private static class PanelDouble extends GFilterInputController {
        GToolbarController<?> toolbar;
        PanelDouble() {
            super(null, null, null);
        }
        int destroyed; // how many times it was let go of
        public void destroy() { destroyed++; }
        boolean shown;
        int updates;
        final ArrayList<String> calls = new ArrayList<>();
        boolean filtersContainer = true;

        public boolean isControlsVisible() { return shown; }
        public void toggleControlsVisible() { shown = !shown; toolbar.showFilterControls(shown); }
        public boolean hasControlsButton() { return toolbar != null; } // the toolbar it was given has it
        public void setControlsVisible(boolean visible) { }
        public void setVisible(boolean visible) { }
        public void update() { updates++; }
        public void addCondition(Event keyEvent, boolean replace, boolean checkExistingFilter) { }
        public void quickEditFilter(Event keyEvent, GPropertyDraw property, GGroupObjectValue columnKey) { }
        public boolean hasConditionsToReset() { return false; }
        public boolean hasFiltersContainer() { return filtersContainer; }
        public void addCondition() { calls.add("add"); }
        public void applyConditions() { calls.add("apply"); }
        public void resetConditions() { calls.add("reset"); }
    }
    // what of a table's user filters the platform draws as rows, as far as the toggle drives them: whether it draws a
    // row at all, and what the toggle told their selectors, in order
    private static final class RowsDouble implements GFilterControlsToggle.Rows {
        final boolean drawsRows;
        final ArrayList<Boolean> selectorsShown = new ArrayList<>();
        RowsDouble(boolean drawsRows) { this.drawsRows = drawsRows; }
        public boolean drawsRows() { return drawsRows; }
        public boolean hasBoxRows() { return false; }
        public void setControlsVisible(boolean visible) { selectorsShown.add(visible); }
        public void update() { }
        public void setVisible(boolean visible) { }
        public void destroy() { }
    }
    // ... and the platform's side of a table's user filters, as far as the projection asks it: the FILTERs it is asked
    // to draw a row of, and how many times it is asked to draw the box - drawing none
    private static final class PlatformFiltersDouble implements GReactFormData.PlatformFilters {
        final ArrayList<GFilter> filtersAsked = new ArrayList<>();
        int boxesAsked;
        public GUserFiltersController.View addFilter(GFilter filter, GUserFiltersController userFilters) { filtersAsked.add(filter); return null; }
        public GFilterInputController addBox(GContainer filtersContainer, GUserFiltersController userFilters) { boxesAsked++; return null; }
        public boolean drawsRows() { return false; }
        public boolean hasBoxRows() { return false; }
        public void setControlsVisible(boolean visible) { }
        public void update() { }
        public void setVisible(boolean visible) { }
        public void destroy() { }
    }

    // the filter controls, of either kind - a view's, or the platform's where a test says so (shownByToolbar) -, as far
    // as the filter input controller binds them: whose commands they give, and what they were told to show, in order
    private static final class FilterControlsDouble implements GFilterControlsController {
        GFiltersHandler handler;
        GUserFiltersController userFilters;
        boolean shownByToolbar;
        final ArrayList<Boolean> shown = new ArrayList<>();
        public void bind(GFiltersHandler handler, GUserFiltersController userFilters) { this.handler = handler; this.userFilters = userFilters; }
        public boolean isShownByToolbar() { return shownByToolbar; }
        public boolean isApplyShown(boolean shownByToolbar) { return !this.shownByToolbar || shownByToolbar; }
        public void setVisible(boolean visible) { shown.add(visible); }
        public void setTableVisible(boolean visible) { }
    }
    // the platform's table's views, as far as its toolbar's view switch asks them: a grid and a pivot, the one shown,
    // and the change, which tells the toolbar, as the platform's does
    private static final class ListViewDouble implements GListViewController {
        GGridToolbarController toolbar;
        GListViewType shown = GListViewType.GRID;
        final ArrayList<GListViewType> changed = new ArrayList<>();

        public List<GListViewType> getListViews() { return Arrays.asList(GListViewType.GRID, GListViewType.PIVOT); }
        public GListViewType getListView() { return shown; }
        public void changeListView(GListViewType view, ExecCallback onExec) { shown = view; changed.add(view); toolbar.showView(view); onExec.onSuccess(0); }
    }

    private static GContainer container(int id) {
        GContainer container = new GContainer();
        container.ID = id; container.nativeSID = "c" + id; container.sID = "c" + id;
        container.react = true; container.custom = "Test";
        return container;
    }
    private static ArrayList<GGroupObjectValue> rows(GGroupObjectValue... keys) { return new ArrayList<>(Arrays.asList(keys)); }
    // a property or an action with a key (CHANGEKEY), whose change asks a value in the cell or not, as the server says
    // it (its async change: an input of its type, or an action run)
    private static GPropertyDraw keyed(GPropertyDraw property, int keyCode, boolean asksValue) {
        property.bindingEvents.add(new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(keyCode)), null));
        property.hasUserChangeAction = true;
        property.asyncExecMap = new HashMap<>();
        property.asyncExecMap.put(GEditBindingMap.CHANGE, asksValue ? new GAsyncInput(new GStringType(GExtInt.UNLIMITED, false, false), false, null, null, null) : new GAsyncNoWaitExec());
        return property;
    }
    // ... and whether its key, through the property's controller, ran what the platform's key runs (pressProperty)
    private static boolean pressed(Fixture f, GPropertyDraw property) {
        int before = f.edits.size();
        f.controllers.properties.get(property).onBinding(property, null);
        return f.edits.size() > before && lastOf(f.edits).equals("press " + property.integrationSID);
    }
    // a property's FILTER of a table, FILTER(<property>), in scope, named as the design names it
    private static GFilter filterIn(GContainer scope, GPropertyDraw property, GGridProperty table) {
        GFilter filter = new GFilter(property);
        filter.ID = 80 + table.filters.size(); filter.nativeSID = "c" + filter.ID; filter.sID = "FILTER(" + property.sID + ")";
        filter.container = scope; scope.children.add(filter);
        table.filters.add(filter);
        return filter;
    }
    // a property of a form, of a group or of none, a list one or not, drawn in scope - named by its name everywhere -,
    // with its loading reader, as the server gives every property one
    private static GPropertyDraw property(GForm form, int id, String name, GGroupObject group, boolean list, GContainer scope) {
        GPropertyDraw property = new GPropertyDraw();
        property.ID = id; property.nativeSID = "p" + id; property.sID = name; property.integrationSID = name;
        property.propertyFormName = name;
        property.groupObject = group; property.isList = list; property.container = scope;
        property.valueType = GIntegerType.instance;
        property.valueAlignmentHorz = GFlexAlignment.START; // the server resolves one for every property
        property.asyncExecMap = new HashMap<>(); // ... and sends what its events do in advance, none here
        property.loadingReader = new GLoadingReader(id, group != null ? group.ID : -1);
        property.pendingReader = new GPendingReader(id, group != null ? group.ID : -1);
        form.propertyDraws.add(property); scope.children.add(property);
        return property;
    }
    // the platform's controller of a group and of a property, as far as the form hands it on - a table controller,
    // which a property's view controller is too, with no form: what reaches it is recorded, and the rest of its
    // surface, which the projection never asks of it, does nothing
    private static final class RecordingTableController extends GPlatformTableController<GGridProperty, GTableView, GToolbarController<?>> implements GGridController {
        final ArrayList<GPropertyReader> updated = new ArrayList<>();
        final ArrayList<GPropertyDraw> dropped = new ArrayList<>(), focused = new ArrayList<>(), loading = new ArrayList<>();

        RecordingTableController() {
            super(null, null, null);
        }
        public void updateValue(GPropertyDraw property, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) { updated.add(property); cells.put(property, values); }
        public void updateOther(GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) { updated.add(reader); }
        public void updateLabel(GExtraLabelReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) { updated.add(reader); }
        public void updateAttribute(GGroupObjectPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) { updated.add(reader); }
        public void dropProperty(GPropertyDraw property) { dropped.add(property); }
        public boolean isPropertyShown(GPropertyDraw property) { return true; }
        public void focusProperty(GPropertyDraw property) { focused.add(property); }
        public Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value) { loading.add(property); return null; }
        // the values of a property that reached it, a cell's - the client's own a test puts on top - answered by key
        final LinkedHashMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, PValue>> cells = new LinkedHashMap<>();
        public PValue getValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey) {
            NativeHashMap<GGroupObjectValue, PValue> values = cells.get(property);
            return values != null ? values.get(fullCurrentKey) : null;
        }
        public GGroupObjectValue getSelectedKey() { return null; }
        public int getSelectedRow() { return selectedRow; }
        public void modifyGroupObject(GGroupObjectValue key, boolean add, int position) { }
        public void updateKeys(GGroupObject group, ArrayList<GGroupObjectValue> keys, GFormChanges fc, int requestIndex) { }
        final ArrayList<Runnable> columnsViews = new ArrayList<>();
        public void bindColumns(Runnable update) { columnsViews.add(update); }
        protected boolean updateView(GFormChanges fc) { return false; }
        public void update(long requestIndex, GFormChanges fc) { columnsViews.forEach(Runnable::run); }
        public void destroy() { }
        public void addUserPreferences(List<GGroupObjectUserPreferences> user, List<GGroupObjectUserPreferences> general) { }
        public void updateCurrentKey(GGroupObjectValue currentKey) { }
        public void updateOrders() { }

        public void updateLoadings(GLoadingReader reader, NativeHashMap<GGroupObjectValue, PValue> values) { }
        public void updateShowIfValues(GShowIfReader reader, NativeHashMap<GGroupObjectValue, PValue> values) { }
        public void updateAttribute(GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) { }
        public void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values) { }
        public void removeProperty(GPropertyDraw property) { }
        public boolean focusFirstWidget(FocusUtils.Reason reason) { return false; }
        public void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values) { }
        public void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) { }
        public void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values) { }
        public void updateCustomOptionsValues(NativeHashMap<GGroupObjectValue, PValue> values) { }
        // the cell it is on, when a test puts it on one - on none, -1, else
        GPropertyDraw selectedProperty; PValue selectedValue; int selectedRow = -1;
        GGroupObjectValue selectedColumnKey = GGroupObjectValue.EMPTY;
        public GPropertyDraw getSelectedFilterProperty() { return selectedProperty; }
        public GGroupObjectValue getSelectedColumnKey() { return selectedColumnKey; }
        public PValue getSelectedValue(GPropertyDraw property, GGroupObjectValue columnKey) { return selectedValue; }
        // ... and the columns it has, with their captions, as a test gives them: to sort by and to filter by alike
        final ArrayList<Pair<Column, String>> columns = new ArrayList<>();
        public List<Pair<Column, String>> getFilterColumns() { return new ArrayList<>(columns); }
        public List<Pair<Column, String>> getOrderColumns() { return new ArrayList<>(columns); }
        // ... and as the rows of a group's grid the platform draws, which give themselves to the group's toolbar
        // (GGridController): their views - a test's, where it gives some -, and how many times they were asked for
        // their buttons, which only the platform's toolbar asks for
        GListViewController views;
        int buttonsAsked;
        public void addToolbarButtons(GGridController.Toolbar toolbar) { buttonsAsked++; }
        public GListViewController getListViewController() { return views; }
        // ... and their selection, a test's - none: a table that shows its rows as another view than the grid
        GGridSelectionController selection;
        public GGridSelectionController getSelectionController() { return selection; }
    }
    // the platform's tree, as far as its toolbar asks it here: what it was asked to open, in order - the fixture asks
    // it nothing else -, what a view's part of the toolbar opens through members of its own, itself, and, for its
    // groups, the fixture's one recording table, as every group's controller and what shows their user orders
    private static final class PlatformTreeDouble implements GTreeController, GUserOrdersController.View {
        final ArrayList<String> asked;
        final RecordingTableController groups;
        PlatformTreeDouble(ArrayList<String> asked, RecordingTableController groups) { this.asked = asked; this.groups = groups; }
        public GGroupController getGroupController(GGroupObject group) { return groups; }
        public void updateOrders() { groups.updateOrders(); }
        public void bindOrders(OrdersEditor editor) { }
        public void expandCurrent() { asked.add("expand current"); }
        public void expandTree() { asked.add("expand tree"); }
        public GTreeController getOpenedByToolbarMembers() { return this; }
        public void forEachTreeRow(GGroupObject group, TreeRow row) { }
        public GPropertyDraw getSelectedFilterProperty() { return null; }
        public GGroupObjectValue getSelectedColumnKey() { return GGroupObjectValue.EMPTY; }
        public int getSelectedRow() { return -1; }
        public PValue getSelectedValue(GPropertyDraw property, GGroupObjectValue columnKey) { return null; }
        public List<Pair<Column, String>> getFilterColumns() { return Collections.emptyList(); }
        public List<Pair<Column, String>> getOrderColumns() { return Collections.emptyList(); }
        public void bindColumns(Runnable update) { }
        public boolean focusFirstWidget(FocusUtils.Reason reason) { return false; }
        public void bindFilter(GFilterInputController filter) { }
        public void update(long requestIndex, GFormChanges fc) { }
        public void destroy() { }
    }
    // ... and the platform's controller of the components: what reaches it is recorded in the same log
    private static final class RecordingComponentController implements GComponentController {
        final RecordingTableController reached;

        RecordingComponentController(RecordingTableController reached) {
            this.reached = reached;
        }
        public void updateLabel(GComponentLabelReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) { reached.updated.add(reader); }
        public void updateOther(GComponentReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) { reached.updated.add(reader); }
    }
    // the form's controllers of the owners, made as the form makes them (GFormController.initializeControllers): what
    // draws each group's rows, in the order of the groups: a table's, whole (initializeTable) - a tree's at its top
    // group -, or a group's in PANEL view; then the form's controller of each owner - what React has of each owner, made from the
    // platform's controller of it -;
    // and a delivery, as the form hands it (GPropertyReader.update): to the controller of the reader's owner, told what
    // kind of reader it is. The platform's controllers are doubles, said once here: one recording table for every
    // group, with the views a test gives it; a tree that records what its toolbar asks; the toolbars' doubles, one
    // where the fixture's design has no toolbar too, as the form makes one always; no filter controls of the
    // platform's; the test's filter input controller over every toolbar, where it gives one; no panel of the platform's
    private static final class Controllers {
        final GForm form;
        final GReactFormData projection;
        final Transport transport;
        final RecordingTableController platform;
        final RecordingComponentController platformComponents;
        final PanelDouble filter;
        final ListViewDouble views;
        final LinkedHashMap<GGroupObject, GGroupController> groups = new LinkedHashMap<>();
        final LinkedHashMap<GGroupObject, GUserOrdersController> userOrders = new LinkedHashMap<>();
        final LinkedHashMap<GGroupObject, GUserFiltersController> userFilters = new LinkedHashMap<>();
        // what draws each group's grid's rows and each tree's, as the projection answers it (createGridController,
        // createTreeController)
        final LinkedHashMap<GGroupObject, GGridController> gridRows = new LinkedHashMap<>();
        final LinkedHashMap<GTreeGroup, GTreeController> treeRows = new LinkedHashMap<>();
        final LinkedHashMap<GPropertyDraw, GPropertyController> properties = new LinkedHashMap<>();
        final LinkedHashMap<GComponent, GComponentController> components = new LinkedHashMap<>();

        final LinkedHashMap<GGroupObject, GGridToolbarController> toolbars = new LinkedHashMap<>();
        // each table's filter controls
        final LinkedHashMap<GGridProperty, GFilterControlsController> filterControls = new LinkedHashMap<>();
        final LinkedHashMap<GRegularFilterGroup, GFilterGroupController> filterGroups = new LinkedHashMap<>();
        final LinkedHashMap<GTreeGroup, GToolbarController<GTreeController>> treeToolbars = new LinkedHashMap<>();
        final ArrayList<String> platformTree = new ArrayList<>(); // what the platform's tree was asked by its toolbar
        // the form's controller, which the projection names on every view's as `form`, its methods put on it and its
        // calls made as a view's own
        final JavaScriptObject formController = GwtClientUtils.newObject();

        Controllers(GReactFormData projection, GForm form, Transport transport, RecordingTableController platform, RecordingComponentController platformComponents) {
            this(projection, form, transport, platform, platformComponents, null, null);
        }
        Controllers(GReactFormData projection, GForm form, Transport transport, RecordingTableController platform, RecordingComponentController platformComponents, PanelDouble filter, ListViewDouble views) {
            this.form = form;
            this.projection = projection;
            this.transport = transport;
            this.platform = platform;
            this.platformComponents = platformComponents;
            this.filter = filter;
            this.views = views;
            platform.views = views;
            // what draws each group's rows, as the form sets it up, in the order of the groups: a table, whole - a
            // tree at its top group, a grid (initializeTable) -, or none in PANEL view
            for (GGroupObject group : form.groupObjects)
                if (group.isInTree()) {
                    if (group.getUpTreeGroup() == null)
                        initializeTable(group.parent);
                } else if (group.viewType.isList())
                    initializeTable(group.grid);
                else
                    initializeGroupControllers(group, projection.createPanelGroupController(group), GUserOrdersController.NONE, GUserFiltersController.NONE);
            // then the properties', the components', the filter groups'; then the projection sets out what it has
            for (GPropertyDraw property : form.propertyDraws)
                properties.put(property, projection.createPropertyController(property, platform));
            initializeComponentControllers(form.mainContainer);
            for (GRegularFilterGroup filterGroup : form.regularFilterGroups)
                filterGroups.put(filterGroup, projection.createFilterGroupController(filterGroup, () -> null));
            projection.initialize(formController);
        }
        // A TABLE, whole, as the form makes it (GFormController.initializeTable): its toolbar and rows of its kind,
        // then its filter controls and input, the models of its user filters and orders and each group's controllers
        void initializeTable(GGridProperty table) {
            Pair<GTableController, GToolbarController<?>> made = table.match(this::initializeGrid, this::initializeTree);
            GTableController rows = made.first;
            GToolbarController<?> toolbar = made.second;
            GFilterControlsController controls = table.filterControls != null ? projection.createFilterControlsController(table, () -> null) : null;
            if (controls != null)
                filterControls.put(table, controls);
            if (filter != null) {
                filter.toolbar = toolbar;
                toolbar.addFilterToggle(filter);
            }
            GFilterControlsToggle toggle = new GFilterControlsToggle(() -> { }, controls != null ? controls : GFilterControlsController.NONE, toolbar);
            GReactFormData.FiltersControllers tableFilters = projection.createFiltersControllers(table, rows, transport, toggle, GReactFormData.PlatformFilters.NONE);
            GUserOrdersController tableOrders = projection.createOrdersController(table, rows, transport, () -> (GUserOrdersController.View) rows, model -> () -> { });
            for (GGroupObject group : table.getGroups())
                initializeGroupControllers(group, rows.getGroupController(group), tableOrders, tableFilters.userFilters);
        }
        // A TABLE of its kind, as the form makes it (GFormController.initializeGrid, initializeTree): a GRID's toolbar,
        // then what draws its rows - the recording table, giving itself to the toolbar, and the view it shows, as the
        // grid tells it -; both given back for what is every table's
        Pair<GTableController, GToolbarController<?>> initializeGrid(GGrid grid) {
            GGroupObject group = grid.groupObject;
            GGridToolbarController toolbar = grid.toolbar != null ? projection.createGridToolbarController(grid, GridToolbarDouble::new) : new GridToolbarDouble();
            toolbars.put(group, toolbar);
            GGridController rows = projection.createGridController(grid, toolbar, () -> {
                toolbar.addRows(platform);
                if (views != null) {
                    views.toolbar = toolbar;
                    toolbar.showView(views.getListView());
                }
                return platform;
            });
            gridRows.put(group, rows);
            return new Pair<>(rows, toolbar);
        }
        // ... a TREE's the same way - the platform's tree in its constructor, as this double does
        Pair<GTableController, GToolbarController<?>> initializeTree(GTreeGroup tree) {
            GToolbarController<GTreeController> toolbar = tree.toolbar != null ? projection.createTreeToolbarController(tree, TreeToolbarDouble::new) : new TreeToolbarDouble();
            treeToolbars.put(tree, toolbar);
            GTreeController rows = projection.createTreeController(tree, toolbar, () -> {
                PlatformTreeDouble platformRows = new PlatformTreeDouble(platformTree, platform);
                toolbar.addRows(platformRows);
                return platformRows;
            });
            treeRows.put(tree, rows);
            return new Pair<>(rows, toolbar);
        }
        // a group's own controllers: the form's controller of it - what draws its rows gives it -, the models of its user
        // orders and filters, settled by its table
        void initializeGroupControllers(GGroupObject group, GGroupController controller, GUserOrdersController groupOrders, GUserFiltersController groupFilters) {
            groups.put(group, controller);
            userOrders.put(group, groupOrders);
            userFilters.put(group, groupFilters);
        }
        void initializeComponentControllers(GComponent component) {
            components.put(component, projection.createComponentController(component, platformComponents));
            for (GComponent child : component.getChildren())
                initializeComponentControllers(child);
        }
        void update(GPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
            if (reader instanceof GPropertyDraw)
                properties.get(reader).updateValue((GPropertyDraw) reader, values, partial);
            // what labels a property too: all of it is its controller's
            else if (reader instanceof GExtraPropertyReader)
                ((GExtraPropertyReader) reader).update(properties.get(form.getProperty(((GExtraPropertyReader) reader).propertyID)), values, partial);
            else if (reader instanceof GGroupObjectPropertyReader)
                groups.get(form.getGroupObject(((GGroupObjectPropertyReader) reader).groupObjectID)).updateAttribute((GGroupObjectPropertyReader) reader, values, partial);
            // a component's reader - a property's too, its class, which is the platform's (createComponentController)
            else
                ((GComponentReader) reader).update(components.get(((GComponentReader) reader).getReaderComponent()), values, partial);
        }
        void drop(GPropertyDraw property) {
            properties.get(property).dropProperty(property);
        }
    }
    // whether what a delta brings for a reader reaches the platform - the form hands it what React takes nothing of
    private static boolean reachesPlatform(RecordingTableController platform, Controllers controllers, GPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        platform.updated.clear();
        controllers.update(reader, values, false);
        return platform.updated.contains(reader);
    }
    // ... and whether a property's drop does
    private static boolean dropReachesPlatform(RecordingTableController platform, Controllers controllers, GPropertyDraw property) {
        platform.dropped.clear();
        controllers.drop(property);
        return platform.dropped.contains(property);
    }
    private static void put(GFormChanges changes, GPropertyReader reader, GGroupObjectValue key, Object value) {
        NativeHashMap<GGroupObjectValue, PValue> values = changes.properties.get(reader);
        if (values == null) { values = new NativeHashMap<>(); changes.properties.put(reader, values); }
        values.put(key, value == null ? null : value instanceof PValue ? (PValue) value : value instanceof Boolean ? PValue.getPValue((Boolean) value)
                : value instanceof String ? PValue.getPValue((String) value) : PValue.getPValue((Integer) value));
    }
    private static GFormChanges drop(GPropertyDraw... properties) {
        GFormChanges changes = new GFormChanges();
        changes.dropProperties.addAll(Arrays.asList(properties));
        return changes;
    }
    private static native double value(JavaScriptObject row, String name) /*-{ return row[name].value; }-*/;
    private static native boolean hasValue(JavaScriptObject entry) /*-{ return Object.prototype.hasOwnProperty.call(entry, "value"); }-*/;
    // a shown cell says its value, null too: none is the server's "no value" for it
    private static native boolean noValue(JavaScriptObject entry) /*-{ return entry.value == null; }-*/;
    private static native String text(JavaScriptObject object, String name) /*-{ return object[name]; }-*/;
    private static native boolean flag(JavaScriptObject object, String name) /*-{ return !!object[name]; }-*/;
    private static native boolean booleanField(JavaScriptObject object, String name, boolean expected) /*-{ return object[name] === expected; }-*/;
    private static native int length(JavaScriptObject array) /*-{ return array.length; }-*/;
    private static native boolean bare(JavaScriptObject object) /*-{ return Object.getPrototypeOf(object) === null; }-*/;
    private static native boolean plain(JavaScriptObject object) /*-{ return Object.getPrototypeOf(object) === Object.prototype; }-*/;
    private static native JavaScriptObject at(JavaScriptObject array, int index) /*-{ return array[index]; }-*/;
    private static native String join(JavaScriptObject array) /*-{ return array.join(","); }-*/;
    // a condition list as the recorder keeps it: each one's property, compare and flags, in order
    private static String describe(ArrayList<GPropertyFilter> conditions) {
        StringBuilder text = new StringBuilder();
        for (GPropertyFilter condition : conditions)
            text.append(" ").append(condition.column.property.integrationSID).append(condition.compare)
                    .append(condition.negation ? " not" : "").append(condition.junction ? "" : " or");
        return text.toString();
    }
    // ... what a change of a grid's current row makes of the rows selected, and of its columns of those the form reads
    // as selected: each by its name, taken in (+) or left out (-)
    private static String describe(GChangeSelection selection) {
        return selection != null ? " " + selection : "";
    }
    // ... and of the rows the view has: each by its key, selected (+) or no longer (-)
    private static String describeRows(NativeHashMap<GGroupObjectValue, PValue> rows, GFormObjects form) {
        ArrayList<String> described = new ArrayList<>();
        if (rows != null)
            rows.foreachEntry((key, value) -> described.add(key.toKeyString(form) + (PValue.getBooleanValue(value) ? "+" : "-")));
        Collections.sort(described);
        return described.isEmpty() ? "" : " rows " + String.join(" ", described);
    }
    // the rows of a grid's node that say they are selected, by their keys
    private static native String selectedRows(JavaScriptObject node) /*-{
        return node.list.filter(function (row) { return row.selected; }).map(function (row) { return row.key; }).join(',');
    }-*/;
    private static String describeColumns(ArrayList<GGridTable.ColumnSelection> selection, GFormObjects form) {
        StringBuilder text = new StringBuilder();
        for (GGridTable.ColumnSelection column : selection)
            text.append(" ").append(name(column.property, column.columnKey, form)).append(column.set ? "+" : "-");
        return text.toString();
    }
    // ... and the columns a clipboard operation is of
    private static String names(ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys, GFormObjects form) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < properties.size(); i++)
            text.append(" ").append(name(properties.get(i), columnKeys.get(i), form));
        return text.toString();
    }
    // ... each by its property's name - with its key, a column of a property grouped in columns
    private static String name(GPropertyDraw property, GGroupObjectValue columnKey, GFormObjects form) {
        return property.integrationSID + (columnKey.isEmpty() ? "" : "@" + columnKey.toKeyString(form));
    }
    // ... a list of sortings, each its property's name and direction, as a test reads it
    private static String describeOrders(LinkedHashMap<Column, Boolean> orders) {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<Column, Boolean> order : orders.entrySet())
            text.append(" ").append(order.getKey().property.integrationSID).append(order.getValue() ? "" : " desc");
        return text.toString();
    }
    // ... and the groups a list is stated for, by their names
    private static String sids(List<GGroupObject> groups) {
        StringBuilder text = new StringBuilder();
        for (GGroupObject group : groups)
            text.append(text.length() > 0 ? " " : "").append(group.getSID());
        return text.toString();
    }
    // a condition on price whose value is 5 the first time it is read and nothing after
    private static native JavaScriptObject valueReadOnce() /*-{
        var condition = {property: 'price'}, reads = 0;
        Object.defineProperty(condition, 'value', {enumerable: true, get: function() { return reads++ === 0 ? 4 : null; }});
        return condition;
    }-*/;
    private static native void callFilters(JavaScriptObject member) /*-{
        member.change([{property: 'price', compare: '<', value: 3, or: true}, {property: 'price'}]);
        member.change({property: 'price', value: 5, negation: true});
        member.change({property: 'price', value: ''});
    }-*/;
    // what a call through a state member is refused with, null where it is made
    private static native String refusedChange(JavaScriptObject member, Object argument) /*-{
        try { member.change(argument); return null; } catch (e) { return e.message; }
    }-*/;
    // a member's change(value, row) with a value as a view writes it, and the reason it is refused, if it is
    private static native String refusedChange(JavaScriptObject member, String value, JavaScriptObject row) /*-{
        try { member.change(value, row); return null; } catch (e) { return e.message; }
    }-*/;
    // a member of a view's controller, at a group (null: the empty group, the controller itself)
    private static JavaScriptObject member(GReactFormData.ViewState state, String group, String name) {
        JavaScriptObject owner = group == null ? state.controller : field(state.controller, group);
        return owner == null ? null : field(owner, name);
    }
    // ... a call through one, as a view makes it - its argument an object, a string, a number or a boolean - and
    // whether it is refused
    private static native JavaScriptObject callChange(JavaScriptObject member, Object argument) /*-{ return member.change(argument); }-*/;
    // a property filter's member's change(value, options), as a view calls it, and the reason it is refused, if it is
    private static native void changeWith(JavaScriptObject member, Object value, JavaScriptObject options) /*-{ member.change(value, options); }-*/;
    private static native String refusedChangeWith(JavaScriptObject member, Object value, JavaScriptObject options) /*-{
        try { member.change(value, options); return null; } catch (e) { return e.message; }
    }-*/;
    // ... and what a call of another verb is refused with
    private static native String refusedWith(JavaScriptObject object, String method, Object... args) /*-{
        try { object[method].apply(object, args); return null; } catch (e) { return e.message; }
    }-*/;
    private static void assertRefusal(String expected, String refused) {
        assertTrue(String.valueOf(refused), refused != null && refused.contains(expected));
    }
    // the names of an object's members, sorted: which there are, not the order they were made in
    private static native String keysOf(JavaScriptObject object) /*-{ return Object.keys(object).sort().join(","); }-*/;
    private static native JavaScriptObject pair(JavaScriptObject first, JavaScriptObject second) /*-{ return [first, second]; }-*/;
    private static native JavaScriptObject changeAt(JavaScriptObject member, int value, JavaScriptObject row) /*-{ return member.change(value, row == null ? undefined : row); }-*/;
    private static boolean refuses(JavaScriptObject member, int value) {
        return refusesAt(member, value, null);
    }
    private static boolean refusesAt(JavaScriptObject member, int value, JavaScriptObject row) {
        try { changeAt(member, value, row); return false; } catch (RuntimeException e) { return true; }
    }
    private static boolean refusesBatch(JavaScriptObject controller, Runnable run) {
        try { batch(controller, run); return false; } catch (RuntimeException e) { return true; }
    }
    // whether a view's controller has a property's member under the name, at a group (null: the empty group, the
    // controller itself): an object of the verbs a property member answers to. The name says which property - the one
    // the view's node of the group carries under it
    private static boolean hasMember(GReactFormData.ViewState state, String group, String name) {
        JavaScriptObject owner = group == null ? state.controller : field(state.controller, group);
        return owner != null && own(owner, name) && "function".equals(typeOf(field(owner, name), "exec"));
    }
    private static native double number(JavaScriptObject object, String name) /*-{ return object[name]; }-*/;
    private static native boolean has(JavaScriptObject object, String name) /*-{ return name in object; }-*/;
    private static native boolean sameField(JavaScriptObject a, String aName, JavaScriptObject b, String bName) /*-{ return a[aName] === b[bName]; }-*/;
    private static native boolean isFalse(JavaScriptObject object, String name) /*-{ return object[name] === false; }-*/;

    // a group in PANEL view - or TOOLBAR - is sent no rows - only its current object, which nothing chooses among rows
    // -, so no view has a node of its rows, wherever its grid is: the platform's controller of such a group has it
    // (GPlatformPanelGroupController) - the whole key the form asks for, no row, nothing a delta brings to draw -,
    // nothing shows its orders or its user filters, as the platform shows neither for it, and a panel property of it
    // is on a plain node, with no rows and no change(row)
    public void testAGroupInPanelViewHasNoRows() {
        Fixture filtered = new Fixture(fixture -> { // ... nor user filters, wherever its FILTERS box is
            fixture.group.viewType = GClassViewType.PANEL;
            fixture.filtersApart();
        });
        assertSame(GUserFiltersController.NONE, filtered.userFilters());
        assertNull(field(filtered.snapshots[2], "items")); // c, where its FILTERS box is, has no node of it
        for (GClassViewType viewType : Arrays.asList(GClassViewType.PANEL, GClassViewType.TOOLBAR)) {
            Fixture f = new Fixture(fixture -> fixture.group.viewType = viewType);
            GGroupController controller = f.controller(f.group);
            assertTrue(controller instanceof GPlatformPanelGroupController);
            controller.updateKeys(f.group, rows(f.one, f.two), new GFormChanges(), 1);
            controller.updateCurrentKey(f.two);
            assertSame(GGroupObjectValue.EMPTY, controller.getSelectedKey());
            assertEquals(-1, controller.getRow(f.two));
            assertSame(GUserOrdersController.NONE, f.userOrdersController());
            assertSame(GUserFiltersController.NONE, f.userFilters()); // it has no user filters
            assertNull(field(f.data(), "items")); // a, where its grid is, carries none of its panel properties: no node
            JavaScriptObject items = field(f.snapshots[1], "items"); // b carries one of them
            assertNotNull(field(items, "panel"));
            assertFalse(own(items, "list"));
            assertFalse(own(items, "keys"));
            assertFalse(own(items, "orders"));
            assertNull(field(field(f.sb.controller, "items"), "change"));
            assertNotNull(field(field(f.sb.controller, "items"), "panel"));
        }
    }
    // ... but it gives its current object, which it shows alone: on its node, wherever a view has one, written as a
    // list's row is - its key, its handle, its objects' values -, null while there is none - before the server sends
    // one, and when it sends the group on none, a key of nulls -; its controller keeps it, for the form's state too,
    // apart from the key its values are by, and tells each node of the group, its views - here in a and in b
    public void testAGroupInPanelViewGivesItsCurrentObject() {
        Fixture f = new Fixture(fixture -> {
            fixture.group.viewType = GClassViewType.PANEL;
            fixture.property(25, "note", fixture.group, false, fixture.a);
        });
        // b carries its panel property, so a node of it: the object the form is opened with
        assertSame(f.one, GGroupObjectValue.resolveObject(field(field(f.snapshots[1], "items"), "current")));
        GFormChanges delta = new GFormChanges();
        delta.objects.put(f.group, f.two);
        f.apply(delta);
        JavaScriptObject current = field(field(f.snapshots[1], "items"), "current");
        assertEquals(2.0, number(current, "key"), 0.0);
        assertSame(f.two, GGroupObjectValue.resolveObject(current));
        assertEquals("{\"item\":2}", GwtClientUtils.jsonStringify(field(current, "objectValues")));
        assertSame(f.two, GGroupObjectValue.resolveObject(field(field(f.data(), "items"), "current"))); // a's node too
        assertSame(f.two, f.controller(f.group).getCurrentObject());
        assertSame(GGroupObjectValue.EMPTY, f.controller(f.group).getSelectedKey());
        GFormChanges none = new GFormChanges();
        none.objects.put(f.group, new GGroupObjectValue(10, null));
        f.apply(none);
        assertTrue(own(field(f.snapshots[1], "items"), "current"));
        assertNull(field(field(f.snapshots[1], "items"), "current"));
        assertNull(f.controller(f.group).getCurrentObject());
    }
    // A ROW GIVES THE VALUES OF ITS OBJECTS, by their names, beside its key - what a server call takes for their
    // parameters, which a key of several objects is not -, as it gives its other values
    public void testARowGivesItsObjectsValues() {
        Fixture f = new Fixture();
        assertEquals("{\"item\":1}", GwtClientUtils.jsonStringify(field(f.row("1"), "objectValues")));
        assertEquals("{\"item\":2}", GwtClientUtils.jsonStringify(field(f.row("2"), "objectValues")));
        Fixture strings = new Fixture(Fixture::keyByStrings); // of a built-in class, its value - the key escaping it
        GFormChanges rows = new GFormChanges(); rows.gridObjects.put(strings.group, rows(new GGroupObjectValue(10, "a|b"))); strings.apply(rows);
        assertEquals("{\"item\":\"a|b\"}", GwtClientUtils.jsonStringify(field(strings.row("a%7Cb"), "objectValues")));
    }

    public void testCellUpdateIsIsolatedAndKeepsOldSnapshots() {
        Fixture f = new Fixture();
        JavaScriptObject oldData = f.data(), oldRow = f.row("1"), otherRow = f.row("2");
        JavaScriptObject oldQuantity = field(oldRow, "quantity"), keys = field(f.node(), "keys");
        JavaScriptObject single = field(oldData, "single"), b = f.snapshots[1];
        int placements = f.placements;
        GFormChanges delta = new GFormChanges();
        put(delta, f.price, f.one, 11); put(delta, f.price, f.two, 20);
        f.setValue(f.price, f.one, 11);
        assertSame(oldData, f.data()); // local edits can be batched before publication
        f.projection.flush();
        assertNotSame(oldData, f.data());
        assertNotSame(oldRow, f.row("1"));
        assertEquals(10.0, value(oldRow, "price"), 0.0);
        assertEquals(11.0, value(f.row("1"), "price"), 0.0);
        assertSame(oldQuantity, field(f.row("1"), "quantity"));
        assertSame(otherRow, f.row("2"));
        assertSame(keys, field(f.node(), "keys"));
        assertSame(single, field(f.data(), "single"));
        assertSame(b, f.snapshots[1]);
        assertEquals(1, f.publications[1]); assertEquals(1, f.publications[2]);
        assertEquals(placements, f.placements); // no placement walk in an ordinary delta
        assertEquals(f.one, f.choose(f.row("1")));
        assertEquals(f.one, f.choose(keyOf("1"))); // a key names a row where the rows are drawn
        f.apply(delta); // server confirmation of the same values is a no-op
        assertEquals(2, f.publications[0]);
    }
    private static native JavaScriptObject keyOf(String key) /*-{ return key; }-*/;

    public void testSeveralWritesPublishOnceAndSelectionStaysWithTheRows() {
        Fixture f = new Fixture();
        JavaScriptObject oldRow = f.row("1");
        GFormChanges delta = new GFormChanges();
        put(delta, f.price, f.one, 12); put(delta, f.price, f.two, 20);
        put(delta, f.quantity, f.one, 3); put(delta, f.quantity, f.two, 2);
        f.apply(delta);
        assertEquals(2, f.publications[0]);
        assertEquals(12.0, value(f.row("1"), "price"), 0.0);
        assertEquals(3.0, value(f.row("1"), "quantity"), 0.0);
        assertEquals(1.0, value(oldRow, "quantity"), 0.0);
        JavaScriptObject panel = field(field(f.snapshots[1], "items"), "panel");
        f.controller(f.group).changeCurrentKey(null); // no current row: the rows say so...
        f.projection.flush();
        assertFalse(flag(f.row("1"), "current"));
        assertSame(panel, field(field(f.snapshots[1], "items"), "panel")); // ... and a panel property stays, value and
        assertTrue(hasMember(f.sb, "items", "panel"));                     // member: the server reads it for the
        assertEquals(1, f.publications[1]);                                // current object itself
        assertEquals(1, f.publications[2]);
        f.controller(f.group).changeCurrentKey(f.two);
        f.projection.flush();
        assertTrue(flag(f.row("2"), "current"));
        assertEquals(30.0, value(field(f.snapshots[1], "items"), "panel"), 0.0);
        assertEquals(1, f.publications[1]);
    }

    // the shape is design data: an entry is there from the start, and a drop - a SHOWIF, a container's SHOWIF above it
    // - hides it instead of taking it away. Hidden, it has no value, and its cells have none either
    public void testADroppedEntryIsHiddenNotGone() {
        Fixture f = new Fixture();
        JavaScriptObject oldRow = f.row("1");
        assertFalse(own(field(f.node(), "price"), "hidden")); // an attribute like any other: there while it has a value
        f.apply(drop(f.price));
        JavaScriptObject column = field(f.node(), "price");
        assertNotNull(column);
        assertTrue(flag(column, "hidden"));
        assertEquals("Price", text(column, "caption"));
        assertNotNull(field(f.row("1"), "price"));
        assertFalse(hasValue(field(f.row("1"), "price")));
        assertEquals(10.0, value(oldRow, "price"), 0.0);
        assertEquals("price,quantity", join(field(f.node(), "properties"))); // the index is the design's, shown or not
        assertTrue(hasMember(f.sa, "items", "price")); // ... and so is the member
        assertFalse(f.controller(f.price).isPropertyShown(f.price));
        assertTrue(refuses(member(f.sa, "items", "price"), 1)); // which refuses a call while it is hidden
        GFormChanges restore = new GFormChanges(); put(restore, f.price, f.one, 12); put(restore, f.price, f.two, 22);
        f.apply(restore);
        assertFalse(own(field(f.node(), "price"), "hidden"));
        assertEquals(12.0, value(f.row("1"), "price"), 0.0);
        assertEquals(22.0, value(f.row("2"), "price"), 0.0);
        assertTrue(f.controller(f.price).isPropertyShown(f.price));
        assertFalse(refuses(member(f.sa, "items", "price"), 13));
    }

    // a property the form hides when it opens is never sent, and never dropped: it is hidden until its first delivery
    public void testAnEntryIsHiddenUntilItsFirstDelivery() {
        Fixture f = Fixture.withNote();
        JavaScriptObject note = field(f.node(), "note");
        assertTrue(flag(note, "hidden"));
        assertFalse(hasValue(note));
        assertFalse(f.controller(f.note).isPropertyShown(f.note));
        assertTrue(hasMember(f.sa, "items", "note"));
        GFormChanges delta = new GFormChanges(); put(delta, f.note, GGroupObjectValue.EMPTY, 7); f.apply(delta);
        assertFalse(flag(field(f.node(), "note"), "hidden"));
        assertEquals(7.0, value(f.node(), "note"), 0.0);
        assertTrue(f.controller(f.note).isPropertyShown(f.note));
    }

    public void testReorderPreservesRowsAndOptimisticAddRemove() {
        Fixture f = new Fixture(Fixture::keyByStrings);
        JavaScriptObject one = f.row("1"), two = f.row("2");
        JavaScriptObject keys = field(f.node(), "keys");
        GFormChanges order = new GFormChanges(); order.gridObjects.put(f.group, rows(f.two, f.one)); f.apply(order);
        assertSame(one, f.row("1")); assertSame(two, f.row("2"));
        assertNotSame(keys, field(f.node(), "keys"));
        GGroupObjectValue third = new GGroupObjectValue(10, "__proto__");
        f.controller(f.group).modifyGroupObject(third, true, 1); f.projection.flush();
        assertNotNull(f.row("__proto__")); assertTrue(bare(field(f.node(), "byKey")));
        assertEquals(3, length(field(f.node(), "list")));
        assertEquals(third, f.choose(f.row("__proto__")));
        f.setValue(f.price, f.one, 11); f.projection.flush(); // a cell edit copies byKey
        assertTrue(bare(field(f.node(), "byKey"))); assertNotNull(f.row("__proto__")); assertEquals(11.0, value(f.row("1"), "price"), 0.0);
        f.controller(f.group).modifyGroupObject(third, false, -1); f.projection.flush();
        assertNull(f.row("__proto__")); assertEquals(2, length(field(f.node(), "list")));
    }

    public void testColumnUpdateDoesNotCopyRows() {
        Fixture f = new Fixture();
        JavaScriptObject list = field(f.node(), "list"), row = f.row("1");
        GFormChanges delta = new GFormChanges();
        put(delta, f.price.captionReader, GGroupObjectValue.EMPTY, "New price");
        f.apply(delta);
        assertEquals("New price", text(field(f.node(), "price"), "caption"));
        assertSame(list, field(f.node(), "list")); assertSame(row, f.row("1"));
        assertEquals(1, f.publications[1]);
    }

    public void testRowsAndValuesInOneDeltaUseTheFinalState() {
        Fixture f = new Fixture();
        GGroupObjectValue third = new GGroupObjectValue(10, 3);
        JavaScriptObject oldOne = f.row("1");
        // the server re-reads a grid whose keys changed: every row comes with values
        GFormChanges delta = new GFormChanges();
        delta.gridObjects.put(f.group, rows(f.one, third));
        delta.objects.put(f.group, third);
        put(delta, f.price, third, 50); put(delta, f.price, f.one, 15);
        put(delta, f.quantity, third, 5); put(delta, f.quantity, f.one, 1);
        f.apply(delta);
        assertNull(f.row("2"));
        assertEquals(50.0, value(f.row("3"), "price"), 0.0);
        assertEquals(5.0, value(f.row("3"), "quantity"), 0.0);
        assertEquals(15.0, value(f.row("1"), "price"), 0.0);
        assertEquals(10.0, value(oldOne, "price"), 0.0);
        assertTrue(flag(f.row("3"), "current"));
        assertFalse(flag(f.row("1"), "current"));
        assertEquals(2, f.publications[0]);
        assertEquals(1, f.publications[2]);
    }

    public void testDescriptorsAndRowAttributesHaveSeparateRecipients() {
        Fixture f = new Fixture();
        JavaScriptObject a = f.data(), nativeEntry = field(f.snapshots[1], "native");
        assertNull(field(field(f.snapshots[1], "items"), "list"));
        assertFalse(flag(nativeEntry, "hidden")); // delivered: the platform draws it, React places it
        GFormChanges caption = new GFormChanges();
        put(caption, f.nativeProperty.captionReader, GGroupObjectValue.EMPTY, "Updated");
        f.apply(caption);
        assertSame(a, f.data());
        assertEquals("Native", text(nativeEntry, "caption"));
        assertEquals("Updated", text(field(f.snapshots[1], "native"), "caption"));
        JavaScriptObject row = f.row("1"), price = field(row, "price");
        GFormChanges selected = new GFormChanges();
        put(selected, f.group.rowSelectReader, f.one, true);
        f.apply(selected);
        assertSame(price, field(f.row("1"), "price"));
        assertNull(field(row, "selected"));
        assertTrue(flag(f.row("1"), "selected"));
        // A row's current boolean and its range selection flag change independently.
        f.controller(f.group).updateCurrentKey(f.two);
        f.projection.flush();
        assertTrue(booleanField(f.row("1"), "current", false));
        assertTrue(flag(f.row("1"), "selected"));
        assertTrue(booleanField(f.row("2"), "current", true));
        assertFalse(own(f.row("2"), "selected"));
        assertFalse(own(f.row("1"), "isCurrent"));
        assertFalse(own(f.row("2"), "isCurrent"));
        GFormChanges unselected = new GFormChanges();
        put(unselected, f.group.rowSelectReader, f.one, null);
        f.apply(unselected);
        assertFalse(own(f.row("1"), "selected"));
        assertTrue(booleanField(f.row("1"), "current", false));
        assertTrue(booleanField(f.row("2"), "current", true));
        JavaScriptObject node = f.node();
        GFormChanges boxCaption = new GFormChanges();
        put(boxCaption, f.box.captionReader, GGroupObjectValue.EMPTY, "Updated");
        f.apply(boxCaption);
        assertSame(node, f.node());
        assertEquals("Updated", text(field(f.data(), "c4"), "caption"));
        f.apply(drop(f.nativeProperty));
        assertTrue(flag(field(f.snapshots[1], "native"), "hidden"));
        assertEquals("Updated", text(field(f.snapshots[1], "native"), "caption"));
        GFormChanges restore = new GFormChanges(); put(restore, f.nativeProperty, GGroupObjectValue.EMPTY, null); f.apply(restore);
        assertFalse(flag(field(f.snapshots[1], "native"), "hidden"));
    }

    public void testCollidingKeysKeepTheirOwnListPositions() {
        Fixture f = new Fixture(Fixture::keyByStrings);
        GGroupObjectValue aa = new GGroupObjectValue(10, "Aa");
        GGroupObjectValue bb = new GGroupObjectValue(10, "BB");
        GGroupObjectValue c = new GGroupObjectValue(10, "C");
        assertEquals(aa.hashCode(), bb.hashCode());
        GFormChanges rows = new GFormChanges(); rows.gridObjects.put(f.group, rows(aa, bb, c)); f.apply(rows);
        JavaScriptObject oldList = field(f.node(), "list"), oldBB = f.row("BB");
        GFormChanges delta = new GFormChanges(); put(delta, f.price, c, 8); f.apply(delta);
        JavaScriptObject list = field(f.node(), "list");
        assertSame(f.row("Aa"), at(list, 0));
        assertSame(oldBB, at(list, 1));
        assertSame(f.row("C"), at(list, 2));
        assertSame(oldBB, at(oldList, 1));
        assertEquals(8.0, value(at(list, 2), "price"), 0.0);
    }

    // the form level is the EMPTY group, and its node is the container's top level: it carries the empty group's
    // entries - a platform-drawn property's among them, by its integration name, with no member - and lists no
    // `properties`, a name a property of the empty group may take there, and carries the components' descriptors too
    public void testTheTopLevelIsTheEmptyGroupsNode() {
        Fixture f = new Fixture();
        assertNotNull(field(f.data(), "single"));
        assertFalse(own(f.data(), "properties"));
        assertTrue(hasMember(f.sa, null, "single"));
        assertFalse(hasMember(f.sb, null, "single"));
        assertNotNull(field(f.snapshots[1], "native")); // a platform-drawn one is carried by name too...
        assertFalse(hasMember(f.sb, null, "native")); // ... with no member: its value is the platform's
        f.apply(drop(f.single));
        assertTrue(flag(field(f.data(), "single"), "hidden"));
        assertTrue(hasMember(f.sa, null, "single"));
        assertFalse(f.controller(f.single).isPropertyShown(f.single));
    }

    // a platform-drawn panel property's entry - what labels it - is keyed by its integration name on its group's node, where a panel
    // property React draws would be, and carried by name with them, with no member: the platform draws its value. The
    // view names it by that name everywhere - a <Platform> places it by its path, o.note - and the container finds its entry
    // by the property - what hides the host (usePlatform)
    public void testAPlatformDrawnPanelPropertyIsKeyedByItsName() {
        final GPropertyDraw[] placed = new GPropertyDraw[2];
        Fixture f = new Fixture(fixture -> {
            placed[0] = fixture.platformPanel(40, "note", fixture.group, fixture.b);
            placed[1] = fixture.platformPanel(41, "memo", null, fixture.b);
        });
        f.projection.flush();
        JavaScriptObject data = f.snapshots[1], node = field(data, "items");
        JavaScriptObject note = field(node, "note"), memo = field(data, "memo");
        assertEquals("NOTE", text(note, "caption"));
        assertFalse(hasValue(note)); // its value is the platform's
        assertEquals("MEMO", text(memo, "caption")); // the empty group's, on the top level
        assertFalse(own(data, "PROPERTY(note)"));
        assertFalse(own(data, "PROPERTY(memo)"));
        assertEquals("panel,note", join(field(node, "properties")));
        assertFalse(hasMember(f.sb, "items", "note"));
        assertFalse(hasMember(f.sb, null, "memo"));
        assertSame(note, f.sb.entryOf(data, placed[0]));
        assertSame(memo, f.sb.entryOf(data, placed[1]));
        assertEquals("items.note", GReactFormData.getName(placed[0])); // the path of its entry, not PROPERTY(note)
        assertEquals("memo", GReactFormData.getName(placed[1]));
    }

    // a per-row <Platform> names a platform-drawn list property as a panel one is named - its group, then its
    // integration name, the path of its column entry -, found among the groups whose rows this container draws: no
    // other container finds it, and a name with no group, or a property whose cells React draws, names no renderer
    public void testAPerRowPlatformDrawnIsNamedWithItsGroup() {
        final GPropertyDraw[] placed = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            placed[0] = fixture.property(44, "memo", fixture.group, true, fixture.a);
            placed[0].platformDrawn = true;
        });
        assertSame(placed[0], f.sa.getRowPlatformProperty("items.memo"));
        assertNull(f.sa.getRowPlatformProperty("memo"));       // no group
        assertNull(f.sa.getRowPlatformProperty("items.price")); // React draws its cells: no renderer
        assertNull(f.sb.getRowPlatformProperty("items.memo"));  // b does not draw the rows
    }

    // ... so two groups whose rows this container draws may share both the name and a row's key: the name says which
    // group, and a row is checked against it by its own objects - another group's row with the same key is none of it
    public void testAPerRowPlatformDrawnIsNamedByItsGroupNotByItsRow() {
        final GPropertyDraw[] memos = new GPropertyDraw[2];
        final GGroupObject[] others = new GGroupObject[1];
        Fixture f = new Fixture(fixture -> {
            GGroupObject other = others[0] = new GGroupObject();
            other.ID = 50; other.nativeSID = "g50"; other.sID = "others"; other.viewType = GClassViewType.LIST;
            other.grid = new GGrid(); other.grid.ID = 51; other.grid.nativeSID = "c51"; other.grid.sID = "otherGrid"; other.grid.container = fixture.a;
            other.grid.groupObject = other;
            other.grid.orders = orders(other.grid);
            fixture.a.children.add(other.grid);
            other.objects.add(new GObject(other, "other", 50, "other", GIntegerType.instance));
            other.rowSelectReader = new GRowSelectReader(50);
            fixture.form.groupObjects.add(other);
            memos[0] = fixture.property(45, "memo", fixture.group, true, fixture.a);
            memos[1] = fixture.property(46, "memo", other, true, fixture.a);
            for (GPropertyDraw memo : memos)
                memo.platformDrawn = true;
        });
        GFormChanges changes = new GFormChanges();
        changes.gridObjects.put(others[0], rows(new GGroupObjectValue(50, 1)));
        f.apply(changes);
        assertSame(memos[0], f.sa.getRowPlatformProperty("items.memo"));
        assertSame(memos[1], f.sa.getRowPlatformProperty("others.memo"));
        GGroupObjectValue itemsRow = GGroupObjectValue.resolveObject(f.row("1"));
        JavaScriptObject othersRows = field(field(f.data(), "others"), "byKey");
        GGroupObjectValue othersRow = GGroupObjectValue.resolveObject(field(othersRows, "1")); // the same key string
        assertNotNull(f.group.getRowKey(itemsRow));
        assertNull(f.group.getRowKey(othersRow)); // what getPlacement checks a row by
        assertNull(GGroupObjectValue.resolveObject(keyOf("1"))); // a key string is no row
    }

    // ... and where nothing else of its group is drawn, it brings the group's node: its entry is carried there, a
    // platform-drawn panel ACTION's too, which says only whether the form shows it, its caption being its button's face
    // - and the group's member is there, with nothing on it. What labels it, and whether the form shows it, are read
    // through the container's answer for the property, from the snapshot handed in
    public void testAPlatformDrawnPanelPropertyBringsItsGroupsNode() {
        final GPropertyDraw[] placed = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> placed[0] = fixture.platformPanel(42, "note", fixture.group, fixture.c));
        GPropertyDraw note = placed[0];
        f.projection.flush();
        assertEquals("note", join(field(field(f.snapshots[2], "items"), "properties")));
        assertTrue(own(f.sc.controller, "items"));
        assertFalse(hasMember(f.sc, "items", "note"));
        NativeHashMap<GGroupObjectValue, PValue> caption = new NativeHashMap<>();
        caption.put(GGroupObjectValue.EMPTY, PValue.getPValue("Remark"));
        assertFalse(reachesPlatform(f.platform, f.controllers, note.captionReader, caption)); // React's
        f.projection.flush();
        assertEquals("Remark", text(f.sc.entryOf(f.snapshots[2], note), "caption"));
        GFormChanges show = new GFormChanges();
        put(show, note, f.one, 5);
        f.apply(show);
        assertFalse(flag(f.sc.entryOf(f.snapshots[2], note), "hidden"));
        f.apply(drop(note));
        assertTrue(flag(f.sc.entryOf(f.snapshots[2], note), "hidden"));

        // ... and so does a platform-drawn action, whose caption is its button's face: its entry only says whether it
        // is shown
        final GPropertyDraw[] action = new GPropertyDraw[1];
        Fixture g = new Fixture(fixture -> (action[0] = fixture.platformPanel(43, "go", fixture.group, fixture.c)).valueType = GActionType.instance);
        g.projection.flush();
        assertEquals("go", join(field(field(g.snapshots[2], "items"), "properties")));
        assertTrue(own(g.sc.controller, "items")); // the group's member, as data has its node ...
        assertFalse(hasMember(g.sc, "items", "go")); // ... with nothing on it: the platform's button runs the action
        assertTrue(reachesPlatform(g.platform, g.controllers, action[0].captionReader, caption)); // the platform's
        g.projection.flush();
        assertFalse(own(g.sc.entryOf(g.snapshots[2], action[0]), "caption"));
        assertTrue(flag(g.sc.entryOf(g.snapshots[2], action[0]), "hidden"));
    }

    // the controller is the state's, and its members mirror the entries, made once with them: a group's member wherever
    // a part of it is drawn, its change(row) only where its rows are, a member per value the node carries - none for a
    // platform-drawn property - and a member stays, as its entry does, while the form hides the property
    public void testMembersMirrorTheEntries() {
        Fixture f = new Fixture();
        assertTrue(own(field(f.sa.controller, "items"), "change"));  // the rows are drawn here...
        assertFalse(own(field(f.sb.controller, "items"), "change")); // ... and not here, where only a panel property is
        assertTrue(hasMember(f.sa, "items", "price"));
        assertTrue(hasMember(f.sb, "items", "panel"));
        assertFalse(hasMember(f.sa, "items", "panel"));
        assertTrue(hasMember(f.sa, null, "single")); // the empty group's, on the controller itself
        assertFalse(hasMember(f.sb, null, "native"));
        JavaScriptObject price = field(field(f.sa.controller, "items"), "price");
        f.apply(drop(f.price));
        assertSame(price, field(field(f.sa.controller, "items"), "price"));
    }

    // the form's controllers of what React draws are what React has of it: a group's rows, its current object, the
    // client's own add or remove go to the part the rows are drawn as; a property's optimistic value, and whether the
    // form shows it, to what React has of the property - whatever group it is of, one whose rows React draws or one
    // whose rows GWT draws - and one React carries by no name has the one that keeps nothing: nothing is sent for it.
    // Which controller the form takes is GFormController.initializeControllers', not built here
    public void testTheRoutesAreWhatReactHasOfIt() {
        Fixture f = Fixture.withOuter();
        GGroupController grid = f.controller(f.group);
        grid.updateKeys(f.group, rows(f.two, f.one), new GFormChanges(), 0);
        grid.updateCurrentKey(f.two);
        f.projection.flush();
        assertEquals("2,1", join(field(f.node(), "keys")));
        assertTrue(flag(f.row("2"), "current"));
        assertSame(f.two, grid.getSelectedKey());
        assertEquals(0, grid.getRow(f.two));
        GFormChanges delta = new GFormChanges(); put(delta, f.outerPanel, GGroupObjectValue.EMPTY, 5); f.apply(delta);
        int published = f.publications[1];
        Pair<GGroupObjectValue, PValue> panel = f.controller(f.panel).setLoadingValueAt(f.panel, GGroupObjectValue.EMPTY, PValue.getPValue(31));
        f.controller(f.outerPanel).setLoadingValueAt(f.outerPanel, GGroupObjectValue.EMPTY, PValue.getPValue(7));
        // a controller writes the draft; the form publishes when the operation is done
        assertEquals(published, f.publications[1]);
        f.projection.flush();
        assertEquals(published + 1, f.publications[1]);
        assertEquals(31.0, value(field(f.snapshots[1], "items"), "panel"), 0.0);
        assertEquals(7.0, value(field(f.snapshots[1], "outer"), "outerPanel"), 0.0);
        assertEquals(GGroupObjectValue.EMPTY, panel.first); // a panel property's one cell
        // a list property's cell is a ROW, asked of its group: the edited row's key, or the current row where there is
        // none
        assertEquals(f.one, f.controller(f.price).setLoadingValueAt(f.price, f.one, PValue.getPValue(11)).first);
        assertEquals(f.two, f.controller(f.price).setLoadingValueAt(f.price, GGroupObjectValue.EMPTY, PValue.getPValue(21)).first);
        assertTrue(f.controller(f.price).isPropertyShown(f.price));
        assertSame(GPropertyController.NONE, f.controller(f.unnamed));
        // a platform-drawn property's value is the platform's, and so is where
        f.controller(f.nativeProperty).focusProperty(f.nativeProperty);
        // it is edited: its controller is the platform's own
        assertTrue(f.platform.focused.contains(f.nativeProperty));
        assertSame(f.platform, f.controller(f.plain)); // ... and one React has nothing of is the platform's alone
        // as a component, a property is the platform's whatever draws it - a platform-drawn one, React labelling it,
        // and one React draws the content of, too (createComponentController)
        assertSame(f.platformComponents, f.controllers.components.get(f.plain));
        assertSame(f.platformComponents, f.controllers.components.get(f.nativeProperty));
        assertSame(f.platformComponents, f.controllers.components.get(f.price));
        assertSame(f.platformComponents, f.controllers.components.get(f.panel));
    }

    // what is sent for a property React draws AS A COMPONENT - its class, where the design gives it a dynamic one; a
    // design showIf on a property is the property's own SHOWIF, never the component's - is the platform's, which has
    // no view of it to apply it to (GFormLayout skips a component it built none for): React's entry is not touched
    public void testAPropertyReactDrawsIsThePlatformsAsAComponent() {
        Fixture f = new Fixture();
        JavaScriptObject before = f.data();
        NativeHashMap<GGroupObjectValue, PValue> highlighted = new NativeHashMap<>();
        highlighted.put(GGroupObjectValue.EMPTY, PValue.getPValue("highlighted"));
        assertTrue(reachesPlatform(f.platform, f.controllers, f.price.elementClassReader, highlighted));
        assertTrue(reachesPlatform(f.platform, f.controllers, f.panel.elementClassReader, highlighted));
        f.projection.flush();
        assertSame(before, f.data());
    }

    // a member holds the state it stands for and reads what a call through it names from that state - the row, the
    // value - handing the form the edit (Verbs)
    public void testAMemberHandsTheFormWhatItNames() {
        Fixture f = new Fixture();
        JavaScriptObject price = member(f.sa, "items", "price");
        changeAt(price, 5, keyOf("2"));
        assertEquals(f.two, f.changed); // a key names a row where the rows are drawn
        changeAt(price, 5, null);
        assertEquals(GGroupObjectValue.EMPTY, f.changed); // no row: the current object
        assertTrue(refusesAt(member(f.sb, "items", "panel"), 1, keyOf("1"))); // a panel entry names no row
    }

    // a platform-drawn ACTION is a part of its group as a platform-drawn property is - its group's node, its entry -,
    // but what labels it is its button's face, the platform's: its entry says only whether the form shows it - a
    // <Platform> hides its host by that -, a column's what the action is too. Like a platform-drawn property, it has no
    // member: the platform's button runs it
    public void testAPlatformDrawnActionHasAnEntryAndNoMember() {
        final GPropertyDraw[] placed = new GPropertyDraw[2];
        Fixture f = new Fixture(fixture -> {
            (placed[0] = fixture.platformPanel(46, "go", fixture.group, fixture.c)).valueType = GActionType.instance;
            GPropertyDraw approve = placed[1] = fixture.property(47, "approve", fixture.group, true, fixture.a);
            approve.platformDrawn = true;
            approve.valueType = GActionType.instance;
            approve.captionReader = new GCaptionReader(47, 10);
        });
        GPropertyDraw go = placed[0], approve = placed[1];
        assertEquals("go", join(field(field(f.snapshots[2], "items"), "properties"))); // c has the group's node for it
        NativeHashMap<GGroupObjectValue, PValue> caption = new NativeHashMap<>();
        caption.put(GGroupObjectValue.EMPTY, PValue.getPValue("Go"));
        assertTrue(reachesPlatform(f.platform, f.controllers, go.captionReader, caption)); // the face of its button
        // ... of each of its buttons
        assertTrue(reachesPlatform(f.platform, f.controllers, approve.captionReader, caption));
        f.projection.flush();
        JavaScriptObject goEntry = f.sc.entryOf(f.snapshots[2], go), approveEntry = field(f.node(), "approve");
        assertFalse(own(goEntry, "caption"));
        assertTrue(flag(goEntry, "hidden")); // the platform does not show it yet
        assertFalse(own(approveEntry, "caption"));
        assertTrue(flag(approveEntry, "action")); // what the action is - an action, with no kind of a value
        assertFalse(own(approveEntry, "type"));
        assertTrue(flag(approveEntry, "hidden"));
        assertTrue(own(f.sc.controller, "items")); // c has the group's member, as it has data.items ...
        assertFalse(hasMember(f.sc, "items", "go")); // ... and nothing on it: the platform's button runs the action
        assertFalse(hasMember(f.sa, "items", "approve")); // ... nor is there one in a, where the rows are
        GFormChanges shown = new GFormChanges();
        put(shown, go, GGroupObjectValue.EMPTY, true);
        put(shown, approve, f.one, true);
        put(shown, approve, f.two, true);
        f.apply(shown);
        assertFalse(flag(f.sc.entryOf(f.snapshots[2], go), "hidden"));
        assertFalse(flag(field(f.node(), "approve"), "hidden"));
        f.apply(drop(go));
        assertTrue(flag(f.sc.entryOf(f.snapshots[2], go), "hidden"));
    }

    // a property's change and exec return the Promise of the request the form makes of them, and a batch the Promise of
    // its one request - so does a change of a selection that picks several options, made in a batch
    // (GFormController.executePropertyEventAction, batch)
    public void testAChangeAndABatchReturnTheFormsPromiseOfTheirRequest() {
        Fixture f = new Fixture(r -> {
            r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", "));
            r.price.asyncExecMap = new HashMap<>(); // its change asks for nothing in advance: exec() runs it
        });
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, TAG_OPTIONS));
        JavaScriptObject price = member(f.sa, "items", "price");
        f.edits.clear();
        assertSame(f.changePromise, changeAt(price, 5, null));
        assertSame(f.changePromise, (JavaScriptObject) call(price, "exec"));
        assertSame(f.batchPromise, batch(f.sa.controller, () -> changeAt(price, 6, null)));
        assertSame(f.batchPromise, callChange(member(f.sa, "items", "tags"), parse("[\"blue\", \"green\"]")));
        assertEquals(Arrays.asList("cell price@", "cell price@", "batch", "cell price@", "sent", "batch", "cell tags@", "cell tags@",
                "cell tags@", "sent"), f.edits);
    }

    // a call made in a batch reaches the form at once, as outside one - read, checked and handed over in the order it
    // was made, an edit of its own -, the form showing it at once and sending it when the batch ends
    // (GFormController.batch)
    public void testABatchHandsTheFormItsCallsAtOnce() {
        Fixture f = new Fixture();
        JavaScriptObject items = field(f.sa.controller, "items");
        JavaScriptObject price = member(f.sa, "items", "price"), quantity = member(f.sa, "items", "quantity");
        f.edits.clear();
        batch(f.sa.controller, () -> {
            changeAt(price, 5, keyOf("2"));
            assertEquals(Arrays.asList("batch", "cell price@2"), f.edits); // at once
            changeAt(quantity, 6, null);
            callChange(items, keyOf("2"));
        });
        assertEquals(Arrays.asList("batch", "cell price@2", "cell quantity@", "current 2 MOVE", "sent"), f.edits);
    }

    // a call is made when it is made, so a batch that throws - a call refused, or the view's own throw - ends with what
    // was made before the throw handed to the form, which sends it as the batch ends (GFormController.batch), as calls
    // made one after the other would have gone; the throw reaches the view, and a call made after it goes at once again
    public void testABatchThatThrowsKeepsWhatItMade() {
        Fixture f = new Fixture();
        JavaScriptObject price = member(f.sa, "items", "price"), single = member(f.sa, null, "single");
        f.edits.clear();
        assertTrue(refusesBatch(f.sa.controller, () -> {
            changeAt(price, 5, keyOf("2"));
            changeAt(single, 1, keyOf("1")); // a property of no group names no row: refused
        }));
        assertTrue(refusesBatch(f.sa.controller, () -> {
            changeAt(price, 6, keyOf("1"));
            throw new IllegalStateException("the view's own");
        }));
        changeAt(price, 7, keyOf("2")); // no batch now: at once
        assertEquals(Arrays.asList("batch", "cell price@2", "sent", "batch", "cell price@1", "sent", "cell price@2"), f.edits);
    }

    // a batch begun inside another is a part of it: what it makes is sent when the outer one ends - and if it throws,
    // what it made is sent too, as what a batch makes before a throw is
    public void testABatchInsideABatchIsAPartOfIt() {
        Fixture f = new Fixture();
        JavaScriptObject price = member(f.sa, "items", "price");
        f.edits.clear();
        batch(f.sa.controller, () -> {
            changeAt(price, 1, keyOf("1"));
            batch(f.sa.controller, () -> changeAt(price, 2, keyOf("2")));
            assertTrue(refusesBatch(f.sa.controller, () -> { // the outer function catches what the inner one threw
                changeAt(price, 3, keyOf("1"));
                throw new IllegalStateException("the view's own");
            }));
            changeAt(price, 4, keyOf("2"));
        });
        assertEquals(Arrays.asList("batch", "cell price@1", "cell price@2", "cell price@1", "cell price@2", "sent"), f.edits);
    }

    // a batch is sent when its function returns, so a function returning a Promise - an async one, whose calls after
    // an await would come when the batch is over - is refused, what it made before sent; but not the batch's own
    // Promise, which a call made in it returns - a function written as that call -; and no function at all is refused
    // before a batch is begun
    public void testABatchRefusesWhatItCannotMakeAtOnce() {
        Fixture f = new Fixture();
        f.edits.clear();
        String refused = refusedThenable(f.sa.controller, member(f.sa, "items", "price"));
        assertTrue(refused, refused.contains("controller.batch(): ") && refused.contains("Promise"));
        assertEquals(Arrays.asList("batch", "cell price@", "sent"), f.edits);
        assertSame(f.batchPromise, batchOfOneCall(f.sa.controller, member(f.sa, "items", "price")));
        refused = refusedBatchOf(f.sa.controller, parse("{\"property\": \"price\"}"));
        assertTrue(refused, refused.contains("takes a function"));
        assertEquals(Arrays.asList("batch", "cell price@", "sent", "batch", "cell price@", "sent"), f.edits);
    }
    private static native String refusedThenable(JavaScriptObject controller, JavaScriptObject member) /*-{
        try {
            controller.batch(function () { member.change(1); return {then: function () {}}; });
            return null;
        } catch (e) { return e.message; }
    }-*/;
    private static native JavaScriptObject batchOfOneCall(JavaScriptObject controller, JavaScriptObject member) /*-{
        return controller.batch(function () { return member.change(2); });
    }-*/;
    private static native String refusedBatchOf(JavaScriptObject controller, JavaScriptObject run) /*-{
        try { controller.batch(run); return null; } catch (e) { return e.message; }
    }-*/;

    // a call in a batch reads the state as the calls before it left it - the form shows each at once -: two sortings
    // stated one at a time in one batch go on from each other, as two calls one after the other do, and so do two
    // conditions
    public void testChangesInABatchGoOnFromEachOther() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        JavaScriptObject items = field(f.sa.controller, "items");
        batch(f.sa.controller, () -> {
            assertSame(f.batchPromise, callChange(field(items, "orders"), parse("{\"property\": \"price\", \"desc\": true}")));
            assertSame(f.batchPromise, callChange(field(items, "orders"), parse("{\"property\": \"quantity\", \"desc\": false}")));
            assertSame(f.batchPromise, callChange(field(items, "filters"), parse("{\"property\": \"price\", \"compare\": \">\", \"value\": 1}")));
            assertSame(f.batchPromise, callChange(field(items, "filters"), parse("{\"property\": \"quantity\", \"value\": 2}")));
        });
        assertEquals(2, f.sortedCalls);
        assertEquals(columns(f.price, f.quantity), new ArrayList<>(f.sorted.keySet())); // the second on the first
        assertEquals(Arrays.asList("changeFilters items price>", "changeFilters items price> quantity="), f.filtersCalls);
    }

    // a react container nothing places draws no caption of its own: the platform draws it around the container, so its
    // own data has no entry for it - while a container it draws has one, and so does a platform-drawn child it places
    public void testAReactContainerHasNoDescriptorOfItsOwn() {
        Fixture f = new Fixture();
        assertFalse(own(f.data(), "c1"));
        assertTrue(own(f.data(), "c4"));
        assertEquals("Box", text(field(f.data(), "c4"), "caption"));
        assertFalse(flag(field(f.data(), "c4"), "hidden"));
    }

    // a container's SHOWIF, as the server sends it for one a react view is told about (true: hidden), is its
    // descriptor's `hidden` - the descriptor stays, as every entry does
    public void testAContainerDescriptorFollowsItsShowIf() {
        Fixture f = new Fixture();
        GFormChanges hide = new GFormChanges(); put(hide, f.box.showIfReader, GGroupObjectValue.EMPTY, true); f.apply(hide);
        assertTrue(flag(field(f.data(), "c4"), "hidden"));
        assertEquals("Box", text(field(f.data(), "c4"), "caption"));
        GFormChanges show = new GFormChanges(); put(show, f.box.showIfReader, GGroupObjectValue.EMPTY, null); f.apply(show);
        assertFalse(own(field(f.data(), "c4"), "hidden"));
    }

    // the component drawing the rows is a component like any other: its descriptor, keyed by its SID, says the form
    // hides it, and its rows stay as the server last sent them - as the platform's own grid keeps them. The columns go
    // the way any property does: the server drops what it does not show
    public void testAHiddenGridSaysSoAndKeepsItsRows() {
        Fixture f = new Fixture();
        JavaScriptObject grid = field(f.data(), "grid");
        assertNotNull(grid);
        assertFalse(own(grid, "hidden"));
        assertFalse(own(grid, "caption")); // a grid has no caption: its descriptor says only whether it is shown
        assertFalse(own(f.sa.controller, "grid")); // ... and it is data only, no member
        GFormChanges hide = new GFormChanges(); put(hide, f.group.grid.showIfReader, GGroupObjectValue.EMPTY, true); f.apply(hide);
        assertTrue(flag(field(f.data(), "grid"), "hidden"));
        assertEquals(2, length(field(f.node(), "list")));
        assertEquals(10.0, value(f.row("1"), "price"), 0.0);
        f.apply(drop(f.price, f.quantity));
        assertEquals(2, length(field(f.node(), "list")));
        assertFalse(hasValue(field(f.row("1"), "price")));
        GFormChanges show = new GFormChanges(); put(show, f.group.grid.showIfReader, GGroupObjectValue.EMPTY, null); f.apply(show);
        assertFalse(own(field(f.data(), "grid"), "hidden"));
    }

    // a grid's record has no container of its own: it is where its grid is, so a react container in the record of a
    // grid the platform draws is built, and projects what it holds - its properties, and the descriptors of its
    // components
    public void testAReactContainerInAGridRecordProjectsWhatItHolds() {
        Fixture f = Fixture.withOuter(); // `outer`: a group GWT draws, its grid in the main container
        GContainer record = container(60);
        record.react = false; record.custom = null;
        f.outer.grid.record = record; // the record is not a child of anything: the grid holds it
        record.recordContainer = f.outer.grid;
        GContainer details = container(61);
        details.container = record; record.children.add(details);
        GPropertyDraw note = f.property(62, "recordNote", f.outer, false, details);
        GContainer box = container(63);
        box.react = false; box.custom = null; box.caption = "In record";
        box.container = details; details.children.add(box);
        RecordingTableController platform = new RecordingTableController();
        GReactFormData projection = new GReactFormData(f.form, GComponent::getReactPlace, f.verbs, f.bindings);
        final JavaScriptObject[] published = new JavaScriptObject[1];
        projection.addView(f.a, data -> { });
        projection.addView(f.b, data -> { });
        projection.addView(f.c, data -> { });
        projection.addView(details, data -> published[0] = data); // GFormLayout builds the record's containers too
        Controllers controllers = new Controllers(projection, f.form, f.transport, platform, new RecordingComponentController(platform));
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue(5));
        assertFalse(reachesPlatform(platform, controllers, note, values));
        projection.flush();
        assertEquals(5.0, value(field(published[0], "outer"), "recordNote"), 0.0);
        assertEquals("In record", text(field(published[0], "c63"), "caption"));
        assertFalse(own(published[0], "c61")); // the react container itself: nothing places it
    }

    // a platform-drawn grid property is a column React draws over the editors the platform draws in its rows: an ordinary column
    // entry, listed in `properties`, with no cells and no member - its values are the platform's
    public void testAPlatformDrawnColumnIsAnOrdinaryColumn() {
        Fixture f = new Fixture();
        GPropertyDraw editor = f.property(27, "editor", f.group, true, f.a); // added before a new projection is made
        editor.platformDrawn = true;
        editor.caption = "Editor";
        editor.captionReader = new GCaptionReader(27, 10); // every property has one: the static caption is its fallback
        RecordingTableController platform = new RecordingTableController();
        GReactFormData projection = new GReactFormData(f.form, GComponent::getReactPlace, f.verbs, f.bindings);
        final JavaScriptObject[] published = new JavaScriptObject[1];
        GReactFormData.ViewState sa = projection.addView(f.a, data -> published[0] = data);
        projection.addView(f.b, data -> { });
        projection.addView(f.c, data -> { });
        Controllers controllers = new Controllers(projection, f.form, f.transport, platform, new RecordingComponentController(platform));
        controllers.groups.get(f.group).updateKeys(f.group, rows(f.one), null, 0);
        projection.flush();
        // hidden until the platform shows it:
        assertTrue(flag(field(field(published[0], "items"), "editor"), "hidden"));
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(f.one, PValue.getPValue(5));
        // its whole delivery, handed on to the platform's editors, which draw the value, theirs alone
        assertTrue(reachesPlatform(platform, controllers, editor, values));
        projection.flush();
        JavaScriptObject node = field(published[0], "items");
        JavaScriptObject column = field(node, "editor");
        assertEquals("Editor", text(column, "caption"));
        assertFalse(flag(column, "hidden"));
        assertFalse(own(field(field(node, "byKey"), "1"), "editor"));
        assertTrue(join(field(node, "properties")).contains("editor"));
        assertFalse(hasMember(sa, "items", "editor"));
    }
    // a property the platform draws in each row has one layout for all the columns the view places its editors in
    public void testAPlatformDrawnPropertyInColumnsSaysItsLayoutOnce() {
        Fixture f = new Fixture(r -> {
            r.addColumns();
            r.perKind.platformDrawn = true;
            r.perKind.setFlex(3); r.perKind.sticky = true; r.perKind.valueAlignmentHorz = GFlexAlignment.CENTER;
        });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject entry = field(f.node(), "perKind");
        assertEquals("7,8", columnKeys(entry));
        assertEquals("string", typeOf(entry, "width"));
        assertEquals(3.0, number(entry, "flex"));
        assertTrue(flag(entry, "sticky"));
        assertEquals("center", text(entry, "align"));
        JavaScriptObject columns = field(entry, "columns");
        for (int i = 0; i < length(columns); i++)
            for (String name : Arrays.asList("width", "flex", "sticky", "align"))
                assertFalse(own(at(columns, i), name));
        assertFalse(own(f.row("1"), "perKind"));
        assertFalse(hasMember(f.sa, "items", "perKind"));
    }

    // ... and its value in the current row is asked of the rows as any other column's - by the platform's filter
    // controller over them, the cell a new condition starts on: the platform's, which draws its cells, so an edit's
    // value is there before the server answers - none of it projected. With no row current the rows are on none
    public void testAPlatformDrawnColumnsValueIsAskedOfTheRows() {
        final GPropertyDraw[] editor = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            editor[0] = fixture.property(27, "editor", fixture.group, true, fixture.a);
            editor[0].platformDrawn = true;
            editor[0].captionReader = new GCaptionReader(27, 10);
        });
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(f.one, PValue.getPValue(5));
        values.put(f.two, PValue.getPValue(7));
        assertTrue(reachesPlatform(f.platform, f.controllers, editor[0], values));
        GTableController rows = f.controllers.gridRows.get(f.group);
        f.controller(f.group).changeCurrentKey(null);
        assertEquals(-1, rows.getSelectedRow());

        f.controller(f.group).updateCurrentKey(f.two);
        assertEquals(1, rows.getSelectedRow());
        assertEquals(PValue.getPValue(7), rows.getSelectedValue(editor[0], GGroupObjectValue.EMPTY));
        // typed in the platform's editor, not yet answered
        f.platform.cells.get(editor[0]).put(f.two, PValue.getPValue(9));
        assertEquals(PValue.getPValue(9), rows.getSelectedValue(editor[0], GGroupObjectValue.EMPTY));
        f.projection.flush();
        assertFalse(own(f.row("2"), "editor"));
    }

    public void testValueBeforeItsRowIsRetainedWithoutPublication() {
        Fixture f = new Fixture();
        GGroupObjectValue third = new GGroupObjectValue(10, 3);
        JavaScriptObject before = f.data();
        GFormChanges value = new GFormChanges(); value.updateProperties.add(f.price); put(value, f.price, third, 42); f.apply(value);
        assertSame(before, f.data());
        f.controller(f.group).modifyGroupObject(third, true, -1);
        f.projection.flush();
        assertEquals(42.0, value(f.row("3"), "price"), 0.0);
        assertSame(field(field(field(before, "items"), "byKey"), "2"), f.row("2"));
    }

    public void testMembershipAndCellEditsShareOneDraft() {
        Fixture f = new Fixture();
        JavaScriptObject before = f.data(), oldOne = f.row("1");
        GGroupObjectValue third = new GGroupObjectValue(10, 3);
        f.controller(f.group).modifyGroupObject(third, true, 0);
        f.setValue(f.price, f.one, 15);
        f.controller(f.group).modifyGroupObject(f.two, false, -1);
        f.setValue(f.quantity, f.one, 7);
        f.setValue(f.price, third, 99);
        assertSame(before, f.data());
        f.projection.flush();
        JavaScriptObject list = field(f.node(), "list");
        assertEquals(2, length(list));
        assertSame(f.row("3"), at(list, 0)); assertSame(f.row("1"), at(list, 1));
        assertNull(f.row("2"));
        assertEquals(15.0, value(f.row("1"), "price"), 0.0);
        assertEquals(7.0, value(f.row("1"), "quantity"), 0.0);
        assertEquals(99.0, value(f.row("3"), "price"), 0.0);
        assertEquals(10.0, value(oldOne, "price"), 0.0);
        assertEquals(1.0, value(oldOne, "quantity"), 0.0);
        assertEquals(2, f.publications[0]);
    }

    public void testSubscriberEditStartsANewDraft() {
        Fixture f = new Fixture();
        final int[] callbacks = {0};
        f.onPublish = () -> {
            if (callbacks[0]++ == 0)
                f.setValue(f.price, f.one, 13);
        };
        GFormChanges delta = new GFormChanges(); put(delta, f.quantity, f.one, 3); put(delta, f.quantity, f.two, 2); f.apply(delta);
        JavaScriptObject first = f.row("1");
        assertEquals(10.0, value(first, "price"), 0.0);
        assertEquals(3.0, value(first, "quantity"), 0.0);
        f.projection.flush();
        assertEquals(13.0, value(f.row("1"), "price"), 0.0);
        assertEquals(10.0, value(first, "price"), 0.0);
        assertEquals(3, f.publications[0]);
        assertEquals(1, f.publications[1]);
    }

    public void testDispatchKeepsNativeValuesAndProjectsTheirDescriptor() {
        Fixture f = new Fixture();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue(17));
        assertTrue(reachesPlatform(f.platform, f.controllers, f.nativeProperty, values));
        assertTrue(reachesPlatform(f.platform, f.controllers, new GBackgroundReader(24, -1), values));
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue("Caption"));
        assertFalse(reachesPlatform(f.platform, f.controllers, f.nativeProperty.captionReader, values));
        f.projection.flush();
        assertEquals("Caption", text(field(f.snapshots[1], "native"), "caption"));
        assertFalse(hasValue(field(f.snapshots[1], "native"))); // its value is the platform's: its descriptor has none
        assertEquals(1, f.publications[0]);
    }

    // a drop goes where the property's values go: one React draws is dropped here alone - the platform has no view of
    // it - and a platform-drawn one, like one nothing places, to the platform alone, which draws it: what React labels
    // of it hides with the drop, which comes through its entry on its way to the platform
    public void testADropGoesWhereTheValuesGo() {
        Fixture f = new Fixture();
        assertFalse(dropReachesPlatform(f.platform, f.controllers, f.panel));
        assertTrue(dropReachesPlatform(f.platform, f.controllers, f.nativeProperty));
        assertTrue(dropReachesPlatform(f.platform, f.controllers, f.plain));
        f.projection.flush();
        assertTrue(flag(field(field(f.snapshots[1], "items"), "panel"), "hidden"));
        assertTrue(flag(field(f.snapshots[1], "native"), "hidden"));
    }

    // a reader of a component React draws, with no field to project, is still React's: the platform has no view for
    // it. A react container's OWN readers are the platform's - it draws the container's frame, caption and SHOWIF
    public void testReactReadersWithoutProjectedFieldsStillSkipNativeViews() {
        Fixture f = new Fixture();
        JavaScriptObject before = f.data();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, null);
        assertFalse(reachesPlatform(f.platform, f.controllers, f.box.elementClassReader, values));
        assertTrue(reachesPlatform(f.platform, f.controllers, f.a.showIfReader, values));
        assertTrue(reachesPlatform(f.platform, f.controllers, f.a.captionReader, values));
        assertTrue(reachesPlatform(f.platform, f.controllers, f.form.mainContainer.showIfReader, values));
        f.projection.flush();
        assertSame(before, f.data());
        assertEquals(1, f.publications[0]);
    }

    // a change a view sent of a cell: the cell says `loading` until the answer to it. The form marks it through the
    // property's controller (setLoadingValueAt: with the value it shows, or with its own for UNDEFINED) and takes it
    // off with the loading reader - null for the cells the answer is to, the others' kept. What React draws it marks;
    // what the platform draws, the platform's own controller
    public void testACellSaysItIsLoadingUntilItsChangeIsAnswered() {
        Fixture f = new Fixture();
        assertFalse(own(field(f.row("1"), "price"), "loading"));
        // nothing to show: the cell, keyed as the answer keys it, and its value before
        Pair<GGroupObjectValue, PValue> cell = f.controller(f.price).setLoadingValueAt(f.price, f.one, PValue.UNDEFINED);
        assertEquals(f.one, cell.first);
        assertEquals(PValue.getPValue(10), cell.second);
        assertEquals(f.two, f.controller(f.price).setLoadingValueAt(f.price, f.two, PValue.UNDEFINED).first);
        f.projection.flush();
        assertTrue(flag(field(f.row("1"), "price"), "loading"));
        assertEquals(10.0, value(f.row("1"), "price"), 0.0); // its own value, kept
        assertTrue(flag(field(f.row("2"), "price"), "loading"));
        assertFalse(own(field(f.row("1"), "quantity"), "loading"));
        assertFalse(own(field(f.node(), "price"), "loading")); // a cell's, not the column's
        GFormChanges answer = new GFormChanges(); // the answer to the first: as the form makes it
        put(answer, f.price.loadingReader, f.one, null);
        answer.updateProperties.add(f.price.loadingReader);
        NativeHashMap<GGroupObjectValue, PValue> answered = answer.properties.get(f.price.loadingReader);
        f.apply(answer);
        assertFalse(own(field(f.row("1"), "price"), "loading"));
        assertTrue(flag(field(f.row("2"), "price"), "loading"));
        assertFalse(reachesPlatform(f.platform, f.controllers, f.price.loadingReader, answered)); // React's alone
        // ... and one with a value to show says it with the value
        f.setValue(f.quantity, f.one, 7);
        f.projection.flush();
        assertEquals(7.0, value(f.row("1"), "quantity"), 0.0);
        assertTrue(flag(field(f.row("1"), "quantity"), "loading"));

        // a panel entry is its one cell: an action's says so while it runs
        assertEquals(GGroupObjectValue.EMPTY, f.controller(f.panel).setLoadingValueAt(f.panel, GGroupObjectValue.EMPTY, PValue.UNDEFINED).first);
        f.projection.flush();
        assertTrue(flag(field(field(f.snapshots[1], "items"), "panel"), "loading"));
        // dropped, its loading goes with its values - no answer takes it off then - so it does not come back with it
        f.apply(drop(f.panel));
        GFormChanges back = new GFormChanges();
        put(back, f.panel, GGroupObjectValue.EMPTY, 30);
        f.apply(back);
        assertFalse(own(field(field(f.snapshots[1], "items"), "panel"), "loading"));

        // the platform's: its own controller marks it - a platform-drawn property's included, React handing it over -,
        // and it is handed the answer
        f.controller(f.nativeProperty).setLoadingValueAt(f.nativeProperty, GGroupObjectValue.EMPTY, PValue.UNDEFINED);
        f.controller(f.plain).setLoadingValueAt(f.plain, GGroupObjectValue.EMPTY, PValue.UNDEFINED);
        assertEquals(Arrays.asList(f.nativeProperty, f.plain), f.platform.loading);
        assertTrue(reachesPlatform(f.platform, f.controllers, f.nativeProperty.loadingReader, answered));
    }

    // ... and the form waiting for the server, where React draws its Refresh button - the property that shows it,
    // drawAsync -: the button's entry gives itself to the form to show it on, as the platform's button of it does, and
    // says `loading` while the form shows it there (GFormController.showAsync) or while its own run waits, either kept
    // when the other goes; only the view that draws it is published anew, and taken off where it is not there it is
    // nothing to publish. One the platform draws is the platform's to show it on (#1669)
    public void testTheRefreshButtonReactDrawsSaysWhileTheFormWaitsForTheServer() {
        GPropertyDraw[] refresh = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            refresh[0] = fixture.property(48, "formRefresh", null, false, fixture.a);
            refresh[0].valueType = GActionType.instance;
            refresh[0].drawAsync = true;
        });
        JavaScriptObject b = f.snapshots[1], c = f.snapshots[2], single = field(f.data(), "single");
        f.asyncView.accept(true);
        f.projection.publish(); // as the entry it is written in exits
        assertTrue(flag(field(f.data(), "formRefresh"), "loading"));
        assertSame(single, field(f.data(), "single"));
        assertSame(b, f.snapshots[1]);
        assertSame(c, f.snapshots[2]);
        f.asyncView.accept(false);
        f.projection.publish();
        assertFalse(own(field(f.data(), "formRefresh"), "loading"));
        JavaScriptObject a = f.data();
        f.asyncView.accept(false); // the last answer, nothing shown before it
        f.projection.publish();
        assertSame(a, f.data());
        GFormChanges shown = new GFormChanges(); // the form shows it
        put(shown, refresh[0], GGroupObjectValue.EMPTY, true);
        f.apply(shown);
        f.controller(refresh[0]).setLoadingValueAt(refresh[0], GGroupObjectValue.EMPTY, PValue.UNDEFINED); // it runs
        f.asyncView.accept(true);
        f.asyncView.accept(false);
        f.projection.publish();
        assertTrue(flag(field(f.data(), "formRefresh"), "loading"));
        f.asyncView.accept(true); // ... and the answer to its run comes while the form's requests are shown on it
        GFormChanges answer = new GFormChanges();
        put(answer, refresh[0].loadingReader, GGroupObjectValue.EMPTY, null);
        answer.updateProperties.add(refresh[0].loadingReader);
        f.apply(answer);
        assertTrue(flag(field(f.data(), "formRefresh"), "loading"));
        f.asyncView.accept(false);
        f.projection.publish();
        assertFalse(own(field(f.data(), "formRefresh"), "loading"));

        Fixture placed = new Fixture(fixture -> {
            GPropertyDraw platform = fixture.platformPanel(48, "formRefresh", null, fixture.b);
            platform.valueType = GActionType.instance;
            platform.drawAsync = true;
        });
        assertNull(placed.asyncView);
    }

    public void testDroppedPropertyComesBackWithItsValues() {
        Fixture f = new Fixture();
        f.apply(drop(f.price, f.nativeProperty));
        assertTrue(flag(field(f.node(), "price"), "hidden"));
        assertFalse(hasValue(field(f.row("1"), "price")));
        assertTrue(flag(field(f.snapshots[1], "native"), "hidden"));
        GFormChanges restore = new GFormChanges();
        put(restore, f.price, f.one, 12); put(restore, f.price, f.two, 22);
        put(restore, f.nativeProperty, GGroupObjectValue.EMPTY, 16);
        f.apply(restore);
        assertEquals(12.0, value(f.row("1"), "price"), 0.0);
        assertEquals(22.0, value(f.row("2"), "price"), 0.0);
        assertEquals("Price", text(field(f.node(), "price"), "caption"));
        assertEquals("Native", text(field(f.snapshots[1], "native"), "caption"));
        assertFalse(flag(field(f.snapshots[1], "native"), "hidden"));
    }

    // each delivery is the server's WHOLE set of a reader's values, so it replaces what was kept - a row that left
    // takes its values with it without anything forgetting them - while one the client marks partial (its own
    // reconciliation) is merged into them
    public void testADeliveryReplacesAndAPartialOneMerges() {
        Fixture f = new Fixture();
        GGroupObjectValue three = new GGroupObjectValue(10, 3);
        GFormChanges page = new GFormChanges();
        page.gridObjects.put(f.group, rows(f.two, three));
        put(page, f.price, f.two, 20); put(page, f.price, three, 30);
        f.apply(page);
        GFormChanges back = new GFormChanges(); // the row that left comes back, with no value delivered for it
        back.gridObjects.put(f.group, rows(f.one, f.two, three));
        f.apply(back);
        assertTrue(noValue(field(f.row("1"), "price"))); // its value left with it: nothing kept brings it back
        assertEquals(30.0, value(f.row("3"), "price"), 0.0);
        GFormChanges partial = new GFormChanges();
        partial.updateProperties.add(f.price);
        put(partial, f.price, three, 33);
        f.apply(partial);
        assertEquals(20.0, value(f.row("2"), "price"), 0.0); // kept: a partial delivery says nothing about the others
        assertEquals(33.0, value(f.row("3"), "price"), 0.0);
        GFormChanges whole = new GFormChanges();
        put(whole, f.price, three, 34);
        f.apply(whole);
        assertTrue(noValue(field(f.row("2"), "price"))); // replaced: the server no longer has a value for it
        assertEquals(34.0, value(f.row("3"), "price"), 0.0);
    }

    public void testGroupWithoutAReactGridKeepsNeitherRowsNorSelection() {
        Fixture f = Fixture.withOuter();
        GGroupObjectValue seven = new GGroupObjectValue(50, 7), eight = new GGroupObjectValue(50, 8);
        GFormChanges delta = new GFormChanges();
        delta.gridObjects.put(f.outer, rows(seven, eight));
        delta.objects.put(f.outer, eight);
        put(delta, f.outerPanel, GGroupObjectValue.EMPTY, 5);
        f.apply(delta);
        // GWT draws these rows and holds their selection: its rows, its add and remove, go to the platform's grid
        assertSame(f.platform, f.controller(f.outer));
        assertEquals(5.0, value(field(f.snapshots[1], "outer"), "outerPanel"), 0.0); // ... and the panel in b is shown
        // no row is chosen there: the group's current object is the platform grid's
        assertNull(field(field(f.snapshots[1], "outer"), "list"));
        NativeHashMap<GGroupObjectValue, PValue> names = new NativeHashMap<>();
        names.put(seven, PValue.getPValue(1));
        // a column of those rows is GWT's too
        assertTrue(reachesPlatform(f.platform, f.controllers, f.outerName, names));
    }

    // the rows a group's per-row renderers follow (GPlatformRowsPanelController): handed out once, while the form is
    // built, they are the node's own list - the server's rows and a view's own add or remove alike -, and reading them
    // asks no placement
    public void testTheRowsRenderersFollowAreTheNodesOwn() {
        Fixture f = new Fixture(); // its form, drawn again by a projection of its own, no row delivered yet
        RecordingTableController platform = new RecordingTableController();
        int[] placements = new int[1];
        GReactFormData projection = new GReactFormData(f.form, component -> {
            placements[0]++;
            return component.getReactPlace();
        }, f.verbs, f.bindings);
        projection.addView(f.a, data -> { });
        projection.addView(f.b, data -> { });
        projection.addView(f.c, data -> { });
        Controllers controllers = new Controllers(projection, f.form, f.transport, platform, new RecordingComponentController(platform));
        GReactFormData.Rows rows = projection.getRows(f.group); // bound once, while the form is built
        int placed = placements[0];
        ArrayList<GGroupObjectValue> none = rows.getRows();
        assertTrue(none.isEmpty());
        assertSame(none, rows.getRows()); // the node's own list, before any delivery too
        GGroupController group = controllers.groups.get(f.group);
        group.updateKeys(f.group, rows(), null, 0); // an empty first delivery changes nothing
        assertSame(none, rows.getRows());
        group.updateKeys(f.group, rows(f.one, f.two), null, 0);
        ArrayList<GGroupObjectValue> delivered = rows.getRows();
        assertEquals(rows(f.one, f.two), delivered);
        assertSame(delivered, rows.getRows());
        assertTrue(none.isEmpty()); // a new list in place: the one handed out says what it said
        group.modifyGroupObject(new GGroupObjectValue(10, 3), true, -1); // a view's own add
        assertEquals(3, rows.getRows().size());
        assertEquals(rows(f.one, f.two), delivered);
        group.updateKeys(f.group, rows(f.two), null, 0);
        assertEquals(rows(f.two), rows.getRows());
        assertEquals(placed, placements[0]); // reading them asks no placement
    }

    // what a delta brings for a reader goes to what React has of its owner, which was settled when the form was built:
    // no delta asks the design where anything is
    public void testADeltaAsksNoPlacement() {
        Fixture f = new Fixture();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue(1));
        int placed = f.placements;
        assertTrue(reachesPlatform(f.platform, f.controllers, f.plain, values)); // React has nothing of it
        // ... nor of any reader of it
        assertTrue(reachesPlatform(f.platform, f.controllers, f.plain.captionReader, values));
        assertEquals(placed, f.placements);
    }

    // a reader goes to ONE place: what React has of its owner - the property, the group, the component it is of - told
    // what kind of reader it is, or the platform, where React takes nothing of it. A platform-drawn column's values and
    // drop go through its entry to the platform (an unnamed one is refused when the form is built); a platform-drawn
    // ACTION's caption is its button's face, the platform's, its entry saying only whether it is shown; a
    // platform-drawn container React places has its caption drawn by React - its caption's class goes on to the
    // platform, named or not, which has no caption widget to put it on - and its SHOWIF is React's alone: a view hides
    // its host (usePlatform)
    public void testAReaderGoesToWhatReactHasOfItsOwner() {
        Fixture f = new Fixture();
        GPropertyDraw column = f.property(32, "column", f.group, true, f.a);
        column.platformDrawn = true;
        GPropertyDraw button = f.property(33, "button", null, false, f.b);
        button.platformDrawn = true;
        button.valueType = GActionType.instance;
        button.captionReader = new GCaptionReader(33, -1);
        GContainer placed = container(34), unnamed = container(35);
        for (GContainer box : Arrays.asList(placed, unnamed)) {
            box.react = false; box.custom = null; box.platformDrawn = true;
            box.container = f.b; f.b.children.add(box);
        }
        unnamed.sID = null;
        RecordingTableController platform = new RecordingTableController();
        GReactFormData projection = new GReactFormData(f.form, GComponent::getReactPlace, f.verbs, f.bindings);
        final JavaScriptObject[] published = new JavaScriptObject[1];
        projection.addView(f.a, data -> { });
        projection.addView(f.b, data -> published[0] = data);
        projection.addView(f.c, data -> { });
        Controllers controllers = new Controllers(projection, f.form, f.transport, platform, new RecordingComponentController(platform));
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue("Go"));
        // a platform-drawn column's values go through its entry...
        assertTrue(reachesPlatform(platform, controllers, column, values));
        assertTrue(dropReachesPlatform(platform, controllers, column));     // ... and so does its drop, to the platform
        // the platform's alone: its button's face
        assertTrue(reachesPlatform(platform, controllers, button.captionReader, values));
        assertFalse(reachesPlatform(platform, controllers, placed.captionReader, values));
        assertTrue(reachesPlatform(platform, controllers, placed.captionClassReader, values));
        assertTrue(reachesPlatform(platform, controllers, placed.valueClassReader, values));
        assertTrue(reachesPlatform(platform, controllers, unnamed.captionClassReader, values));
        assertTrue(reachesPlatform(platform, controllers, unnamed.captionReader, values));
        NativeHashMap<GGroupObjectValue, PValue> hidden = new NativeHashMap<>();
        hidden.put(GGroupObjectValue.EMPTY, PValue.getPValue(true));
        assertFalse(reachesPlatform(platform, controllers, placed.showIfReader, hidden)); // React's alone
        projection.flush();
        assertFalse(own(field(published[0], "button"), "caption")); // a platform-drawn ACTION's entry says only whether the form
        assertTrue(flag(field(published[0], "button"), "hidden"));   // shows it
        assertEquals("Go", text(field(published[0], "c34"), "caption"));
        assertTrue(flag(field(published[0], "c34"), "hidden"));
    }

    // a form with no react container has its projection too, an empty one: it places nothing and takes none of the
    // readers - not even one that would be React's if its container's state were made - and walks no placement, at its
    // start or with a delta
    public void testAProjectionWithNoReactContainerTakesNothing() {
        Fixture f = new Fixture(); // its form, and this time no react container's state
        int[] placements = new int[1];
        RecordingTableController platform = new RecordingTableController();
        GReactFormData projection = new GReactFormData(f.form, component -> {
            placements[0]++;
            return component.getReactPlace();
        }, f.verbs, f.bindings);
        Controllers controllers = new Controllers(projection, f.form, f.transport, platform, new RecordingComponentController(platform));
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(f.one, PValue.getPValue(5));
        assertTrue(reachesPlatform(platform, controllers, f.price, values));
        assertTrue(reachesPlatform(platform, controllers, f.box.elementClassReader, values));
        assertTrue(reachesPlatform(platform, controllers, f.group.rowSelectReader, values));
        assertSame(platform, controllers.groups.get(f.group)); // its rows go to the platform's grid
        assertTrue(dropReachesPlatform(platform, controllers, f.price));
        projection.flush();
        assertSame(platform, controllers.properties.get(f.price)); // its values go to the platform too
        assertEquals(0, placements[0]); // nothing is walked: there is nowhere to be placed
    }

    public void testRowsAndAPanelPropertyShareTheGridNode() {
        Fixture f = Fixture.withNote();
        GFormChanges delta = new GFormChanges();
        put(delta, f.note, GGroupObjectValue.EMPTY, 7);
        f.apply(delta);
        assertEquals(7.0, value(f.node(), "note"), 0.0); // one node: the rows and the panel entry side by side
        assertEquals(2, length(field(f.node(), "list")));
        assertTrue(hasMember(f.sa, "items", "note"));
        JavaScriptObject note = field(f.node(), "note");
        f.controller(f.group).changeCurrentKey(f.two);
        f.projection.flush();
        assertTrue(flag(f.row("2"), "current"));
        assertSame(note, field(f.node(), "note")); // the selection moved in the rows, and the panel entry stayed
    }

    // a container carries an entry for what it draws or places, and a member for what it draws, and for no other
    // property of the group - one carried in another container is not on its node -, while a state names the group's
    // property wherever that is drawn (testASortingNamesThePropertyOfItsGroupWhereverItIsDrawn)
    public void testAContainerCarriesWhatItDraws() {
        Fixture f = new Fixture(); // `price`: a column where the rows are, in a; `panel`: a panel property in b
        assertTrue(hasMember(f.sa, "items", "price"));
        assertTrue(hasMember(f.sb, "items", "panel"));
        assertFalse(own(f.node(), "panel")); // a does not carry the panel property
        assertFalse(hasMember(f.sa, "items", "panel"));
        assertFalse(hasMember(f.sb, "items", "price")); // ... nor b the column
        assertFalse(own(f.sc.controller, "items")); // nor has a container with no node of it a member of the group
        assertNotNull(field(f.node(), "list")); // a draws the rows ...
        assertNull(field(field(f.snapshots[1], "items"), "list")); // ... b only a panel property of the group
    }

    // a group's node is data's OWN field: a group named like a member of Object.prototype gets a node of its own, a
    // plain object, and not a copy of what a plain `{}` answers for that name
    public void testAGroupNamedLikeAnObjectPrototypeMemberHasItsOwnNode() {
        Fixture f = new Fixture();
        f.group.sID = "constructor";
        RecordingTableController platform = new RecordingTableController();
        GReactFormData projection = new GReactFormData(f.form, GComponent::getReactPlace, f.verbs, f.bindings);
        final JavaScriptObject[] published = new JavaScriptObject[1];
        projection.addView(f.a, data -> published[0] = data);
        projection.addView(f.b, data -> { });
        projection.addView(f.c, data -> { });
        Controllers controllers = new Controllers(projection, f.form, f.transport, platform, new RecordingComponentController(platform));
        controllers.groups.get(f.group).updateKeys(f.group, rows(f.one, f.two), null, 0);
        projection.flush();
        JavaScriptObject node = field(published[0], "constructor");
        assertTrue(plain(node));
        assertEquals("1,2", join(field(node, "keys")));
        assertEquals("price,quantity", join(field(node, "properties")));
    }

    // the client's own reconciliation marks its delivery partial: it puts back what the server did not send, and is no
    // arrival - a dropped property stays hidden until the server delivers it whole
    public void testAPartialDeliveryIsNoArrival() {
        Fixture f = new Fixture();
        f.apply(drop(f.price));
        GFormChanges partial = new GFormChanges(); put(partial, f.price, f.one, 12); partial.updateProperties.add(f.price);
        f.apply(partial);
        assertTrue(flag(field(f.node(), "price"), "hidden"));
        assertFalse(f.controller(f.price).isPropertyShown(f.price));
        assertFalse(hasValue(field(f.row("1"), "price")));
        GFormChanges whole = new GFormChanges(); put(whole, f.price, f.one, 12); put(whole, f.price, f.two, 22);
        f.apply(whole);
        assertTrue(f.controller(f.price).isPropertyShown(f.price));
        assertEquals(12.0, value(f.row("1"), "price"), 0.0);
    }

    // The form's publication hook runs after the views have received their snapshots.
    public void testThePublishedHookFollowsTheViewsPublications() {
        Fixture f = new Fixture();
        ArrayList<String> calls = new ArrayList<>();
        GReactFormData projection = new GReactFormData(f.form, GComponent::getReactPlace, f.verbs, new GReactFormData.Bindings() {
            public Widget getViewWidget(GComponent scope) { return null; }
            public void pressProperty(GPropertyDraw property, GGroupObjectValue columnKey, Event event) { }
            public void setAsyncView(java.util.function.Consumer<Boolean> asyncView) { }
            public void published() { calls.add("published"); }
        });
        projection.addView(f.a, data -> calls.add("view"));
        projection.publish();
        assertEquals(Arrays.asList("view", "published"), calls);
        projection.publish();
        assertEquals(Arrays.asList("view", "published"), calls);
    }

    // a subscriber may flush from inside a publication (a member call does): what it changed goes out then, with what
    // the outer flush had committed for it, and the outer flush does not give that container out again
    public void testANestedFlushPublishesWhatChangedOnce() {
        Fixture f = Fixture.withRemark(); // b's two properties: the outer batch changes one, the nested flush the other
        GFormChanges first = new GFormChanges(); put(first, f.remark, GGroupObjectValue.EMPTY, 7); f.apply(first);
        final int[] callbacks = {0};
        f.onPublish = () -> {
            if (callbacks[0]++ == 0) { // during a's publication: b, still in the outer batch, is changed and flushed
                f.setValue(f.remark, GGroupObjectValue.EMPTY, 13);
                f.projection.flush();
            }
        };
        GFormChanges delta = new GFormChanges(); put(delta, f.quantity, f.one, 3); put(delta, f.panel, GGroupObjectValue.EMPTY, 31); f.apply(delta);
        assertEquals(3.0, value(f.row("1"), "quantity"), 0.0);
        // the nested flush gave b out, with both changes: the outer batch's and its own
        assertEquals(31.0, value(field(f.snapshots[1], "items"), "panel"), 0.0);
        assertEquals(13.0, value(field(f.snapshots[1], "items"), "remark"), 0.0);
        assertEquals(2, f.publications[0]); // the fixture's own, the delta's
        // the fixture's own, remark's first value, the nested flush's: the outer flush did not give b out again
        assertEquals(3, f.publications[1]);
    }

    public void testATreeRowSaysWhereItHangs() {
        TreeFixture f = new TreeFixture();
        f.apply(f.page());
        assertTrue(has(f.row(f.cat, f.c1), "parent")); // a root states that it is one
        assertNull(field(f.row(f.cat, f.c1), "parent"));
        assertEquals(1.0, number(f.row(f.item, f.i15), "parent"), 0.0); // the way a key is written: the number
        assertEquals(2.0, number(f.row(f.item, f.i27), "parent"), 0.0);
        assertTrue(sameField(f.row(f.item, f.i27), "parent", f.row(f.cat, f.c2), "key")); // ===, not merely alike
        JavaScriptObject c1 = f.row(f.cat, f.c1), i15 = f.row(f.item, f.i15);
        int publications = f.publications;
        f.apply(f.page()); // the same rows and hierarchy again: nothing is rewritten, nothing published
        assertSame(c1, f.row(f.cat, f.c1));
        assertSame(i15, f.row(f.item, f.i15));
        assertEquals(publications, f.publications);
        GFormChanges broken = new GFormChanges(); // parents that are not parallel to the rows: no parent is stated
        broken.gridObjects.put(f.item, rows(f.i15, f.i16, f.i27));
        broken.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY));
        f.apply(broken);
        assertNull(field(f.row(f.item, f.i15), "parent"));
        assertNull(field(f.row(f.item, f.i27), "parent"));
    }
    public void testATreeRowThatMovesIsRewrittenAndNothingElse() {
        TreeFixture f = new TreeFixture();
        GGroupObjectValue c3 = new GGroupObjectValue(60, 3), c4 = new GGroupObjectValue(60, 4), c5 = new GGroupObjectValue(60, 5);
        GFormChanges page = new GFormChanges(); // categories hang in categories: 3 and 4 under 1, 5 under 2
        page.gridObjects.put(f.cat, rows(f.c1, f.c2, c3, c4, c5));
        page.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, f.c1, f.c1, f.c2));
        f.apply(page);
        JavaScriptObject c1 = f.row(f.cat, f.c1), c2 = f.row(f.cat, f.c2), moved = f.row(f.cat, c3);
        GFormChanges move = new GFormChanges(); // ... and then 3 under 2
        move.gridObjects.put(f.cat, rows(f.c1, f.c2, c3, c4, c5));
        move.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, f.c2, f.c1, f.c2));
        f.apply(move);
        assertEquals(2.0, number(f.row(f.cat, c3), "parent"), 0.0);
        assertEquals(1.0, number(moved, "parent"), 0.0); // the object handed out before still says what it said
        assertSame(c1, f.row(f.cat, f.c1));
        assertSame(c2, f.row(f.cat, f.c2));
    }
    public void testATreeRowKeepsNamingAParentThatWasTakenAway() {
        TreeFixture f = new TreeFixture();
        GGroupObjectValue c3 = new GGroupObjectValue(60, 3);
        GFormChanges page = new GFormChanges(); // 1 > 2 > 3
        page.gridObjects.put(f.cat, rows(f.c1, f.c2, c3));
        page.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, f.c1, f.c2));
        f.apply(page);
        GFormChanges filtered = new GFormChanges(); // a filter takes 2 away, and 3 stays: the server keeps sending it
        filtered.gridObjects.put(f.cat, rows(f.c1, c3));
        filtered.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, f.c2));
        f.apply(filtered);
        assertEquals(2.0, number(f.row(f.cat, c3), "parent"), 0.0); // it still names the parent this client lost
        JavaScriptObject orphan = f.row(f.cat, c3);
        GFormChanges removed = new GFormChanges(); // rows alone, with no hierarchy - a view's own remove
        removed.gridObjects.put(f.cat, rows(f.c1));
        f.apply(removed);
        f.apply(filtered); // ... and 3 back: a row made anew, which says nothing yet, is given its parent
        assertNotSame(orphan, f.row(f.cat, c3));
        assertEquals(2.0, number(f.row(f.cat, c3), "parent"), 0.0);
    }
    public void testATreeRowSaysWhetherItHasChildrenNotHowMany() {
        TreeFixture f = new TreeFixture();
        GFormChanges page = f.page();
        page.expandables.put(f.cat, counts(f.c1, 2, f.c2, 0));
        f.apply(page);
        assertTrue(flag(f.row(f.cat, f.c1), "hasChildren"));
        assertTrue(isFalse(f.row(f.cat, f.c2), "hasChildren")); // stated, not merely missing
        JavaScriptObject c1 = f.row(f.cat, f.c1), c2 = f.row(f.cat, f.c2);
        GFormChanges more = new GFormChanges(); // a count that moves without crossing zero changes nothing a row states
        more.gridObjects.put(f.cat, rows(f.c1, f.c2)); // the counts come with the rows, as the server sends them
        more.expandables.put(f.cat, counts(f.c1, 3, f.c2, 0));
        int publications = f.publications;
        f.apply(more);
        assertSame(c1, f.row(f.cat, f.c1));
        assertEquals(publications, f.publications); // nothing rewritten, nothing published
        GFormChanges first = new GFormChanges(); // ... and one that does flips exactly that row
        first.gridObjects.put(f.cat, rows(f.c1, f.c2));
        first.expandables.put(f.cat, counts(f.c1, 3, f.c2, 1));
        f.apply(first);
        assertTrue(flag(f.row(f.cat, f.c2), "hasChildren"));
        assertNotSame(c2, f.row(f.cat, f.c2));
        assertTrue(isFalse(c2, "hasChildren")); // the object handed out before still says what it said
        assertSame(c1, f.row(f.cat, f.c1));
        GFormChanges last = new GFormChanges(); // ... back to zero; and children counted, none of them loaded
        last.gridObjects.put(f.cat, rows(f.c1, f.c2));
        last.expandables.put(f.cat, counts(f.c1, 0, f.c2, 1));
        last.gridObjects.put(f.item, rows(f.i15, f.i16)); // nothing under 2
        last.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.apply(last);
        assertTrue(isFalse(f.row(f.cat, f.c1), "hasChildren"));
        assertTrue(flag(f.row(f.cat, f.c2), "hasChildren"));
    }
    private static NativeHashMap<GGroupObjectValue, Integer> counts(GGroupObjectValue key1, int count1, GGroupObjectValue key2, int count2) {
        NativeHashMap<GGroupObjectValue, Integer> counts = new NativeHashMap<>();
        counts.put(key1, count1);
        counts.put(key2, count2);
        return counts;
    }
    public void testATreeNodeIsOpenWhileItsChildrenAreLoaded() {
        TreeFixture f = new TreeFixture();
        f.apply(f.page());
        assertTrue(flag(f.row(f.cat, f.c1), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertTrue(isFalse(f.row(f.item, f.i15), "expanded")); // the bottom group: nothing under it
        JavaScriptObject c1 = f.row(f.cat, f.c1), c2 = f.row(f.cat, f.c2);
        GFormChanges collapse = new GFormChanges(); // 2 is closed: the server takes its children away
        collapse.gridObjects.put(f.item, rows(f.i15, f.i16));
        collapse.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.apply(collapse);
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        assertTrue(flag(c2, "expanded")); // the object handed out before still says what it said
        assertTrue(flag(f.row(f.cat, f.c1), "expanded"));
        assertSame(c1, f.row(f.cat, f.c1)); // the node that stayed open kept its object
        GFormChanges again = new GFormChanges(); // 2 is opened again
        again.gridObjects.put(f.item, rows(f.i15, f.i16, f.i27));
        again.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.apply(again);
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        GFormChanges gone = new GFormChanges(); // rows alone, no hierarchy - a view's own remove: 2's only child leaves
        gone.gridObjects.put(f.item, rows(f.i15, f.i16));
        f.apply(gone);
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        TreeFixture nested = new TreeFixture(); // a recursive group holds its own children too
        GFormChanges page = new GFormChanges();
        page.gridObjects.put(nested.cat, rows(nested.c1, nested.c2));
        page.parentObjects.put(nested.cat, rows(GGroupObjectValue.EMPTY, nested.c1));
        nested.apply(page);
        assertTrue(flag(nested.row(nested.cat, nested.c1), "expanded"));
        assertTrue(isFalse(nested.row(nested.cat, nested.c2), "expanded"));
    }
    public void testANodeOfATreeIsOpenedAndClosedThroughItsGroup() {
        TreeFixture f = new TreeFixture();
        f.apply(f.page());
        JavaScriptObject cat = field(f.sa.controller, "cat");
        assertSame(f.verbs.requestPromise, call(cat, "expand", f.row(f.cat, f.c1))); // the row - the Promise of its request
        assertSame(f.verbs.requestPromise, call(cat, "collapse", field(f.row(f.cat, f.c2), "objects"))); // its objects handle
        call(cat, "expand", field(f.row(f.cat, f.c2), "key")); // its key
        call(cat, "expand", f.row(f.item, f.i27)); // a row BELOW names the node it hangs under here
        assertEquals(Arrays.asList("expand cat 1", "collapse cat 2", "expand cat 2", "expand cat 2"), f.verbs.asked);
        try { // a row ABOVE names no node of the group below
            call(field(f.sa.controller, "item"), "expand", f.row(f.cat, f.c1));
            fail();
        } catch (RuntimeException e) {
            assertTrue(e.getMessage().contains("not a row of 'item'"));
        }
        Fixture grid = new Fixture(); // a group outside a tree has no such members at all
        assertFalse(has(field(grid.sa.controller, "items"), "expand"));
        assertFalse(has(field(grid.sa.controller, "items"), "expandAll"));
    }
    // a page where both categories have children and only 1's are loaded: 2 is closed
    private static GFormChanges closedPage(TreeFixture f) {
        GFormChanges page = new GFormChanges();
        page.gridObjects.put(f.cat, rows(f.c1, f.c2));
        page.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        page.expandables.put(f.cat, counts(f.c1, 2, f.c2, 1));
        page.gridObjects.put(f.item, rows(f.i15, f.i16));
        page.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        return page;
    }
    // ... and 2's child loaded too: 2 is open
    private static GFormChanges openPage(TreeFixture f) {
        GFormChanges page = new GFormChanges();
        page.gridObjects.put(f.item, rows(f.i15, f.i16, f.i27));
        page.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        return page;
    }
    public void testANodeIsShownAsAskedUntilTheServerAnswers() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f));
        JavaScriptObject cat = field(f.sa.controller, "cat"), c1 = f.row(f.cat, f.c1);
        int publications = f.publications;
        call(cat, "expand", f.row(f.cat, f.c2));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded")); // at once, published, before its children
        assertTrue(flag(f.row(f.cat, f.c2), "loading")); // ... and says it waits for the answer
        assertEquals(publications + 1, f.publications);
        assertSame(c1, f.row(f.cat, f.c1)); // the other node kept its object
        assertFalse(own(c1, "loading"));
        f.answer(new GFormChanges(), 0); // an answer to a request before it changes nothing
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "loading"));
        GFormChanges gone = new GFormChanges(); // ... nor does one that takes the node away and brings it back: a row
        gone.gridObjects.put(f.cat, rows(f.c1)); // made anew is given what was asked of it
        f.answer(gone, 0);
        GFormChanges back = new GFormChanges();
        back.gridObjects.put(f.cat, rows(f.c1, f.c2));
        back.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.answer(back, 0);
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        f.answer(openPage(f), 1); // its answer: the children, and 2 open as the rows say
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertFalse(own(f.row(f.cat, f.c2), "loading"));
        assertEquals(2.0, number(f.row(f.item, f.i27), "parent"), 0.0);
        call(cat, "collapse", f.row(f.cat, f.c2));
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded")); // closed at once, while its child is still loaded
        assertNotNull(f.row(f.item, f.i27));
        assertFalse(own(f.row(f.cat, f.c2), "loading")); // closing a node loads nothing
        f.answer(new GFormChanges(), 2); // an answer with no keys - a failed one - leaves it as asked, as the platform's
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded")); // tree does
        f.answer(openPage(f), 2); // ... and keys that still hold its child: the server did not close it
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertFalse(own(f.row(f.cat, f.c2), "loading"));
    }
    // ... and so do two toggles of a node made in one batch: the second reads what the first asked, and the projection
    // is published when the batch ends - the view never sees the node opened in between. Both are asked under the one
    // index the batch's request is sent with, so its answer settles both
    public void testTwoTogglesInABatchOpenAndCloseANode() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f));
        JavaScriptObject cat = field(f.sa.controller, "cat"), c2 = f.row(f.cat, f.c2);
        int publications = f.publications;
        batch(f.sa.controller, () -> {
            call(cat, "toggle", c2);
            call(cat, "toggle", c2);
        });
        assertEquals(Arrays.asList("batch", "expand cat 2", "collapse cat 2", "sent"), f.verbs.asked);
        assertEquals(publications, f.publications); // nothing to publish: the second toggle undid the first
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        f.answer(openPage(f), (int) f.verbs.requestIndex); // the batch's answer: keys still holding its child - the
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));   // server did not close it, and nothing asked waits any more
    }
    // WHEN IT IS PUBLISHED (GReactFormData.change): what a member's call writes is published before the call returns
    // - a view calls it from its event handler, and React puts a controlled input back to what the store says once the
    // handler is done -, the form asked for no publication of its own
    public void testAMembersCallIsPublishedBeforeItReturns() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f));
        JavaScriptObject cat = field(f.sa.controller, "cat");
        int publications = f.publications;
        call(cat, "expand", f.row(f.cat, f.c2));
        assertEquals(publications + 1, f.publications);
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
    }
    // ... what is written outside a change - by an event of the platform's -: not at once, but when the GWT entry it is
    // written in exits, the writes of the event together (Scheduler.scheduleFinally)
    public void testWhatIsWrittenOutsideAChangeIsPublishedWhenItsEntryExits() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f));
        int publications = f.publications;
        delayTestFinish(5000);
        inATaskOfItsOwn(() -> { // no GWT entry on the stack, as an event of the platform's comes
            enter(() -> { // the event's entry
                f.controllers.groups.get(f.cat).changeExpanded(f.c2, true, 1); // as the platform's toolbar writes it
                f.controllers.groups.get(f.cat).changeCurrentKey(f.c2);
                assertEquals(publications, f.publications);
            });
            assertEquals(publications + 1, f.publications); // its exit published them
            assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
            finishTest();
        });
    }
    private static native void inATaskOfItsOwn(Runnable run) /*-{
        $wnd.setTimeout(function () {
            run.@java.lang.Runnable::run()();
        }, 0);
    }-*/;
    private static native void enter(Runnable run) /*-{
        $entry(function () {
            run.@java.lang.Runnable::run()();
        })();
    }-*/;
    // ... and what the form is set out with - its nodes, written outside a change - waits, and goes out with its
    // first changes, applied in the same task: the form's publication then finds nothing left (ReactRoot draws a form's
    // view from its first changes)
    public void testWhatTheFormIsSetOutWithGoesOutWithItsFirstChanges() {
        TreeFixture f = new TreeFixture(); // set out: its nodes written, nothing applied
        assertEquals(0, f.publications);
        f.apply(closedPage(f));
        assertEquals(1, f.publications);
        f.projection.publish(); // the projection's own, once the code running now is done
        assertEquals(1, f.publications);
    }
    public void testTwoTogglesBeforeTheAnswerOpenAndCloseANode() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f));
        JavaScriptObject cat = field(f.sa.controller, "cat"), c2 = f.row(f.cat, f.c2);
        assertSame(f.verbs.requestPromise, call(cat, "toggle", c2)); // closed: opened
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        call(cat, "toggle", c2); // the same row handed in again: closed again - what was asked is read, not the row
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        assertEquals(Arrays.asList("expand cat 2", "collapse cat 2"), f.verbs.asked);
        f.answer(openPage(f), 1); // the first answer: the second request is not answered yet, and it wins
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        f.answer(closedPage(f), 2);
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        call(cat, "toggle", f.row(f.cat, f.c1)); // its children loaded: open, so closed
        assertEquals("collapse cat 1", f.verbs.asked.get(2));
    }
    public void testANodeWithNoChildrenStaysClosed() {
        TreeFixture f = new TreeFixture();
        GFormChanges page = closedPage(f);
        page.expandables.put(f.cat, counts(f.c1, 2, f.c2, 0));
        f.apply(page);
        JavaScriptObject c2 = f.row(f.cat, f.c2);
        int publications = f.publications;
        call(field(f.sa.controller, "cat"), "expand", c2);
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded")); // asked, but there is nothing to open - nor to load
        assertSame(c2, f.row(f.cat, f.c2)); // so nothing is rewritten, nothing published
        assertEquals(publications, f.publications);
        assertEquals(Arrays.asList("expand cat 2"), f.verbs.asked); // the server is asked all the same
    }
    public void testAllTheNodesOfAGroupAreOpenedAndClosedThroughIt() {
        TreeFixture f = new TreeFixture(t -> t.item.isRecursive = true); // an item has children too: the group recurses
        GFormChanges page = closedPage(f);
        page.expandables.put(f.item, counts(f.i15, 1, f.i16, 0));
        f.apply(page);
        JavaScriptObject cat = field(f.sa.controller, "cat"), item = field(f.sa.controller, "item");
        assertSame(f.verbs.requestPromise, call(cat, "expandAll")); // the top group: the whole tree
        assertTrue(flag(f.row(f.cat, f.c1), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded")); // at once
        assertTrue(flag(f.row(f.item, f.i15), "expanded")); // ... the group below as well
        assertTrue(isFalse(f.row(f.item, f.i16), "expanded")); // ... where a node has children
        call(cat, "collapse", f.row(f.cat, f.c1)); // a node asked after it: the later request wins
        assertTrue(isFalse(f.row(f.cat, f.c1), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertSame(f.verbs.requestPromise, call(item, "collapseAll")); // a group below: its nodes, not those above it
        assertTrue(isFalse(f.row(f.item, f.i15), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertEquals(Arrays.asList("expand all cat", "collapse cat 1", "collapse all item"), f.verbs.asked);
        f.answer(openPage(f), 3); // all answered: the rows say
        assertTrue(flag(f.row(f.cat, f.c1), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertTrue(isFalse(f.row(f.item, f.i15), "expanded"));
        call(cat, "collapse", f.row(f.cat, f.c2)); // a node asked before it: the later request, all of them, wins
        call(cat, "expandAll");
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        GFormChanges older = new GFormChanges(); // the answer to the earlier one leaves it - and brings a row the later
        GGroupObjectValue i18 = TreeFixture.itemKey(2, 8); // one was not asked of: it says what its rows say
        older.gridObjects.put(f.item, rows(f.i15, f.i16, f.i27, i18));
        older.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        older.expandables.put(f.item, counts(f.i15, 1, i18, 1));
        f.answer(older, 4);
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertTrue(isFalse(f.row(f.item, i18), "expanded"));
        f.answer(openPage(f), 5);
        call(cat, "collapseAll");
        assertTrue(isFalse(f.row(f.cat, f.c1), "expanded"));
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded")); // at once
        GFormChanges collapsed = new GFormChanges(); // ... and its answer takes the items away
        collapsed.gridObjects.put(f.item, rows());
        collapsed.parentObjects.put(f.item, rows());
        f.answer(collapsed, 6);
        assertTrue(isFalse(f.row(f.cat, f.c1), "expanded"));
        call(cat, "expand", f.row(f.cat, f.c1)); // what was open below stays open on the server: it comes back so
        GFormChanges reopened = new GFormChanges();
        reopened.gridObjects.put(f.item, rows(f.i15, f.i16));
        reopened.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, new GGroupObjectValue(61, 5)));
        f.answer(reopened, 7);
        assertTrue(flag(f.row(f.cat, f.c1), "expanded"));
        assertTrue(flag(f.row(f.item, f.i15), "expanded"));
    }
    public void testATreeDeclaredBottomUpStillHangsTogether() {
        TreeFixture f = new TreeFixture(t -> java.util.Collections.reverse(t.form.groupObjects)); // the form's order
        f.apply(closedPage(f));
        assertTrue(flag(f.row(f.cat, f.c1), "expanded")); // the items still open the categories they hang under
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        call(field(f.sa.controller, "cat"), "expandAll"); // ... and asking all of them reaches below
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        f.answer(openPage(f), 1); // the items' keys answer it
        assertEquals(2.0, number(f.row(f.item, f.i27), "parent"), 0.0);
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
    }
    public void testAClosedNodeIsHeldClosedByAllAgainstAnEarlierAnswer() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f)); // 1 open, 2 closed - both with children
        call(field(f.sa.controller, "cat"), "collapseAll");
        assertTrue(isFalse(f.row(f.cat, f.c1), "expanded")); // closed at once
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        f.answer(openPage(f), 0); // an answer to an earlier request opens 2: what was asked of all of them holds it
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        GFormChanges collapsed = new GFormChanges(); // ... until its own answer, which takes the items away
        collapsed.gridObjects.put(f.item, rows());
        collapsed.parentObjects.put(f.item, rows());
        f.answer(collapsed, 1);
        assertTrue(isFalse(f.row(f.cat, f.c1), "expanded"));
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
    }

    // a tree of three groups: the categories, the subcategories in them, the items in those - every row keyed by the
    // whole path down to it, its objects in the order of their ids, as the platform builds a key
    private static GGroupObjectValue subKey(int category, int sub) {
        return new GGroupObjectValue(2, new int[]{60, 63}, new Serializable[]{category, sub});
    }
    private static GGroupObjectValue deepKey(int category, int sub, int item) {
        return new GGroupObjectValue(3, new int[]{60, 61, 63}, new Serializable[]{category, item, sub});
    }
    private static TreeFixture deepTree(GGroupObject sub) {
        return new TreeFixture(t -> {
            t.group(sub, 63, "sub"); // between the categories and the items, in the tree and in the form
            t.tree.groups.remove(sub);
            t.tree.groups.add(1, sub);
            t.form.groupObjects.remove(sub);
            t.form.groupObjects.add(1, sub);
            sub.upTreeGroups.add(t.cat);
            t.item.upTreeGroups.add(sub);
        });
    }
    public void testAThreeLevelTreeHangsAndOpensLevelByLevel() {
        GGroupObject sub = new GGroupObject();
        TreeFixture f = deepTree(sub);
        GGroupObjectValue s11 = subKey(1, 1), s12 = subKey(1, 2), s21 = subKey(2, 1);
        GGroupObjectValue i115 = deepKey(1, 1, 5), i126 = deepKey(1, 2, 6);
        GFormChanges page = new GFormChanges(); // category 1 open, with subcategories 1 and 2; 1.1 open, with item 5
        page.gridObjects.put(f.cat, rows(f.c1, f.c2));
        page.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        page.expandables.put(f.cat, counts(f.c1, 2, f.c2, 1));
        page.gridObjects.put(sub, rows(s11, s12));
        page.parentObjects.put(sub, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        page.expandables.put(sub, counts(s11, 1, s12, 1));
        page.gridObjects.put(f.item, rows(i115));
        page.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY));
        f.apply(page);
        assertTrue(sameField(f.row(sub, s11), "parent", f.row(f.cat, f.c1), "key")); // each row hangs one level up
        assertTrue(sameField(f.row(f.item, i115), "parent", f.row(sub, s11), "key"));
        assertTrue(flag(f.row(f.cat, f.c1), "expanded")); // ... and each level is opened by the one below it
        assertTrue(flag(f.row(sub, s11), "expanded"));
        assertTrue(isFalse(f.row(sub, s12), "expanded"));
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        call(field(f.sa.controller, "sub"), "expandAll"); // the middle group: its nodes and below, not those above
        assertTrue(flag(f.row(sub, s12), "expanded"));
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        call(field(f.sa.controller, "cat"), "expand", f.row(f.cat, f.c2)); // a node above, asked after it
        assertEquals(Arrays.asList("expand all sub", "expand cat 2"), f.verbs.asked);
        GFormChanges items = new GFormChanges(); // the first answer: the items' keys - they answer the middle group
        items.gridObjects.put(f.item, rows(i115, i126));
        items.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.answer(items, 1);
        assertTrue(flag(f.row(sub, s12), "expanded")); // what its rows say now
        assertTrue(flag(f.row(f.cat, f.c2), "expanded")); // ... and the top node is still as asked: not answered yet
        GFormChanges subs = new GFormChanges(); // the second: the subcategories' keys - they answer the top group
        subs.gridObjects.put(sub, rows(s11, s12, s21));
        subs.parentObjects.put(sub, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.answer(subs, 2);
        assertTrue(sameField(f.row(sub, s21), "parent", f.row(f.cat, f.c2), "key"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertTrue(isFalse(f.row(sub, s21), "expanded")); // its own children are not loaded
    }

    // what the rows of a tree's groups state about one another is the tree's: a change of it - here the items'
    // children - places the rows of every group anew, and placing rewrites only a row whose facts changed - the
    // categories' rows keep their objects -, the tree published once; a delta that changes nothing of it places nothing
    // and publishes nothing
    public void testATreePlacesItsRowsAsOneAndRewritesNothingThatStayed() {
        TreeFixture f = new TreeFixture(t -> t.item.isRecursive = true); // an item has children too: the group recurses
        f.apply(closedPage(f));
        JavaScriptObject c1 = f.row(f.cat, f.c1), c2 = f.row(f.cat, f.c2), i16 = f.row(f.item, f.i16);
        int publications = f.publications;
        GFormChanges children = new GFormChanges(); // the same items, one of them with children now
        children.gridObjects.put(f.item, rows(f.i15, f.i16));
        children.expandables.put(f.item, counts(f.i15, 1, f.i16, 0));
        f.apply(children);
        assertEquals(publications + 1, f.publications);
        assertTrue(flag(f.row(f.item, f.i15), "hasChildren"));
        assertSame(i16, f.row(f.item, f.i16));
        assertSame(c1, f.row(f.cat, f.c1));
        assertSame(c2, f.row(f.cat, f.c2));
        f.apply(children);
        assertEquals(publications + 1, f.publications);
        assertSame(c1, f.row(f.cat, f.c1));
    }

    // a react container that draws a grid's rows beside a tree's keeps the two tables: each group's rows are its own
    // table's - a list property's column goes with its group's -, and what rows state about one another the tree
    // alone places, a grid's rows saying nothing of the kind
    public void testAContainerKeepsTheGridAndTheTreeItDraws() {
        final GGroupObject[] plain = new GGroupObject[1];
        TreeFixture f = new TreeFixture(t -> {
            GGroupObject g = plain[0] = new GGroupObject();
            g.ID = 80; g.nativeSID = "g80"; g.sID = "plain"; g.viewType = GClassViewType.LIST;
            g.grid = new GGrid(); g.grid.ID = 81; g.grid.nativeSID = "c81"; g.grid.sID = "plainGrid"; g.grid.container = t.a;
            g.grid.groupObject = g;
            g.grid.orders = orders(g.grid);
            t.a.children.add(g.grid);
            g.objects.add(new GObject(g, "plain", 80, "plain", GIntegerType.instance));
            t.form.groupObjects.add(g);
            property(t.form, 85, "note", g, true, t.a);
        });
        GFormChanges page = closedPage(f);
        GGroupObjectValue p1 = new GGroupObjectValue(80, 1);
        page.gridObjects.put(plain[0], rows(p1));
        f.apply(page);
        assertEquals("note", join(field(field(f.data, "plain"), "properties"))); // its column, with its rows
        assertNotNull(f.row(plain[0], p1));
        assertFalse(own(f.row(plain[0], p1), "parent")); // a grid's row says nothing of where it hangs ...
        assertTrue(own(f.row(f.cat, f.c1), "parent")); // ... a tree's does, the tree placing it
        assertTrue(own(f.row(f.item, f.i15), "parent"));
    }

    // the rows of a group that come with a request's index answer the requests up to it asked of the group's own nodes
    // and of the nodes of the group above - whose children they are -, and of no other group's, whatever their index:
    // of two requests sent together, one asked of the middle group of a three-level tree and one of the top, the top
    // group's rows answer the top's and leave the middle's as asked, and the bottom group's rows answer the middle's
    // and leave the top's
    public void testAGroupsRowsAnswerForItsOwnNodesAndThoseOfTheGroupAbove() {
        GGroupObject sub = new GGroupObject();
        TreeFixture f = deepTree(sub);
        GGroupObjectValue s11 = subKey(1, 1), s12 = subKey(1, 2), s21 = subKey(2, 1);
        GGroupObjectValue i115 = deepKey(1, 1, 5), i126 = deepKey(1, 2, 6);
        GFormChanges page = new GFormChanges(); // category 1 open, with subcategories 1 and 2; 1.1 open, with item 5
        page.gridObjects.put(f.cat, rows(f.c1, f.c2));
        page.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        page.expandables.put(f.cat, counts(f.c1, 2, f.c2, 1));
        page.gridObjects.put(sub, rows(s11, s12));
        page.parentObjects.put(sub, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        page.expandables.put(sub, counts(s11, 1, s12, 1));
        page.gridObjects.put(f.item, rows(i115));
        page.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY));
        f.apply(page);
        JavaScriptObject cat = field(f.sa.controller, "cat"), middle = field(f.sa.controller, "sub");
        batch(f.sa.controller, () -> { // one request, asked of a node of the middle group and of one of the top
            call(middle, "expand", f.row(sub, s12));
            call(cat, "expand", f.row(f.cat, f.c2));
        });
        int request = (int) f.verbs.requestIndex;
        assertTrue(flag(f.row(sub, s12), "loading"));
        assertTrue(flag(f.row(f.cat, f.c2), "loading"));
        GFormChanges top = new GFormChanges(); // the top group's rows, with the request's index: its own node answered
        top.gridObjects.put(f.cat, rows(f.c1, f.c2));
        top.parentObjects.put(f.cat, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.answer(top, request);
        assertFalse(own(f.row(f.cat, f.c2), "loading")); // ... as the rows say: nothing under it yet
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded"));
        assertTrue(flag(f.row(sub, s12), "loading")); // ... and the middle group's left as asked
        assertTrue(flag(f.row(sub, s12), "expanded"));
        GFormChanges bottom = new GFormChanges(); // the bottom group's: the middle's answer, 1.2 open as the rows say
        bottom.gridObjects.put(f.item, rows(i115, i126));
        bottom.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.answer(bottom, request);
        assertTrue(flag(f.row(sub, s12), "expanded"));
        assertFalse(own(f.row(sub, s12), "loading"));

        batch(f.sa.controller, () -> { // the same two again, the bottom group's rows coming first this time
            call(middle, "collapse", f.row(sub, s12));
            call(cat, "expand", f.row(f.cat, f.c2));
        });
        request = (int) f.verbs.requestIndex;
        assertTrue(isFalse(f.row(sub, s12), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "loading"));
        f.answer(bottom, request); // the middle's answered: its child is still there, so it is open
        assertTrue(flag(f.row(sub, s12), "expanded"));
        assertTrue(flag(f.row(f.cat, f.c2), "loading")); // ... and the top's left as asked: two groups above
        GFormChanges subs = new GFormChanges(); // the middle group's rows: the top's answer, 2 open as the rows say
        subs.gridObjects.put(sub, rows(s11, s12, s21));
        subs.parentObjects.put(sub, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.answer(subs, request);
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertFalse(own(f.row(f.cat, f.c2), "loading"));
    }

    // By default the rows have both lists and the change member. A panel property alone gets none of them.
    public void testUnplacedOrdersAreProjectedWithTheRows() {
        Fixture f = new Fixture();
        assertEquals(0, length(field(f.node(), "orders")));
        assertEquals(3, length(field(f.node(), "orderProperties")));
        assertEquals("function", typeOf(member(f.sa, "items", "orders"), "change"));
        JavaScriptObject panel = field(f.snapshots[1], "items");
        assertFalse(own(panel, "orders"));
        assertFalse(own(panel, "orderProperties"));
        assertFalse(own(field(f.sb.controller, "items"), "orders"));
    }

    // Separate views draw GRID and ORDERS. Only the editor gets both lists and the change member.
    public void testPlacedOrdersAreProjectedOnlyWhereTheirComponentIsDrawn() {
        Fixture f = new Fixture(fixture -> {
            fixture.ordersIn(fixture.c);
            fixture.quantity.noSort = true;
            fixture.property(74, "perColumn", fixture.group, true, fixture.a).columnGroupObjects = new ArrayList<>(Arrays.asList(new GGroupObject()));
            fixture.property(75, "unnamedOrder", fixture.group, true, fixture.a).integrationSID = null;
        });
        JavaScriptObject editor = field(f.snapshots[2], "items");
        assertEquals(0, length(field(editor, "orders")));
        assertFalse(own(editor, "list"));
        assertFalse(own(field(f.sa.controller, "items"), "orders"));
        JavaScriptObject properties = field(editor, "orderProperties");
        assertEquals(3, length(properties));
        assertEquals("price", text(at(properties, 0), "property"));
        assertEquals("Price", text(at(properties, 0), "caption"));
        assertEquals("panel", text(at(properties, 1), "property"));
        assertEquals("panel", text(at(properties, 1), "caption")); // none in the design: its name on the form
        assertEquals("perColumn", text(at(properties, 2), "property")); // a sorting names one of its columns
        assertFalse(own(f.node(), "orders"));
        assertFalse(own(f.node(), "orderProperties"));
        assertFalse(own(field(f.snapshots[1], "items"), "orderProperties"));
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(column(f.price), true);
        f.reportOrders(orders);
        f.projection.flush();
        assertEquals("price", text(at(field(field(f.snapshots[2], "items"), "orders"), 0), "property"));
        assertFalse(own(f.node(), "orders"));
        assertSame(f.requestPromise, callChange(member(f.sc, "items", "orders"), parse("{\"property\": \"price\", \"desc\": true}")));
        f.projection.flush();
        assertTrue(flag(at(field(field(f.snapshots[2], "items"), "orders"), 0), "desc"));
        assertSame(properties, field(field(f.snapshots[2], "items"), "orderProperties"));
    }

    public void testOrdersComponentDoesNotRequireReactRows() {
        Fixture f = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.ordersIn(fixture.c);
        });
        JavaScriptObject editor = field(f.snapshots[2], "items");
        assertFalse(own(editor, "list"));
        assertEquals(3, length(field(editor, "orderProperties")));
        callChange(member(f.sc, "items", "orders"), parse("{\"property\": \"price\", \"desc\": false}"));
        f.projection.flush();
        assertEquals("price", text(at(field(field(f.snapshots[2], "items"), "orders"), 0), "property"));
        assertEquals(1, f.userOrdersController().getOrders(f.group).size());

        GReactFormData.GroupViewState view = f.projection.addGroupView(f.group.grid, f.controllers.formController, data -> {}, rows -> null);
        JavaScriptObject node = view.getData();
        assertFalse(own(node, "orders"));
        assertFalse(own(node, "orderProperties"));
        assertFalse(own(view.controller, "orders"));
    }

    // A view drawing GRID and ORDERS together gets both parts on the same node.
    public void testOrdersAndRowsInOneView() {
        Fixture f = new Fixture(fixture -> fixture.ordersIn(fixture.a));
        JavaScriptObject list = field(f.node(), "list");
        assertEquals(3, length(field(f.node(), "orderProperties")));
        callChange(member(f.sa, "items", "orders"), parse("{\"property\": \"price\", \"desc\": true}"));
        f.projection.flush();
        assertEquals(1, f.sortedCalls);
        assertSame(list, field(f.node(), "list"));
        assertTrue(flag(at(field(f.node(), "orders"), 0), "desc"));
        assertNodeReserved("the orders with rows", f.node(), field(f.sa.controller, "items"), "price,quantity,panel",
                ReactProjectionNames.NODE_OWN, ReactProjectionNames.GRID_PART, ReactProjectionNames.VIEW_FILTERS_PART,
                ReactProjectionNames.SELECTION_PART, ReactProjectionNames.ORDERS_PART);
    }

    // A switch to a group's CUSTOM reads the model only when the grid owns the sortings. Otherwise
    // both names are available to the group's columns, even with a sorting already in effect.
    public void testGroupCustomReservesOnlyTheOrdersItShows() {
        Fixture grid = new Fixture(Fixture::rowsByThePlatform);
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(column(grid.price), false);
        grid.reportOrders(orders);
        GReactFormData.GroupViewState view = grid.projection.addGroupView(grid.group.grid, grid.controllers.formController, data -> {}, rows -> null);
        JavaScriptObject node = view.getData();
        assertTrue(flag(at(field(node, "orders"), 0), "desc"));
        assertEquals(3, length(field(node, "orderProperties")));
        assertNotNull(field(field(view.controller, "orders"), "change"));

        Fixture placed = new Fixture(f -> {
            f.rowsByThePlatform();
            f.ordersIn(f.c);
            f.price.integrationSID = "orders";
            f.quantity.integrationSID = "orderProperties";
        });
        orders = new LinkedHashMap<>();
        orders.put(column(placed.price), false);
        placed.reportOrders(orders);
        view = placed.projection.addGroupView(placed.group.grid, placed.controllers.formController, data -> {}, rows -> null);
        assertEquals("orders,orderProperties", join(field(view.getData(), "properties")));
        assertNotNull(field(view.controller, "orderProperties"));
        assertNotNull(field(view.controller, "orders"));
    }

    // the component's own React CUSTOM draws its content; custom = NULL leaves the editor to the platform even
    // inside a React scope, which keeps only its descriptor. The rows get no sortings in either case.
    public void testOrdersUseTheirComponentsContentScope() {
        Fixture own = new Fixture(f -> {
            f.ordersIn(f.c);
            f.ownView(f.group.grid.orders);
        });
        assertNotNull(field(field(own.ownData(own.group.grid.orders), "items"), "orders"));
        assertNotNull(field(member(own.ownStates.get(own.group.grid.orders), "items", "orders"), "change"));
        assertNull(member(own.sa, "items", "orders"));
        assertFalse(own(own.node(), "orders"));
        assertNull(field(own.snapshots[2], "items"));
        Fixture platform = new Fixture(f -> {
            f.ordersIn(f.c);
            f.group.grid.orders.platformDrawn = true;
        });
        assertNull(field(platform.snapshots[2], "items"));
        assertFalse(own(platform.node(), "orders"));
        assertNull(member(platform.sa, "items", "orders"));
        assertSame(platform.requestPromise, call(field(platform.sa.controller, "form"), "changeOrders", "items",
                parse("{\"property\": \"price\", \"desc\": true}")));
        assertEquals(Boolean.FALSE, platform.userOrdersController().getDirection(column(platform.price)));
    }

    // an orders-only view beside a tree gets one list, grouped top down and named as its filters name properties, with
    // the captions of its columns now; the view of the tree's rows gets none
    public void testOrdersOfATreeAreProjectedOnlyWhereTheyArePlaced() {
        TreeFixture f = new TreeFixture(t -> {
            t.column(63, "rank", t.cat).caption = "Rank";
            GPropertyDraw price = t.column(64, "price", t.item);
            price.caption = "Price";
            price.captionReader = new GCaptionReader(64, t.item.ID);
            t.b().add(t.tree.orders);
        });
        f.projection.flush();
        JavaScriptObject data = field(f.sb.data, "t");
        assertNull(member(f.sa, "t", "orders"));
        JavaScriptObject properties = field(data, "orderProperties");
        assertEquals("cat.rank", text(at(properties, 0), "property"));
        assertEquals("item.price", text(at(properties, 1), "property"));
        assertEquals("Price", text(at(properties, 1), "caption"));
        GFormChanges header = f.page();
        put(header, byName(f.form, "price"), f.i15, 150);
        put(header, byName(f.form, "price").captionReader, GGroupObjectValue.EMPTY, "Unit price");
        f.apply(header);
        assertEquals("Unit price", text(at(field(field(f.sb.data, "t"), "orderProperties"), 1), "caption"));
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(column(byName(f.form, "price")), false);
        f.controllers.userOrders.get(f.item).updateOrders(f.item, orders);
        f.projection.flush();
        assertEquals("item.price", text(at(field(field(f.sb.data, "t"), "orders"), 0), "property"));
        assertFalse(own(field(f.data, "t"), "orders"));
        assertFalse(own(field(f.data, "t"), "orderProperties"));
        callChange(member(f.sb, "t", "orders"), parse("{\"property\": \"cat.rank\", \"desc\": false}"));
        f.projection.flush();
        assertEquals(2, length(field(field(f.sb.data, "t"), "orders")));
    }

    // the sortings the form hands their part - its own ORDERS in the first changes, then what the server reports - are
    // projected in priority order and in the ORDER operator's shape, replacing the ones before; the rows stay as they
    // are, and a value that changes leaves the sortings as they were
    public void testSortingsAreTheOnesTheFormHasNow() {
        Fixture f = new Fixture();
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>(); // as the form has them: true - ascending
        orders.put(column(f.quantity), false);
        orders.put(column(f.price), true);
        JavaScriptObject list = field(f.node(), "list");
        f.reportOrders(orders);
        f.projection.flush();
        JavaScriptObject sorted = field(f.node(), "orders");
        assertEquals(2, length(sorted));
        assertEquals("quantity", text(at(sorted, 0), "property"));
        assertTrue(flag(at(sorted, 0), "desc"));
        assertEquals("price", text(at(sorted, 1), "property"));
        assertFalse(flag(at(sorted, 1), "desc"));
        assertSame(list, field(f.node(), "list")); // the rows for the new order come from the server, separately
        f.setValue(f.price, f.one, 11); // a value changes, the sortings do not: the same array
        f.projection.flush();
        assertSame(sorted, field(f.node(), "orders"));
        f.reportOrders(new LinkedHashMap<>(orders)); // an echo leaves the same array too
        f.projection.flush();
        assertSame(sorted, field(f.node(), "orders"));

        LinkedHashMap<Column, Boolean> reordered = new LinkedHashMap<>();
        reordered.put(column(f.price), true);
        reordered.put(column(f.quantity), false);
        f.reportOrders(reordered); // only the priority changed
        f.projection.flush();
        assertEquals("price", text(at(field(f.node(), "orders"), 0), "property"));
        assertEquals(0, f.sortedCalls); // nothing the server reports goes back
        LinkedHashMap<Column, Boolean> next = new LinkedHashMap<>();
        next.put(column(f.price), false);
        f.reportOrders(next); // ... and the next list replaces them
        f.projection.flush();
        assertEquals(1, length(field(f.node(), "orders")));
        assertTrue(flag(at(field(f.node(), "orders"), 0), "desc"));
    }

    // A group's CUSTOM can be chosen at runtime. A panel property can share a column's EXTID
    // even though orders.change can name neither of them.
    public void testGroupCustomLeavesAmbiguousNamesOutOfOrders() {
        Fixture f = new Fixture(grid -> {
            grid.rowsByThePlatform();
            grid.panel.integrationSID = grid.price.integrationSID;
        });
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(column(f.price), false);
        f.reportOrders(orders);
        JavaScriptObject errors = spyConsoleErrors();
        try {
            GReactFormData.GroupViewState view = f.projection.addGroupView(f.group.grid, f.controllers.formController, data -> {}, rows -> null);
            JavaScriptObject node = view.getData();
            JavaScriptObject properties = field(node, "orderProperties");
            assertEquals(1, length(properties));
            assertEquals("quantity", text(at(properties, 0), "property"));
            assertEquals(0, length(field(node, "orders")));
            assertEquals(1, countMatching(errors, "drawn more than once"));
            JavaScriptObject member = field(view.controller, "orders");
            assertRefusal("'price' is drawn more than once", refusedChange(member, parse("{\"property\": \"price\", \"desc\": true}")));
            callChange(member, parse("[{\"property\": \"quantity\", \"desc\": false}]"));
            assertEquals(columns(f.price, f.quantity), new ArrayList<>(f.sorted.keySet()));
        } finally {
            restoreConsole(errors);
        }
    }

    // a sorting is named by the group's name of its property, wherever that is drawn - the panel property in b, one the
    // platform draws -, as a condition is, one on a property grouped in columns with its column's key; one on a
    // property no sorting can name - one with no name - is left out (and reported) rather than named by a name that
    // says nothing
    public void testASortingIsNamedByTheGroupsName() {
        Fixture f = Fixture.withPlatformProperties();
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(column(f.panel), true);
        orders.put(column(f.platformNamed), false);
        orders.put(column(f.platformUnnamed), true);
        orders.put(new Column(f.platformInColumns, f.one), true);
        orders.put(column(f.quantity), false);
        f.reportOrders(orders);
        f.projection.flush();
        JavaScriptObject sorted = field(f.node(), "orders");
        assertEquals(4, length(sorted));
        assertEquals("panel", text(at(sorted, 0), "property"));
        assertFalse(has(at(sorted, 0), "column"));
        assertEquals("platform", text(at(sorted, 1), "property"));
        assertTrue(flag(at(sorted, 1), "desc"));
        assertEquals("columns", text(at(sorted, 2), "property"));
        assertEquals(1.0, number(at(sorted, 2), "column"), 0.0);
        assertEquals("quantity", text(at(sorted, 3), "property"));
    }

    // ... and a view names one the same way: the group's property of that name, wherever it is drawn - the panel
    // property in b, one the platform draws -, with what it can be sorted by checked as for any other; a name the group
    // does not carry is refused; a property grouped in columns is sorted by one of its columns, which the sorting has
    // to name - as a member's call names one -, and one not in columns by none
    public void testASortingNamesThePropertyOfItsGroupWhereverItIsDrawn() {
        Fixture f = Fixture.withPlatformProperties();
        JavaScriptObject orders = field(field(f.sa.controller, "items"), "orders");
        assertSame(f.requestPromise, callChange(orders, parse("[{\"property\": \"panel\", \"desc\": true}, {\"property\": \"platform\", \"desc\": false}]")));
        assertEquals(columns(f.panel, f.platformNamed), new ArrayList<>(f.sorted.keySet()));
        assertEquals(Boolean.FALSE, f.sorted.get(column(f.panel)));
        String refused = refusedChange(orders, parse("{\"property\": \"nosuch\", \"desc\": true}"));
        assertTrue(refused, refused.contains("controller.items.orders.change(): unknown property 'nosuch' of object group 'items'"));
        refused = refusedChange(orders, parse("{\"property\": \"columns\", \"desc\": true}"));
        assertTrue(refused, refused.contains("controller.items.orders.change(): 'columns' is grouped in columns: name the column"));
        refused = refusedChange(orders, parse("{\"property\": \"columns\", \"column\": 5, \"desc\": true}"));
        assertTrue(refused, refused.contains("that is no column the form shows of it now"));
        refused = refusedChange(orders, parse("{\"property\": \"panel\", \"column\": 2, \"desc\": true}"));
        assertTrue(refused, refused.contains("'panel' is not grouped in columns, so there is no column to name"));
        assertEquals(1, f.sortedCalls);
        callChange(orders, parse("[{\"property\": \"columns\", \"column\": 2, \"desc\": true}, {\"property\": \"columns\", \"column\": \"1\", \"desc\": false}]"));
        assertEquals(Arrays.asList(new Column(f.platformInColumns, f.two), new Column(f.platformInColumns, f.one)), new ArrayList<>(f.sorted.keySet()));
        f.projection.flush();
        callChange(orders, field(f.node(), "orders")); // what a view reads it hands back
        assertEquals(Arrays.asList(new Column(f.platformInColumns, f.two), new Column(f.platformInColumns, f.one)), new ArrayList<>(f.sorted.keySet()));
        refused = refusedChange(orders, parse("[{\"property\": \"columns\", \"column\": 2, \"desc\": true}, {\"property\": \"columns\", \"column\": 2}]"));
        assertTrue(refused, refused.contains("'columns' is already in this list"));
    }
    // a refusal says its reason alone, as a view shows it to its user: nothing of the Java exception it is on the Java
    // side - "java.lang.RuntimeException: ", which a Java exception thrown into JS puts before its message - comes first
    public void testARefusalSaysItsReasonAlone() {
        Fixture f = Fixture.withPlatformProperties();
        JavaScriptObject orders = field(field(f.sa.controller, "items"), "orders");
        String refused = refusedChange(orders, parse("{\"property\": \"nosuch\", \"desc\": true}"));
        assertTrue(refused, refused.startsWith("controller.items.orders.change(): unknown property 'nosuch' of object group 'items'"));
    }
    // a member's exec() runs the property's change event with no value given, including where the platform asks for a
    // value before it runs - an input the client knows of in advance, of a data property or an action -: the call
    // reaches the form (where GFormController.asyncInput with no cell falls back to the server, which opens InputDialog)
    public void testAnExecOfAPropertyOrActionThatAsksForAValueRunsIt() {
        Fixture f = new Fixture(r -> {
            asksForAString(r.single); // single = DATA STRING (): its change, an input of a string
            asksForAString(r.panel); // ... and an action that asks for a string first, INPUT s = STRING DO ...
            r.panel.valueType = GActionType.instance;
        });
        assertNull(refusedWith(member(f.sa, null, "single"), "exec", null));
        assertNull(refusedWith(member(f.sb, "items", "panel"), "exec", null));
        assertEquals(Arrays.asList("cell single@", "cell panel@"), f.edits);
        assertEquals(Arrays.asList(PValue.UNDEFINED, PValue.UNDEFINED), f.sent);

        f.single.asyncExecMap = new HashMap<>(); // its change asks for nothing in advance - an ON CHANGE of its own, say
        assertNull(refusedWith(member(f.sa, null, "single"), "exec", null));
        assertEquals(Arrays.asList("cell single@", "cell panel@", "cell single@"), f.edits);
    }
    private static void asksForAString(GPropertyDraw property) {
        property.asyncExecMap = new HashMap<>();
        property.asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncInput(new GStringType(GExtInt.UNLIMITED, false, false), false, null, null, null));
    }
    // the one column of a property not in COLUMNS, which a sorting names by the property alone
    private static Column column(GPropertyDraw property) {
        return new Column(property, GGroupObjectValue.EMPTY);
    }
    private static GOrders orders(GGridProperty table) {
        GOrders orders = new GOrders();
        orders.ID = table.ID + 1000;
        orders.sID = "ORDERS(" + table.sID + ")";
        return orders;
    }

    // whether a user may NOT sort by a property (the design's noSort) is said once, by what a sorting can be on: the
    // list leaves out a column and a panel property alike, and no entry repeats it - neither of a column, nor of a
    // panel property, nor of a property of the empty group, which no sorting can name
    public void testWhatASortingCanBeOnSaysWhetherAPropertyCanBeSortedBy() {
        Fixture f = new Fixture(r -> { r.quantity.noSort = true; r.panel.noSort = true; r.single.noSort = true; }); // a design that says not to sort by it
        JavaScriptObject properties = field(f.node(), "orderProperties");
        assertEquals(1, length(properties));
        assertEquals("price", text(at(properties, 0), "property"));
        assertEquals("undefined", typeOf(field(f.node(), "quantity"), "noSort"));
        assertEquals("undefined", typeOf(field(field(f.snapshots[1], "items"), "panel"), "noSort"));
        assertEquals("undefined", typeOf(field(f.data(), "single"), "noSort"));
    }
    private static native String typeOf(JavaScriptObject object, String name) /*-{ return typeof object[name]; }-*/;

    // whether the form marks a property as required (the design's notNull, NONULL), as the platform marks its column's
    // header and its field: the entry says so - a column's and a property's of the empty group -, one not marked says
    // nothing
    public void testAPropertySaysWhetherTheFormMarksItAsRequired() {
        Fixture f = new Fixture(r -> { r.quantity.notNull = true; r.single.notNull = true; });
        assertTrue(flag(field(f.node(), "quantity"), "notNull"));
        assertTrue(flag(field(f.data(), "single"), "notNull"));
        assertEquals("undefined", typeOf(field(f.node(), "price"), "notNull"));
    }

    // whether a change of a property asks the user first, and with what (CONFIRM, the design's askConfirm): the
    // platform's own editor and button ask, a view's call does not, so the view is told - an entry that asks says the
    // question, one that asks nothing says nothing; a property of the empty group too
    public void testAPropertySaysWhetherItsChangeAsksFirst() {
        Fixture f = new Fixture(r -> {
            r.quantity.askConfirm = true; r.quantity.askConfirmMessage = "Change the quantity?";
            r.single.askConfirm = true; r.single.askConfirmMessage = "Change it?";
        });
        assertEquals("Change the quantity?", text(field(f.node(), "quantity"), "askConfirm"));
        assertEquals("undefined", typeOf(field(f.node(), "quantity"), "askConfirmMessage"));
        assertEquals("undefined", typeOf(field(f.node(), "price"), "askConfirm"));
        assertEquals("Change it?", text(field(f.data(), "single"), "askConfirm"));
    }

    // the class of a property's value, as the language spells it (N116, G1): `valueType` beside `type`, where the server
    // names one - an action has none; and the value written and read as the platform's grid writes and reads it, by the
    // type the cell is drawn by and the cell's pattern: format / parse of the member, an empty text none, a text that is
    // no value of the type refused, and so is a file, which the grid shows as no text (its renderer cannot write one)
    public void testAPropertySaysItsValueClassAndFormatsAndParsesAsTheGrid() {
        Fixture f = new Fixture(r -> {
            GPropertyDraw amount = r.property(79, "amount", r.group, true, r.a);
            amount.cellType = amount.valueType = amount.externalChangeType = new GNumericType(new GExtInt(14), new GExtInt(2));
            amount.valueClassName = "NUMERIC[14,2]";
            amount.pattern = "#,##0.00";
            GPropertyDraw doc = r.property(80, "doc", r.group, true, r.a);
            doc.cellType = doc.valueType = new GCustomStaticFormatFileType();
        });
        assertEquals("NUMERIC[14,2]", text(field(f.node(), "amount"), "valueType"));
        assertEquals("undefined", typeOf(field(f.node(), "quantity"), "valueType"));
        JavaScriptObject amount = member(f.sa, "items", "amount");
        assertEquals("1,234.50", format(amount, 1234.5));
        assertEquals(1234.5, parseNumber(amount, "1,234.50"));
        assertTrue(parsesToNull(amount, ""));
        assertEquals("controller.items.amount.parse(): '1x2' is not a value of 'amount' (NUMERIC[14,2])", refusedWith(amount, "parse", "1x2"));
        assertEquals("controller.items.doc.format(): 'doc' is a file, which has no text to format",
                refusedWith(member(f.sa, "items", "doc"), "format", "https://host/files/doc.txt"));
    }
    private static native String format(JavaScriptObject member, double value) /*-{ return member.format(value); }-*/;
    private static native double parseNumber(JavaScriptObject member, String text) /*-{ return member.parse(text); }-*/;
    private static native boolean parsesToNull(JavaScriptObject member, String text) /*-{ return member.parse(text) === null; }-*/;

    // a column's layout in the platform's grid (N116, G2): its width as a CSS length, always; its flex only where it
    // takes a share of the free width; sticky only where it stays in sight; its value's alignment only where it is not
    // the start; focusable only where the grid's keys skip it - a column's alone, a panel property's entry has none of them.
    // A column the platform draws in each row has its layout too, but for focusable: the view lays out the cell its
    // renderer is placed in, and no key of the view stops on it
    public void testAColumnSaysItsLayoutInThePlatformsGrid() {
        GPropertyDraw[] placed = new GPropertyDraw[1];
        Fixture f = new Fixture(r -> {
            r.price.setFlex(2); r.price.sticky = true; r.price.valueAlignmentHorz = GFlexAlignment.END;
            r.quantity.focusable = false;
            placed[0] = r.property(44, "memo", r.group, true, r.a);
            placed[0].platformDrawn = true;
            placed[0].setFlex(3); placed[0].sticky = true; placed[0].valueAlignmentHorz = GFlexAlignment.CENTER;
            placed[0].focusable = false;
        });
        JavaScriptObject memo = field(f.node(), "memo");
        assertEquals("string", typeOf(memo, "width"));
        assertEquals(3.0, number(memo, "flex"));
        assertTrue(flag(memo, "sticky"));
        assertEquals("center", text(memo, "align"));
        assertEquals("undefined", typeOf(memo, "focusable"));
        JavaScriptObject price = field(f.node(), "price"), quantity = field(f.node(), "quantity");
        assertEquals("string", typeOf(price, "width"));
        assertEquals(2.0, number(price, "flex"));
        assertTrue(flag(price, "sticky"));
        assertEquals("end", text(price, "align"));
        assertEquals("undefined", typeOf(price, "focusable"));
        assertEquals("undefined", typeOf(quantity, "flex"));
        assertEquals("undefined", typeOf(quantity, "sticky"));
        assertEquals("undefined", typeOf(quantity, "align"));
        assertTrue(isFalseField(quantity, "focusable"));
        assertEquals("undefined", typeOf(field(field(f.snapshots[1], "items"), "panel"), "width"));
    }

    // a column's width is measured as the platform's table measures it (GGridPropertyTable.getColumnBaseWidth): in the
    // design font of the table that draws the rows - the grid's, the tree's - where the property has none of its own.
    // Of a type whose width is the size of the font it is measured in: the test's browser measures no text
    public void testAColumnsWidthIsMeasuredInTheFontOfTheTableThatDrawsItsRows() {
        GType byFont = new GIntegerType() {
            @Override
            public GSize getValueWidth(GFont font, GPropertyDraw propertyDraw, boolean needNotNull, boolean globalCaptionIsDrawn) {
                return GSize.getValueSize(font != null ? font.size : 1);
            }
        };
        GFont font = new GFont("serif", 30, false, false);
        String measured = GSize.getValueSize(30).getString();
        Fixture f = new Fixture(r -> {
            r.group.grid.font = font;
            r.price.valueType = byFont; r.price.valueWidth = -1;
        });
        assertEquals(measured, text(field(f.node(), "price"), "width"));

        TreeFixture t = new TreeFixture(r -> {
            r.tree.font = font;
            GPropertyDraw price = r.column(64, "price", r.item);
            price.valueType = byFont; price.valueWidth = -1;
        });
        t.projection.flush();
        assertEquals(measured, text(field(field(t.data, "item"), "price"), "width"));
    }

    // what a change of a property is (N116, G3): `change` - a value given ('input'), typed against a list ('list'), the
    // change run with none ('exec', including an action that asks a value first, which exec() asks in the input
    // dialog), none where it has no change -, the events of its context menu as `contextMenu` - the platform's own
    // group change and object edit among them where its menu has them, and an event that asks a value first -, and
    // exec's `event`: 'change' or one of the menu, each sent as its event; any other refused, naming what it has. And
    // `changeType`, the kind of the value change() takes where the property's value is of another - an object's name
    // changed by its id -: none of an action, whose member takes no value (GFormState gives it for changeProperty)
    public void testAPropertySaysWhatItsChangeIsAndExecRunsItsOtherEvents() {
        GPropertyDraw[] extra = new GPropertyDraw[3];
        Fixture f = new Fixture(r -> {
            GStringType string = new GStringType(GExtInt.UNLIMITED, false, false);
            r.price.hasChangeAction = true;
            r.price.cellType = r.price.externalChangeType = GIntegerType.instance; // a value given, as the server sends it
            r.price.asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncInput(string, false, null, null, null));
            r.quantity.hasChangeAction = true;
            r.quantity.cellType = r.quantity.externalChangeType = GIntegerType.instance;
            r.quantity.asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncInput(string, false,
                    new GInputList(GCompletionType.STRICT, GCompare.CONTAINS), null, null));
            LinkedHashMap<String, String> menu = new LinkedHashMap<>(); // as the server gives a list property's
            menu.put(GEditBindingMap.GROUP_CHANGE, "Change for all");
            menu.put(GEditBindingMap.EDIT_OBJECT, "Edit object");
            menu.put("menuAction", "Menu action");
            menu.put("rename", "Rename"); // a context action that asks a value first
            r.quantity.asyncExecMap.put("rename", new GAsyncInput(string, false, null, null, null));
            r.quantity.editBindingMap = new GEditBindingMap(new HashMap<>(), menu, null);
            r.single.hasChangeAction = true;
            r.single.asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncOpenForm());
            r.panel.hasChangeAction = true;
            extra[0] = r.property(81, "note", r.group, true, r.a); // WAIT: no asyncs sent, a value given all the same
            extra[0].hasChangeAction = true;
            extra[0].cellType = extra[0].externalChangeType = GIntegerType.instance;
            extra[1] = r.property(82, "ask", r.group, true, r.a); // an action that asks a value first: exec() runs it
            extra[1].valueType = extra[1].cellType = GActionType.instance;
            extra[1].hasChangeAction = true;
            extra[1].externalChangeType = string;
            extra[1].asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncInput(string, false, null, null, null));
            extra[2] = r.property(83, "customer", r.group, true, r.a); // an object's name, changed by its id
            extra[2].hasChangeAction = true;
            extra[2].valueType = extra[2].cellType = string;
            extra[2].externalChangeType = GLongType.instance;
        });
        assertEquals("number", text(field(f.node(), "customer"), "changeType"));
        assertEquals("undefined", typeOf(field(f.node(), "price"), "changeType")); // changed by a value of its kind
        assertEquals("undefined", typeOf(field(f.node(), "ask"), "changeType")); // no member call passes a value to an action
        assertEquals("input", text(field(f.node(), "price"), "change"));
        assertEquals("list", text(field(f.node(), "quantity"), "change"));
        assertEquals("input", text(field(f.node(), "note"), "change"));
        assertEquals("exec", text(field(f.node(), "ask"), "change"));
        assertEquals("exec", text(field(f.data(), "single"), "change"));
        assertEquals("exec", text(field(field(f.snapshots[1], "items"), "panel"), "change"));
        assertEquals("undefined", typeOf(field(f.node(), "price"), "contextMenu"));
        JavaScriptObject menu = field(field(f.node(), "quantity"), "contextMenu");
        assertEquals(4, length(menu));
        assertEquals("groupChange", text(at(menu, 0), "event"));
        assertEquals("menuAction", text(at(menu, 2), "event"));
        assertEquals("Menu action", text(at(menu, 2), "caption"));
        assertEquals("rename", text(at(menu, 3), "event"));
        assertEquals("Rename", text(at(menu, 3), "caption"));
        JavaScriptObject entry = field(f.node(), "quantity"); // made once: the same array in every snapshot
        call(field(field(f.sa.controller, "items"), "properties"), "change", "quantity");
        f.projection.flush();
        assertNotSame(entry, field(f.node(), "quantity")); // the entry rebuilt - it is the current column now
        assertSame(menu, field(field(f.node(), "quantity"), "contextMenu"));

        GFormChanges shown = new GFormChanges(); put(shown, extra[1], f.one, true); f.apply(shown);
        int beforeAsk = f.edits.size();
        assertNull(refusedWith(member(f.sa, "items", "ask"), "exec", null));
        assertTrue(f.edits.get(beforeAsk), f.edits.get(beforeAsk).startsWith("cell ask@"));

        JavaScriptObject quantity = member(f.sa, "items", "quantity");
        for (String event : new String[] {"groupChange", "editObject", "menuAction", "rename"}) {
            int before = f.edits.size();
            execWith(quantity, parse("{\"event\": \"" + event + "\"}"));
            assertTrue(f.edits.get(before), f.edits.get(before).startsWith("cell quantity " + event + "@"));
        }
        assertEquals("controller.items.quantity.exec(): 'quantity' has no event 'nope': it has 'change' and the events of its 'contextMenu'",
                refusedWith(quantity, "exec", null, parse("{\"event\": \"nope\"}")));
        assertEquals("controller.items.quantity.exec(): unknown field 'row'; the options has event",
                refusedWith(quantity, "exec", null, parse("{\"row\": 1}")));
        // a property whose menu has no group change
        assertEquals("controller.single.exec(): 'single' has no event 'groupChange': it has 'change' and the events of its 'contextMenu'",
                refusedWith(member(f.sa, null, "single"), "exec", null, parse("{\"event\": \"groupChange\"}")));
    }
    private static native void execWith(JavaScriptObject member, JavaScriptObject options) /*-{ member.exec(null, options); }-*/;

    // ===== A SELECTION a view draws (N32): its cell holds the options, as the platform's element gets them - each
    // option's view, the object it is, whether it is picked -, and its entry gives them as `select`, each by its key -
    // the object's id -, its value - the view - and `selected` while picked; of one value the value picked is `value`,
    // the property's own; a call changes it by what is picked, sent as the platform's element sends a pick
    private static final String STATUS_OPTIONS = "[{\"name\": \"New\", \"objects\": {\"obj2\": 581}, \"selected\": true},"
            + " {\"name\": \"Done\", \"objects\": {\"obj2\": 583}}, {\"name\": \"Lost\", \"objects\": {\"obj2\": 584}}]";
    private static final String TAG_OPTIONS = "[{\"name\": \"red\", \"objects\": {\"obj2\": 575}, \"selected\": true},"
            + " {\"name\": \"green\", \"objects\": {\"obj2\": 576}}, {\"name\": \"blue\", \"objects\": {\"obj2\": 577}}]";
    private static GFormChanges cell(GPropertyDraw property, GGroupObjectValue key, String value) {
        GFormChanges changes = new GFormChanges();
        put(changes, property, key, value);
        return changes;
    }
    private static String json(PValue value) {
        return value == null ? null : PValue.getStringValue(value);
    }
    // the options of a selection's entry: the list of its select
    private static JavaScriptObject options(JavaScriptObject entry) {
        return field(field(entry, "select"), "list");
    }

    public void testASelectionGivesItsOptionsAndTheValuePicked() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS));
        JavaScriptObject status = field(f.node(), "status");
        JavaScriptObject select = options(status);
        assertEquals(3, length(select));
        assertEquals(581.0, number(at(select, 0), "key"), 0.0);
        assertEquals("New", text(at(select, 0), "value"));
        assertTrue(flag(at(select, 0), "selected"));
        assertEquals(583.0, number(at(select, 1), "key"), 0.0);
        assertEquals("Done", text(at(select, 1), "value"));
        assertFalse(own(at(select, 1), "selected")); // an attribute absent while false
        assertEquals("New", text(status, "value")); // the property's own value: the view of the option picked
        assertFalse(own(field(status, "select"), "multi")); // what SELECT adds is one field: its list, and what it is
        assertFalse(own(field(status, "select"), "notNull"));
        assertFalse(own(status, "selectType")); // how it is drawn is the view's own
        assertEquals("string", text(status, "type")); // the value's kind, not the cell's JSON
        // nothing picked: no option says so, and the value is null
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS.replace(", \"selected\": true", "")));
        assertTrue(noValue(field(f.node(), "status")));
        assertFalse(own(at(options(field(f.node(), "status")), 0), "selected"));
    }

    // ... of one value the view of the option picked, the first where several are: an explicit change taking the option's
    // view picks every option of that view
    public void testOneValueIsTheViewOfTheFirstOptionPicked() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, true, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, "[{\"name\": \"Done\", \"objects\": {\"obj2\": 583}, \"selected\": true},"
                + " {\"name\": \"Done\", \"objects\": {\"obj2\": 584}, \"selected\": true}]"));
        assertEquals("Done", text(field(f.node(), "status"), "value"));
    }

    // ... a text, whatever its options are shown by - a date as the server sends it, a number -, as the platform's
    // element shows them, and its type says so
    public void testASelectionIsGivenItsViewsAsText() {
        Fixture f = new Fixture(r -> {
            r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null));
            r.status.valueType = GDateType.instance;
        });
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, "[{\"name\": \"2026-01-02\", \"objects\": {\"obj2\": 581}, \"selected\": true},"
                + " {\"name\": 5, \"objects\": {\"obj2\": 582}}]"));
        assertEquals("string", text(field(f.node(), "status"), "type"));
        assertEquals("2026-01-02", text(field(f.node(), "status"), "value"));
        assertEquals("string", typeOf(at(options(field(f.node(), "status")), 1), "value"));
        // ... and a value names an option by that text
        JavaScriptObject member = member(f.sa, "items", "status");
        assertRefusal("'status' has no option 5", refusedChange(member, parse("5")));
        callChange(member, "5");
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":582},\"value\":true}", json(f.sent.get(0)));
    }

    // ... of several values: the options checked, and their values, in the list's order, joined by the separator its
    // select says too - the property's own value, of a GROUP CONCAT of them -, null with none checked
    public void testASelectionOfSeveralValuesHasItsOptionsCheckedJoined() {
        Fixture f = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", ")));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, TAG_OPTIONS.replace("\"obj2\": 577}", "\"obj2\": 577}, \"selected\": true")));
        JavaScriptObject tags = field(f.node(), "tags");
        assertTrue(flag(field(tags, "select"), "multi"));
        assertEquals(", ", text(field(tags, "select"), "separator"));
        assertEquals("red, blue", text(tags, "value"));
        assertTrue(flag(at(options(tags), 0), "selected"));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, TAG_OPTIONS.replace(", \"selected\": true", "")));
        assertTrue(noValue(field(f.node(), "tags")));
        // an option with no view checked is left out of the value, as its GROUP CONCAT leaves it out
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, "[{\"objects\": {\"obj2\": 578}, \"selected\": true},"
                + " {\"name\": \"red\", \"objects\": {\"obj2\": 575}, \"selected\": true}]"));
        assertEquals("red", text(field(f.node(), "tags"), "value"));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, "[{\"objects\": {\"obj2\": 578}, \"selected\": true}]"));
        assertTrue(noValue(field(f.node(), "tags")));
    }

    // ... their value given back as the view is given it - the values joined by the separator -: the options it names
    // checked from now on, the others unchecked; none for null or an empty value
    public void testSeveralValuesAreChangedByTheirValue() {
        Fixture f = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", ")));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, TAG_OPTIONS));
        JavaScriptObject member = member(f.sa, "items", "tags");
        callChange(member, "blue, green");
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":576},\"value\":true}", json(f.sent.get(0)));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":577},\"value\":true}", json(f.sent.get(1)));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":575},\"value\":null}", json(f.sent.get(2)));
        callChange(member, null);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":575},\"value\":null}", json(f.sent.get(3)));
        callChange(member, "");
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":575},\"value\":null}", json(f.sent.get(4)));
        assertRefusal("'tags' has no option \"yellow\"", refusedChange(member, "red, yellow"));
        assertEquals(5, f.sent.size());
    }

    // ... but not split where it splits more ways than one - a view with the separator in it, or one that joins with it at
    // its edge: the parts could name other options - the array names them
    public void testSeveralValuesWithTheSeparatorInAViewAreNotSplit() {
        Fixture f = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", ")));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, "[{\"name\": \"red, blue\", \"objects\": {\"obj2\": 1}},"
                + " {\"name\": \"red\", \"objects\": {\"obj2\": 2}}, {\"name\": \"blue\", \"objects\": {\"obj2\": 3}}]"));
        JavaScriptObject member = member(f.sa, "items", "tags");
        assertRefusal("the views of the options of 'tags' do not split back", refusedChange(member, "red, blue"));
        assertEquals(0, f.sent.size());
        callChange(member, parse("[\"red, blue\"]"));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":1},\"value\":true}", json(f.sent.get(0)));
        // 'a|' and 'b' joined by '||' are 'a|||b' - and so are 'a' and '|b'
        Fixture g = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, "||")));
        g.apply(cell(g.tags, GGroupObjectValue.EMPTY, "[{\"name\": \"a|\", \"objects\": {\"obj2\": 1}}, {\"name\": \"b\", \"objects\": {\"obj2\": 2}},"
                + " {\"name\": \"a\", \"objects\": {\"obj2\": 3}}, {\"name\": \"|b\", \"objects\": {\"obj2\": 4}}]"));
        assertRefusal("the views of the options of 'tags' do not split back", refusedChange(member(g.sa, "items", "tags"), "a|||b"));
        assertEquals(0, g.sent.size());
        callChange(member, ""); // an empty value clears all the same: nothing to split
        assertEquals(1, f.sent.size()); // none was checked, so nothing changes
    }

    // a pick is the change of the cell the platform's element sends - the option by its object, picked or no longer -,
    // sent as it is, the cell showing the options with it picked meanwhile; an option named by its value or by itself
    public void testAPickIsTheChangeThePlatformsElementSends() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS));
        JavaScriptObject member = member(f.sa, "items", "status");
        f.edits.clear();
        callChange(member, "Done");
        assertEquals(Arrays.asList("cell status@"), f.edits); // one change, in no batch
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":583},\"value\":true}", json(f.sent.get(0)));
        assertEquals("[{\"name\":\"New\",\"objects\":{\"obj2\":581}},{\"name\":\"Done\",\"objects\":{\"obj2\":583},\"selected\":true},"
                + "{\"name\":\"Lost\",\"objects\":{\"obj2\":584}}]", json(f.shownAs.get(0)));
        assertEquals(GGroupObjectValue.EMPTY, f.changed); // a panel property: the current object
        callChange(member, at(options(field(f.node(), "status")), 2)); // the option itself
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":584},\"value\":true}", json(f.sent.get(1)));
        callChange(member, null); // cleared: the option picked, no longer
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":581},\"value\":null}", json(f.sent.get(2)));
        assertRefusal("'status' has no option \"Gone\"", refusedChange(member, "Gone"));
        callChange(member, "New"); // the option picked: nothing changes, nothing is sent
        assertEquals(3, f.sent.size());
    }

    // an option of one value - an element of `select.list`, its key and its view - is named by its key, as a value by its
    // view: picked, the change made of its objects, the cell showing it picked, it alone; the option picked already
    // changes nothing, and objects alone, which name no option, are refused
    public void testAnOptionIsPickedByItsKey() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS));
        JavaScriptObject member = member(f.sa, "items", "status"), select = options(field(f.node(), "status"));
        assertFalse(own(at(select, 1), "objects"));
        callChange(member, at(select, 0)); // New, picked already
        assertEquals(0, f.sent.size());
        f.edits.clear();
        callChange(member, at(select, 2)); // Lost
        assertEquals(Arrays.asList("cell status@"), f.edits);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":584},\"value\":true}", json(f.sent.get(0)));
        assertEquals("[{\"name\":\"New\",\"objects\":{\"obj2\":581}},{\"name\":\"Done\",\"objects\":{\"obj2\":583}},"
                + "{\"name\":\"Lost\",\"objects\":{\"obj2\":584},\"selected\":true}]", json(f.shownAs.get(0)));
        callChange(member, parse("{\"key\": 583}")); // Done, by its key alone
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":583},\"value\":true}", json(f.sent.get(1)));
        assertRefusal("'status' has no option", refusedChange(member, parse("{\"objects\": {\"obj2\": 584}}")));
        assertEquals(2, f.sent.size());
    }

    // ... of several values, an option alone is checked or unchecked - one change, in no batch -: the opposite of what the
    // cell shows now, a pick not answered yet included, and not of what the view was given, which may be behind it
    public void testAnOptionOfSeveralValuesIsToggledAgainstTheCell() {
        Fixture f = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", ")));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, TAG_OPTIONS));
        JavaScriptObject member = member(f.sa, "items", "tags"), select = options(field(f.node(), "tags"));
        JavaScriptObject green = at(select, 1);
        f.edits.clear();
        callChange(member, green); // unchecked: checked
        assertEquals(Arrays.asList("cell tags@"), f.edits);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":576},\"value\":true}", json(f.sent.get(0)));
        assertEquals("[{\"name\":\"red\",\"objects\":{\"obj2\":575},\"selected\":true},{\"name\":\"green\",\"objects\":{\"obj2\":576},\"selected\":true},"
                + "{\"name\":\"blue\",\"objects\":{\"obj2\":577}}]", json(f.shownAs.get(0)));
        // the cell shows the pick (GFormController.setLoadingValueAt): the same option, as the view was given it before
        // the pick, unchecks it now
        f.controller(f.tags).setLoadingValueAt(f.tags, GGroupObjectValue.EMPTY, f.shownAs.get(0));
        callChange(member, green);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":576},\"value\":null}", json(f.sent.get(1)));
        callChange(member, at(select, 0)); // red, checked: unchecked
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":575},\"value\":null}", json(f.sent.get(2)));
        assertRefusal("'tags' is a selection of several values", refusedChange(member, parse("5"))); // neither a value nor an option
        assertRefusal("'tags' has no option {\"key\":999}", refusedChange(member, parse("{\"key\": 999}"))); // an option it has not
        assertEquals(3, f.sent.size());
    }

    // ... shown at once: what the cell is shown as meanwhile is the options with the pick - the form puts it on the
    // cell (GFormController.setLoadingValueAt) -, the value picked with them
    public void testAPickIsShownAtOnce() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS));
        callChange(member(f.sa, "items", "status"), "Lost");
        f.controller(f.status).setLoadingValueAt(f.status, GGroupObjectValue.EMPTY, f.shownAs.get(0));
        f.projection.flush();
        JavaScriptObject status = field(f.node(), "status");
        assertEquals("Lost", text(status, "value"));
        assertTrue(flag(at(options(status), 2), "selected"));
        assertFalse(own(at(options(status), 0), "selected"));
        assertTrue(flag(status, "loading"));
        // a second pick goes from what is shown: the pick before included
        callChange(member(f.sa, "items", "status"), null);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":584},\"value\":null}", json(f.sent.get(1)));
    }

    // an option is named by one value only: several options of a value are named by themselves; and one that has to
    // have a value is not cleared
    public void testAPickNamesOneOption() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, true, false, false, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS.replace("Lost", "Done")));
        JavaScriptObject member = member(f.sa, "items", "status");
        assertTrue(flag(field(field(f.node(), "status"), "select"), "notNull"));
        assertRefusal("several options of 'status' have the value \"Done\": pass the option itself",
                refusedChange(member, "Done"));
        assertRefusal("'status' has to have a value", refusedChange(member, null));
        assertEquals(0, f.sent.size());
        callChange(member, at(options(field(f.node(), "status")), 2));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":584},\"value\":true}", json(f.sent.get(0)));
    }

    // several values: the options checked from now on, a pick each in one batch - the checks before the unchecks
    public void testSeveralValuesArePickedInOneBatch() {
        Fixture f = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", ")));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, TAG_OPTIONS));
        JavaScriptObject member = member(f.sa, "items", "tags");
        f.edits.clear();
        callChange(member, parse("[\"blue\", \"green\"]"));
        assertEquals(Arrays.asList("batch", "cell tags@", "cell tags@", "cell tags@", "sent"), f.edits);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":576},\"value\":true}", json(f.sent.get(0)));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":577},\"value\":true}", json(f.sent.get(1)));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":575},\"value\":null}", json(f.sent.get(2)));
        assertEquals("[{\"name\":\"red\",\"objects\":{\"obj2\":575}},{\"name\":\"green\",\"objects\":{\"obj2\":576},\"selected\":true},"
                + "{\"name\":\"blue\",\"objects\":{\"obj2\":577},\"selected\":true}]", json(f.shownAs.get(2)));
        assertEquals(json(f.shownAs.get(2)), json(f.shownAs.get(0))); // each pick of the batch shows them as after all of them
        assertRefusal("'tags' is a selection of several values", refusedChange(member, parse("5")));
        JavaScriptObject select = options(field(f.node(), "tags"));
        callChange(member, pair(at(select, 0), at(select, 2))); // the options themselves: red stays, blue checked
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":577},\"value\":true}", json(f.sent.get(3)));
        f.sent.subList(3, f.sent.size()).clear();
        callChange(member, parse("[]")); // none checked: the one checked, unchecked
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":575},\"value\":null}", json(f.sent.get(3)));
        assertEquals(4, f.sent.size());
    }

    // an option of a selection over a group by several objects is those objects: keyed by them all, the JSON of their
    // ids, and named by that key - two options sharing one of their objects are two options
    public void testAnOptionOfSeveralObjectsIsKeyedByThemAll() {
        Fixture f = new Fixture(r -> r.tags = r.selection(28, "tags", false, new GSelect(true, false, false, false, ", ")));
        f.apply(cell(f.tags, GGroupObjectValue.EMPTY, "[{\"name\": \"a\", \"objects\": {\"obj2\": 1, \"obj3\": 5}},"
                + " {\"name\": \"b\", \"objects\": {\"obj2\": 2, \"obj3\": 5}, \"selected\": true}]"));
        JavaScriptObject select = options(field(f.node(), "tags"));
        assertEquals("[1,5]", text(at(select, 0), "key"));
        assertEquals("[2,5]", text(at(select, 1), "key"));
        callChange(member(f.sa, "items", "tags"), parse("[{\"key\": \"[1,5]\"}]"));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":1,\"obj3\":5},\"value\":true}", json(f.sent.get(0)));
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":2,\"obj3\":5},\"value\":null}", json(f.sent.get(1)));
    }

    // a column's options are its cell's, each row's own, and a pick names the row as any change of a column does
    public void testAColumnSelectionIsEachRows() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", true, new GSelect(false, false, false, false, null)));
        GFormChanges changes = cell(f.status, f.one, STATUS_OPTIONS);
        put(changes, f.status, f.two, STATUS_OPTIONS.replace(", \"selected\": true", ""));
        f.apply(changes);
        assertEquals("New", text(field(f.row("1"), "status"), "value"));
        assertTrue(noValue(field(f.row("2"), "status")));
        assertEquals(3, length(options(field(f.row("2"), "status"))));
        assertNull(refusedChange(member(f.sa, "items", "status"), "Done", f.row("2")));
        assertEquals(f.two, f.changed);
        assertEquals("{\"property\":\"selected\",\"objects\":{\"obj2\":583},\"value\":true}", json(f.sent.get(0)));
    }

    // ... and with no current row, a call naming no row is refused: there is no cell to pick in
    public void testAColumnSelectionWithNoCurrentRowNamesTheRow() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", true, new GSelect(false, false, false, false, null)));
        f.apply(cell(f.status, f.one, STATUS_OPTIONS));
        f.controller(f.group).changeCurrentKey(null);
        assertRefusal("'items' has no current row", refusedChange(member(f.sa, "items", "status"), "Done"));
        assertEquals(0, f.sent.size());
    }

    // ... and a cell that holds no options: none is named, and clearing sends nothing
    public void testASelectionWithNoOptionsPicksNone() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, null));
        JavaScriptObject member = member(f.sa, "items", "status");
        assertEquals(0, length(options(field(f.node(), "status"))));
        assertRefusal("'status' has no option \"Done\"", refusedChange(member, "Done"));
        callChange(member, null);
        assertEquals(0, f.sent.size());
    }

    // exec() of a selection whose change asks no value ahead runs its change event as any property's exec() does - one
    // change, with no value, sent as it is -, not a pick
    public void testExecOfASelectionIsNoPick() {
        Fixture f = new Fixture(r -> {
            r.status = r.selection(27, "status", false, new GSelect(false, false, false, false, null));
            r.status.asyncExecMap = new HashMap<>(); // its change - the pick - asks for nothing in advance
        });
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS));
        f.edits.clear();
        assertNull(refusedWith(member(f.sa, "items", "status"), "exec", null));
        assertEquals(Arrays.asList("cell status@"), f.edits);
        assertSame(PValue.UNDEFINED, f.sent.get(0));
    }

    // where an explicit change takes the option's view - an INPUT with a list -, a pick sends that view as text, as the
    // platform's element does (an option with no view: an empty one, not the null that clears), and clearing sends none
    public void testAPickOfAnInputSendsTheOptionsView() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, true, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, STATUS_OPTIONS.replace("{\"name\": \"Lost\", ", "{")));
        JavaScriptObject member = member(f.sa, "items", "status");
        callChange(member, "Done");
        assertEquals("Done", json(f.sent.get(0)));
        callChange(member, null);
        assertNull(f.sent.get(1));
        callChange(member, at(options(field(f.node(), "status")), 2)); // the option with no view
        assertEquals("", json(f.sent.get(2)));
    }

    // ... and an explicit change taking the option's view picks every option of that view: one of them picked again
    // changes nothing - the others are no uncheck that would clear the value -, and a pick sends the view the cell has
    // for the option named, not one the call carries
    public void testAnInputsOptionPickedAgainSendsNothing() {
        Fixture f = new Fixture(r -> r.status = r.selection(27, "status", false, new GSelect(false, false, false, true, null)));
        f.apply(cell(f.status, GGroupObjectValue.EMPTY, "[{\"name\": \"Done\", \"objects\": {\"obj2\": 583}, \"selected\": true},"
                + " {\"name\": \"Done\", \"objects\": {\"obj2\": 584}, \"selected\": true}, {\"name\": \"Lost\", \"objects\": {\"obj2\": 585}}]"));
        JavaScriptObject member = member(f.sa, "items", "status");
        callChange(member, at(options(field(f.node(), "status")), 0));
        assertEquals(0, f.sent.size());
        callChange(member, parse("{\"key\": 585, \"value\": \"Gone\"}"));
        assertEquals("Lost", json(f.sent.get(0)));
        assertEquals(1, f.sent.size());
    }

    // Resolve each property in its group, convert desc to ascending and preserve priority.
    public void testSortingsAreChangedThroughTheMember() {
        Fixture f = new Fixture();
        JavaScriptObject orders = field(field(f.sa.controller, "items"), "orders");
        callChange(orders, parse("{\"property\": \"price\", \"desc\": true}")); // one, merged into none
        assertEquals(columns(f.price), new ArrayList<>(f.sorted.keySet()));
        assertEquals(Boolean.FALSE, f.sorted.get(column(f.price)));
        callChange(orders, parse("[{\"property\": \"quantity\"}, {\"property\": \"price\", \"desc\": false}]"));
        assertEquals(columns(f.price), new ArrayList<>(f.sorted.keySet())); // an order with no `desc` is none
        assertEquals(Boolean.TRUE, f.sorted.get(column(f.price)));
        callChange(orders, parse("[{\"property\": \"quantity\", \"desc\": true}, {\"property\": \"price\", \"desc\": false}]"));
        assertEquals(columns(f.quantity, f.price), new ArrayList<>(f.sorted.keySet())); // the array's order
        assertEquals(Boolean.FALSE, f.sorted.get(column(f.quantity)));
        assertEquals(Boolean.TRUE, f.sorted.get(column(f.price)));
        callChange(orders, parse("[]")); // both sortings are listed
        assertEquals(0, f.sorted.size());
        int before = f.sortedCalls;
        callChange(orders, parse("[]")); // the same list is sent again even where nothing changes on the page
        assertEquals(before + 1, f.sortedCalls);
        // one order is merged into the sortings the form has: a property already sorted keeps its place, another is
        // appended, and the rest stay as they are
        LinkedHashMap<Column, Boolean> held = new LinkedHashMap<>();
        held.put(column(f.quantity), true);
        f.reportOrders(held);
        callChange(orders, parse("{\"property\": \"price\", \"desc\": true}"));
        assertEquals(columns(f.quantity, f.price), new ArrayList<>(f.sorted.keySet())); // appended
        assertEquals(Boolean.FALSE, f.sorted.get(column(f.price)));
        held.put(column(f.price), true);
        f.reportOrders(held);
        callChange(orders, parse("{\"property\": \"quantity\", \"desc\": true}"));
        assertEquals(columns(f.quantity, f.price), new ArrayList<>(f.sorted.keySet())); // in its place
        assertEquals(Boolean.FALSE, f.sorted.get(column(f.quantity)));
        assertEquals(Boolean.TRUE, f.sorted.get(column(f.price)));
        callChange(orders, parse("{\"property\": \"quantity\"}")); // no direction: taken off
        assertEquals(columns(f.price), new ArrayList<>(f.sorted.keySet()));
        assertEquals(Collections.singletonList(f.group), f.sortedGroups);
    }

    // what the member refuses, the form is not handed at all: a direction on a noSort property, a list naming one
    // column twice - here a property not in COLUMNS, by its name alone, whichever of the two has a direction - and a
    // `desc` that is no boolean, after a good entry of the same array too
    public void testRefusedSortingsAreNotHandedOn() {
        Fixture f = new Fixture(r -> r.quantity.noSort = true);
        JavaScriptObject orders = field(field(f.sa.controller, "items"), "orders");
        assertTrue(refusesChange(orders, parse("{\"property\": \"quantity\", \"desc\": false}")));
        assertTrue(refusesChange(orders, parse("[{\"property\": \"price\"}, {\"property\": \"price\", \"desc\": true}]")));
        assertTrue(refusesChange(orders, parse("[{\"property\": \"price\", \"desc\": true}, {\"property\": \"price\"}]")));
        assertTrue(refusesChange(orders, parse("{\"property\": \"price\", \"desc\": \"true\"}")));
        assertEquals(0, f.sortedCalls);
        Fixture g = new Fixture(); // both properties may be sorted by: only the second entry's `desc` is wrong
        assertTrue(refusesChange(field(field(g.sa.controller, "items"), "orders"),
                parse("[{\"property\": \"price\", \"desc\": true}, {\"property\": \"quantity\", \"desc\": 1}]")));
        assertEquals(0, g.sortedCalls);
        // ... while taking a noSort sorting off is allowed: a form's default ORDERS may name one
        LinkedHashMap<Column, Boolean> held = new LinkedHashMap<>();
        held.put(column(f.quantity), true);
        f.reportOrders(held);
        callChange(orders, parse("{\"property\": \"quantity\"}"));
        assertEquals(1, f.sortedCalls);
        assertEquals(0, f.sorted.size());
        f.reportOrders(held);
        callChange(orders, parse("[]")); // orders lists the noSort sorting even though orderProperties omits the property
        assertTrue(f.sorted.isEmpty());
    }

    // A single order and an array both keep sortings the view cannot list (NOEXTID) with their directions; a sorting
    // on a column of a property grouped in COLUMNS is listed by its `column` and replaced as any other. The array
    // fills the listed places in order, then adds any extra orders after the last such place.
    public void testSortingChangesKeepUnlistedSortingsInPlace() {
        Fixture f = Fixture.withPlatformProperties();
        Column unnamed = column(f.platformUnnamed), grouped = new Column(f.platformInColumns, f.one);
        LinkedHashMap<Column, Boolean> held = new LinkedHashMap<>();
        held.put(column(f.price), true);
        held.put(unnamed, false);
        held.put(column(f.quantity), true);
        held.put(grouped, true);
        f.reportOrders(held);
        f.projection.flush();
        JavaScriptObject orders = member(f.sa, "items", "orders");
        callChange(orders, field(f.node(), "orders"));
        assertEquals(new ArrayList<>(held.entrySet()), new ArrayList<>(f.sorted.entrySet()));
        callChange(orders, parse("{\"property\": \"price\", \"desc\": true}"));
        assertEquals(new ArrayList<>(held.keySet()), new ArrayList<>(f.sorted.keySet()));
        callChange(orders, parse("[{\"property\": \"quantity\", \"desc\": true}, {\"property\": \"price\", \"desc\": false},"
                + " {\"property\": \"panel\", \"desc\": true}]"));
        assertEquals(Arrays.asList(column(f.quantity), unnamed, column(f.price), column(f.panel)), new ArrayList<>(f.sorted.keySet()));
        assertEquals(Boolean.FALSE, f.sorted.get(unnamed));

        callChange(orders, parse("[]"));
        assertEquals(Collections.singletonList(unnamed), new ArrayList<>(f.sorted.keySet()));
        assertEquals(0, length(field(f.node(), "orders")));
        assertSame(f.requestPromise, call(field(f.sa.controller, "form"), "resetOrders", "items"));
        assertTrue(f.sorted.isEmpty());
    }

    // `desc` is read once: a getter answering differently the second time does not decide the direction
    public void testSortingReadsItsDirectionOnce() {
        Fixture f = new Fixture();
        JavaScriptObject order = flippingOrder("price"); // desc: true, then false
        assertSame(f.requestPromise, callChange(field(field(f.sa.controller, "items"), "orders"), order)); // the Promise of its request
        assertEquals(Boolean.FALSE, f.sorted.get(column(f.price))); // descending: the first answer
        assertEquals(1, descReads(order));
    }
    private static native JavaScriptObject flippingOrder(String property) /*-{
        var order = {property: property};
        var desc = function () { desc.reads = (desc.reads || 0) + 1; return desc.reads === 1; };
        Object.defineProperty(order, 'desc', {enumerable: true, get: desc});
        return order;
    }-*/;
    private static native int descReads(JavaScriptObject order) /*-{
        return Object.getOwnPropertyDescriptor(order, 'desc').get.reads || 0;
    }-*/;
    private static List<Column> columns(GPropertyDraw... properties) {
        List<Column> columns = new ArrayList<>();
        for (GPropertyDraw property : properties)
            columns.add(column(property));
        return columns;
    }
    private static boolean refusesChange(JavaScriptObject member, JavaScriptObject argument) {
        try { callChange(member, argument); return false; } catch (RuntimeException e) { return true; }
    }

    // conditions as the form hands them on - the way the client sends them and the server reports them
    private static ArrayList<GPropertyFilterDTO> dtos(List<GPropertyFilter> conditions) {
        ArrayList<GPropertyFilterDTO> dtos = new ArrayList<>();
        for (GPropertyFilter condition : conditions)
            dtos.add(condition.getFilterDTO());
        return dtos;
    }

    public void testConditionsAreOnTheNodeWhereFiltersAre() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        assertEquals(0, length(field(f.node(), "filters"))); // always there, empty while the group is unfiltered
        assertNull(field(f.node(), "filtersApplied")); // one list, what the server filters by: nothing held back here
        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(15), true, GCompare.GREATER, false));
        JavaScriptObject list = field(f.node(), "list");
        f.reportFilters(dtos(conditions));
        f.projection.flush();
        JavaScriptObject filters = field(f.node(), "filters"); // in the FILTER operator's shape
        assertEquals(1, length(filters));
        assertEquals("price", text(at(filters, 0), "property"));
        assertEquals(">", text(at(filters, 0), "compare"));
        assertEquals(15.0, number(at(filters, 0), "value"), 0.0);
        assertTrue(flag(at(filters, 0), "negation"));
        assertTrue(flag(at(filters, 0), "or"));
        assertSame(list, field(f.node(), "list")); // the rows they leave come from the server, separately
        // b holds a panel property of the group, no filters
        assertNull(field(field(f.snapshots[1], "items"), "filters"));
        assertNotNull(field(field(f.sa.controller, "items"), "filters")); // the member, where the part is
        assertNull(field(field(f.sb.controller, "items"), "filters"));
        f.controller(f.group).updateCurrentKey(f.two); // an unrelated change: the node is new, the array is not
        f.projection.flush();
        assertTrue(flag(f.row("2"), "current"));
        assertSame(filters, field(f.node(), "filters"));

        // a condition's value is its filter type's: a property named `image` draws its own value as an image, not this
        GPropertyDraw image = f.property(71, "image", f.group, true, f.a);
        image.valueType = new GStringType(GExtInt.UNLIMITED, false, false);
        conditions.add(new GPropertyFilter(new GFilter(image), f.group, GGroupObjectValue.EMPTY, PValue.getPValue("logo.svg"), GCompare.EQUALS));
        f.reportFilters(dtos(conditions));
        f.projection.flush();
        assertEquals("logo.svg", text(at(field(f.node(), "filters"), 1), "value"));
    }

    // ... what a sorting and a condition can be on say each column's caption as its entry has it: a plain property's
    // live caption - its HEADER where set, else its static caption - with no `columns`, and a property grouped in
    // COLUMNS with `columns` in place of `caption` - each column the table's rows have `{key, objectValues, caption}` with
    // the `objects` handle in the platform's order, SHOWIF-hidden ones to filter by alone; passing a list's column object
    // itself to orders.change sorts by it; the array is replaced when a caption or the columns it says change
    public void testWhatASortingOrAConditionCanBeOnSaysEachColumnsCaption() {
        Fixture f = new Fixture(fixture -> {
            fixture.addColumns();
            fixture.ordersIn(fixture.c);
            fixture.filtersApart();
            fixture.price.hasDynamicCaption = true;
        });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject node = field(f.snapshots[2], "items");
        String[] lists = {"orderProperties", "filterProperties"};
        JavaScriptObject[] before = new JavaScriptObject[lists.length];
        for (int i = 0; i < lists.length; i++) {
            String list = lists[i];
            JavaScriptObject properties = before[i] = field(node, list);
            JavaScriptObject perKind = findByProperty(properties, "perKind"), price = findByProperty(properties, "price");
            assertFalse(list, own(perKind, "caption"));
            JavaScriptObject columns = field(perKind, "columns");
            assertEquals(list, "[{\"key\":7,\"objectValues\":{\"kind\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kind\":8},\"caption\":\"Kind 8\"}]",
                    withoutObjects(columns));
            assertEquals(list, Fixture.kind(8), GGroupObjectValue.resolveObject(at(columns, 1)));
            assertEquals(list, "Price", text(price, "caption"));
            assertFalse(list, own(price, "columns"));
        }

        // a list's column carries the `objects` handle, so passing the column object itself to orders.change sorts by it
        JavaScriptObject orders = field(field(f.sc.controller, "items"), "orders");
        JavaScriptObject column = at(field(findByProperty(before[0], "perKind"), "columns"), 1);
        callChange(orders, orderOn("perKind", column, true));
        Column eight = new Column(f.perKind, Fixture.kind(8));
        assertEquals(Collections.singletonList(eight), new ArrayList<>(f.sorted.keySet()));
        assertEquals(Boolean.FALSE, f.sorted.get(eight));

        // a delivery that changes nothing either list says leaves both arrays identical
        int publicationsBefore = f.publications[2];
        GFormChanges valuesOnly = new GFormChanges();
        put(valuesOnly, f.price, f.one, 99);
        f.apply(valuesOnly);
        assertEquals(publicationsBefore, f.publications[2]);
        node = field(f.snapshots[2], "items");
        for (int i = 0; i < lists.length; i++)
            assertSame(lists[i], before[i], field(node, lists[i]));

        // a column hidden by SHOWIF leaves the columns to sort by, replacing the array without mutating the previously
        // published one, and stays among those to filter by, whose array stays as it is
        f.apply(showIfs(f, null, true, null));
        node = field(f.snapshots[2], "items");
        assertNotSame(before[0], field(node, lists[0]));
        assertSame(before[1], field(node, lists[1]));
        assertEquals("[{\"key\":7,\"objectValues\":{\"kind\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kind\":8},\"caption\":\"Kind 8\"}]",
                withoutObjects(field(findByProperty(before[0], "perKind"), "columns")));
        before[0] = field(node, lists[0]);
        assertEquals("[{\"key\":7,\"objectValues\":{\"kind\":7},\"caption\":\"Kind 7\"}]",
                withoutObjects(field(findByProperty(before[0], "perKind"), "columns")));
        callChange(field(field(f.sc.controller, "items"), "filters"), conditionOn("perKind", at(field(findByProperty(before[1], "perKind"), "columns"), 1), 8));
        assertEquals(eight, f.userFilters().getConditions().get(0).column);

        // a live caption change of a COLUMNS column replaces the arrays with the new caption
        GFormChanges columnCaption = new GFormChanges();
        put(columnCaption, f.perKind.captionReader, Fixture.kind(7), "  Seven  ");
        put(columnCaption, f.perKind.captionReader, Fixture.kind(8), "Kind 8");
        f.apply(columnCaption);
        node = field(f.snapshots[2], "items");
        for (int i = 0; i < lists.length; i++) {
            String list = lists[i];
            JavaScriptObject properties = field(node, list);
            assertNotSame(list, before[i], properties);
            assertEquals(list, "[{\"key\":7,\"objectValues\":{\"kind\":7},\"caption\":\"Seven\"}" + (i == 0 ? "]" : ",{\"key\":8,\"objectValues\":{\"kind\":8},\"caption\":\"Kind 8\"}]"),
                    withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            before[i] = properties;
        }

        // a plain property with a HEADER gives its live caption, replacing the array without mutating the previous one
        GFormChanges caption = new GFormChanges();
        put(caption, f.price.captionReader, GGroupObjectValue.EMPTY, "  Unit price  ");
        f.apply(caption);
        node = field(f.snapshots[2], "items");
        for (int i = 0; i < lists.length; i++) {
            String list = lists[i];
            JavaScriptObject properties = field(node, list);
            assertNotSame(list, before[i], properties);
            assertEquals(list, "Price", text(findByProperty(before[i], "price"), "caption"));
            assertEquals(list, "Unit price", text(findByProperty(properties, "price"), "caption"));
            before[i] = properties;
        }

        // echoing the same caption leaves both arrays identical
        GFormChanges sameCaption = new GFormChanges();
        put(sameCaption, f.price.captionReader, GGroupObjectValue.EMPTY, "  Unit price  ");
        f.apply(sameCaption);
        node = field(f.snapshots[2], "items");
        for (int i = 0; i < lists.length; i++)
            assertSame(lists[i], before[i], field(node, lists[i]));
    }
    // ... and when the form drops a property grouped in COLUMNS, its item in both lists has no columns (the arrays
    // replaced), until a delivery brings the property back
    public void testWhatASortingOrAConditionCanBeOnListsNoColumnsOfADroppedProperty() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.ordersIn(fixture.c); fixture.filtersApart(); });
        f.apply(f.kindsDelta(7, 8));
        String[] lists = {"orderProperties", "filterProperties"};
        JavaScriptObject node = field(f.snapshots[2], "items");
        JavaScriptObject[] before = new JavaScriptObject[lists.length];
        for (int i = 0; i < lists.length; i++)
            before[i] = field(node, lists[i]);

        f.apply(drop(f.perKind));
        node = field(f.snapshots[2], "items");
        for (int i = 0; i < lists.length; i++) {
            String list = lists[i];
            JavaScriptObject properties = field(node, list);
            assertNotSame(list, before[i], properties);
            assertEquals(list, "[]", withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            before[i] = properties;
        }

        GFormChanges restore = new GFormChanges();
        put(restore, f.perKind, GGroupObjectValue.getFullKey(f.one, Fixture.kind(7)), 107);
        put(restore, f.perKind, GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), 108);
        f.apply(restore);
        node = field(f.snapshots[2], "items");
        for (int i = 0; i < lists.length; i++) {
            String list = lists[i];
            JavaScriptObject properties = field(node, list);
            assertNotSame(list, before[i], properties);
            assertEquals(list, "[{\"key\":7,\"objectValues\":{\"kind\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kind\":8},\"caption\":\"Kind 8\"}]",
                    withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
        }
    }
    // what stays static in orderProperties / filterProperties (design caption, empty `columns`): a property that is no
    // column of the table, a panel's, whoever draws it, and a list property omitted from a group's React CUSTOM because of
    // a name collision
    public void testListedPropertyThatIsNoColumnOfTheTableStaysStatic() {
        GPropertyDraw[] platformPanels = new GPropertyDraw[2];
        Fixture f = new Fixture(fixture -> {
            fixture.addColumns();
            fixture.ordersIn(fixture.c);
            fixture.filtersApart();
            GPropertyDraw platformNote = platformPanels[0] = fixture.property(95, "platformNote", fixture.group, false, fixture.form.mainContainer);
            platformNote.caption = "Platform note";
            platformNote.hasDynamicCaption = true;
            platformNote.captionReader = new GCaptionReader(95, 10);
            GPropertyDraw platformLimit = platformPanels[1] = fixture.property(96, "platformLimit", fixture.group, false, fixture.form.mainContainer);
            platformLimit.columnGroupObjects = new ArrayList<>(Collections.singletonList(fixture.kinds));
            platformLimit.captionReader = new GCaptionReader(96, 10);
        });
        JavaScriptObject node = field(f.snapshots[2], "items");
        JavaScriptObject ordersBefore = field(node, "orderProperties"), filtersBefore = field(node, "filterProperties");
        int pubsBefore = f.publications[2];

        GFormChanges delta = f.kindsDelta(7, 8);
        put(delta, platformPanels[0].captionReader, GGroupObjectValue.EMPTY, "Live note");
        put(delta, platformPanels[1], Fixture.kind(7), 7);
        put(delta, platformPanels[1].captionReader, Fixture.kind(7), "Platform 7");
        f.apply(delta);

        // platformNote and platformLimit are panel properties the platform draws, and kindLimit is one of React's: they
        // stay static, while perKind, a column, says its columns
        node = field(f.snapshots[2], "items");
        for (String list : new String[] {"orderProperties", "filterProperties"}) {
            JavaScriptObject properties = field(node, list);
            assertEquals(list, "Platform note", text(findByProperty(properties, "platformNote"), "caption"));
            assertEquals(list, "[]", withoutObjects(field(findByProperty(properties, "platformLimit"), "columns")));
            assertEquals(list, "[]", withoutObjects(field(findByProperty(properties, "kindLimit"), "columns")));
            assertEquals(list, "[{\"key\":7,\"objectValues\":{\"kind\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kind\":8},\"caption\":\"Kind 8\"}]",
                    withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
        }
        assertTrue(f.publications[2] > pubsBefore);
        assertNotSame(ordersBefore, field(node, "orderProperties"));
        assertNotSame(filtersBefore, field(node, "filterProperties"));

        // a list property omitted from a group's React CUSTOM because its integration SID collides with a reserved
        // group-view name gets no entry (GPropertyController.NONE) and stays static in the list
        GPropertyDraw[] colliding = new GPropertyDraw[2];
        Fixture custom = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.addColumns();
            fixture.price.hasDynamicCaption = true;
            GPropertyDraw listCol = colliding[0] = fixture.property(97, "list", fixture.group, true, fixture.form.mainContainer);
            listCol.caption = "List col";
            listCol.hasDynamicCaption = true;
            listCol.captionReader = new GCaptionReader(97, 10);
            GPropertyDraw keysCol = colliding[1] = fixture.property(98, "keys", fixture.group, true, fixture.form.mainContainer);
            keysCol.columnGroupObjects = new ArrayList<>(Collections.singletonList(fixture.kinds));
            keysCol.captionReader = new GCaptionReader(98, 10);
        });
        custom.gridObjects.put(custom.kinds, rows(Fixture.kind(7), Fixture.kind(8)));
        JavaScriptObject[] published = new JavaScriptObject[1];
        JavaScriptObject consoleLog = spyConsoleErrors();
        GReactFormData.GroupViewState view;
        try {
            view = custom.projection.addGroupView(custom.group.grid, custom.controllers.formController,
                    data -> published[0] = data, rows -> null);
            assertEquals(2, countMatching(consoleLog, "is not given to the group's CUSTOM"));
        } finally {
            restoreConsole(consoleLog);
        }
        assertSame(GPropertyController.NONE, view.getPropertyController(colliding[0]));
        assertSame(GPropertyController.NONE, view.getPropertyController(colliding[1]));

        custom.projection.change(() -> {
            NativeHashMap<GGroupObjectValue, PValue> priceCap = new NativeHashMap<>();
            priceCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Unit price"));
            view.getPropertyController(custom.price).updateLabel(custom.price.captionReader, priceCap, false);
            view.getPropertyController(custom.price).updateValue(custom.price, new NativeHashMap<>(), false);
            NativeHashMap<GGroupObjectValue, PValue> listCap = new NativeHashMap<>();
            listCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live list"));
            view.getPropertyController(colliding[0]).updateLabel(colliding[0].captionReader, listCap, false);
            NativeHashMap<GGroupObjectValue, PValue> keysCap = new NativeHashMap<>();
            keysCap.put(Fixture.kind(7), PValue.getPValue("Keys 7"));
            view.getPropertyController(colliding[1]).updateLabel(colliding[1].captionReader, keysCap, false);
            view.getPropertyController(colliding[1]).updateValue(colliding[1], new NativeHashMap<>(), false);
        });
        JavaScriptObject customOrders = field(published[0], "orderProperties");
        assertEquals("Unit price", text(findByProperty(customOrders, "price"), "caption"));
        assertEquals("List col", text(findByProperty(customOrders, "list"), "caption"));
        assertEquals("[]", withoutObjects(field(findByProperty(customOrders, "keys"), "columns")));
    }
    private static JavaScriptObject findByProperty(JavaScriptObject properties, String name) {
        for (int i = 0; i < length(properties); i++)
            if (name.equals(text(at(properties, i), "property")))
                return at(properties, i);
        return null;
    }
    private static native JavaScriptObject orderOn(String property, JavaScriptObject column, boolean desc) /*-{
        return {property: property, column: column, desc: desc};
    }-*/;
    private static native JavaScriptObject conditionOn(String property, JavaScriptObject column, double value) /*-{
        return {property: property, column: column, value: value};
    }-*/;
    private static native String withoutObjects(JavaScriptObject array) /*-{
        return JSON.stringify(array.map(function (item) {
            var copy = {};
            for (var key in item)
                if (key !== 'objects')
                    copy[key] = item[key];
            return copy;
        }));
    }-*/;

    // the filters say what a condition can be on - beside the conditions, where FILTERS(g) is, even with no property of
    // the group drawn there: the group's properties a condition can be stated on, in the form's order - not an action,
    // not one with no name, and not a file, whose condition can only be taken off -, each
    // with its caption, the type of a condition's value, and what the platform's own editor offers, in the same
    // spelling, its list as it is, the default beside it. A property's entry says nothing of it: filtering is the
    // filters'
    public void testTheFiltersSayWhatAConditionCanBeOn() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersApart(); // FILTERS(g) is c, where no property of the group is drawn
            fixture.property(73, "approve", fixture.group, true, fixture.a).valueType = GActionType.instance;
            fixture.property(74, "perColumn", fixture.group, true, fixture.a).columnGroupObjects = new ArrayList<>(Arrays.asList(new GGroupObject()));
            fixture.property(75, "hidden", fixture.group, true, fixture.a).integrationSID = null;
            fixture.property(76, "name", fixture.group, true, fixture.a).valueType = new GStringType(GExtInt.UNLIMITED, false, false);
            fixture.property(77, "photo", fixture.group, true, fixture.a).valueType = new GCustomStaticFormatFileType();
        });
        JavaScriptObject properties = field(field(f.snapshots[2], "items"), "filterProperties");
        assertEquals(5, length(properties));
        assertEquals("price", text(at(properties, 0), "property"));
        assertEquals("quantity", text(at(properties, 1), "property"));
        assertEquals("panel", text(at(properties, 2), "property")); // a panel property of the group too
        assertEquals("perColumn", text(at(properties, 3), "property")); // one grouped in columns, once: a condition names its column
        assertEquals("name", text(at(properties, 4), "property"));
        JavaScriptObject price = at(properties, 0);
        assertEquals("Price", text(price, "caption"));
        assertEquals("number", text(price, "type"));
        assertEquals(f.price.getDefaultCompare().toString(), text(price, "defaultCompare"));
        StringBuilder compares = new StringBuilder();
        for (GCompare compare : f.price.getFilterCompares())
            compares.append(compares.length() == 0 ? "" : ",").append(compare);
        assertEquals(compares.toString(), join(field(price, "compares")));
        assertEquals("string", text(at(properties, 4), "type"));
        assertEquals("quantity", text(at(properties, 1), "caption")); // none in the design: its name on the form
        // a property's entry says nothing of filtering; and where the filters are not, there is no catalog
        JavaScriptObject priceEntry = field(field(f.snapshots[0], "items"), "price");
        assertFalse(own(priceEntry, "compares"));
        assertFalse(own(priceEntry, "defaultCompare"));
        assertFalse(has(field(f.snapshots[0], "items"), "filterProperties"));
        // a condition on the file the server states is listed all the same - with no value here: a link to the file,
        // which the test's page cannot make (GwtClientUtils.getAppDownloadURL), for one -, so a view can take it off,
        // with no value, while one with a value is refused: the link is not the file
        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(byName(f.form, "photo")), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS));
        f.reportFilters(dtos(conditions)); // as the form has them now
        f.projection.flush();
        JavaScriptObject filters = field(field(f.snapshots[2], "items"), "filters");
        assertEquals(1, length(filters));
        assertEquals("photo", text(at(filters, 0), "property"));
        JavaScriptObject member = field(field(f.sc.controller, "items"), "filters");
        assertRefusal("'photo' is a file", refusedChange(member, parse("{\"property\": \"photo\", \"value\": \"logo.png\"}")));
        callChange(member, parse("{\"property\": \"photo\"}"));
        assertEquals(Arrays.asList("changeFilters items"), f.filtersCalls);
    }

    public void testConditionsApartNameTheColumnsWhereTheRowsAre() {
        Fixture f = new Fixture(Fixture::filtersApart); // FILTERS(g) is c, the rows are in a
        assertNull(field(field(f.snapshots[2], "items"), "list")); // c does not draw the rows
        assertNotNull(field(field(f.sc.controller, "items"), "filters")); // FILTERS(g) apart: its member is there,
        assertNull(field(field(f.sc.controller, "items"), "change"));     // and no row to choose
        assertNull(field(field(f.sa.controller, "items"), "filters"));
        callFilters(field(field(f.sc.controller, "items"), "filters")); // the member hands the form its group's edit
        // ... read where the member is and handed over as the list it makes: a condition with no value in a list compares
        // with NULL; one alone takes the place of the first on its property, what it does not state as that one has it,
        // and with no value takes that one off (each call merges into the list the one before it handed over, the form
        // telling the part of it)
        assertEquals(Arrays.asList("changeFilters items price< or price=", "changeFilters items price< not or price=",
                "changeFilters items price="), f.filtersCalls);
        JavaScriptObject member = field(field(f.sc.controller, "items"), "filters"); // every mistake is refused there,
        String refused = refusedChange(member, parse("{\"property\": \"nosuch\", \"value\": 1}")); // with the call
        assertTrue(refused, refused.contains("controller.items.filters.change(): ") && refused.contains("nosuch"));
        refused = refusedChange(member, parse("[{\"property\": \"price\", \"value\": 1, \"or\": \"yes\"}]"));
        assertTrue(refused, refused.contains("condition 0: ") && refused.contains("'or' must be true or false"));
        refused = refusedChange(member, parse("{\"property\": \"price\", \"compare\": \"IN ARRAY\", \"value\": 1}"));
        assertTrue(refused, refused.contains("'IN ARRAY' is no comparison of a filter condition"));
        assertEquals(3, f.filtersCalls.size()); // ... and the form is handed nothing
        assertNull(field(f.node(), "filters")); // not a part of the rows
        assertEquals(1, length(field(field(f.snapshots[2], "items"), "filters"))); // the one comparing with NULL
        // c carries no column: a condition names the group's property
        callChange(member, parse("{\"property\": \"price\", \"value\": 4}"));
        assertSame(f.price, f.stated.get(0).column.property);
        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(3), GCompare.LESS));
        f.reportFilters(dtos(conditions));
        f.projection.flush();
        JavaScriptObject filters = field(field(f.snapshots[2], "items"), "filters");
        assertEquals(1, length(filters));
        assertEquals("price", text(at(filters, 0), "property"));
    }

    public void testOneConditionIsMergedWhereThePartIs() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        GPropertyFilter low = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.GREATER);
        GPropertyFilter high = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.LESS);
        GPropertyFilter amount = new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS);
        // a range on price - two conditions - and one on quantity, what the server filters by: what one condition
        // merges into
        f.reportFilters(dtos(Arrays.asList(low, high, amount)));
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        callChange(member, parse("{\"property\": \"price\", \"compare\": \">=\", \"value\": 3}"));
        // the FIRST on price, in place, and the other bound kept as it was
        assertEquals("changeFilters items price>= price< quantity=", f.filtersCalls.get(0));
        // (each merged into the list the form has: the one the call before it handed over)
        callChange(member, parse("{\"property\": \"panel\", \"value\": 7}")); // a property with none: appended
        assertEquals("changeFilters items price>= price< quantity= panel=", f.filtersCalls.get(1));
        callChange(member, parse("{\"property\": \"price\"}")); // no value: the first on price off - the other bound stays
        assertEquals("changeFilters items price< quantity= panel=", f.filtersCalls.get(2));
        callChange(member, valueReadOnce()); // a value read a second time would be none: it is read once
        assertEquals("changeFilters items price< quantity= panel=", f.filtersCalls.get(3));
        assertEquals(PValue.getPValue(4), f.stated.get(0).value.value);
    }

    // the form tells what shows a group's filters of every list it sends, before the answer (GFormController
    // .applyCurrentFilters): a second change merges into the list the first one sent, not into the one before it - so
    // two changes in a row both stand
    public void testAChangeMergesIntoTheListTheFormLastSent() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        // the double keeps the list, the form's now, and tells the part, as the form does once it has sent it
        callChange(member, parse("{\"property\": \"price\", \"compare\": \">\", \"value\": 1}"));
        f.projection.flush();
        assertEquals("price", text(at(field(f.node(), "filters"), 0), "property")); // shown at once
        callChange(member, parse("{\"property\": \"quantity\", \"value\": 2}"));
        assertEquals("changeFilters items price> quantity=", f.filtersCalls.get(1));
    }

    // one condition `filters.change` states is a value given its property as a FILTER's member gives one (a FILTER
    // is a user filter given in advance, one rule for both): in the place of the first condition on the property, what
    // it does not state of that one's comparison, negation and `or` kept - "price > 100 or ..." given 300 stays "price
    // > 300 or ..." -, what it states as stated
    public void testOneConditionKeepsWhatItDoesNotStateOfTheFirstOnItsProperty() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        GPropertyFilter over = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(100), true, GCompare.GREATER, false);
        GPropertyFilter amount = new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS);
        f.reportFilters(dtos(Arrays.asList(over, amount)));
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        callChange(member, parse("{\"property\": \"price\", \"value\": 300}"));
        assertEquals("changeFilters items price> not or quantity=", f.filtersCalls.get(0));
        assertFalse(f.stated.get(0).nullValue());
        callChange(member, parse("{\"property\": \"price\", \"value\": 300, \"compare\": \"<\", \"negation\": false, \"or\": false}"));
        assertEquals("changeFilters items price< quantity=", f.filtersCalls.get(1));
    }

    // a list `filters.change` states is the list of conditions, as FILTER reads one in .lsf: an element with no
    // value - absent, null, '' - is a condition comparing with NULL ("is empty", negated "is not empty"), not one left
    // out, a file's too - so the list `filters` gives is taken back as it is, a condition with no value in it, which F3
    // on an empty cell states, and a LOGICAL's, listed as false, included. A file's with a value is refused, as ever
    public void testAListsConditionWithNoValueComparesWithNull() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            fixture.property(74, "active", fixture.group, true, fixture.a).valueType = GLogicalType.instance;
            fixture.property(77, "photo", fixture.group, true, fixture.a).valueType = new GCustomStaticFormatFileType();
        });
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        callChange(member, parse("[{\"property\": \"price\"}, {\"property\": \"quantity\", \"value\": null, \"negation\": true},"
                + " {\"property\": \"photo\", \"value\": \"\"}]"));
        assertEquals("changeFilters items price= quantity= not photo=", f.filtersCalls.get(0));
        for (GPropertyFilter condition : f.stated)
            assertTrue(condition.nullValue());

        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS));
        conditions.add(new GPropertyFilter(new GFilter(byName(f.form, "active")), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS));
        conditions.add(new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.GREATER));
        f.reportFilters(dtos(conditions));
        f.projection.flush();
        // the list `filters` gives, handed back: the conditions the form has - nothing to send
        callChange(member, field(f.node(), "filters"));
        assertEquals(1, f.filtersCalls.size());
        ArrayList<GPropertyFilter> working = f.userFilters().getConditions();
        assertEquals(" price= active= quantity>", describe(working));
        assertTrue(working.get(0).nullValue());
        assertTrue(working.get(1).nullValue());
        assertFalse(working.get(2).nullValue());

        assertRefusal("'photo' is a file", refusedChange(member, parse("[{\"property\": \"photo\", \"value\": \"logo.png\"}]")));
        assertEquals(1, f.filtersCalls.size());
    }

    // a list `filters.change` states replaces the conditions a view can name - the ones `filters` lists -: one on a
    // property no view names - one with no integration SID - stays in its place, the list's
    // extra conditions after the last one it replaces; so a list `filters` gives, handed back, changes nothing, and an
    // empty one takes off what a view names alone
    public void testAListReplacesOnlyTheConditionsAViewCanName() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            fixture.property(76, "perColumn", fixture.group, true, fixture.a);
        });
        byName(f.form, "perColumn").integrationSID = null; // carried by no name, once the fixture's own name found it
        f.reportFilters(dtos(Arrays.asList(condition(f.price, 1), condition(byName(f.form, "perColumn"), 1))));
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        assertSame(f.requestPromise, callChange(member, parse("[{\"property\": \"quantity\", \"value\": 2}, {\"property\": \"price\", \"compare\": \"<\", \"value\": 9}]")));
        assertEquals("changeFilters items quantity= price< null=", f.filtersCalls.get(0));
        f.projection.flush();
        callChange(member, field(f.node(), "filters"));
        assertEquals(1, f.filtersCalls.size());
        callChange(member, parse("[]"));
        assertEquals("changeFilters items null=", f.filtersCalls.get(1));
    }

    // ... while one value given a property - the one condition `filters.change` states - with none takes the first
    // condition on its property off, alone, as an emptied FILTER row of the platform's does: "none" is judged after the
    // property's FILTER type reads it, so a two-state LOGICAL's false - its NULL - takes it off too, where a three-state
    // LOGICAL's false is a value
    public void testOneConditionWithNoValueTakesTheFirstOnItsPropertyOff() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            fixture.property(74, "active", fixture.group, true, fixture.a).valueType = GLogicalType.instance;
            fixture.property(78, "checked", fixture.group, true, fixture.a).valueType = GLogicalType.threeStateInstance;
        });
        GPropertyFilter low = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.GREATER_EQUALS);
        GPropertyFilter high = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.LESS_EQUALS);
        GPropertyFilter active = new GPropertyFilter(new GFilter(byName(f.form, "active")), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(true), GCompare.EQUALS);
        f.reportFilters(dtos(Arrays.asList(low, high, active)));
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        callChange(member, parse("{\"property\": \"price\", \"value\": null}"));
        assertEquals("changeFilters items price<= active=", f.filtersCalls.get(0)); // the range's other bound stays
        callChange(member, parse("{\"property\": \"active\", \"value\": false}"));
        assertEquals("changeFilters items price<=", f.filtersCalls.get(1));
        callChange(member, parse("{\"property\": \"checked\", \"value\": false}"));
        assertEquals("changeFilters items price<= checked=", f.filtersCalls.get(2));
        assertFalse(f.stated.get(1).nullValue());
    }

    // ===== the projection's non-obvious behaviour, each pinned (React: common's QA, 2026-10-07)

    // a condition set elsewhere that compares with no value - the platform's panel can state one - is listed with a
    // null `value`, which a view hands back as the same condition (a list's comparing with NULL); on a LOGICAL property
    // the filter type's JS value of nothing is `false`, so there it is listed as false
    public void testAConditionWithNoValueIsListedAsNullAndOnALogicalPropertyAsFalse() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            fixture.property(74, "active", fixture.group, true, fixture.a).valueType = GLogicalType.instance;
        });
        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS));
        conditions.add(new GPropertyFilter(new GFilter(byName(f.form, "active")), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS));
        f.reportFilters(dtos(conditions));
        f.projection.flush();
        JavaScriptObject filters = field(f.node(), "filters");
        assertEquals(2, length(filters));
        assertEquals("price", text(at(filters, 0), "property"));
        assertTrue(isNullField(at(filters, 0), "value"));
        assertEquals("active", text(at(filters, 1), "property"));
        assertTrue(isFalseField(at(filters, 1), "value"));
    }

    // a condition set elsewhere on what no condition the projection names can be on - an action, a property with no
    // integration SID, one whose integration SID its group carries twice (a CUSTOM chosen at runtime, whose names no
    // server checked) - is left out of `filters`, the rest listed in their order, and the console says which and why,
    // once per property however many times the list comes; an array the member states keeps them where they are, as
    // it keeps such sortings
    public void testAConditionTheProjectionCannotNameIsLeftOutAndSaidOnce() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            fixture.property(75, "approve", fixture.group, true, fixture.a).valueType = GActionType.instance;
            fixture.property(77, "hidden", fixture.group, true, fixture.a).integrationSID = null;
            fixture.property(78, "twice", fixture.group, true, fixture.a);
            fixture.property(79, "twiceToo", fixture.group, true, fixture.a).integrationSID = "twice";
        });
        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(byName(f.form, "approve")), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.EQUALS));
        conditions.add(new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.GREATER));
        conditions.add(new GPropertyFilter(new GFilter(byName(f.form, "hidden")), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.EQUALS));
        conditions.add(new GPropertyFilter(new GFilter(byName(f.form, "twice")), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.EQUALS));
        JavaScriptObject errors = spyConsoleErrors();
        try {
            f.reportFilters(dtos(conditions));
            f.projection.flush();
            JavaScriptObject filters = field(f.node(), "filters");
            assertEquals(1, length(filters));
            assertEquals("price", text(at(filters, 0), "property"));
            assertEquals(3, countMatching(errors, "data.items.filters"));
            assertEquals(1, countMatching(errors, "an action"));
            assertEquals(1, countMatching(errors, "no integration SID"));
            assertEquals(1, countMatching(errors, "drawn more than once"));
            conditions.remove(1); // another list with the same ones in it: nothing said twice
            f.reportFilters(dtos(conditions));
            f.projection.flush();
            assertEquals(3, countMatching(errors, "data.items.filters"));
        } finally {
            restoreConsole(errors);
        }
        callChange(field(field(f.sa.controller, "items"), "filters"), parse("[{\"property\": \"price\", \"value\": 2}]"));
        assertEquals("changeFilters items approve= null= twice= price" + f.price.getDefaultCompare(), lastOf(f.filtersCalls));
    }

    // what the member refuses, the form is not handed at all - a condition on an action, one on a property grouped in
    // columns that names no column, an unknown field, an unknown compare, a `negation` that is no boolean - and the message quotes the call
    public void testTheFiltersMemberRefusesWhatNoConditionCanBe() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            fixture.property(75, "approve", fixture.group, true, fixture.a).valueType = GActionType.instance;
            fixture.property(76, "perColumn", fixture.group, true, fixture.a).columnGroupObjects = new ArrayList<>(Arrays.asList(new GGroupObject()));
        });
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        String refused = refusedChange(member, parse("{\"property\": \"approve\", \"value\": 1}"));
        assertTrue(refused, refused != null && refused.contains("controller.items.filters.change(): ") && refused.contains("an action"));
        refused = refusedChange(member, parse("{\"property\": \"perColumn\", \"value\": 1}"));
        assertTrue(refused, refused != null && refused.contains("'perColumn' is grouped in columns: name the column"));
        refused = refusedChange(member, parse("{\"property\": \"price\", \"value\": 1, \"vaule\": 2}"));
        assertTrue(refused, refused != null && refused.contains("unknown field 'vaule'"));
        refused = refusedChange(member, parse("{\"property\": \"price\", \"compare\": \"~\", \"value\": 1}"));
        assertTrue(refused, refused != null && refused.contains("unknown compare '~'"));
        refused = refusedChange(member, parse("{\"property\": \"price\", \"value\": 1, \"negation\": \"yes\"}"));
        assertTrue(refused, refused != null && refused.contains("'negation' must be true or false"));
        refused = refusedChange(member, parse("[{\"property\": \"price\", \"value\": 1}, {\"property\": \"approve\", \"value\": 1}]"));
        assertTrue(refused, refused != null && refused.contains("condition 1: ")); // one wrong entry refuses the whole list
        assertEquals(0, f.filtersCalls.size());
    }

    // a grid's VIEW FILTERS are its rows': `viewFilters` on the group's node where a view draws them, there from the
    // start, none of them. Their member states them all, an array - each condition read as one of `filters`' list is,
    // and handed to the form with no page size -, and the node shows them at once, as the form tells what draws the
    // rows, in the shape `filters` gives a condition, the snapshot a view had before left as it was; an empty array
    // takes them off, the form's controller states them by the group's name, and in a batch the Promise is the
    // batch's. What is no list of them is refused, the form handed nothing: no array, a condition joined by `or`, a
    // name the group does not carry
    public void testAGridsViewFiltersAreStatedThroughItsRowsMember() {
        Fixture f = new Fixture();
        assertEquals(0, length(field(f.node(), "viewFilters")));
        assertNull(field(field(f.snapshots[1], "items"), "viewFilters")); // b holds a panel property of the group, no rows
        JavaScriptObject member = member(f.sa, "items", "viewFilters");
        assertNull(member(f.sb, "items", "viewFilters"));
        JavaScriptObject before = f.data();
        int published = f.publications[0];
        assertSame(f.requestPromise, callChange(member, parse("[{\"property\": \"quantity\", \"compare\": \">=\", \"value\": 2},"
                + " {\"property\": \"price\", \"negation\": true}]")));
        assertEquals("changeViewFilters items quantity>= price" + f.price.getDefaultCompare() + " not", lastOf(f.filtersCalls));
        assertEquals(published + 1, f.publications[0]);
        JavaScriptObject viewFilters = field(f.node(), "viewFilters");
        assertEquals(2, length(viewFilters));
        assertEquals("quantity", text(at(viewFilters, 0), "property"));
        assertEquals(">=", text(at(viewFilters, 0), "compare"));
        assertEquals(2.0, number(at(viewFilters, 0), "value"), 0.0);
        assertTrue(isFalse(at(viewFilters, 0), "negation") && isFalse(at(viewFilters, 0), "or"));
        assertTrue(flag(at(viewFilters, 1), "negation") && noValue(at(viewFilters, 1))); // no value: compared with NULL
        assertEquals(0, length(field(field(before, "items"), "viewFilters")));
        f.controller(f.group).updateCurrentKey(f.two); // an unrelated change: the node is new, the array is not
        f.projection.flush();
        assertSame(viewFilters, field(f.node(), "viewFilters"));

        callChange(member, parse("[]"));
        assertEquals("changeViewFilters items", lastOf(f.filtersCalls));
        assertEquals(0, length(field(f.node(), "viewFilters")));
        assertSame(f.requestPromise, call(field(f.sb.controller, "form"), "changeViewFilters", "items", parse("[{\"property\": \"quantity\", \"value\": 5}]")));
        assertEquals("quantity", text(at(field(f.node(), "viewFilters"), 0), "property"));
        batch(f.sa.controller, () -> assertSame(f.batchPromise, callChange(member, parse("[{\"property\": \"price\", \"value\": 3}]"))));
        assertEquals("price", text(at(field(f.node(), "viewFilters"), 0), "property"));

        int calls = f.filtersCalls.size();
        assertRefusal("controller.items.viewFilters.change(): takes the conditions, as an array - an empty one for none",
                refusedChange(member, parse("{\"property\": \"price\", \"value\": 1}")));
        assertRefusal("controller.items.viewFilters.change(): condition 1: view filters are all applied together, so 'or' cannot be true",
                refusedChange(member, parse("[{\"property\": \"price\", \"value\": 1}, {\"property\": \"quantity\", \"value\": 1, \"or\": true}]")));
        assertRefusal("controller.items.viewFilters.change(): condition 0: unknown property 'nope' of object group 'items'",
                refusedChange(member, parse("[{\"property\": \"nope\", \"value\": 1}]")));
        assertEquals(calls, f.filtersCalls.size());
        assertEquals("price", text(at(field(f.node(), "viewFilters"), 0), "property"));
    }

    // a sorting set elsewhere on a property with no integration SID is left out of `orders`, and said once; a sorting a
    // view asks for by a name its group does not carry is refused, and the form handed nothing
    public void testASortingTheProjectionCannotNameIsLeftOutAndAnUnknownOneRefused() {
        Fixture f = new Fixture(fixture -> fixture.property(77, "hidden", fixture.group, true, fixture.a).integrationSID = null);
        LinkedHashMap<Column, Boolean> held = new LinkedHashMap<>();
        held.put(column(byName(f.form, "hidden")), true);
        held.put(column(f.price), false);
        JavaScriptObject errors = spyConsoleErrors();
        try {
            f.reportOrders(held);
            f.projection.flush();
            JavaScriptObject sorted = field(f.node(), "orders");
            assertEquals(1, length(sorted));
            assertEquals("price", text(at(sorted, 0), "property"));
            assertEquals(1, countMatching(errors, "data.items.orders"));
            LinkedHashMap<Column, Boolean> next = new LinkedHashMap<>(held);
            next.remove(column(f.price)); // another list with the same one in it: nothing said twice
            f.reportOrders(next);
            f.projection.flush();
            assertEquals(1, countMatching(errors, "data.items.orders"));
        } finally {
            restoreConsole(errors);
        }
        assertTrue(refusesChange(field(field(f.sa.controller, "items"), "orders"), parse("{\"property\": \"nosuch\", \"desc\": true}")));
        assertEquals(0, f.sortedCalls);
    }

    // The tree node lists all groups in tree order with qualified property names. Each group
    // keeps its own priority order and has no sortings on its own node.
    public void testATreesSortingsAreOnTheTreesNode() {
        TreeFixture f = new TreeFixture(fixture -> {
            fixture.column(63, "price", fixture.item);
            fixture.column(64, "rank", fixture.cat);
        });
        f.apply(f.page());
        assertEquals(0, length(field(field(f.data, "t"), "orders")));
        assertFalse(has(field(f.data, "cat"), "orders"));
        assertFalse(has(field(f.data, "item"), "orders"));
        assertFalse(has(field(f.sa.controller, "cat"), "orders"));
        assertFalse(has(field(f.sa.controller, "item"), "orders"));
        // the item group's sortings, then the cat group's: listed in the tree's order, each group's as the form has it
        LinkedHashMap<Column, Boolean> items = new LinkedHashMap<>();
        items.put(column(byName(f.form, "price")), false);
        GUserOrdersController model = f.controllers.userOrders.get(f.item);
        model.updateOrders(f.item, items);
        LinkedHashMap<Column, Boolean> cats = new LinkedHashMap<>();
        cats.put(column(byName(f.form, "rank")), true);
        model.updateOrders(f.cat, cats);
        f.projection.flush();
        JavaScriptObject listed = field(field(f.data, "t"), "orders");
        assertEquals(2, length(listed));
        assertEquals("cat.rank", text(at(listed, 0), "property"));
        assertTrue(isFalse(at(listed, 0), "desc"));
        assertEquals("item.price", text(at(listed, 1), "property"));
        assertTrue(flag(at(listed, 1), "desc"));
        // one model for the tree
        assertSame(f.controllers.userOrders.get(f.cat), model);
        // one order, merged into the tree's list - the other group's stays -, stated as the tree's
        JavaScriptObject member = field(field(f.sa.controller, "t"), "orders");
        callChange(member, parse("{\"property\": \"item.price\", \"desc\": false}"));
        assertEquals(Arrays.asList("cat item rank price"), f.verbs.sorted);
        callChange(member, parse("[{\"property\": \"item.price\", \"desc\": true}]"));
        assertEquals(Arrays.asList("cat item rank price", "cat item price desc"), f.verbs.sorted);
        assertEquals(0, model.getOrders(f.cat).size()); // the cat group, named by none of it, sorted by nothing
        // a name with no group, or a group of no such tree, names nothing
        assertTrue(refusesChange(member, parse("{\"property\": \"price\", \"desc\": true}")));
        assertTrue(refusesChange(member, parse("{\"property\": \"other.price\", \"desc\": true}")));
    }

    // The form's array names only the lower group. The upper one loses its listed sorting alone, in the same request.
    public void testAnOrdersArrayKeepsUnlistedSortingsOfAnOmittedTreeGroup() {
        TreeFixture f = new TreeFixture(tree -> {
            tree.column(63, "price", tree.item);
            tree.column(64, "rank", tree.cat);
            property(tree.form, 65, "unnamed", tree.cat, false, tree.form.mainContainer).integrationSID = null; // NOEXTID
        });
        f.apply(f.page());
        Column unnamed = column(byName(f.form, "unnamed"));
        LinkedHashMap<Column, Boolean> cats = new LinkedHashMap<>();
        cats.put(column(byName(f.form, "rank")), true);
        cats.put(unnamed, false);
        GUserOrdersController model = f.controllers.userOrders.get(f.cat);
        model.updateOrders(f.cat, cats);
        JavaScriptObject form = field(f.sa.controller, "form");
        assertSame(f.verbs.requestPromise, call(form, "changeOrders", "t", parse("[{\"property\": \"item.price\", \"desc\": false}]")));
        assertEquals(Collections.singletonList("cat item null desc price"), f.verbs.sorted); // a NOEXTID property: no integration SID
        assertEquals(Collections.singletonMap(unnamed, false), model.getOrders(f.cat));
        JavaScriptObject listed = field(field(f.data, "t"), "orders");
        assertEquals(1, length(listed));
        assertEquals("item.price", text(at(listed, 0), "property"));
        call(form, "resetOrders", "t");
        assertEquals("cat item", lastOf(f.verbs.sorted));
    }

    // a tree's groups share one FILTERS box, and its user filters are the tree's: one part on the tree's node,
    // data.<tree> - the conditions of all its groups, in the tree's order of the groups, each property named by its
    // group's name and its own -, and a list its member states is the tree's, one request for all the groups. The
    // groups' nodes carry none of it
    public void testATreesFiltersAreOnTheTreesNode() {
        TreeFixture f = new TreeFixture(fixture -> {
            fixture.filtersIn(fixture.a);
            fixture.column(63, "price", fixture.item);
            fixture.column(64, "rank", fixture.cat);
        });
        f.apply(f.page());
        assertEquals(0, length(field(field(f.data, "t"), "filters")));
        // what a condition can be on: the properties of all its groups, the upper group's first, named as `filters`
        // does
        JavaScriptObject properties = field(field(f.data, "t"), "filterProperties");
        assertEquals(2, length(properties));
        assertEquals("cat.rank", text(at(properties, 0), "property"));
        assertEquals("item.price", text(at(properties, 1), "property"));
        assertFalse(has(field(f.data, "cat"), "filters"));
        assertFalse(has(field(f.data, "item"), "filters"));
        assertFalse(has(field(f.sa.controller, "cat"), "filters"));
        assertFalse(has(field(f.sa.controller, "item"), "filters"));
        // the item group's list, then the cat group's: listed in the tree's order, each group's as the form has it
        ArrayList<GPropertyFilter> items = new ArrayList<>();
        items.add(new GPropertyFilter(new GFilter(byName(f.form, "price")), f.item, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.GREATER));
        f.report(f.item, dtos(items));
        ArrayList<GPropertyFilter> cats = new ArrayList<>();
        cats.add(new GPropertyFilter(new GFilter(byName(f.form, "rank")), f.cat, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS));
        f.report(f.cat, dtos(cats));
        f.projection.flush();
        JavaScriptObject listed = field(field(f.data, "t"), "filters");
        assertEquals(2, length(listed));
        assertEquals("cat.rank", text(at(listed, 0), "property"));
        assertEquals("item.price", text(at(listed, 1), "property"));
        // one part for the tree
        assertSame(f.controllers.userFilters.get(f.cat), f.controllers.userFilters.get(f.item));
        // one condition, merged into the tree's list - the other group's condition stays -, sent as the tree's
        JavaScriptObject member = field(field(f.sa.controller, "t"), "filters");
        callChange(member, parse("{\"property\": \"item.price\", \"compare\": \"<\", \"value\": 9}"));
        assertEquals(Arrays.asList("cat item rank= price<"), f.verbs.filtered);
        callChange(member, parse("[]"));
        assertEquals(Arrays.asList("cat item rank= price<", "cat item"), f.verbs.filtered); // all its groups', cleared
        // a name with no group, or a group of no such tree, names nothing
        assertTrue(refusesChange(member, parse("{\"property\": \"price\", \"value\": 9}")));
        assertTrue(refusesChange(member, parse("{\"property\": \"other.price\", \"value\": 9}")));
        assertTrue(refusesChange(member, parse("{\"property\": \"cat.price\", \"value\": 9}")));
        assertEquals(2, f.verbs.filtered.size());
    }

    // ... and a change of one condition merges into the lists the form has, which the tree's list it sends last is -
    // the condition of the other group it stated included -, so two changes in a row both stand, in a batch too; each
    // group's conditions sent in order, the groups top down
    public void testATreesChangeMergesIntoTheListsTheFormLastSent() {
        TreeFixture f = new TreeFixture(fixture -> {
            fixture.filtersIn(fixture.a);
            fixture.column(63, "price", fixture.item);
            fixture.column(64, "rank", fixture.cat);
        });
        f.apply(f.page());
        JavaScriptObject member = field(field(f.sa.controller, "t"), "filters");
        callChange(member, parse("{\"property\": \"item.price\", \"compare\": \">\", \"value\": 1}"));
        callChange(member, parse("{\"property\": \"cat.rank\", \"value\": 2}"));
        batch(f.sa.controller, () -> {
            callChange(member, parse("{\"property\": \"item.price\", \"compare\": \"<\", \"value\": 9}"));
            callChange(member, parse("{\"property\": \"cat.rank\"}"));
        });
        assertEquals(Arrays.asList("cat item price>", "cat item rank= price>", "cat item rank= price<", "cat item price<"),
                f.verbs.filtered);
    }

    // a tree's condition names a property by its group's name and its own, c.name, read up to the group's dot: the
    // group's name has none here, as its node is named, while an integration name may - a property the platform draws,
    // which nothing projects by name, keeps an EXTID with a dot -, and such a name is taken back as `filters` gives it
    public void testATreesConditionNameIsReadUpToTheGroupsDot() {
        TreeFixture f = new TreeFixture(t -> {
            t.treeByThePlatform(); // the platform draws the tree, a view what its FILTERS box holds
            t.filtersIn(t.a);
            GPropertyDraw price = t.column(63, "unit.price", t.item); // ... and the item's column is the platform's
            t.a.children.remove(price); price.container = t.form.mainContainer; t.form.mainContainer.children.add(price);
        });
        f.projection.flush();
        JavaScriptObject properties = field(field(f.data, "t"), "filterProperties");
        assertEquals("item.unit.price", text(at(properties, 0), "property"));
        JavaScriptObject member = field(field(f.sa.controller, "t"), "filters");
        callChange(member, parse("{\"property\": \"item.unit.price\", \"value\": 9}"));
        assertEquals(Arrays.asList("cat item unit.price="), f.verbs.filtered);
        assertTrue(refusesChange(member, parse("{\"property\": \"unit.price\", \"value\": 9}"))); // no group's name
        assertEquals(1, f.verbs.filtered.size());
    }

    // what the platform's filter input controller and toolbar ask of a TREE React draws they ask the tree as a whole
    // (GTreeController): the columns of all its groups, in the tree's order, whatever the form's; a new
    // condition on the first column of the current node's group - the group whose current object was set last, by the
    // server or by the view: a row even it already was -, in its current row, with a column's value in its group's
    // current row; the conditions stated as the tree's, each group's its own list
    public void testATreeReactDrawsAnswersThePlatformsFilterInputController() {
        GPropertyDraw[] columns = new GPropertyDraw[3];
        TreeFixture f = new TreeFixture(t -> { // declared bottom-up: the item's columns before the category's
            columns[1] = t.column(64, "itemName", t.item);
            columns[2] = t.column(65, "price", t.item);
            columns[0] = t.column(63, "catName", t.cat);
        });
        GFormChanges page = f.page();
        put(page, columns[0], f.c1, 1); put(page, columns[0], f.c2, 2);
        put(page, columns[1], f.i15, 15); put(page, columns[1], f.i27, 27);
        put(page, columns[2], f.i15, 150); put(page, columns[2], f.i27, 270);
        f.apply(page);
        GTreeController tree = f.controllers.treeRows.get(f.tree);

        List<Pair<Column, String>> filterColumns = tree.getFilterColumns();
        assertEquals(3, filterColumns.size()); // the top group's, then the group's below
        assertEquals(new Column(columns[0], GGroupObjectValue.EMPTY), filterColumns.get(0).first);
        assertEquals(new Column(columns[1], GGroupObjectValue.EMPTY), filterColumns.get(1).first);
        assertEquals(new Column(columns[2], GGroupObjectValue.EMPTY), filterColumns.get(2).first);
        assertSame(columns[0], tree.getSelectedFilterProperty()); // no current object yet: the top group, on no row
        assertEquals(GGroupObjectValue.EMPTY, tree.getSelectedColumnKey());
        assertEquals(-1, tree.getSelectedRow());

        // as the server reports them: of a tree, one group in an answer, the deepest it read - here the categories,
        // then the items
        GFormChanges category = new GFormChanges();
        category.objects.put(f.cat, f.c2);
        f.apply(category);
        GFormChanges current = new GFormChanges();
        current.objects.put(f.item, f.i27);
        f.apply(current);
        assertTrue(tree.getSelectedRow() >= 0);
        assertSame(columns[1], tree.getSelectedFilterProperty());
        assertEquals(PValue.getPValue(270), tree.getSelectedValue(columns[2], GGroupObjectValue.EMPTY));
        // a column's value in its own group's current row
        assertEquals(PValue.getPValue(2), tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY));

        f.controllers.groups.get(f.cat).changeCurrentKey(f.c1); // the view's own choice, as the form hands it on
        assertSame(columns[0], tree.getSelectedFilterProperty());
        f.controllers.groups.get(f.item).updateCurrentKey(f.i27); // the server reporting a row it already was
        assertSame(columns[1], tree.getSelectedFilterProperty());
        // the top group of an empty tree, reported on a path of NULLs: the top group, on no row - no condition starts
        f.controllers.groups.get(f.cat).updateCurrentKey(new GGroupObjectValue(60, (Serializable) null));
        assertSame(columns[0], tree.getSelectedFilterProperty());
        assertEquals(-1, tree.getSelectedRow());

        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(columns[2]), f.item, GGroupObjectValue.EMPTY, PValue.getPValue(100), GCompare.GREATER));
        f.controllers.userFilters.get(f.item).changeConditions(conditions, null); // the tree's model: one list for its groups
        assertEquals(Arrays.asList("cat item price>"), f.verbs.filtered);
        assertFalse(tree.focusFirstWidget(FocusUtils.Reason.APPLYFILTER)); // the focus is the view's
    }

    // a row of a group below carries the path above it: made current - by the view, or by the server, which reports
    // the deepest group's objects alone -, it makes the rows on that path current in their groups too, as the
    // platform's tree selects one node - so a column's value in its group's current row is the path's, not the row the
    // group was on before
    public void testARowOfAGroupBelowMakesItsPathCurrent() {
        GPropertyDraw[] columns = new GPropertyDraw[2];
        TreeFixture f = new TreeFixture(t -> {
            columns[0] = t.column(63, "catName", t.cat);
            columns[1] = t.column(64, "price", t.item);
        });
        GFormChanges page = f.page();
        put(page, columns[0], f.c1, 1); put(page, columns[0], f.c2, 2);
        put(page, columns[1], f.i15, 150); put(page, columns[1], f.i27, 270);
        page.objects.put(f.cat, f.c1);
        f.apply(page);
        GTreeController tree = f.controllers.treeRows.get(f.tree);
        assertEquals(PValue.getPValue(1), tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY));
        f.controllers.groups.get(f.item).changeCurrentKey(f.i27); // the view's choice under the other category
        assertEquals(PValue.getPValue(2), tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY));
        assertEquals(PValue.getPValue(270), tree.getSelectedValue(columns[1], GGroupObjectValue.EMPTY));
        f.projection.flush();
        assertTrue(flag(f.row(f.cat, f.c2), "current"));
        assertFalse(flag(f.row(f.cat, f.c1), "current"));
        assertTrue(flag(f.row(f.item, f.i27), "current"));
        GFormChanges answer = new GFormChanges(); // the server reporting an item under the first category: its alone
        answer.objects.put(f.item, f.i15);
        f.apply(answer);
        assertEquals(PValue.getPValue(1), tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY));
        assertTrue(flag(f.row(f.cat, f.c1), "current"));
        assertFalse(flag(f.row(f.cat, f.c2), "current"));
    }

    // ... and leaves the groups below it on no row, as the server has them - it drops their objects when a row above
    // is chosen, and reports nothing for them -: no row of theirs says `current`, and a column of theirs has no
    // current value to start a condition with, until a row is chosen there again - by the view, or by the server
    public void testARowMadeCurrentLeavesTheGroupsBelowOnNoRow() {
        GPropertyDraw[] columns = new GPropertyDraw[1];
        TreeFixture f = new TreeFixture(t -> columns[0] = t.column(64, "price", t.item));
        GFormChanges page = f.page();
        put(page, columns[0], f.i15, 150); put(page, columns[0], f.i27, 270);
        page.objects.put(f.item, f.i15); // the server reporting an item: the path above it current with it
        f.apply(page);
        GTreeController tree = f.controllers.treeRows.get(f.tree);
        assertEquals(PValue.getPValue(150), tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY));
        f.controllers.groups.get(f.cat).changeCurrentKey(f.c2); // the view's choice of a category
        assertNull(tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY)); // no item is current now
        f.projection.flush();
        assertTrue(flag(f.row(f.cat, f.c2), "current"));
        assertFalse(flag(f.row(f.item, f.i15), "current"));
        GFormChanges answer = new GFormChanges(); // the server reporting an item under it
        answer.objects.put(f.item, f.i27);
        f.apply(answer);
        assertTrue(flag(f.row(f.item, f.i27), "current"));
        answer = new GFormChanges(); // ... and then a category: the item's group on no row again
        answer.objects.put(f.cat, f.c1);
        f.apply(answer);
        assertFalse(flag(f.row(f.item, f.i27), "current"));
        assertNull(tree.getSelectedValue(columns[0], GGroupObjectValue.EMPTY));
    }

    // ... and what the platform's toolbar's two buttons open over these rows (GTreeController), as over the platform's
    // tree: the current node and every node under it, as the tree's own member does
    // (testATreesOwnMemberOpensItsCurrentNode), or the tree from the current node's group down - nothing with no
    // current node
    public void testATreesToolbarOpensItsCurrentNodeOrAllOfIt() {
        TreeFixture f = new TreeFixture(t -> t.cat.isRecursive = true); // a category hangs under a category
        GGroupObjectValue c3 = new GGroupObjectValue(60, 3), c4 = new GGroupObjectValue(60, 4);
        f.apply(nestedPage(f, c3, c4));
        GTreeController tree = f.controllers.treeRows.get(f.tree);
        tree.expandTree(); // no node current yet
        assertEquals(0, f.verbs.asked.size());
        f.controllers.groups.get(f.cat).updateCurrentKey(f.c1);
        tree.expandCurrent(); // the platform's button: published once its event is over
        assertEquals(Arrays.asList("expand current cat 1"), f.verbs.asked);
        f.projection.publish(); // as the projection's own, then
        assertTrue(flag(f.row(f.cat, c4), "expanded")); // under it all the way down
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded")); // ... and nothing else

        tree.expandTree();
        assertEquals(Arrays.asList("expand current cat 1", "expand all cat"), f.verbs.asked);
        f.projection.publish();
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        f.controllers.groups.get(f.item).updateCurrentKey(f.i15); // the current node an item: from its group down
        tree.expandTree();
        assertEquals("expand all item", f.verbs.asked.get(2));
    }

    // a closed form refuses opening a loaded React tree before the tree is asked: one refusal a call, handled, so a
    // view that drops it is not reported an unhandled rejection
    public void testOpeningALoadedReactTreeOnAClosedFormHandlesEveryRefusal() {
        JsniTestSupport.installPageSetup();
        GFormControllerTest.installPageHelpers();
        TreeFixture f = new TreeFixture(t -> {
            t.toolbarIn(t.a);
            t.filterControlsIn(t.a);
        });
        f.form.mainContainer.custom = null;
        f.form.mainContainer.lines = 1;
        f.form.mainContainer.childrenAlignment = GFlexAlignment.START;
        for (GContainer container : Arrays.asList(f.form.mainContainer, f.a)) {
            container.span = 1;
            container.setAlignment(GFlexAlignment.STRETCH);
        }
        f.form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = GFormControllerTest.controllerApart(f.form);
        GFormChanges shown = closedPage(f);
        shown.objects.put(f.cat, f.c1);
        controller.applyRemoteChanges(shown, -1);
        GFormControllerTest.closeForm(controller);
        ArrayList<String> errors = new ArrayList<>();
        delayTestFinish(5000);
        JavaScriptObject rejected = rejectedPromises(() -> {
            for (String method : Arrays.asList("expandCurrent", "expandTree"))
                then((JavaScriptObject) call(controller.controller, method, "t"), answer -> fail("resolved"), errors::add);
        });
        assertEquals(2, length(rejected)); // one refusal a call: the tree is not asked to open
        for (int i = 0; i < length(rejected); i++)
            assertTrue("refusal " + i, flag(at(rejected, i), "handled"));
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(Arrays.asList("Form is closed", "Form is closed"), errors);
            finishTest();
        });
    }

    // Include refusals the caller never receives in the handler check.
    private static native JavaScriptObject rejectedPromises(Runnable run) /*-{
        var reject = $wnd.Promise.reject, rejected = [];
        $wnd.Promise.reject = function (reason) {
            var promise = reject.call(this, reason), caught = promise['catch'];
            var entry = {handled: false};
            rejected.push(entry);
            promise['catch'] = function (handler) {
                entry.handled = true;
                return caught.call(this, handler);
            };
            return promise;
        };
        try {
            run.@java.lang.Runnable::run()();
        } finally {
            $wnd.Promise.reject = reject;
        }
        return rejected;
    }-*/;

    // a recursive tree's page: 3 under 1, 4 under 3, 1's item loaded; 2 closed - all of them with children
    private static GFormChanges nestedPage(TreeFixture f, GGroupObjectValue c3, GGroupObjectValue c4) {
        GFormChanges page = new GFormChanges();
        page.gridObjects.put(f.cat, rows(c4, f.c1, f.c2, c3)); // a row before the one it hangs under
        page.parentObjects.put(f.cat, rows(c3, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, f.c1));
        NativeHashMap<GGroupObjectValue, Integer> expandables = counts(f.c1, 2, f.c2, 1);
        expandables.put(c3, 1); expandables.put(c4, 1);
        page.expandables.put(f.cat, expandables);
        page.gridObjects.put(f.item, rows(f.i15));
        page.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY));
        return page;
    }

    // where React draws a tree's rows the tree has a node of its own there, as a group has where its rows are - here
    // with nothing else of the tree drawn, no toolbar, no filters -, and on it the one verb only the tree has: its
    // current node opened, and every node under it - read when it is called: nothing before a node is current, nor for
    // a node with no children -, shown so at once all the way down, and waiting, until the answer to its request says
    // what the rows are: an answer to an earlier request leaves it as asked
    public void testATreesOwnMemberOpensItsCurrentNode() {
        TreeFixture f = new TreeFixture(t -> t.cat.isRecursive = true);
        GGroupObjectValue c3 = new GGroupObjectValue(60, 3), c4 = new GGroupObjectValue(60, 4);
        GFormChanges page = nestedPage(f, c3, c4);
        f.apply(page);
        JavaScriptObject tree = field(f.sa.controller, "t");
        assertEquals("expandCurrent,orders", keysOf(tree)); // the tree's own and its sortings: no toolbar is drawn here
        assertSame(f.verbs.requestPromise, call(tree, "expandCurrent")); // no current node: nothing to open
        assertTrue(f.verbs.asked.isEmpty());
        f.verbs.asked.clear();

        f.controllers.groups.get(f.cat).updateCurrentKey(f.c1);
        f.projection.flush();
        int publications = f.publications;
        assertSame(f.verbs.requestPromise, call(tree, "expandCurrent"));
        assertEquals(Collections.singletonList("expand current cat 1"), f.verbs.asked);
        assertEquals(publications + 1, f.publications); // shown at once
        assertTrue(flag(f.row(f.cat, c3), "expanded")); // ... all the way down
        assertTrue(flag(f.row(f.cat, c4), "expanded"));
        assertTrue(flag(f.row(f.cat, c4), "loading")); // ... its children asked for
        assertTrue(isFalse(f.row(f.cat, f.c2), "expanded")); // ... and nothing else
        GFormChanges earlier = new GFormChanges(); // an answer to a request before it: still as asked
        earlier.gridObjects.put(f.cat, page.gridObjects.get(f.cat));
        earlier.parentObjects.put(f.cat, page.parentObjects.get(f.cat));
        f.answer(earlier, 0);
        assertTrue(flag(f.row(f.cat, c4), "expanded"));
        assertTrue(flag(f.row(f.cat, c4), "loading"));
        GGroupObjectValue c5 = new GGroupObjectValue(60, 5);
        GFormChanges answer = new GFormChanges(); // its own: 4's child has come, and 4 is open as the rows say
        answer.gridObjects.put(f.cat, rows(c4, f.c1, f.c2, c3, c5));
        answer.parentObjects.put(f.cat, rows(c3, GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY, f.c1, c4));
        f.answer(answer, 1);
        assertTrue(flag(f.row(f.cat, c4), "expanded"));
        assertFalse(own(f.row(f.cat, c4), "loading"));

        f.controllers.groups.get(f.item).updateCurrentKey(f.i15); // a node with no children: nothing to open
        assertSame(f.verbs.requestPromise, call(tree, "expandCurrent"));
        assertEquals(Collections.singletonList("expand current cat 1"), f.verbs.asked);
    }

    // ... read when it is called, in a batch too: the row a view made current before it in the batch is the node it
    // opens - both going in the batch's one request, in that order, as the server makes them -, and the projection is
    // published once, when the batch ends
    public void testInABatchTheTreesMemberOpensTheRowMadeCurrentBeforeIt() {
        TreeFixture f = new TreeFixture();
        f.apply(closedPage(f)); // 1 open, 2 closed - both with children
        JavaScriptObject tree = field(f.sa.controller, "t"), cat = field(f.sa.controller, "cat");
        int publications = f.publications;
        batch(f.sa.controller, () -> {
            assertSame(f.verbs.batchPromise, call(cat, "change", f.row(f.cat, f.c2)));
            assertSame(f.verbs.batchPromise, call(tree, "expandCurrent"));
        });
        assertEquals(Arrays.asList("batch", "current cat 2", "expand current cat 2", "sent"), f.verbs.asked);
        assertEquals(publications + 1, f.publications); // once, when it ended
        assertTrue(flag(f.row(f.cat, f.c2), "current"));
        assertTrue(flag(f.row(f.cat, f.c2), "expanded")); // shown opened at once
        assertTrue(flag(f.row(f.cat, f.c2), "loading"));
        assertTrue(sameField(field(f.data, "t"), "current", f.row(f.cat, f.c2), "key")); // the tree's current row
        f.answer(openPage(f), (int) f.verbs.requestIndex); // the batch's answer: 2's child has come
        assertTrue(flag(f.row(f.cat, f.c2), "expanded"));
        assertFalse(own(f.row(f.cat, f.c2), "loading"));
    }

    // what opens a tree in bulk has one member each, whoever draws what: where React draws the rows, the tree's own
    // expandCurrent() and the top group's expandAll() - a view's part of the toolbar over those rows gives no second
    // pair, in the same container or in another, where it opens nothing at all (given up: one member each, wherever the
    // toolbar is drawn) -; where the platform draws them, a view's part of the toolbar has the platform's two buttons
    // as members, opening the platform's tree - no group's node there, nor the tree's current row -; and a toolbar the
    // design hides, or makes platform-drawn, is the platform's, given the rows React draws as its own buttons are
    public void testATreeIsOpenedInBulkByOneMemberEach() {
        TreeFixture same = new TreeFixture(t -> t.toolbarIn(t.a)); // the rows and the toolbar in one container
        same.apply(closedPage(same));
        JavaScriptObject tree = field(same.sa.controller, "t");
        assertEquals("expandCurrent,export,filterControlsVisible,orders", keysOf(tree));
        assertTrue(has(field(same.sa.controller, "cat"), "expandAll")); // the whole tree: the top group's
        same.controllers.groups.get(same.cat).updateCurrentKey(same.c2);
        call(tree, "expandCurrent");
        assertEquals(Collections.singletonList("expand current cat 2"), same.verbs.asked); // the rows React draws opened

        TreeFixture split = new TreeFixture(t -> t.toolbarIn(t.b())); // ... in two: the rows' and the toolbar's
        assertEquals("expandCurrent,orders", keysOf(field(split.sa.controller, "t")));
        assertEquals("export,filterControlsVisible", keysOf(field(split.sb.controller, "t")));

        TreeFixture platform = new TreeFixture(t -> { t.treeByThePlatform(); t.toolbarIn(t.a); }); // its tree's
        JavaScriptObject platformTree = field(platform.sa.controller, "t");
        assertEquals("expandCurrent,expandTree,export,filterControlsVisible", keysOf(platformTree));
        assertFalse(has(platform.sa.controller, "cat")); // the rows are the platform's: no node of a group here
        platform.projection.flush();
        assertFalse(has(field(platform.data, "t"), "current")); // ... nor the tree's current row: the platform's has it
        call(platformTree, "expandCurrent");
        call(platformTree, "expandTree");
        assertEquals(Arrays.asList("expand current", "expand tree"), platform.controllers.platformTree);

        TreeFixture hidden = new TreeFixture(t -> { t.toolbarIn(t.a); t.tree.toolbar.visible = false; });
        TreeFixture platformDrawn = new TreeFixture(t -> { t.toolbarIn(t.a); t.tree.toolbar.platformDrawn = true; });
        for (TreeFixture f : Arrays.asList(hidden, platformDrawn)) {
            TreeToolbarDouble toolbar = (TreeToolbarDouble) f.controllers.treeToolbars.get(f.tree);
            assertEquals(Arrays.asList(f.controllers.treeRows.get(f.tree)), toolbar.treeRows);
            assertEquals("expandCurrent,orders", keysOf(field(f.sa.controller, "t")));
        }
    }

    // where a view draws a TREE's toolbar, the toolbar is a part of the TREE there, on the tree's node, one for all its
    // groups: what its filter button shows - the platform's controls, shown and hidden as a group's toolbar's button
    // shows and hides them - is on the tree's node, and its buttons are members on the tree's, whatever the flags say,
    // as the platform's tree shows them - over the rows React draws, as here, the filter button and the export, the
    // tree's own expandCurrent() beside them -; the groups' nodes carry none of it
    public void testATreesToolbarAViewDrawsIsAPartOfTheTree() {
        TreeFixture f = new TreeFixture(t -> {
            t.toolbarIn(t.a);
            t.tree.toolbar.showPrintGroupXls = false; t.tree.toolbar.showFilters = false; // not a tree's
            t.filter = new PanelDouble();
        });
        assertFalse(f.controllers.treeToolbars.get(f.tree) instanceof ToolbarDouble);
        f.apply(closedPage(f));
        JavaScriptObject tree = field(f.sa.controller, "t");
        for (String name : Arrays.asList("filterControlsVisible", "export")) {
            assertTrue(name, has(tree, name));
            assertFalse(name, has(field(f.sa.controller, "cat"), name)); // the tree's, not its groups'
            assertFalse(name, has(field(f.sa.controller, "item"), name));
        }
        assertFalse(has(tree, "expandTree")); // the whole tree is the top group's expandAll()
        assertTrue(isFalse(field(f.data, "t"), "filterControlsVisible"));
        assertFalse(has(field(f.data, "cat"), "filterControlsVisible"));
        assertSame(f.verbs.requestPromise, callChange(field(tree, "filterControlsVisible"), true));
        assertTrue(f.filter.shown);
        f.projection.flush();
        assertTrue(flag(field(f.data, "t"), "filterControlsVisible"));

        f.controllers.groups.get(f.cat).updateCurrentKey(f.c2);
        call(tree, "expandCurrent"); // the tree's own, beside the toolbar's members
        call(tree, "export");
        assertEquals(Arrays.asList("expand current cat 2", "export tree 60"), f.verbs.asked);
        batch(f.sa.controller, () -> {
            call(tree, "expandCurrent"); // opens nodes: an edit, made in the batch
            call(tree, "export"); // asks the server, changing nothing: refused, not thrown
        });
        assertEquals(Arrays.asList("batch", "expand current cat 2", "sent"), f.verbs.asked.subList(2, f.verbs.asked.size()));
    }

    // the TREE's current row, on its node where React draws its rows - data.<tree>.current: the key of the current
    // node's row, written as `key` is, so `row.key === data.t.current` holds, as `parent` does -, null while the tree
    // has no current row loaded - before any is chosen, while the current node's group is on no row, while its row
    // has not come or has gone -, never a row above it in its stead; rewritten only when it changes - not when a cell
    // does, nor when what is asked of the nodes does
    public void testATreesNodeSaysItsCurrentRow() {
        GPropertyDraw[] columns = new GPropertyDraw[1];
        TreeFixture f = new TreeFixture(t -> columns[0] = t.column(64, "price", t.item));
        f.projection.flush();
        assertTrue(has(field(f.data, "t"), "current")); // there from the start: an empty tree has no current row
        assertTrue(isNullField(field(f.data, "t"), "current"));
        GFormChanges page = closedPage(f);
        put(page, columns[0], f.i16, 150);
        f.apply(page);
        assertTrue(isNullField(field(f.data, "t"), "current")); // rows, none chosen
        GFormChanges chosen = new GFormChanges(); // the server reporting an item, the path above it with it
        chosen.objects.put(f.item, f.i15);
        f.apply(chosen);
        assertTrue(sameField(field(f.data, "t"), "current", f.row(f.item, f.i15), "key"));
        f.controllers.groups.get(f.cat).changeCurrentKey(f.c2); // the view's choice of a category: the category
        f.projection.flush();
        assertTrue(sameField(field(f.data, "t"), "current", f.row(f.cat, f.c2), "key"));
        chosen = new GFormChanges(); // ... and the server's of an item under the first: the path moved
        chosen.objects.put(f.item, f.i16);
        f.apply(chosen);
        assertTrue(sameField(field(f.data, "t"), "current", f.row(f.item, f.i16), "key"));

        JavaScriptObject node = field(f.data, "t"); // a cell changing, or a node asked to open, rewrites none of it
        GFormChanges cell = new GFormChanges();
        put(cell, columns[0], f.i16, 160);
        f.apply(cell);
        call(field(f.sa.controller, "cat"), "expand", f.row(f.cat, f.c2));
        assertSame(node, field(f.data, "t"));

        GFormChanges gone = new GFormChanges(); // the current row taken away - by a filter, say -: none, not the
        gone.gridObjects.put(f.item, rows(f.i15)); // category above it
        gone.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY));
        f.apply(gone);
        assertTrue(isNullField(field(f.data, "t"), "current"));
        GFormChanges back = new GFormChanges(); // ... and back
        back.gridObjects.put(f.item, rows(f.i15, f.i16));
        back.parentObjects.put(f.item, rows(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY));
        f.apply(back);
        assertTrue(sameField(field(f.data, "t"), "current", f.row(f.item, f.i16), "key"));

        GFormChanges none = new GFormChanges(); // the current node's group on no row, reported on a path of nulls
        none.objects.put(f.item, new GGroupObjectValue(2, new int[]{60, 61}, new Serializable[]{null, null}));
        f.apply(none);
        assertTrue(isNullField(field(f.data, "t"), "current"));
    }

    // where a view draws a TREE's filter controls, they are a part of the tree there, on the tree's node, one for all
    // its groups, as a group's are on the group's: members on the tree's, which give the commands of the tree's filter
    // controller once it binds them, and what the apply button shows on its node
    public void testATreesFilterControlsAViewDrawsAreAPartOfTheTree() {
        TreeFixture f = new TreeFixture(t -> t.filterControlsIn(t.a));
        GFilterControlsController controls = f.controllers.filterControls.get(f.tree);
        assertNotNull(controls); // not the platform's
        f.apply(closedPage(f));
        JavaScriptObject tree = field(f.sa.controller, "t"), node = field(f.data, "t");
        for (String name : Arrays.asList("addFilter", "applyFilters", "resetFilters")) {
            assertTrue(name, has(tree, name));
            assertFalse(name, has(field(f.sa.controller, "cat"), name));
        }
        assertTrue(isFalse(node, "filtersManual"));
        assertTrue(isFalse(node, "filtersPending"));
        PanelDouble handler = new PanelDouble(); // the tree's filter input controller, binding them
        controls.bind(handler, f.controllers.userFilters.get(f.cat));
        call(tree, "resetFilters");
        assertEquals(Arrays.asList("reset"), handler.calls);
    }

    // where a view draws what the group's FILTERS box holds, the controller of the box, which the platform wires up
    // where it would build its panel (createFiltersControllers), is the commands over the conditions the view draws
    // - an object of their own, not the part that shows them -, with no condition rows: each key writes into the
    // table's user filters, sent at once, as a pivot's drill-down does, whoever draws the box (the table's
    // replaceFilterConditions) - F3 and Alt+F3 on no cell, and typing, nothing; F3 on a cell its condition in the
    // list, Alt+F3 its condition alone; Shift+F3, Escape and the controls' reset an empty list
    public void testThePlatformsFilterCommandsWorkOnTheConditionsAViewDraws() {
        Fixture f = new Fixture(Fixture::filtersApart);
        FilterControlsDouble controls = new FilterControlsDouble(); // FILTERCONTROLS a view draws: no platform ones
        RecordingTableController table = new RecordingTableController();
        table.bindFilter(viewCommands(f, table, controls));
        assertNotSame(f.controllers.userFilters.get(f.group), table.getFilter()); // the commands, not the part
        assertSame(table.getFilter(), controls.handler); // ... which the view's controls give
        table.addFilter(null); table.replaceFilter(null); table.quickEditFilter(null, null, null); // on no cell, typing
        assertEquals(0, f.filtersCalls.size()); // ... change nothing
        f.reportFilters(dtos(Arrays.asList(new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS))));
        table.selectedProperty = f.price; table.selectedValue = PValue.getPValue(5); table.selectedRow = 0;
        table.addFilter(null); // F3 on a cell: its condition, in the list the form has
        table.replaceFilter(null); // Alt+F3 on a cell: alone
        table.resetFilters(); // Shift+F3, Escape, the controls' reset
        ArrayList<GPropertyFilter> drillDown = new ArrayList<>();
        drillDown.add(new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(3), GCompare.EQUALS));
        f.userFilters().replaceConditions(drillDown); // a pivot cell's drill-down
        assertEquals(Arrays.asList("changeFilters items quantity= price=", "changeFilters items price=", "changeFilters items",
                "changeFilters items quantity="), f.filtersCalls);
    }

    // a key typed in a column of the platform's table goes to whichever filter input controller the table has, as its
    // keys do: the panel's editor takes it, and where a view draws the conditions nothing starts - no list is stated
    public void testTypingInAColumnStartsNoConditionWhereAViewDrawsThem() {
        Fixture f = new Fixture(Fixture::filtersApart);
        RecordingTableController table = onCell(f.price, 0, PValue.getPValue(5));
        table.bindFilter(viewCommands(f, table, new FilterControlsDouble()));
        table.quickEditFilter(null, f.price, GGroupObjectValue.EMPTY);
        assertEquals(0, f.filtersCalls.size());
    }

    // over conditions a view draws, the commands bind the controls with no editors of the platform's - the add they
    // give all the same, the FILTERS box being there -; the manual apply mode is the client's setting, a view's apply
    // button being always there - off here: not manual -, and the apply sends nothing with nothing waiting, refusing
    // nothing
    public void testAViewsConditionsHaveNoEditorsAndTheApplySendsWhatWaits() {
        Fixture f = new Fixture(fixture -> { fixture.filtersApart(); fixture.filterControlsIn(fixture.c); });
        GFilterControlsController controls = f.controllers.filterControls.get(f.group.grid);
        RecordingTableController table = onCell(f.price, 0, PValue.getPValue(5));
        table.bindFilter(viewCommands(f, table, controls));
        assertTrue(table.getFilter().hasFiltersContainer());
        f.projection.flush();
        JavaScriptObject node = field(f.snapshots[2], "items");
        assertTrue(isFalse(node, "filtersManual"));
        assertTrue(isFalse(node, "filtersPending"));
        call(field(f.sc.controller, "items"), "applyFilters"); // nothing waits
        assertEquals(0, f.filtersCalls.size());
        FilterControlsDouble platform = new FilterControlsDouble(); // the platform's buttons, as the commands bind them
        GFilterInputController commands = viewCommands(f, table, platform);
        assertSame(commands, platform.handler);
    }
    // the commands over the conditions a view draws, over what draws the rows, with the controls given, as the form
    // wires them - no toolbar, no panel -, the model they write into the group's now, the server's lists reaching it
    private static GFilterInputController viewCommands(Fixture f, GTableController rows, GFilterControlsController controls) {
        GReactFormData.FiltersControllers made = f.projection.createFiltersControllers(f.group.grid, rows, f.transport, new GFilterControlsToggle(null, controls, null), GReactFormData.PlatformFilters.NONE);
        for (GGroupObject group : f.group.grid.getGroups())
            f.controllers.userFilters.put(group, made.userFilters);
        return made.input;
    }

    // ... a command that makes a condition makes it at once, as F3 and Enter make one on the platform's panel: the one
    // the table's cell starts (GReactFormData.getCellCondition), put where a condition on its property already is
    // (GUserFiltersController.putCondition)
    public void testACellStartsTheConditionOfItsColumnComparedTheDefaultWayWithItsValue() {
        Fixture f = new Fixture();
        GPropertyFilter condition = GReactFormData.getCellCondition(onCell(f.price, 0, PValue.getPValue(5)), column -> null);
        assertSame(f.price, condition.column.property);
        assertSame(f.group, condition.groupObject);
        assertEquals(GGroupObjectValue.EMPTY, condition.column.columnKey);
        assertEquals(GCompare.EQUALS, condition.compare);
        assertEquals(PValue.getPValue(5), condition.value.value);
    }
    // a table on a cell - of a property, in a row, -1 for none - and that cell's value
    private static RecordingTableController onCell(GPropertyDraw property, int row, PValue value) {
        RecordingTableController table = new RecordingTableController();
        table.selectedProperty = property; table.selectedRow = row; table.selectedValue = value;
        return table;
    }
    // ... and what a value on a column starts from in a list, as the working list gives it (GUserFiltersController
    // .getValueBase): the first condition on the column
    private static Function<Column, GPropertyFilter> firstOn(List<GPropertyFilter> conditions) {
        return column -> {
            for (GPropertyFilter condition : conditions)
                if (condition.column.equals(column))
                    return condition;
            return null;
        };
    }

    // a table on no row names a column all the same - an empty grid its first, a pivot, a map, a calendar or a custom
    // view, which have no cell, their first property -, and has no value there: a condition made at once would filter
    // by NULL and empty the rows, so none is started. An empty cell of a row is a NULL value all the same
    public void testATableOnNoRowStartsNoCondition() {
        Fixture f = new Fixture();
        assertNull(GReactFormData.getCellCondition(onCell(f.price, -1, null), column -> null));

        GPropertyFilter condition = GReactFormData.getCellCondition(onCell(f.price, 0, null), column -> null);
        assertSame(f.price, condition.column.property);
        assertNull(condition.value.value);
    }

    // what a view could not name in data.<g>.filters - it would filter the rows by a condition nobody is shown -, and
    // what shows another value than it filters by
    public void testACellAViewCannotNameOrWithAnotherValueStartsNoCondition() {
        Fixture f = new Fixture();
        GPropertyDraw unnamed = f.property(75, "hidden", f.group, true, f.a);
        unnamed.integrationSID = null;
        assertNull(GReactFormData.getCellCondition(onCell(unnamed, 0, PValue.getPValue(5)), column -> null));

        GPropertyDraw action = f.property(73, "approve", f.group, true, f.a);
        action.valueType = GActionType.instance;
        assertNull(GReactFormData.getCellCondition(onCell(action, 0, null), column -> null));

        GPropertyDraw inColumns = f.property(74, "perColumn", f.group, true, f.a);
        inColumns.columnGroupObjects = new ArrayList<>(Arrays.asList(new GGroupObject()));
        RecordingTableController onColumn = onCell(inColumns, 0, PValue.getPValue(5)); // ... on the column the table is on
        onColumn.selectedColumnKey = f.two;
        assertEquals(new Column(inColumns, f.two), GReactFormData.getCellCondition(onColumn, column -> null).column);

        GPropertyDraw different = f.property(76, "shown", f.group, true, f.a);
        different.differentValue = true;
        assertNull(GReactFormData.getCellCondition(onCell(different, 0, PValue.getPValue(5)), column -> null));
    }

    // ... but a selection's cell, which holds its options, starts the condition with its value - the option picked, the
    // one the view is given and the cell is copied by -, read by the property's FILTER type, NULL with none picked; of
    // several values none
    public void testASelectionCellStartsTheConditionWithTheValuePicked() {
        Fixture f = new Fixture(r -> {
            r.status = r.selection(27, "status", true, new GSelect(false, false, false, false, null));
            r.tags = r.selection(28, "tags", true, new GSelect(true, false, false, false, ", "));
        });
        String separator = MainFrame.matchSearchSeparator;
        MainFrame.matchSearchSeparator = ","; // the client's setting, as the server gives it: '=' escapes it in a string
        try {
            GPropertyFilter condition = GReactFormData.getCellCondition(onCell(f.status, 0, PValue.getPValue(STATUS_OPTIONS)), column -> null);
            assertSame(f.status, condition.column.property);
            assertEquals(GCompare.EQUALS, condition.compare);
            assertEquals(PValue.getPValue("New"), condition.value.value);
        } finally {
            MainFrame.matchSearchSeparator = separator;
        }
        GPropertyFilter condition = GReactFormData.getCellCondition(onCell(f.status, 0, PValue.getPValue(STATUS_OPTIONS.replace(", \"selected\": true", ""))), column -> null);
        assertNull(condition.value.value);

        JsniTestSupport.installDates(); // a date's text is read by moment
        f.status.valueType = GDateType.instance;
        condition = GReactFormData.getCellCondition(onCell(f.status, 0, PValue.getPValue(
                "[{\"name\": \"2026-01-02\", \"objects\": {\"obj2\": 581}, \"selected\": true}]")), column -> null);
        assertEquals("2026-01-02", GDateType.instance.formatISOString(condition.value.value));

        assertNull(GReactFormData.getCellCondition(onCell(f.tags, 0, PValue.getPValue(TAG_OPTIONS)), column -> null));
    }

    // F3 on a selection grouped in COLUMNS takes the value picked in the current column of the current row
    public void testF3OnASelectionInColumnsTakesThePickOfThatColumn() {
        Fixture f = new Fixture(r -> {
            r.addColumns();
            r.filtersBesideRows();
            r.status = r.selection(27, "status", true, new GSelect(false, false, false, false, null));
            r.status.columnGroupObjects = new ArrayList<>(Arrays.asList(r.kinds));
        });
        GFormChanges delta = f.kindsDelta(7, 8);
        put(delta, f.status, GGroupObjectValue.getFullKey(f.one, Fixture.kind(7)), STATUS_OPTIONS);
        put(delta, f.status, GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), STATUS_OPTIONS.replace("New", "Open"));
        f.apply(delta);
        call(field(field(f.sa.controller, "items"), "properties"), "change", parse("{\"property\": \"status\", \"column\": 8}"));
        String separator = MainFrame.matchSearchSeparator;
        MainFrame.matchSearchSeparator = ",";
        try {
            call(field(f.sa.controller, "form"), "addFilter", "items");
        } finally {
            MainFrame.matchSearchSeparator = separator;
        }
        GPropertyFilter condition = f.stated.get(0);
        assertEquals(new Column(f.status, Fixture.kind(8)), condition.column);
        assertEquals(PValue.getPValue("Open"), condition.value.value);
    }

    // F3 on a property already filtered by takes the place of the first condition on it, so a range's other bound
    // stays; on a property not filtered by, it is appended
    public void testAConditionTakesThePlaceOfTheFirstOnItsProperty() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        f.reportFilters(dtos(Arrays.asList(condition(f.price, 1), condition(f.quantity, 2), condition(f.price, 3))));
        f.userFilters().putCondition(condition(f.price, 5));
        assertEquals(Arrays.asList(PValue.getPValue(5), PValue.getPValue(2), PValue.getPValue(3)), values(f.stated));
        f.reportFilters(dtos(Arrays.asList(condition(f.quantity, 2))));
        f.userFilters().putCondition(condition(f.price, 5));
        assertEquals("changeFilters items quantity= price=", f.filtersCalls.get(1));
    }
    private static List<PValue> values(List<GPropertyFilter> conditions) {
        List<PValue> values = new ArrayList<>();
        for (GPropertyFilter condition : conditions)
            values.add(condition.value.value);
        return values;
    }
    private static GPropertyFilter condition(GPropertyDraw property, int value) {
        return new GPropertyFilter(new GFilter(property), property.groupObject, GGroupObjectValue.EMPTY, PValue.getPValue(value), null);
    }

    // a value given a column goes by one rule for the platform's panel and a view (GUserFiltersController): the first
    // condition on the COLUMN - a property grouped in columns has one per column key, the platform's panel stating a
    // condition on one of them; a property not grouped in columns is its one column, the one a view names
    public void testAConditionIsTheFirstOnItsColumn() {
        Fixture f = new Fixture(Fixture::filtersBesideRows);
        GPropertyDraw perColumn = f.property(74, "perColumn", f.group, true, f.a);
        perColumn.columnGroupObjects = new ArrayList<>(Arrays.asList(new GGroupObject()));
        GGroupObjectValue one = new GGroupObjectValue(30, 1), two = new GGroupObjectValue(30, 2);
        GPropertyFilter first = new GPropertyFilter(new GFilter(perColumn), f.group, one, PValue.getPValue(1), null);
        GPropertyFilter second = new GPropertyFilter(new GFilter(perColumn), f.group, two, PValue.getPValue(2), null);
        GPropertyFilter price = condition(f.price, 3);
        f.reportFilters(dtos(Arrays.asList(first, second, price)));
        GUserFiltersController userFilters = f.userFilters();

        assertEquals(PValue.getPValue(2), userFilters.getValueBase(new Column(perColumn, two), false).value.value);
        assertEquals(PValue.getPValue(3), userFilters.getValueBase(new Column(f.price, GGroupObjectValue.EMPTY), false).value.value);
        assertNull(userFilters.getValueBase(new Column(f.quantity, GGroupObjectValue.EMPTY), false));
        userFilters.putCondition(second.restated(PValue.getPValue(5), false, GCompare.GREATER, true));
        assertEquals(Arrays.asList(PValue.getPValue(1), PValue.getPValue(5), PValue.getPValue(3)), values(f.stated));
        assertEquals(two, f.stated.get(1).column.columnKey);
        userFilters.removeCondition(new Column(perColumn, one));
        assertEquals(Arrays.asList(PValue.getPValue(5), PValue.getPValue(3)), values(f.stated));
        // a new one on a column: of its property's group and its key, compared the property's default way, AND
        GPropertyFilter created = GPropertyFilter.getBase(new Column(perColumn, two), null);
        assertEquals(two, created.column.columnKey);
        assertSame(f.group, created.groupObject);
        assertEquals(perColumn.getDefaultCompare(), created.compare);
        assertFalse(created.negation);
        assertTrue(created.junction);
        assertNull(created.value.value);
    }

    // F3 gives the cell's value to its property as a value is given a property's FILTER (a FILTER is a user filter
    // given in advance, one rule for both): in the place of the first condition on it, its comparison, negation and
    // junction kept - "NOT price > 100 OR ..." on a cell of 250 is "NOT price > 250 OR ...", not "price = 250 AND ..." -
    // and the value's separator escaped by the comparison kept, as the panel's row puts a cell's value into itself; with
    // none on it, a new one, the default way
    public void testACellsConditionKeepsTheWayOfTheFirstOnItsProperty() {
        Fixture f = new Fixture();
        GPropertyDraw name = f.property(75, "name", f.group, true, f.a);
        name.valueType = new GStringType(GExtInt.UNLIMITED, false, false);
        GPropertyFilter over = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(100), true, GCompare.GREATER, false);
        GPropertyFilter part = new GPropertyFilter(new GFilter(name), f.group, GGroupObjectValue.EMPTY, PValue.getPValue("ab"), GCompare.CONTAINS);
        ArrayList<GPropertyFilter> conditions = new ArrayList<>(Arrays.asList(over, part));

        GPropertyFilter condition = GReactFormData.getCellCondition(onCell(f.price, 0, PValue.getPValue(250)), firstOn(conditions));
        assertEquals(GCompare.GREATER, condition.compare);
        assertTrue(condition.negation);
        assertFalse(condition.junction);
        assertEquals(PValue.getPValue(250), condition.value.value);

        // '_' is a pattern's wildcard where a string is compared by containing it, and a plain character by '>'
        String separator = MainFrame.matchSearchSeparator;
        MainFrame.matchSearchSeparator = ","; // the client's setting, as the server gives it
        try {
            assertEquals(PValue.getPValue("a\\_b"), GReactFormData.getCellCondition(onCell(name, 0, PValue.getPValue("a_b")), firstOn(conditions)).value.value);
            GPropertyFilter after = new GPropertyFilter(new GFilter(name), f.group, GGroupObjectValue.EMPTY, PValue.getPValue("a"), GCompare.GREATER);
            assertEquals(PValue.getPValue("a_b"), GReactFormData.getCellCondition(onCell(name, 0, PValue.getPValue("a_b")), firstOn(Arrays.asList(after))).value.value);
        } finally {
            MainFrame.matchSearchSeparator = separator;
        }

        condition = GReactFormData.getCellCondition(onCell(f.quantity, 0, PValue.getPValue(3)), firstOn(conditions));
        assertEquals(f.quantity.getDefaultCompare(), condition.compare);
        assertFalse(condition.negation);
        assertTrue(condition.junction);
    }

    // ... as the table's F3 states it over the conditions a view draws, and Alt+F3 states a new one alone, the default
    // way: the list stated anew, nothing kept of it
    public void testF3KeepsTheWayOfTheFirstConditionOnItsPropertyAndAltF3StatesANewOne() {
        Fixture f = new Fixture(Fixture::filtersApart);
        RecordingTableController table = onCell(f.price, 0, PValue.getPValue(250));
        table.bindFilter(viewCommands(f, table, new FilterControlsDouble()));
        f.reportFilters(dtos(Arrays.asList(
                new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(100), true, GCompare.GREATER, false),
                new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS))));
        table.addFilter(null);
        table.replaceFilter(null);
        assertEquals(Arrays.asList("changeFilters items price> not or quantity=", "changeFilters items price="), f.filtersCalls);
    }

    // a FILTERS box's list stated - a group's, or a tree's - is split into its groups' lists, each condition under its
    // property's group; a condition on a property of a group outside the box, or of no group - a quick filter on such
    // a property, sacrificed - is no condition of the box's: left out, and said on the console, which names the box's
    // groups, the property and its group
    public void testAConditionOnAPropertyOfNoGroupOfTheBoxIsLeftOutAndSaid() {
        Fixture f = new Fixture();
        GGroupObject other = new GGroupObject(); other.ID = 90; other.sID = "other";
        GPropertyDraw foreign = f.property(78, "foreign", other, true, f.a);
        GPropertyDraw nobodys = f.property(79, "nobodys", null, false, f.a); // the empty group's
        GPropertyFilter some = condition(f.price, 1), amount = condition(f.quantity, 2), theirs = condition(foreign, 3),
                nobody = condition(nobodys, 4);
        JavaScriptObject errors = spyConsoleErrors();
        try {
            NativeSIDMap<GGroupObject, ArrayList<GPropertyFilter>> lists = GPropertyFilter.getGroupConditions(
                    Collections.singletonList(f.group), new ArrayList<>(Arrays.asList(some, theirs, amount, nobody)));
            assertEquals(1, lists.size());
            assertEquals(Arrays.asList(some, amount), lists.get(f.group));
            assertEquals(2, countMatching(errors, "the filters of 'items': the condition on"));
            assertEquals(1, countMatching(errors, "'foreign' is on a property of group 'other', which is none of theirs"));
            assertEquals(1, countMatching(errors, "'nobodys' is on a property of no group, which is none of theirs"));
            lists = GPropertyFilter.getGroupConditions(Arrays.asList(other, f.group), new ArrayList<>(Arrays.asList(theirs, some)));
            assertEquals(Arrays.asList(theirs), lists.get(other)); // a box of two groups: each its own, in order
            assertEquals(Arrays.asList(some), lists.get(f.group));
            assertEquals(2, countMatching(errors, "the filters of")); // nothing left out, nothing said
        } finally {
            restoreConsole(errors);
        }
    }

    // the row a per-row <Platform> is given has to be a row of the property's group, read as a group's change(row)
    // reads it (GGroupObject.getRowKey): a tree's row of a group below passes, narrowed to the path down to the group,
    // while a row of a group above names no row of the one below
    public void testATreeRowNarrowsUpToAGroupButNotDown() {
        TreeFixture f = new TreeFixture();
        assertEquals(f.c1, f.cat.getRowKey(f.i15)); // an item under category 1: category 1's row
        assertEquals(f.i15, f.item.getRowKey(f.i15)); // the item's own
        assertNull(f.item.getRowKey(f.c1)); // a category's row is no item's
    }

    private static GPropertyDraw byName(GForm form, String sID) {
        for (GPropertyDraw property : form.propertyDraws)
            if (sID.equals(property.sID))
                return property;
        throw new IllegalArgumentException(sID);
    }
    private static native boolean isNullField(JavaScriptObject object, String name) /*-{ return object[name] === null; }-*/;
    private static native boolean isFalseField(JavaScriptObject object, String name) /*-{ return object[name] === false; }-*/;
    // the errors the console is told while the spy is on - the page's console (GwtClientUtils.logCustomViewError) and
    // the module's own (GwtClientUtils.consoleError), one object or two -, their own error put back by restoreConsole
    private static native JavaScriptObject spyConsoleErrors() /*-{
        var log = [], pageError = $wnd.console.error, moduleError = console.error;
        var spy = function () { log.push(Array.prototype.join.call(arguments, ' ')); };
        $wnd.console.error = spy;
        console.error = spy;
        log.restore = function () { $wnd.console.error = pageError; console.error = moduleError; };
        return log;
    }-*/;
    private static native void restoreConsole(JavaScriptObject log) /*-{ log.restore(); }-*/;
    private static native int countMatching(JavaScriptObject log, String part) /*-{
        return log.filter(function (message) { return message.indexOf(part) >= 0; }).length;
    }-*/;

    // a color and an interval go out as strings of their own, and come back as what they are: a condition `filters`
    // lists, handed back as it is, is the condition it was, and a member given a value in that shape changes the cell
    // to it - one in another shape is refused, not sent as a string the server takes for neither. A file's condition
    // says a link to the file, which is not the file: it is stated with no value alone
    public void testAValueComesBackAsItWentOut() {
        Fixture f = new Fixture(fixture -> {
            fixture.filtersBesideRows();
            GPropertyDraw tint = fixture.property(74, "tint", fixture.group, true, fixture.a);
            tint.cellType = tint.valueType = tint.externalChangeType = GColorType.instance;
            GPropertyDraw period = fixture.property(75, "period", fixture.group, true, fixture.a);
            period.cellType = period.valueType = period.externalChangeType = GDateIntervalType.instance;
            fixture.property(76, "scan", fixture.group, true, fixture.a).valueType = new GCSVType();
        });
        GPropertyDraw tint = f.form.getPropertyDraw(f.group, "tint"), period = f.form.getPropertyDraw(f.group, "period");
        PValue red = PValue.getPValue(new ColorDTO("ff0000")), year = PValue.getPValue(1000L, 2000L);
        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(tint), f.group, GGroupObjectValue.EMPTY, red, GCompare.EQUALS));
        conditions.add(new GPropertyFilter(new GFilter(period), f.group, GGroupObjectValue.EMPTY, year, GCompare.EQUALS));
        f.reportFilters(dtos(conditions));
        f.projection.flush();
        JavaScriptObject filters = field(f.node(), "filters");
        assertEquals("#ff0000", text(at(filters, 0), "value"));
        assertEquals("1000.2000", text(at(filters, 1), "value"));
        JavaScriptObject member = field(field(f.sa.controller, "items"), "filters");
        callChange(member, filters); // handed back as it is: the conditions the form has - nothing to send
        assertTrue(f.filtersCalls.isEmpty());
        assertEquals(red, f.userFilters().getConditions().get(0).value.value);
        assertEquals(year, f.userFilters().getConditions().get(1).value.value);
        String refused = refusedChange(member, parse("{\"property\": \"tint\", \"value\": \"red\"}"));
        assertTrue(refused, refused != null && refused.contains("is not a color"));
        refused = refusedChange(member, parse("{\"property\": \"period\", \"value\": \"1000-2000\"}"));
        assertTrue(refused, refused != null && refused.contains("is not an interval"));

        // a cell: the value its member is given in the shape it is projected in
        GFormChanges shown = new GFormChanges();
        put(shown, tint, f.one, red);
        put(shown, period, f.one, year);
        f.apply(shown);
        JavaScriptObject items = field(f.sa.controller, "items");
        assertNull(refusedChange(field(items, "tint"), "#00FF00", f.row("1")));
        assertEquals(PValue.getPValue(new ColorDTO("00ff00")), f.changedTo); // its digits in lower case, as the server sends them
        assertNull(refusedChange(field(items, "period"), "-5.3000", f.row("1"))); // a bound before 1970
        assertEquals(PValue.getPValue(-5L, 3000L), f.changedTo);
        refused = refusedChange(field(items, "tint"), "#0f0", f.row("1"));
        assertTrue(refused, refused != null && refused.contains("is not a color"));

        // a file's condition: what `filters` would say of its value is a link to the file (a link this test has no
        // page to build), which is not the file - so a condition on it with a value is not stated, alone or in a list
        int calls = f.filtersCalls.size();
        refused = refusedChange(member, parse("{\"property\": \"scan\", \"value\": \"files/scan.csv\"}"));
        assertTrue(refused, refused != null && refused.contains("'scan' is a file"));
        refused = refusedChange(member, parse("[{\"property\": \"tint\", \"value\": \"#ff0000\"},"
                + " {\"property\": \"scan\", \"value\": \"files/scan.csv\"}]"));
        assertTrue(refused, refused != null && refused.contains("condition 1: ") && refused.contains("'scan' is a file"));
        assertEquals(calls, f.filtersCalls.size());
        // ... and taken off, as any other property's is: one comparing with NULL, the only one on a file
        conditions.add(new GPropertyFilter(new GFilter(f.form.getPropertyDraw(f.group, "scan")), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS));
        f.reportFilters(dtos(conditions));
        callChange(member, parse("{\"property\": \"scan\"}"));
        assertEquals("changeFilters items tint= period=", f.filtersCalls.get(calls));
    }

    // a file a view is given is a link to it, whatever the server sends it as: a cell of a PDF as an image made of the
    // file (FormChanges.getConvertData), whose src the link is; a call's result, as the form hands it to the view
    // (GFormActionDispatcher), as the path the file is saved under - an image's too
    public void testAFileIsALinkToItWhateverTheServerSendsItAs() {
        Fixture f = new Fixture(fixture -> {
            GPropertyDraw scan = fixture.property(93, "scan", fixture.group, true, fixture.a);
            scan.cellType = scan.valueType = new GPDFType();
        });
        JsniTestSupport.installPageSetup();
        GFormChanges shown = new GFormChanges();
        put(shown, byName(f.form, "scan"), f.one, PValue.convertFileValue(new AppFileImage("files/scan.pdf", "pdf")));
        f.apply(shown);
        assertEquals(GwtClientUtils.getAppDownloadURL("files/scan.pdf"), text(field(f.row("1"), "scan"), "value"));
        for (GRenderedType type : new GRenderedType[] {new GPDFType(), new GImageType("png")})
            assertEquals(GwtClientUtils.getAppDownloadURL("files/result"),
                    JSValueConverter.toString(JSValueConverter.convertToJSValue(type, null, false, PValue.getPValue("files/result"))));
    }

    // where the platform draws a group's filters over the rows React draws, its filter input controller asks those rows
    // what it would ask a table (GTableController): the columns the view carries that the form shows and a condition
    // can be on - not a panel property beside them, not an action -, by their captions; the first of them for a new
    // condition, a view having no current column; a column's value in the current row; and the conditions it states are
    // stated as a view's are
    public void testTheRowsReactDrawsAnswerThePlatformsFilterInputController() {
        GPropertyDraw[] action = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            fixture.note = fixture.property(25, "note", fixture.group, false, fixture.a);
            action[0] = fixture.property(27, "act", fixture.group, true, fixture.a);
            action[0].valueType = GActionType.instance;
        });
        f.price.caption = "Price"; f.quantity.caption = "Quantity";
        GFormChanges delta = new GFormChanges();
        put(delta, f.price, f.one, 10); put(delta, f.price, f.two, 20);
        put(delta, f.quantity, f.one, 1); put(delta, f.quantity, f.two, 2);
        put(delta, action[0], f.one, null); put(delta, f.note, GGroupObjectValue.EMPTY, "n");
        f.apply(delta);
        GTableController rows = f.controllers.gridRows.get(f.group);

        List<Pair<Column, String>> columns = rows.getFilterColumns();
        assertEquals(2, columns.size());
        assertEquals(new Column(f.price, GGroupObjectValue.EMPTY), columns.get(0).first);
        assertEquals("Price", columns.get(0).second);
        assertEquals(new Column(f.quantity, GGroupObjectValue.EMPTY), columns.get(1).first);
        // a caption the server sends: the column is offered by it, as a grid's
        GFormChanges caption = new GFormChanges();
        put(caption, f.price.captionReader, GGroupObjectValue.EMPTY, "Unit price");
        f.apply(caption);
        assertEquals("Unit price", rows.getFilterColumns().get(0).second);
        assertSame(f.price, rows.getSelectedFilterProperty());
        assertEquals(GGroupObjectValue.EMPTY, rows.getSelectedColumnKey());
        assertEquals(PValue.getPValue(10), rows.getSelectedValue(f.price, GGroupObjectValue.EMPTY)); // the current row
        f.controller(f.group).updateCurrentKey(f.two);
        assertEquals(PValue.getPValue(20), rows.getSelectedValue(f.price, GGroupObjectValue.EMPTY));

        f.apply(drop(f.price)); // a column the form does not show now is not offered
        assertEquals(1, rows.getFilterColumns().size());
        assertSame(f.quantity, rows.getSelectedFilterProperty());

        ArrayList<GPropertyFilter> conditions = new ArrayList<>();
        conditions.add(new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS));
        f.userFilters().changeConditions(conditions, null); // the table's model sends it
        assertEquals("changeFilters items quantity=", f.filtersCalls.get(0));
        assertFalse(rows.focusFirstWidget(FocusUtils.Reason.APPLYFILTER)); // the focus is the view's
    }
    // ... of a property grouped in COLUMNS, each column of it, one its SHOWIF hides too, which can be filtered by and not
    // sorted by, and whose value starts no condition, as over the platform's table
    public void testTheRowsReactDrawsGiveAColumnAShowIfHidesToFilterByAlone() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        f.apply(showIfs(f, null, true, null)); // the column of 8 hidden
        GTableController rows = f.controllers.gridRows.get(f.group);
        Pair<Column, String> seven = new Pair<>(new Column(f.perKind, Fixture.kind(7)), "Kind 7"), eight = new Pair<>(new Column(f.perKind, Fixture.kind(8)), "Kind 8");
        assertTrue(rows.getFilterColumns().containsAll(Arrays.asList(seven, eight)));
        assertTrue(rows.getOrderColumns().contains(seven));
        assertFalse(rows.getOrderColumns().contains(eight));
        f.controller(f.group).updateCurrentKey(f.one);
        assertEquals(PValue.getPValue(107), rows.getSelectedValue(f.perKind, Fixture.kind(7)));
        assertNull(rows.getSelectedValue(f.perKind, Fixture.kind(8)));
    }
    // ... and the filter input controller over them, given to them once it is made, is told by them that they have
    // changed, once per delta, and let go of when the form closes - a group's grid's rows and a tree's alike -, as a
    // table of the platform's does with the one over it (GTableController.update, destroy)
    public void testTheFilterInputControllerOverTheRowsReactDrawsIsToldOfTheirChanges() {
        Fixture f = Fixture.withOuter(); // the items' rows React's
        PanelDouble filter = new PanelDouble();
        GGridController rows = f.controllers.gridRows.get(f.group);
        rows.bindFilter(filter);
        rows.update(0, new GFormChanges()); // a delta
        assertEquals(1, filter.updates);
        assertEquals(0, filter.destroyed);
        rows.destroy(); // the form closing
        assertEquals(1, filter.destroyed);

        TreeFixture tree = new TreeFixture();
        PanelDouble treeFilter = new PanelDouble();
        GTreeController treeRows = tree.controllers.treeRows.get(tree.tree);
        treeRows.bindFilter(treeFilter);
        treeRows.update(0, new GFormChanges());
        treeRows.update(1, new GFormChanges());
        assertEquals(2, treeFilter.updates);
    }

    // where a view draws a group's TOOLBARSYSTEM, the toolbar is a part of the group there, and its controller: what
    // its buttons show is on the group's node, all its buttons are members on the group's - whatever the design's
    // flags say, which are the platform's - only there
    public void testAToolbarAViewDrawsIsAPartOfTheGroup() {
        Fixture f = new Fixture(fixture -> fixture.toolbarIn(fixture.c));
        assertFalse(f.controllers.toolbars.get(f.group) instanceof ToolbarDouble);
        JavaScriptObject node = field(f.snapshots[2], "items");
        assertTrue(isFalse(node, "manual"));
        assertTrue(isFalse(node, "updatePending"));
        assertTrue(isFalse(node, "filterControlsVisible"));
        assertTrue(isNullField(node, "listView"));
        String all = "export,filterControlsVisible,getStatistics,listView,manual,update";
        assertEquals(all, keysOf(field(f.sc.controller, "items")));
        assertNull(member(f.sa, "items", "getStatistics"));

        Fixture fewer = new Fixture(fixture -> { // ... whatever the design's flags say
            fixture.toolbarIn(fixture.c);
            fixture.group.grid.toolbar.showCalculateSum = false; fixture.group.grid.toolbar.showCalculateStatistics = false;
            fixture.group.grid.toolbar.showManualUpdate = false;
        });
        assertEquals(all, keysOf(field(fewer.sc.controller, "items")));
        assertTrue(isFalse(field(fewer.snapshots[2], "items"), "manual"));
    }

    // ... and where the platform draws it, or the design does not show it, the toolbar is the platform's
    public void testAToolbarThePlatformDrawsIsThePlatforms() {
        Fixture drawn = new Fixture(fixture -> fixture.toolbarIn(fixture.form.mainContainer));
        assertTrue(drawn.controllers.toolbars.get(drawn.group) instanceof ToolbarDouble);
        Fixture hidden = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            fixture.group.grid.toolbar.visible = false;
        });
        assertTrue(hidden.controllers.toolbars.get(hidden.group) instanceof ToolbarDouble);
        assertNull(member(hidden.sc, "items", "getStatistics"));
    }

    // its manual update is the group's update mode, as the platform's toggle sets it - on, nothing held back yet -; the
    // server holding changes back says so, in its delta; the update brings them
    public void testTheToolbarsManualUpdateIsTheGroupsUpdateMode() {
        Fixture f = new Fixture(fixture -> fixture.toolbarIn(fixture.c));
        JavaScriptObject member = field(f.sc.controller, "items");
        GGridToolbarController toolbar = f.controllers.toolbars.get(f.group);
        assertSame(f.requestPromise, callChange(field(member, "manual"), true));
        assertEquals("updateMode items MANUAL", f.toolbarCalls.get(0));
        assertTrue(f.manualUpdates.get(f.group)); // the form keeps it
        assertTrue(flag(field(f.snapshots[2], "items"), "manual")); // a member's call: published before it returns

        // the server's delta, as the form takes it - kept, the toolbar told -: published once it is applied
        f.projection.change(() -> {
            f.pendingUpdates.put(f.group, true);
            toolbar.updateState(true);
        });
        assertTrue(flag(field(f.snapshots[2], "items"), "updatePending"));
        assertSame(f.requestPromise, call(member, "update"));
        assertEquals("updateMode items FORCE", f.toolbarCalls.get(1));

        assertSame(f.requestPromise, callChange(field(member, "manual"), true)); // on already
        assertEquals(2, f.toolbarCalls.size());
        assertRefusal("controller.items.manual.change(): takes true or false", refusedChange(field(member, "manual"), "yes"));
    }

    // ... and it shows the group's update mode as the form keeps it (Verbs.isManualUpdate) - as the server starts the
    // group, manual with enableManualUpdate -, which is what a pivot restores (GPlatformGridController.changeGroups):
    // no toolbar keeps a mode of its own
    public void testAToolbarShowsTheUpdateModeTheFormKeeps() {
        Fixture f = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            fixture.group.enableManualUpdate = true;
        });
        assertTrue(flag(field(f.snapshots[2], "items"), "manual"));
        callChange(field(field(f.sc.controller, "items"), "manual"), false);
        assertEquals("updateMode items AUTO", f.toolbarCalls.get(0));
        f.projection.flush();
        assertTrue(isFalse(field(f.snapshots[2], "items"), "manual"));

        Fixture hidden = new Fixture(fixture -> { // ... whatever the platform's toggle shows: a flag of its own alone
            fixture.toolbarIn(fixture.c);
            fixture.group.enableManualUpdate = true;
            fixture.group.grid.toolbar.showManualUpdate = false;
        });
        assertTrue(flag(field(hidden.snapshots[2], "items"), "manual"));
        call(field(hidden.sc.controller, "items"), "update"); // the changes held back brought: the mode stays
        assertEquals("updateMode items FORCE", hidden.toolbarCalls.get(0));
        hidden.projection.flush();
        assertTrue(flag(field(hidden.snapshots[2], "items"), "manual"));
    }

    // a member's lookup names the query first and the rest in its options - the mode, how many more suggestions -, and
    // is the form's Promise; a member the form does not show refuses it, as it refuses a change
    public void testAMembersLookupReadsTheQueryAndItsOptions() {
        Fixture f = new Fixture();
        JavaScriptObject member = member(f.sa, null, "single");
        assertSame(f.lookupPromise, (JavaScriptObject) call(member, "getValues", "ab", null));
        call(member, "getValues", "", parse("{\"mode\":\"values\",\"count\":30}"));
        call(member, "getValues", "ab", parse("{\"mode\":\"change\"}"));
        assertEquals(Arrays.asList("lookup single.getValues() single@ ab objects 0", "lookup single.getValues() single@  values 30",
                "lookup single.getValues() single@ ab change 0"), f.lookups);
        f.apply(drop(f.single));
        assertRefusal("controller.single.getValues(): 'single' is not shown by the form now", refusedWith(member, "getValues", "ab", null));
        assertEquals(3, f.lookups.size());
    }

    // ... its row in its options as a member's change takes one - the row, its handle, its key, a string key too, which a
    // query named first is not mistaken for -, only on a list property's member, the options' other fields beside it
    public void testAMembersLookupTakesItsRowAsAChangeDoes() {
        Fixture f = new Fixture();
        JavaScriptObject member = member(f.sa, "items", "price"), options = rowOptions(f.row("2"));
        for (int i = 0; i < length(options); i++)
            call(member, "getValues", "ab", at(options, i));
        call(member, "getValues", "ab", rowAndMode(f.row("2"), "values"));
        assertEquals(Arrays.asList("lookup items.price.getValues() price@2 ab objects 0", "lookup items.price.getValues() price@2 ab objects 0",
                "lookup items.price.getValues() price@2 ab objects 0", "lookup items.price.getValues() price@2 ab objects 0",
                "lookup items.price.getValues() price@2 ab values 0"), f.lookups);
        assertRefusal("belongs to no object group", refusedWith(member(f.sa, null, "single"), "getValues", "ab", at(options, 0)));
        assertRefusal("is a panel property", refusedWith(member(f.sb, "items", "panel"), "getValues", "ab", at(options, 0)));
        assertRefusal("; the options argument has row, mode, count, column", refusedWith(member, "getValues", "ab", f.row("2"))); // the row is an option
    }
    private static native JavaScriptObject rowAndMode(JavaScriptObject row, String mode) /*-{ return {row: row, mode: mode}; }-*/;

    // ... and a mistake in them is thrown at the call, the form not asked - falsy values and explicit nulls too
    public void testAMistakeInAMembersLookupIsThrown() {
        Fixture f = new Fixture();
        JavaScriptObject member = member(f.sa, null, "single");
        for (Object query : Arrays.asList(null, 3.0, false))
            assertRefusal("controller.single.getValues(): takes the query, as a string", refusedWith(member, "getValues", query, null));
        for (String options : Arrays.asList("false", "0", "\"\"", "[]"))
            assertRefusal("the options argument must be an object", refusedWith(member, "getValues", "ab", parse(options)));
        assertRefusal("unknown field 'typo'", refusedWith(member, "getValues", "ab", parse("{\"typo\":true}")));
        assertRefusal("unknown mode 'typo'", refusedWith(member, "getValues", "ab", parse("{\"mode\":\"typo\"}")));
        for (String options : Arrays.asList("{\"mode\":3}", "{\"mode\":null}", "{\"mode\":false}"))
            assertRefusal("'mode' must be the lookup's name, as a string", refusedWith(member, "getValues", "ab", parse(options)));
        for (String options : Arrays.asList("{\"count\":-1}", "{\"count\":1.5}", "{\"count\":\"3\"}", "{\"count\":null}", "{\"count\":false}"))
            assertRefusal("'count' must be a whole number, 0 or more", refusedWith(member, "getValues", "ab", parse(options)));
        assertTrue(f.lookups.isEmpty());
    }

    // Arguments are checked before the form refuses a lookup in a batch.
    public void testAMembersLookupChecksItsArgumentsBeforeTheFormRefusesIt() {
        Fixture f = new Fixture();
        JavaScriptObject member = member(f.sa, null, "single");
        JavaScriptObject[] promises = new JavaScriptObject[1];
        batch(f.sa.controller, () -> {
            promises[0] = (JavaScriptObject) call(member, "getValues", "ab", null);
            assertRefusal("takes the query, as a string", refusedWith(member, "getValues", null, parse("{\"typo\":true}")));
            assertRefusal("unknown field 'typo'", refusedWith(member, "getValues", "ab", parse("{\"typo\":true}")));
        });
        assertTrue(f.lookups.isEmpty());
        delayTestFinish(5000);
        then(promises[0], value -> fail("answered: " + value), error -> {
            assertRefusal("controller.single.getValues(): a batch is running", error);
            finishTest();
        });
    }

    // the options naming a row each way a member's row is named
    private static native JavaScriptObject rowOptions(JavaScriptObject row) /*-{
        return [{row: row}, {row: row.objects}, {row: row.key}, {row: String(row.key)}];
    }-*/;

    // a property the form's controller is given by its name alone, with no group: the form level's of that name, else that
    // of the one object group that has one - its row, given beside it, a row of that group -; a name that several groups
    // have, none of them the form level, or that none has is refused, saying how to name it
    public void testTheFormsControllerTakesANameWithoutItsGroup() {
        Fixture f = new Fixture(fixture -> {
            fixture.addOuter();
            fixture.property(54, "quantity", fixture.outer, true, fixture.form.mainContainer);
            fixture.property(55, "single", fixture.outer, true, fixture.form.mainContainer);
            fixture.property(56, "twice", fixture.outer, true, fixture.form.mainContainer);
            fixture.property(57, "twice", fixture.outer, true, fixture.form.mainContainer);
            fixture.filterIn(fixture.c, fixture.price);
        });
        JavaScriptObject form = field(f.sa.controller, "form"), rowKey = at(rowOptions(f.row("2")), 2);
        call(form, "getValues", "price", "ab", rowKey);
        assertEquals("lookup form.getValues('price') price@2 ab objects 0", lastOf(f.lookups));
        assertRefusal("controller.form.getValues('single'): 'single' names a property of the form level, which has no rows",
                refusedWith(form, "getValues", "single", "ab", rowKey));
        call(form, "changeFilter", "price", 4.0, parse("{\"compare\": \">\"}"));
        assertEquals("changeFilters items price>", lastOf(f.filtersCalls));

        for (String method : Arrays.asList("getValues", "changeFilter")) {
            for (String name : Arrays.asList("quantity", "nope"))
                assertRefusal("controller.form." + method + "('" + name + "'): '" + name + "' names no property of the form level, nor of one"
                        + " object group alone: a property several groups have is named with its group, '<group>." + name + "'",
                        refusedWith(form, method, name, "4", null));
            assertRefusal("controller.form." + method + "('twice'): 'twice' is drawn more than once on group 'outer'", refusedWith(form, method, "twice", "4", null));
        }
        assertRefusal("controller.form.changeFilter('single'): 'single' has no FILTER to change", refusedWith(form, "changeFilter", "single", 1.0));
        assertEquals(1, f.lookups.size());
        assertEquals(1, f.filtersCalls.size());
    }

    // the form's controller asks for the same by the property's name - as the classic changeProperty names one: a
    // property of an object group with its group's name, one of the form level bare -, the row as its methods take one:
    // a data row, its objects handle or its key - looked up among the group's rows, refused where it names none -, of
    // the named group, none for the current objects, and none for a property of the form level; the name is read first,
    // a mistake in it thrown, the rest as a member's lookup
    public void testTheFormsControllerAsksAPropertysSuggestionsByName() {
        Fixture f = new Fixture();
        JavaScriptObject form = field(f.sa.controller, "form"), options = rowOptions(f.row("2"));
        assertSame(f.lookupPromise, (JavaScriptObject) call(form, "getValues", "single", "ab", null));
        call(form, "getValues", "items.price", "ab", at(options, 0));
        call(form, "getValues", "items.price", "ab", at(options, 1));
        call(form, "getValues", "items.price", "", parse("{\"mode\":\"values\",\"count\":30}"));
        assertEquals(Arrays.asList("lookup form.getValues('single') single@ ab objects 0", "lookup form.getValues('items.price') price@2 ab objects 0",
                "lookup form.getValues('items.price') price@2 ab objects 0", "lookup form.getValues('items.price') price@  values 30"), f.lookups);
        call(form, "getValues", "items.price", "ab", at(options, 2)); // its key, as the form's state gives it
        call(form, "getValues", "items.price", "ab", at(options, 3));
        assertEquals(Arrays.asList("lookup form.getValues('items.price') price@2 ab objects 0", "lookup form.getValues('items.price') price@2 ab objects 0"),
                f.lookups.subList(4, 6));
        assertRefusal("controller.form.getValues('items.price'): '9' is no row the form has of group 'items'",
                refusedWith(form, "getValues", "items.price", "ab", parse("{\"row\": \"9\"}")));
        assertRefusal("controller.form.getValues('single'): 'single' names a property of the form level, which has no rows",
                refusedWith(form, "getValues", "single", "ab", at(options, 0)));
        assertRefusal("controller.form.getValues('nope.price'): unknown object group 'nope'", refusedWith(form, "getValues", "nope.price", "ab", null));
        assertRefusal("controller.form.getValues('items.nope'): property 'nope' is not drawn on group 'items'", refusedWith(form, "getValues", "items.nope", "ab", null));
        // ... with the names like it the group draws: one in another case
        assertRefusal("controller.form.getValues('items.PRICE'): property 'PRICE' is not drawn on group 'items'; the group draws 'items.price'",
                refusedWith(form, "getValues", "items.PRICE", "ab", null));
        assertRefusal("controller.form.getValues(): takes the name of a property, as a string", refusedWith(form, "getValues", 3.0, "ab", null));
        assertRefusal("controller.form.getValues('single'): takes the query, as a string", refusedWith(form, "getValues", "single", null, null));
        assertRefusal("unknown field 'typo'", refusedWith(form, "getValues", "single", "ab", parse("{\"typo\":true}")));
        // ... and one grouped in columns by another group: the row and the column, each its group's objects
        Fixture columns = Fixture.withColumns();
        columns.apply(columns.kindsDelta(7, 8));
        assertRefusal("controller.form.getValues('items.perKind'): 'perKind' is grouped in columns: name the column", refusedWith(field(columns.sa.controller, "form"), "getValues", "items.perKind", "ab", null));
        for (int kind : new int[] {8, 7}) { // by its key, by its objects' values
            call(field(columns.sa.controller, "form"), "getValues", "items.perKind", "ab", columnOptions(columns.row("2"),
                    kind == 8 ? boxed(kind) : parse("{\"kind\": " + kind + "}")));
            assertEquals("lookup form.getValues('items.perKind') perKind@" + GGroupObjectValue.getFullKey(columns.two, Fixture.kind(kind)).toKeyString(columns.form) + " ab objects 0", lastOf(columns.lookups));
        }
        assertEquals(2, columns.lookups.size());
        assertEquals(6, f.lookups.size()); // no lookup of a call refused
    }

    // the statistics of the rows are asked of the server when called, the Promise of its answer, those of the type
    // named: the count, of no column; the sum, of a number; all of a property of any class - the property named as a
    // state names one, with its column where grouped in COLUMNS -, on the group's member and on the form's controller
    public void testTheToolbarsStatisticsAreThePromiseOfTheAnswer() {
        Fixture f = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            fixture.property(27, "act", fixture.group, true, fixture.a).valueType = GActionType.instance;
            fixture.property(28, "\u0446\u0435\u043d\u0430", fixture.group, true, fixture.a); // an EXTID in Cyrillic
        });
        JavaScriptObject member = field(f.sc.controller, "items"), form = field(f.sc.controller, "form");
        assertSame(f.statisticsPromise, call(member, "getStatistics", "count"));
        assertSame(f.statisticsPromise, call(member, "getStatistics", "sum", "price"));
        assertSame(f.statisticsPromise, call(member, "getStatistics", "all", "act"));
        assertSame(f.statisticsPromise, call(form, "getStatistics", "items", "all", "price"));
        assertEquals(Arrays.asList("count items", "sum items price", "all items act", "all items price"), f.toolbarCalls);
        assertRefusal("controller.items.getStatistics(): takes the name of the statistics to get: count, sum, all", refusedWith(member, "getStatistics", "average", "price"));
        assertRefusal("controller.items.getStatistics(): unknown property 'nope' of object group 'items'", refusedWith(member, "getStatistics", "sum", "nope"));
        assertRefusal("controller.items.getStatistics(): takes the name of the property, as a string", refusedWith(member, "getStatistics", "all", 42.0));
        assertRefusal("controller.items.getStatistics(): 'act' is not a number", refusedWith(member, "getStatistics", "sum", "act"));
        assertRefusal("controller.form.getStatistics('items'): unknown property 'nope' of object group 'items'", refusedWith(form, "getStatistics", "items", "all", "nope"));
        // ... with the names like it the group draws: one that is a word of it, as a name guessed from the logic has it
        assertRefusal("controller.form.getStatistics('items'): unknown property 'Invoicing.price[Item]' of object group 'items'; the group draws 'price'",
                refusedWith(form, "getStatistics", "items", "all", "Invoicing.price[Item]"));
        // ... or the whole name, in any alphabet, as an EXTID may be written
        assertRefusal("controller.form.getStatistics('items'): unknown property '\u0426\u0415\u041d\u0410' of object group 'items'; the group draws '\u0446\u0435\u043d\u0430'",
                refusedWith(form, "getStatistics", "items", "all", "\u0426\u0415\u041d\u0410"));
        Fixture columns = Fixture.withPlatformProperties();
        assertRefusal("controller.form.getStatistics('items'): 'columns' is grouped in columns: name the column",
                refusedWith(field(columns.sa.controller, "form"), "getStatistics", "items", "all", "columns"));
        // ... a property grouped in COLUMNS too: the call names its column separately
        assertRefusal("controller.form.getStatistics('items'): unknown property 'COLUMNS' of object group 'items'; the group draws 'columns'",
                refusedWith(field(columns.sa.controller, "form"), "getStatistics", "items", "all", "COLUMNS"));
        assertEquals(4, f.toolbarCalls.size());
        assertTrue(columns.toolbarCalls.isEmpty());
        call(member, "export");
        assertEquals("export 10", f.toolbarCalls.get(4));
    }

    // the filter button, where the toolbar is a view's: a member, and what the node shows - the
    // platform's controls shown or hidden, as the platform's button shows and hides them
    public void testTheToolbarsFilterButtonIsAMember() {
        Fixture f = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            fixture.group.grid.toolbar.showFilters = true;
            fixture.filter = new PanelDouble();
        });
        JavaScriptObject member = field(f.sc.controller, "items");
        assertTrue(has(member, "filterControlsVisible"));
        assertTrue(isFalse(field(f.snapshots[2], "items"), "filterControlsVisible"));
        assertSame(f.requestPromise, callChange(field(member, "filterControlsVisible"), true));
        assertTrue(f.filter.shown);
        assertTrue(flag(field(f.snapshots[2], "items"), "filterControlsVisible")); // published before the call returns
        batch(f.sc.controller, () -> assertSame(f.batchPromise, callChange(field(member, "filterControlsVisible"), true))); // shown already
        assertTrue(f.filter.shown);
        assertRefusal("controller.items.filterControlsVisible.change(): takes true or false", refusedChange(field(member, "filterControlsVisible"), 1.0));
    }

    // a member's call that throws - refused - is over all the same: the next one is published before it returns again
    public void testACallThatThrowsIsOverAllTheSame() {
        Fixture f = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            fixture.group.grid.toolbar.showFilters = true;
            fixture.filter = new PanelDouble();
        });
        JavaScriptObject member = field(f.sc.controller, "items");
        assertRefusal("controller.items.filterControlsVisible.change(): takes true or false", refusedChange(field(member, "filterControlsVisible"), 1.0));
        callChange(field(member, "filterControlsVisible"), true);
        assertTrue(flag(field(f.snapshots[2], "items"), "filterControlsVisible"));
    }

    // ... and its buttons there with nothing of the platform's to work refuse, saying why: the filter button has no
    // filter controls of the platform's to show, and the switch no view to switch to
    public void testTheToolbarsButtonsRefuseWhatThePlatformHasNot() {
        Fixture f = new Fixture(fixture -> fixture.toolbarIn(fixture.c));
        JavaScriptObject node = field(f.snapshots[2], "items"), member = field(f.sc.controller, "items");
        assertTrue(isFalse(node, "filterControlsVisible"));
        assertRefusal("controller.items.filterControlsVisible.change(): has no filter controls of the platform's to show",
                refusedChange(field(member, "filterControlsVisible"), true));
        assertTrue(isNullField(node, "listView"));
        assertEquals(0, length(field(node, "listViews")));
        assertRefusal("controller.items.listView.change(): has no view to switch to: no table of the platform's draws the rows",
                refusedChange(field(member, "listView"), "grid"));
    }

    // the platform's table tells its toolbar that it is shown or hidden - a grid with no columns hides itself -, and
    // its filter input controller tells the filter controls, whichever kind each is: the platform's hide with it, and a
    // view's parts, of a group or of a tree, leave what the view draws as it is - nothing written, nothing published
    public void testATableHidingItselfHidesNothingAViewDraws() {
        Fixture f = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            fixture.filterControlsIn(fixture.c);
        });
        JavaScriptObject node = field(f.snapshots[2], "items");
        int publications = f.publications[2];
        f.controllers.toolbars.get(f.group).setVisible(false);
        f.controllers.filterControls.get(f.group.grid).setTableVisible(false);
        f.controllers.toolbars.get(f.group).setVisible(true);
        f.controllers.filterControls.get(f.group.grid).setTableVisible(true);
        f.projection.flush();
        assertSame(node, field(f.snapshots[2], "items"));
        assertEquals(publications, f.publications[2]);

        TreeFixture tree = new TreeFixture(t -> { t.toolbarIn(t.a); t.filterControlsIn(t.a); });
        tree.apply(closedPage(tree));
        JavaScriptObject treeNode = field(tree.data, "t");
        publications = tree.publications;
        tree.controllers.treeToolbars.get(tree.tree).setVisible(false);
        tree.controllers.filterControls.get(tree.tree).setTableVisible(false);
        tree.projection.flush();
        assertSame(treeNode, field(tree.data, "t"));
        assertEquals(publications, tree.publications);
    }

    // where a view draws a group's FILTERCONTROLS, the controls are a part of the group there: the add, the apply and
    // the reset are members on the group's, and what the apply button shows is on its node - the same whoever draws the
    // conditions -; with no filter input controller to give their commands, the members refuse, saying why
    public void testFilterControlsAViewDrawsAreAPartOfTheGroup() {
        Fixture f = new Fixture(fixture -> fixture.filterControlsIn(fixture.c));
        JavaScriptObject node = field(f.snapshots[2], "items"), member = field(f.sc.controller, "items");
        assertEquals("addFilter,applyFilters,resetFilters", keysOf(member));
        assertTrue(isFalse(node, "filtersManual"));
        assertTrue(isFalse(node, "filtersPending"));
        assertFalse(has(field(f.sa.controller, "items"), "addFilter")); // only where they are drawn
        for (String verb : Arrays.asList("addFilter", "applyFilters", "resetFilters"))
            assertRefusal("controller.items." + verb + "(): has nothing to give its commands to",
                    refusedWith(member, verb, null));
    }

    // where the table's apply button is there - a view draws the controls, always shown -, the client's manual apply
    // mode holds what every writer states: a condition of the list, a FILTER's value wait in the working list - what
    // `filters` and the FILTER show, `filtersPending` saying so -, the controls' apply sends them; the reset is sent at
    // once
    public void testTheManualApplyModeHoldsWhatAViewStates() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            Fixture f = new Fixture(fixture -> {
                fixture.filtersBesideRows();
                fixture.filterControlsIn(fixture.c);
                fixture.filterIn(fixture.c, fixture.quantity);
            });
            assertSame(f.requestPromise, callChange(field(field(f.sa.controller, "items"), "filters"), parse("{\"property\": \"price\", \"value\": 5}")));
            assertSame(f.requestPromise, callChange(field(member(f.sc, "items", "filter"), "quantity"), 2.0));
            assertTrue(f.filtersCalls.isEmpty()); // waiting for the apply: nothing sent
            f.projection.flush();
            assertEquals(2, length(field(f.node(), "filters")));
            assertEquals(2.0, number(field(field(field(f.snapshots[2], "items"), "filter"), "quantity"), "value"), 0);
            assertTrue(flag(field(f.snapshots[2], "items"), "filtersManual"));
            assertTrue(flag(field(f.snapshots[2], "items"), "filtersPending"));

            assertSame(f.requestPromise, call(field(f.sc.controller, "items"), "applyFilters"));
            assertEquals(Arrays.asList("changeFilters items quantity= price="), f.filtersCalls);
            f.projection.flush();
            assertTrue(isFalse(field(f.snapshots[2], "items"), "filtersPending"));
            assertSame(f.requestPromise, call(field(f.sc.controller, "items"), "resetFilters"));
            assertEquals("changeFilters items", f.filtersCalls.get(1));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and the working list emptied in the manual apply mode, what the server filters by is still there to reset:
    // Escape in the grid, which asks whether there is anything, sends the empty list at once
    public void testWhatTheServerFiltersByIsThereToResetInTheManualApplyMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            Fixture f = new Fixture(fixture -> { fixture.filtersApart(); fixture.filterControlsIn(fixture.c); });
            RecordingTableController table = onCell(f.price, 0, PValue.getPValue(5));
            GFilterInputController commands = viewCommands(f, table, f.controllers.filterControls.get(f.group.grid));
            f.reportFilters(dtos(Arrays.asList(condition(f.price, 5))));
            f.userFilters().changeConditions(new ArrayList<>(), null);
            assertTrue(f.filtersCalls.isEmpty());
            assertTrue(commands.hasConditionsToReset());
            commands.resetConditions();
            assertEquals(Arrays.asList("changeFilters items"), f.filtersCalls);
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... while a view's controls with no filter input controller to give the commands of - no FILTERS box a view
    // draws, no panel of the platform's - have no apply, so nothing waits for one: a FILTER's value is sent at once
    public void testFilterControlsWithNoCommandsHoldNothingBack() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            Fixture f = new Fixture(fixture -> { fixture.filterControlsIn(fixture.c); fixture.filterIn(fixture.c, fixture.price); });
            callChange(field(member(f.sc, "items", "filter"), "price"), 3.0);
            assertEquals(1, f.filtersCalls.size());
            f.projection.flush();
            assertTrue(isFalse(field(f.snapshots[2], "items"), "filtersManual"));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and their members give the filter input controller's commands, as the platform's buttons do: the add where
    // the design has the FILTERS box, the apply - nothing sent with nothing waiting -, the reset; what the node
    // shows follows the table's user filters - the manual apply mode, the client's setting, the apply button a view
    // draws being always there; and whether anything waits -, published once the event is over
    public void testFilterControlsGiveTheFilterInputControllersCommands() {
        Fixture f = new Fixture(fixture -> fixture.filterControlsIn(fixture.c));
        PanelDouble handler = new PanelDouble();
        GFilterControlsController controls = f.controllers.filterControls.get(f.group.grid);
        assertFalse(controls.isShownByToolbar()); // the view shows them
        GUserFiltersController userFilters = f.userFilters();
        controls.bind(handler, userFilters); // its commands, and the user filters it shows
        JavaScriptObject member = field(f.sc.controller, "items");
        assertSame(f.requestPromise, call(member, "addFilter"));
        assertSame(f.requestPromise, call(member, "resetFilters"));
        assertSame(f.requestPromise, call(member, "applyFilters")); // nothing waits
        assertEquals(Arrays.asList("add", "reset", "apply"), handler.calls);
        handler.filtersContainer = false; // no FILTERS box in the design: no add, as the platform has no such button
        assertRefusal("controller.items.addFilter(): has no FILTERS box to add a condition to", refusedWith(member, "addFilter", null));
        assertEquals(3, handler.calls.size());

        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            userFilters.controlsChanged(true);
            f.projection.flush();
            assertTrue(flag(field(f.snapshots[2], "items"), "filtersManual"));
            assertTrue(isFalse(field(f.snapshots[2], "items"), "filtersPending"));
            userFilters.putCondition(condition(f.price, 5)); // a condition stated: it waits
            f.projection.flush();
            assertTrue(flag(field(f.snapshots[2], "items"), "filtersPending"));
            assertTrue(f.filtersCalls.isEmpty());

            MainFrame.userFiltersManualApplyMode = false; // the setting off: no apply waited for - what waits stays
            userFilters.controlsChanged(true);            // unsent till the next write
            f.projection.flush();
            assertTrue(isFalse(field(f.snapshots[2], "items"), "filtersManual"));
            assertTrue(flag(field(f.snapshots[2], "items"), "filtersPending"));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }
    // showFilters FALSE turns off the platform's filter UI alone, a group's and a tree's alike: the form gives no panel
    // and no controls of the platform's (GFormController.initializeTable) -
    // where the platform draws the conditions, there is no filter input controller at all; where a view draws them,
    // the commands over them are there all the same, the platform's keys working, and the toolbar gets a button only
    // with the platform's controls to show
    public void testShowFiltersTurnsOffThePlatformsFilterUIOnly() {
        Fixture platform = new Fixture(); // the platform draws the conditions: with no panel, nothing
        GReactFormData.FiltersControllers none = platform.projection.createFiltersControllers(platform.group.grid,
                new RecordingTableController(), platform.transport, new GFilterControlsToggle(() -> { }, GFilterControlsController.NONE, new GridToolbarDouble()), GReactFormData.PlatformFilters.NONE);
        assertNull(none.input);
        assertTrue(none.userFilters.getConditions().isEmpty()); // ... their model there all the same, nothing drawing it
        for (boolean showFilters : new boolean[]{true, false}) {
            Fixture f = new Fixture(Fixture::filtersApart); // a view draws the conditions, the platform the controls
            FilterControlsDouble platformControls = new FilterControlsDouble();
            platformControls.shownByToolbar = true;
            // the platform's controls, as the form makes them where the platform draws FILTERCONTROLS
            GFilterControlsController controls = showFilters ? platformControls : GFilterControlsController.NONE;
            GridToolbarDouble toolbar = new GridToolbarDouble();
            RecordingTableController table = onCell(f.price, 0, PValue.getPValue(5));
            PlatformFiltersDouble platformFilters = new PlatformFiltersDouble();
            GFilterInputController input = f.projection.createFiltersControllers(f.group.grid, table, f.transport,
                    new GFilterControlsToggle(() -> { }, controls, toolbar), platformFilters).input;
            // no rows of the platform's where a view draws the conditions, and no FILTER
            assertEquals(0, platformFilters.boxesAsked);
            assertTrue(platformFilters.filtersAsked.isEmpty());
            table.bindFilter(input);
            table.addFilter(null); // F3 on a cell
            assertEquals(Arrays.asList("changeFilters items price="), f.filtersCalls);
            assertEquals(showFilters ? 1 : 0, toolbar.filterToggles);
            assertSame(showFilters ? input : null, platformControls.handler);
            assertSame(f.requestPromise, call(field(f.sa.controller, "form"), "addFilter", "items"));
            if (showFilters)
                assertSame(f.requestPromise, call(field(f.sa.controller, "form"), "changeFilterControlsVisible", "items", false));

            TreeFixture tree = new TreeFixture(t -> t.filtersIn(t.a)); // ... and a tree's
            FilterControlsDouble treePlatformControls = new FilterControlsDouble();
            treePlatformControls.shownByToolbar = true;
            TreeToolbarDouble treeToolbar = new TreeToolbarDouble();
            PlatformFiltersDouble treePlatformFilters = new PlatformFiltersDouble();
            GFilterInputController treeInput = tree.projection.createFiltersControllers(tree.tree,
                    new RecordingTableController(), tree.verbs, new GFilterControlsToggle(() -> { },
                            showFilters ? treePlatformControls : GFilterControlsController.NONE, treeToolbar), treePlatformFilters).input;
            assertEquals(0, treePlatformFilters.boxesAsked);
            assertTrue(treePlatformFilters.filtersAsked.isEmpty());
            assertNotNull(treeInput);
            assertEquals(showFilters ? 1 : 0, treeToolbar.filterToggles);
            assertSame(showFilters ? treeInput : null, treePlatformControls.handler);
        }
    }
    // the toolbar's filter button shows and hides what of the user filters THE PLATFORM draws, by one rule for every
    // kind of what draws FILTERS and FILTER (GFilterControlsToggle): a button where the platform draws rows or the
    // controls, none where it draws neither - the controls then always shown -, and the controls bound to the input
    // whoever draws them. Pressed, it shows and hides what of them the platform draws - the rows' selectors, the
    // controls - and lays the form out anew; with no button, nothing changes
    public void testTheFilterButtonTogglesWhatOfTheFiltersThePlatformDraws() {
        // rows drawn by the platform or none, the platform's controls or a view's: whether there is a button
        boolean[][] cases = {{true, true, true}, {true, false, true}, {false, true, true}, {false, false, false}};
        for (boolean[] c : cases) {
            boolean platformRows = c[0], platformControls = c[1], button = c[2];
            String which = (platformRows ? "rows of the platform's" : "no row of the platform's") + ", " + (platformControls ? "the platform's" : "a view's") + " controls";
            ToolbarDouble toolbar = new GridToolbarDouble();
            FilterControlsDouble controls = new FilterControlsDouble();
            controls.shownByToolbar = platformControls;
            int[] relayouts = new int[1];
            GFilterControlsToggle toggle = new GFilterControlsToggle(() -> relayouts[0]++, controls, toolbar);
            PanelDouble filter = new PanelDouble();
            RowsDouble rows = new RowsDouble(platformRows);
            toggle.bind(filter, GUserFiltersController.NONE, rows);
            assertEquals(which, button ? 1 : 0, toolbar.filterToggles);
            assertEquals(which, !button, toggle.isVisible()); // with no button, always shown
            assertSame(which, filter, controls.handler);
            assertEquals(which, Arrays.asList(!button), controls.shown); // the controls told so once, as they are bound
            toggle.setVisible(true);
            toggle.setVisible(false);
            assertEquals(which, button ? Arrays.asList(false, true, false) : Arrays.asList(true), controls.shown);
            assertEquals(which, button ? Arrays.asList(false, true, false) : Arrays.asList(true), rows.selectorsShown); // as they are bound, then
            assertEquals(which, button ? Arrays.asList(true, false) : new ArrayList<Boolean>(), toolbar.controlsShown);
            assertEquals(which, button ? 2 : 0, relayouts[0]);
            assertEquals(which, !button, toggle.isVisible()); // hidden again - or always shown
        }
    }
    // ... where the platform draws rows, which the button is there for (GPlatformFilterRows.drawsRows): a FILTER's row,
    // for good, or the box's, the box laid out - a box the design lays out nowhere draws none, so it is no reason for
    // one
    public void testThePlatformDrawsRowsOfAFilterOrOfABoxLaidOut() {
        GPlatformFilterRows box = new GPlatformFilterRows(null, null, null);
        box.addBox(null, GUserFiltersController.NONE); // laid out nowhere
        assertFalse(box.drawsRows());
        GPlatformFilterRows filter = new GPlatformFilterRows(null, null, null);
        GFilter component = new GFilter();
        component.nativeSID = "f1";
        filter.addFilter(component, GUserFiltersController.NONE);
        assertTrue(filter.drawsRows());
    }
    // a filter group with no filters has no view of either kind, so no controller: the platform is not asked to build
    // its check box or list, and where a view would draw it, nothing of it is there - the server claims no name for it
    // either (FormView.filterGroupScope)
    public void testAFilterGroupWithNoFiltersHasNoController() {
        GRegularFilterGroup[] empty = new GRegularFilterGroup[1];
        Fixture f = new Fixture(fixture -> (empty[0] = fixture.filterGroupIn(fixture.c, false)).filters.clear());
        assertNull(f.controllers.filterGroups.get(empty[0]));
        assertNull(field(f.snapshots[2], "items")); // c draws nothing of the group
        assertNull(f.projection.createFilterGroupController(empty[0], () -> {
            throw new AssertionError("the platform is asked for the view of a filter group with no filters");
        }));
    }

    // where a view draws a filter group, it is a part of its group there, under its own name, shaped as a property's
    // entry - the filter selected, none at first; the filters' captions; whether none may be selected - with a member
    // that selects one; only there. Its filters' keys are taken with the view of the container
    public void testAFilterGroupAViewDrawsIsAPartOfTheGroup() {
        Fixture f = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false));
        JavaScriptObject stock = field(field(f.snapshots[2], "items"), "stock");
        assertTrue(isNullField(stock, "value"));
        assertEquals("In stock,Out of stock", join(field(stock, "filters")));
        assertTrue(flag(stock, "canClear"));
        assertNotNull(member(f.sc, "items", "stock"));
        assertFalse(has(field(f.snapshots[0], "items"), "stock")); // only where it is drawn
        assertSame(f.viewWidget(f.c), f.controllers.filterGroups.get(f.form.regularFilterGroups.get(0)).getBindingWidget());
    }

    // its member selects a filter by its index, as the platform's list does, in a batch too - the form sends it and
    // shows it at once (showFilter), as it shows the one the server reports -, null for none where none may be; one
    // selected already is asked again - a batch that failed leaves it shown, the server holding another -; what is no
    // filter is refused, null too where one has to be selected
    public void testAFilterGroupsMemberSelectsAFilter() {
        Fixture f = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false));
        JavaScriptObject member = member(f.sc, "items", "stock");
        assertSame(f.requestPromise, callChange(member, 1.0)); // the Promise of its request
        assertEquals("regularFilter FILTERGROUP(stock) Out of stock", lastOf(f.edits));
        f.projection.flush();
        assertEquals(1.0, number(field(field(f.snapshots[2], "items"), "stock"), "value"), 0);
        int edits = f.edits.size();
        callChange(member, 1.0); // selected already: set again
        assertEquals(edits + 1, f.edits.size());
        assertEquals("regularFilter FILTERGROUP(stock) Out of stock", lastOf(f.edits));
        callChange(member, null);
        assertEquals("regularFilter FILTERGROUP(stock) none", lastOf(f.edits));
        batch(f.sc.controller, () -> assertSame(f.batchPromise, callChange(member, 0.0)));
        assertEquals("regularFilter FILTERGROUP(stock) In stock", f.edits.get(f.edits.size() - 2));
        assertEquals("sent", lastOf(f.edits));
        batch(f.sa.controller, () -> assertSame(f.batchPromise, callChange(member, 1.0))); // another view's batch: it goes with it
        assertEquals("regularFilter FILTERGROUP(stock) Out of stock", f.edits.get(f.edits.size() - 2));
        assertRefusal("controller.items.stock.change(): takes the index of one of its filters, 0 to 1, or null for none", refusedChange(member, 2.0));
        assertRefusal("controller.items.stock.change(): takes the index of one of its filters", refusedChange(member, 0.5));
        assertRefusal("controller.items.stock.change(): takes the index of one of its filters", refusedChange(member, "In stock"));

        Fixture noNull = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, true));
        assertTrue(isFalse(field(field(noNull.snapshots[2], "items"), "stock"), "canClear"));
        assertRefusal("controller.items.stock.change(): takes the index of one of its filters, 0 to 1: one has to be selected",
                refusedChange(member(noNull.sc, "items", "stock"), null));
        // ... a NONULL group of one filter being the platform's check box, which is cleared all the same
        Fixture checkBox = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, true).filters.remove(1));
        assertTrue(flag(field(field(checkBox.snapshots[2], "items"), "stock"), "canClear"));
        callChange(member(checkBox.sc, "items", "stock"), null);
        assertEquals("regularFilter FILTERGROUP(stock) none", lastOf(checkBox.edits));
    }

    // a filter's key works as the platform's widget's does, through the filter group's part, which the form binds it
    // with: taken with the view of the container the view draws the group in, while the form shows the filter group -
    // hidden by its SHOWIF, its descriptor saying so, the part gives no widget, as the platform's widget is hidden with
    // it: not taken, so another binding of it may be -: it selects the filter - and in a group of one filter, the
    // platform's check box, pressed again, takes it off, whatever NONULL says, as the check box is cleared; a group of
    // several's list only selects
    public void testAFilterGroupsKeySelectsItsFilter() {
        Fixture f = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false));
        GRegularFilterGroup stock = f.form.regularFilterGroups.get(0);
        GFilterGroupController part = f.controllers.filterGroups.get(stock);
        assertSame(f.viewWidget(f.c), part.getBindingWidget());
        part.onBinding(stock.filters.get(0)); // F10
        assertEquals("regularFilter FILTERGROUP(stock) In stock", lastOf(f.edits));
        part.onBinding(stock.filters.get(0)); // a list: selected again
        assertEquals("regularFilter FILTERGROUP(stock) In stock", lastOf(f.edits));
        GFormChanges hide = new GFormChanges(); put(hide, stock.showIfReader, GGroupObjectValue.EMPTY, true); f.apply(hide);
        assertNull(part.getBindingWidget()); // the form hides the filter group: the key is not taken
        GFormChanges show = new GFormChanges(); put(show, stock.showIfReader, GGroupObjectValue.EMPTY, null); f.apply(show);
        assertSame(f.viewWidget(f.c), part.getBindingWidget());

        Fixture single = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false).filters.remove(1));
        GRegularFilterGroup one = single.form.regularFilterGroups.get(0);
        GFilterGroupController check = single.controllers.filterGroups.get(one);
        check.onBinding(one.filters.get(0));
        assertEquals("regularFilter FILTERGROUP(stock) In stock", lastOf(single.edits));
        check.onBinding(one.filters.get(0)); // a check box: taken off
        assertEquals("regularFilter FILTERGROUP(stock) none", lastOf(single.edits));
        Fixture noNull = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, true).filters.remove(1));
        GRegularFilterGroup cleared = noNull.form.regularFilterGroups.get(0);
        GFilterGroupController key = noNull.controllers.filterGroups.get(cleared);
        key.onBinding(cleared.filters.get(0));
        key.onBinding(cleared.filters.get(0)); // NONULL: the check box is cleared all the same
        assertEquals("regularFilter FILTERGROUP(stock) none", lastOf(noNull.edits));
    }

    // the key of an action a view draws is the platform's binding, which the form binds for every property, its
    // controller - the action's entry - giving the widget it is taken with: the view's that draws it, while the form
    // shows the action - its entry not `hidden`: not before its first delivery, nor once it is dropped -, pressed on the
    // current objects, which a panel entry always has, running what the platform's key of its button runs
    public void testAnActionAViewDrawsTakesItsKey() {
        GPropertyDraw[] go = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            go[0] = keyed(fixture.property(45, "go", null, false, fixture.b), 118, false); // F7
            go[0].valueType = GActionType.instance;
        });
        GPropertyController entry = f.controllers.properties.get(go[0]);
        assertNull(entry.getBindingWidget(go[0])); // not delivered yet: its entry says `hidden`
        GFormChanges shown = new GFormChanges(); put(shown, go[0], GGroupObjectValue.EMPTY, true); f.apply(shown);
        assertSame(f.viewWidget(f.b), entry.getBindingWidget(go[0])); // the view that draws it
        assertTrue(pressed(f, go[0]));
        f.apply(drop(go[0]));
        assertNull(entry.getBindingWidget(go[0])); // the form hides it: the key is not taken
    }

    // ... and of an action in the rows a view draws, on the current row, as a grid column's key is on its selected row:
    // with no current row, it is not taken - left to the other bindings
    public void testAListActionsKeyIsPressedOnTheCurrentRow() {
        GPropertyDraw[] mark = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            mark[0] = keyed(fixture.property(46, "mark", fixture.group, true, fixture.a), 119, false); // F8
            mark[0].valueType = GActionType.instance;
        });
        GFormChanges shown = new GFormChanges(); put(shown, mark[0], f.one, true); f.apply(shown);
        GPropertyController entry = f.controllers.properties.get(mark[0]);
        assertSame(f.viewWidget(f.a), entry.getBindingWidget(mark[0])); // where its rows are, with a current row
        assertTrue(pressed(f, mark[0])); // for the current objects, which hold that row
        f.controller(f.group).changeCurrentKey(null);
        assertNull(entry.getBindingWidget(mark[0]));
    }

    // ... and not while the form shows it read only: on a cell READONLYIF it is not taken, as the platform's key of a
    // cell does nothing there; one READONLY on the form takes no key at all
    public void testAKeyIsNotPressedOnACellTheFormShowsReadOnly() {
        GPropertyDraw[] p = new GPropertyDraw[2];
        Fixture f = new Fixture(fixture -> {
            p[0] = keyed(fixture.property(45, "go", null, false, fixture.b), 118, false); // F7
            p[0].valueType = GActionType.instance;
            p[0].readOnlyReader = new GReadOnlyReader(45, -1);
            p[1] = keyed(fixture.property(46, "fixed", null, false, fixture.b), 119, false); // F8
            p[1].editType = GPropertyEditType.READONLY;
        });
        GFormChanges shown = new GFormChanges(); put(shown, p[0], GGroupObjectValue.EMPTY, true); put(shown, p[1], GGroupObjectValue.EMPTY, 1); f.apply(shown);
        GPropertyController go = f.controllers.properties.get(p[0]);
        assertNotNull(go.getBindingWidget(p[0]));
        assertNull(f.controllers.properties.get(p[1]).getBindingWidget(p[1])); // READONLY: no key
        GFormChanges readOnly = new GFormChanges(); put(readOnly, p[0].readOnlyReader, GGroupObjectValue.EMPTY, true); f.apply(readOnly);
        assertNull(go.getBindingWidget(p[0]));
        GFormChanges editable = new GFormChanges(); put(editable, p[0].readOnlyReader, GGroupObjectValue.EMPTY, null); f.apply(editable);
        assertNotNull(go.getBindingWidget(p[0]));
    }

    // a cell says whether it can be changed as the platform's own cell has it: `disabled` or `readOnly` by READONLYIF
    // where it says so, else by the property itself - READONLY on the form, or no change at all -, and nothing of one
    // that can be changed
    public void testACellSaysWhetherItCanBeChangedByThePropertyToo() {
        GPropertyDraw[] p = new GPropertyDraw[3];
        Fixture f = new Fixture(fixture -> {
            p[0] = fixture.property(45, "free", null, false, fixture.a);
            p[0].hasChangeAction = true;
            p[0].readOnlyReader = new GReadOnlyReader(45, -1);
            p[1] = fixture.property(46, "fixed", null, false, fixture.a);
            p[1].hasChangeAction = true;
            p[1].editType = GPropertyEditType.READONLY;
            p[2] = fixture.property(47, "computed", null, false, fixture.a); // no change action
        });
        GFormChanges shown = new GFormChanges();
        for (GPropertyDraw property : p)
            put(shown, property, GGroupObjectValue.EMPTY, 1);
        f.apply(shown);
        assertFalse(own(field(f.data(), "free"), "readOnly"));
        assertFalse(own(field(f.data(), "free"), "disabled"));
        assertTrue(flag(field(f.data(), "fixed"), "readOnly"));
        assertTrue(flag(field(f.data(), "computed"), "readOnly"));
        GFormChanges disabled = new GFormChanges(); put(disabled, p[0].readOnlyReader, GGroupObjectValue.EMPTY, true); f.apply(disabled);
        assertTrue(flag(field(f.data(), "free"), "disabled"));
        assertFalse(own(field(f.data(), "free"), "readOnly"));
    }

    // a property a view draws takes its key wherever it has a change - both one whose change asks a value (a DATA
    // property's default change, a scanner's field: pressing it asks in the input dialog) and one whose ON CHANGE runs
    // an action -, as an action does; not one with no change
    public void testAPropertysKeyIsTakenWhereItHasAChange() {
        GPropertyDraw[] p = new GPropertyDraw[3];
        Fixture f = new Fixture(fixture -> {
            p[0] = keyed(fixture.property(47, "barcode", null, false, fixture.b), 115, true); // F4: an input
            p[1] = keyed(fixture.property(48, "toggled", null, false, fixture.b), 117, false); // F6: ON CHANGE
            p[2] = keyed(fixture.property(49, "computed", null, false, fixture.b), 116, false); // F5: no change
            p[2].hasUserChangeAction = false;
        });
        GFormChanges shown = new GFormChanges();
        for (GPropertyDraw property : p)
            put(shown, property, GGroupObjectValue.EMPTY, 1);
        f.apply(shown);
        assertSame(f.viewWidget(f.b), f.controllers.properties.get(p[0]).getBindingWidget(p[0]));
        assertTrue(pressed(f, p[0]));
        assertSame(f.viewWidget(f.b), f.controllers.properties.get(p[1]).getBindingWidget(p[1]));
        assertNull(f.controllers.properties.get(p[2]).getBindingWidget(p[2]));
    }

    // the table's view switch, where the toolbar is a view's and the platform draws the rows: the node says the view
    // the table shows and the views the design gives it, and its member changes it, as the platform's buttons do - to
    // one of those only
    public void testTheToolbarsViewSwitchIsAMember() {
        Fixture f = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.toolbarIn(fixture.c);
            fixture.group.grid.toolbar.showViews = true;
            fixture.views = new ListViewDouble();
        });
        assertEquals(0, f.platform.buttonsAsked); // the part takes the table's views alone, none of its buttons
        JavaScriptObject node = field(f.snapshots[2], "items");
        assertEquals("grid", text(node, "listView"));
        assertEquals("grid,pivot", join(field(node, "listViews")));
        JavaScriptObject member = field(f.sc.controller, "items");
        assertSame(f.requestPromise, callChange(field(member, "listView"), "pivot"));
        assertEquals(Arrays.asList(GListViewType.PIVOT), f.views.changed);
        assertEquals("pivot", text(field(f.snapshots[2], "items"), "listView")); // published before the call returns
        assertSame(f.requestPromise, callChange(field(member, "listView"), "pivot")); // shown already
        assertEquals(1, f.views.changed.size());
        assertSame(f.requestPromise, call(member, "export")); // the server's report of the rows, whatever view the platform's table shows
        assertEquals(Arrays.asList("export 10"), f.toolbarCalls);
        assertRefusal("controller.items.listView.change(): takes the name of a view of the table: grid, pivot",
                refusedChange(field(member, "listView"), "map"));
    }

    // what draws a group's rows gives itself to the group's toolbar as it is made, once, whoever draws them
    // (GGridController): the rows React draws through the projection - the grid's table part, with no views, which only
    // a table of the platform's has; the group's controller is its group's rows' part, as a tree's group's is -, the
    // platform's table in its constructor, as the recording one does, the projection giving the toolbar nothing then
    public void testTheRowsGiveThemselvesToTheGroupsToolbar() {
        Fixture f = Fixture.withOuter(); // the items' rows React's, the outer group's the platform's
        List<GGridController> given = ((GridToolbarDouble) f.controllers.toolbars.get(f.group)).gridRows;
        assertEquals(1, given.size());
        assertSame(f.controllers.gridRows.get(f.group), given.get(0)); // the table's part
        assertNotSame(f.controller(f.group), given.get(0));
        assertNull(given.get(0).getListViewController());
        assertEquals(Arrays.<GGridController>asList(f.platform), ((GridToolbarDouble) f.controllers.toolbars.get(f.outer)).gridRows);
    }
    // ... and what draws a tree's rows gives itself to the tree's toolbar the same way, once, whoever draws them
    // (GTreeController): the rows React draws through the projection - the tree as a whole, its grid's part -, the
    // platform's tree in its constructor, as the recording one does, the projection giving the toolbar nothing then.
    // What a view's part of the toolbar opens through members of its own the rows say: nothing over the rows React
    // draws, whose tree has those members already
    public void testTheRowsGiveThemselvesToTheTreesToolbar() {
        TreeFixture react = new TreeFixture();
        GTreeController rows = react.controllers.treeRows.get(react.tree);
        assertEquals(Arrays.asList(rows), ((TreeToolbarDouble) react.controllers.treeToolbars.get(react.tree)).treeRows);
        assertNull(rows.getOpenedByToolbarMembers());
        TreeFixture platform = new TreeFixture(TreeFixture::treeByThePlatform);
        List<GTreeController> given = ((TreeToolbarDouble) platform.controllers.treeToolbars.get(platform.tree)).treeRows;
        assertEquals(1, given.size());
        assertTrue(given.get(0) instanceof PlatformTreeDouble);
    }

    // EVERY NAME A PART WRITES - on its group's node, in data.<g> and on controller.<g>, and on a row of the group's
    // rows - is one the server reserves for that part there (ReactProjectionNames, of which FormView builds
    // getReservedNodeNames and getReservedRowNames), so no property the server lets through takes it: each part where
    // it alone is drawn, made to write all it writes, the entries' names its node carries aside. Which lists the
    // server takes for a scope - the toolbar's all of them, whatever its flags say - the corpus pins
    // (tests/compile/*/react)
    public void testEveryNameAPartWritesIsOneTheServerReservesThere() {
        // The default grid includes the sortings. Deliver every attribute of the group and its rows.
        Fixture rows = new Fixture(fixture -> {
            fixture.group.rowBackgroundReader = new GRowBackgroundReader(10);
            fixture.group.rowForegroundReader = new GRowForegroundReader(10);
            fixture.group.customOptionsReader = new GCustomOptionsReader(10);
        });
        GFormChanges attributes = new GFormChanges();
        put(attributes, rows.group.rowBackgroundReader, rows.one, PValue.getPValue(new ColorDTO("ff0000")));
        put(attributes, rows.group.rowForegroundReader, rows.one, PValue.getPValue(new ColorDTO("00ff00")));
        put(attributes, rows.group.rowSelectReader, rows.one, true);
        put(attributes, rows.group.customOptionsReader, GGroupObjectValue.EMPTY, "{\"columns\": 2}");
        rows.apply(attributes);
        JavaScriptObject row = rows.row("1");
        assertTrue(own(rows.node(), "options") && own(row, "background") && own(row, "foreground") && own(row, "selected"));
        String columns = join(field(rows.node(), "properties"));
        assertNodeReserved("the rows", rows.node(), field(rows.sa.controller, "items"), columns,
                ReactProjectionNames.NODE_OWN, ReactProjectionNames.GRID_PART, ReactProjectionNames.VIEW_FILTERS_PART,
                ReactProjectionNames.SELECTION_PART, ReactProjectionNames.ORDERS_PART);
        assertReserved("a row", row, columns, ReactProjectionNames.GRID_ROW);
        // ... and the controller of the container they are in: its own names - the form's controller and its batch -,
        // beside the group's and the properties'
        assertTrue(own(rows.sa.controller, "form") && own(rows.sa.controller, "batch"));
        assertReserved("the controller", rows.sa.controller, "items,single", ReactProjectionNames.CONTROLLER);

        // the rows of a tree's groups, one of its nodes asked to open: loading
        TreeFixture tree = new TreeFixture();
        tree.apply(closedPage(tree));
        call(field(tree.sa.controller, "cat"), "expand", tree.row(tree.cat, tree.c2));
        assertTrue(flag(tree.row(tree.cat, tree.c2), "loading"));
        for (GGroupObject group : Arrays.asList(tree.cat, tree.item)) {
            JavaScriptObject node = field(tree.data, group.getSID()), list = field(node, "list");
            assertNodeReserved("the rows of " + group.getSID(), node, field(tree.sa.controller, group.getSID()), "",
                    ReactProjectionNames.NODE_OWN, ReactProjectionNames.GRID_PART, ReactProjectionNames.TREE_PART);
            for (int i = 0; i < length(list); i++)
                assertReserved("a row of " + group.getSID(), at(list, i), "", ReactProjectionNames.GRID_ROW,
                        ReactProjectionNames.TREE_ROW);
        }

        Fixture orders = new Fixture(fixture -> fixture.ordersIn(fixture.c));
        assertNodeReserved("the orders", field(orders.snapshots[2], "items"), field(orders.sc.controller, "items"),
                "", ReactProjectionNames.NODE_OWN, ReactProjectionNames.ORDERS_PART);

        // what the FILTERS box holds, the filter controls, a filter group - each alone in c
        Fixture filters = new Fixture(Fixture::filtersApart);
        assertNodeReserved("the user filters", field(filters.snapshots[2], "items"), field(filters.sc.controller, "items"),
                "", ReactProjectionNames.NODE_OWN, ReactProjectionNames.FILTERS_PART);
        Fixture controls = new Fixture(fixture -> fixture.filterControlsIn(fixture.c));
        assertNodeReserved("the filter controls", field(controls.snapshots[2], "items"), field(controls.sc.controller, "items"),
                "", ReactProjectionNames.NODE_OWN, ReactProjectionNames.FILTER_CONTROLS_PART);
        Fixture filterGroup = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false));
        assertNodeReserved("a filter group", field(filterGroup.snapshots[2], "items"), field(filterGroup.sc.controller, "items"),
                "stock", ReactProjectionNames.NODE_OWN); // its own name, claimed as a property's is
        Fixture propertyFilter = new Fixture(fixture -> fixture.filterIn(fixture.c, fixture.price));
        assertNodeReserved("a property's filter", field(propertyFilter.snapshots[2], "items"), field(propertyFilter.sc.controller, "items"),
                "", ReactProjectionNames.NODE_OWN, ReactProjectionNames.FILTER_PART);
        // a group in PANEL view, its panel property in b: its current object, wherever its node is
        Fixture panel = new Fixture(fixture -> fixture.group.viewType = GClassViewType.PANEL);
        assertTrue(own(field(panel.snapshots[1], "items"), "current"));
        assertNodeReserved("a group in PANEL view", field(panel.snapshots[1], "items"), field(panel.sb.controller, "items"),
                "panel", ReactProjectionNames.NODE_OWN, ReactProjectionNames.PANEL_NODE_OWN);

        // the toolbar in c, all its buttons whatever the design's flags say, which are the platform's
        Fixture toolbar = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.c);
            GToolbar design = fixture.group.grid.toolbar;
            design.showCountQuantity = design.showCalculateSum = design.showCalculateStatistics = design.showPrintGroupXls = design.showManualUpdate = false;
        });
        assertNodeReserved("the toolbar", field(toolbar.snapshots[2], "items"), field(toolbar.sc.controller, "items"), "",
                ReactProjectionNames.NODE_OWN, ReactProjectionNames.TOOLBAR_PART);
    }
    // A COMPONENT'S OWN REACT VIEW: a component that is not a container whose custom is a React component draws what
    // it shows of its group - GRID(o) { custom = 'X'; }, as NEW w { custom = 'X'; MOVE GRID(o); } draws it -: the
    // grid's rows, a part of the group on the group's node in its view, with the entries of their columns and the
    // group's change(row); none of it the platform's, nor in a react container beside it
    public void testAGridOfItsOwnDrawsTheRows() {
        Fixture f = new Fixture(fixture -> { fixture.rowsByThePlatform(); fixture.ownView(fixture.group.grid); });
        assertFalse(f.controllers.gridRows.get(f.group) instanceof RecordingTableController);
        JavaScriptObject node = field(f.ownData(f.group.grid), "items");
        assertEquals(2, length(field(node, "list")));
        assertEquals(10.0, value(field(field(node, "byKey"), "1"), "price"), 0.0);
        assertNotNull(field(node, "quantity")); // a column's entry
        assertNotNull(member(f.ownStates.get(f.group.grid), "items", "change"));
        assertNull(field(f.data(), "items")); // a, beside it, has no node of the group
        assertFalse(own(f.ownData(f.group.grid), "grid")); // its own descriptor is not in its view
    }

    // ... and inside a react container it is placed there, as a component with a view of its own: the container
    // carries its descriptor and nothing of its rows, which its own view draws
    public void testAGridOfItsOwnInAContainerIsPlacedThere() {
        Fixture f = new Fixture(fixture -> fixture.ownView(fixture.group.grid)); // the grid in a
        assertTrue(f.group.grid.platformDrawn);
        assertNotNull(field(f.data(), "grid")); // a's entry of it, which labels what a places
        assertNull(field(f.data(), "items"));
        assertEquals(2, length(field(field(f.ownData(f.group.grid), "items"), "list")));
    }

    // a view the layout has not built - what a REMOVEd component would have - draws nothing: the platform's rows
    public void testAComponentWithNoViewBuiltIsThePlatforms() {
        Fixture f = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.group.grid.custom = "Own"; fixture.group.grid.react = true; // ... and no view of it
        });
        assertTrue(f.controllers.gridRows.get(f.group) instanceof RecordingTableController);
    }

    // a TOOLBARSYSTEM of its own is the toolbar's part on the group's node in its view, all its buttons - over the
    // rows a react container draws, or over the platform's -, and the container drawing the rows has none of them
    public void testAToolbarOfItsOwnDrawsTheButtons() {
        Fixture f = new Fixture(fixture -> {
            fixture.toolbarIn(fixture.form.mainContainer);
            fixture.ownView(fixture.group.grid.toolbar);
        });
        GReactFormData.ViewState toolbar = f.ownStates.get(f.group.grid.toolbar);
        assertFalse(f.controllers.toolbars.get(f.group) instanceof ToolbarDouble);
        assertTrue(isFalse(field(f.ownData(f.group.grid.toolbar), "items"), "manual"));
        assertEquals("export,filterControlsVisible,getStatistics,listView,manual,update", keysOf(field(toolbar.controller, "items")));
        assertFalse(own(field(f.data(), "items"), "manual")); // a draws the rows, not the toolbar
        assertNull(member(f.sa, "items", "getStatistics"));

        Fixture platform = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.toolbarIn(fixture.form.mainContainer);
            fixture.ownView(fixture.group.grid.toolbar);
        });
        assertTrue(platform.controllers.gridRows.get(platform.group) instanceof RecordingTableController);
        assertNotNull(member(platform.ownStates.get(platform.group.grid.toolbar), "items", "getStatistics"));
    }

    // FILTERCONTROLS of their own are the controls' part on the group's node in their view
    public void testFilterControlsOfTheirOwnAreThePart() {
        Fixture f = new Fixture(fixture -> {
            fixture.filterControlsIn(fixture.form.mainContainer);
            fixture.ownView(fixture.group.grid.filterControls);
        });
        GReactFormData.ViewState controls = f.ownStates.get(f.group.grid.filterControls);
        assertEquals("addFilter,applyFilters,resetFilters", keysOf(field(controls.controller, "items")));
        assertTrue(isFalse(field(f.ownData(f.group.grid.filterControls), "items"), "filtersPending"));
        assertFalse(has(field(f.sa.controller, "items"), "addFilter"));
    }

    // a FILTERGROUP of its own is the filter group's part on its group's node in its view, its keys bound to that view
    public void testAFilterGroupOfItsOwnIsThePart() {
        GRegularFilterGroup[] stock = new GRegularFilterGroup[1];
        Fixture f = new Fixture(fixture -> {
            stock[0] = fixture.filterGroupIn(fixture.form.mainContainer, false);
            fixture.ownView(stock[0]);
        });
        JavaScriptObject entry = field(field(f.ownData(stock[0]), "items"), "stock");
        assertEquals("In stock,Out of stock", join(field(entry, "filters")));
        assertNotNull(member(f.ownStates.get(stock[0]), "items", "stock"));
        // its F10, taken with its own view - no descriptor of its own there to say it is hidden
        assertSame(f.viewWidget(stock[0]), f.controllers.filterGroups.get(stock[0]).getBindingWidget());
    }

    // A PROPERTY'S FILTER a view draws, FILTER(<property>), is a part of the group of its property there, as a filter
    // group is: under `filter` by its property's name - one object for the filters, with no prototype -, shaped as a
    // property's entry - its caption and the type of a condition's value, and its condition's compare, negation and
    // value: none at first, compared the property's default way -, with a member that states its value; only there.
    // Its descriptor, by its design name, is at the top level of the view, as any component's, and says whether the
    // form shows it
    public void testAFilterAViewDrawsIsAPartOfItsGroup() {
        GFilter[] filter = new GFilter[1];
        Fixture f = new Fixture(fixture -> filter[0] = fixture.filterIn(fixture.c, fixture.price));
        JavaScriptObject filters = field(field(f.snapshots[2], "items"), "filter");
        assertTrue(bare(filters));
        JavaScriptObject price = field(filters, "price");
        assertEquals("Price", text(price, "caption"));
        assertEquals("number", text(price, "type"));
        assertEquals(f.price.getDefaultCompare().toString(), text(price, "compare"));
        assertTrue(isFalse(price, "negation"));
        assertTrue(isNullField(price, "value"));
        assertEquals("price", keysOf(member(f.sc, "items", "filter")));
        assertFalse(has(field(f.snapshots[0], "items"), "filter")); // only where it is drawn
        assertFalse(own(field(f.snapshots[2], "FILTER(price)"), "hidden"));
        GFormChanges hide = new GFormChanges(); put(hide, filter[0].showIfReader, GGroupObjectValue.EMPTY, true); f.apply(hide);
        f.projection.flush();
        assertTrue(flag(field(f.snapshots[2], "FILTER(price)"), "hidden"));
    }

    // the filter's condition is the FIRST on its property in the group's list - as the platform's row of the filter
    // takes the first on its column -, shown whenever the list changes, whoever changes it; with none there, no value
    // is shown, and what it showed last of the condition - its comparison, its negation - stays
    public void testAFilterShowsTheFirstConditionOnItsProperty() {
        Fixture f = new Fixture(fixture -> fixture.filterIn(fixture.c, fixture.price));
        GPropertyFilter low = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), true, GCompare.GREATER, true);
        GPropertyFilter high = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.LESS);
        GPropertyFilter amount = new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS);
        f.reportFilters(dtos(Arrays.asList(amount, low, high)));
        f.projection.flush();
        JavaScriptObject price = field(field(field(f.snapshots[2], "items"), "filter"), "price");
        assertEquals(1.0, number(price, "value"), 0);
        assertEquals(">", text(price, "compare"));
        assertTrue(flag(price, "negation"));
        f.reportFilters(dtos(Arrays.asList(amount)));
        f.projection.flush();
        price = field(field(field(f.snapshots[2], "items"), "filter"), "price");
        assertTrue(isNullField(price, "value"));
        assertTrue(isFalse(price, "active"));
        assertEquals(">", text(price, "compare"));
        assertTrue(flag(price, "negation"));
    }

    // ... and a value given it then is compared, negated and joined as it remembers of that condition, as the
    // platform's row of a FILTER keeps them - while one condition `filters.change` states is compared the default way
    public void testAFiltersValueTakesWhatItRemembersOfItsLastCondition() {
        Fixture f = new Fixture(fixture -> { fixture.filtersBesideRows(); fixture.filterIn(fixture.c, fixture.price); });
        GPropertyFilter low = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), true, GCompare.GREATER, false);
        f.reportFilters(dtos(Arrays.asList(low)));
        f.reportFilters(dtos(new ArrayList<>()));
        JavaScriptObject member = field(member(f.sc, "items", "filter"), "price");
        callChange(member, 3.0);
        assertEquals("changeFilters items price> not or", f.filtersCalls.get(0));
        callChange(member, null);
        callChange(field(field(f.sa.controller, "items"), "filters"), parse("{\"property\": \"price\", \"value\": 3}"));
        assertEquals("changeFilters items price" + f.price.getDefaultCompare(), f.filtersCalls.get(2));
    }

    // its member states its value as the platform's row of the filter does: in the first condition on its property, its
    // compare, negation and junction kept, or appended compared the property's default way; no value - null, '' - takes
    // that one condition off, a range's other bound staying; in a batch too, another view's included
    public void testAFiltersMemberStatesItsValue() {
        Fixture f = new Fixture(fixture -> fixture.filterIn(fixture.c, fixture.price));
        JavaScriptObject member = field(member(f.sc, "items", "filter"), "price");
        callChange(member, 3.0); // no condition on price: appended, compared the default way
        assertEquals("changeFilters items price" + f.price.getDefaultCompare(), f.filtersCalls.get(0));
        GPropertyFilter low = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), true, GCompare.GREATER, false);
        GPropertyFilter high = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.LESS);
        GPropertyFilter amount = new GPropertyFilter(new GFilter(f.quantity), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS);
        f.reportFilters(dtos(Arrays.asList(amount, low, high)));
        callChange(member, 4.0); // the first on price, in place, as it was but for its value
        assertEquals("changeFilters items quantity= price> not or price<", f.filtersCalls.get(1));
        f.projection.flush();
        assertEquals(4.0, number(field(field(field(f.snapshots[2], "items"), "filter"), "price"), "value"), 0);
        callChange(member, null); // no value: that one off - the range's other bound stays, the first on price now
        assertEquals("changeFilters items quantity= price<", f.filtersCalls.get(2));
        callChange(member, "");
        assertEquals("changeFilters items quantity=", f.filtersCalls.get(3));
        int calls = f.filtersCalls.size();
        batch(f.sa.controller, () -> assertSame(f.batchPromise, callChange(member, 2.0))); // another view's batch: it goes with it
        assertEquals(calls + 1, f.filtersCalls.size());
        assertEquals("sent", lastOf(f.edits));
    }

    // ... and its options state the condition's compare and negation too, either or both - what they leave out stays as
    // the condition has it, the default way for a new one, its junction kept -; they are read whatever the value, so one
    // that is wrong is refused where there is no value too, which takes the condition off all the same
    public void testAFiltersMemberStatesItsCompareAndNegation() {
        Fixture f = new Fixture(fixture -> fixture.filterIn(fixture.c, fixture.price));
        JavaScriptObject member = field(member(f.sc, "items", "filter"), "price");
        changeWith(member, 3.0, parse("{\"compare\": \">=\"}")); // a new condition, compared as stated, not negated
        assertEquals("changeFilters items price>=", f.filtersCalls.get(0));
        GPropertyFilter low = new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), true, GCompare.GREATER, false);
        f.reportFilters(dtos(Arrays.asList(low)));
        changeWith(member, 4.0, parse("{\"compare\": \"<\"}")); // the condition's negation and junction kept
        assertEquals("changeFilters items price< not or", f.filtersCalls.get(1));
        changeWith(member, 4.0, parse("{\"negation\": false}")); // ... and its compare
        assertEquals("changeFilters items price< or", f.filtersCalls.get(2));
        changeWith(member, 5.0, parse("{\"compare\": \">\", \"negation\": true}"));
        assertEquals("changeFilters items price> not or", f.filtersCalls.get(3));
        f.projection.flush();
        JavaScriptObject price = field(field(field(f.snapshots[2], "items"), "filter"), "price");
        assertEquals(">", text(price, "compare"));
        assertTrue(flag(price, "negation"));

        int calls = f.filtersCalls.size();
        assertRefusal("controller.items.filter.price.change(): unknown field 'comapre'; the options argument has compare, negation, or",
                refusedChangeWith(member, 5.0, parse("{\"comapre\": \">\"}")));
        assertRefusal("unknown compare '~'", refusedChangeWith(member, null, parse("{\"compare\": \"~\"}")));
        assertRefusal("'negation' must be true or false", refusedChangeWith(member, 5.0, parse("{\"negation\": \"yes\"}")));
        assertRefusal("the options argument must be an object {compare, negation, or}", refusedChangeWith(member, 5.0, parse("[\">\"]")));
        assertEquals(calls, f.filtersCalls.size());
        changeWith(member, null, parse("{\"compare\": \"=\"}")); // no value: the condition off, whatever they state
        assertEquals("changeFilters items", f.filtersCalls.get(calls));
    }

    // ... and its junction (`or`, as `filters` says it), which its state shows - false while it has no condition - and
    // its options state, as compare and negation: what they leave out as the condition has it, AND for a new one
    public void testAFiltersMemberStatesItsJunction() {
        Fixture f = new Fixture(fixture -> fixture.filterIn(fixture.c, fixture.price));
        JavaScriptObject member = field(member(f.sc, "items", "filter"), "price");
        f.projection.flush();
        assertTrue(isFalse(field(field(field(f.snapshots[2], "items"), "filter"), "price"), "or"));
        changeWith(member, 3.0, parse("{\"or\": true}"));
        assertEquals("changeFilters items price" + f.price.getDefaultCompare() + " or", f.filtersCalls.get(0));
        callChange(member, 4.0); // kept
        assertEquals("changeFilters items price" + f.price.getDefaultCompare() + " or", f.filtersCalls.get(1));
        f.projection.flush();
        assertTrue(flag(field(field(field(f.snapshots[2], "items"), "filter"), "price"), "or"));
        changeWith(member, 4.0, parse("{\"or\": false}"));
        assertEquals("changeFilters items price" + f.price.getDefaultCompare(), f.filtersCalls.get(2));
        int calls = f.filtersCalls.size();
        assertRefusal("'or' must be true or false", refusedChangeWith(member, null, parse("{\"or\": \"yes\"}")));
        assertEquals(calls, f.filtersCalls.size());
    }

    // ... and whether it has a condition (`active`): its value is null with none and with one comparing with NULL - a
    // NULL a list the server reports has, which F3 on an empty cell states -, which `active` tells apart; and a
    // two-state LOGICAL's false - its NULL - is no value, taking the condition off, as an emptied FILTER row of the
    // platform's does
    public void testAFilterSaysWhetherItHasACondition() {
        Fixture f = new Fixture(fixture -> {
            fixture.filterIn(fixture.c, fixture.price);
            GPropertyDraw active = fixture.property(74, "active", fixture.group, true, fixture.a);
            active.valueType = GLogicalType.instance;
            fixture.filterIn(fixture.c, active);
        });
        f.projection.flush();
        JavaScriptObject price = field(field(field(f.snapshots[2], "items"), "filter"), "price");
        assertTrue(isFalse(price, "active"));
        assertTrue(isNullField(price, "value"));
        f.reportFilters(dtos(Arrays.asList(new GPropertyFilter(new GFilter(f.price), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS))));
        f.projection.flush();
        price = field(field(field(f.snapshots[2], "items"), "filter"), "price");
        assertTrue(flag(price, "active"));
        assertTrue(isNullField(price, "value"));

        JavaScriptObject member = field(member(f.sc, "items", "filter"), "active");
        callChange(member, true);
        assertEquals("changeFilters items price= active=", f.filtersCalls.get(0));
        callChange(member, false);
        assertEquals("changeFilters items price=", f.filtersCalls.get(1));
    }

    // a file's filter: a condition on a file has a link to the file for its value, not the file it compares with, so
    // the filter's condition - one comparing with NULL, the only one on a file - is taken off and not stated
    public void testAFileFiltersConditionIsOnlyTakenOff() {
        Fixture f = new Fixture(fixture -> {
            GPropertyDraw photo = fixture.property(77, "photo", fixture.group, true, fixture.a);
            photo.valueType = new GCustomStaticFormatFileType();
            fixture.filterIn(fixture.c, photo);
        });
        GPropertyDraw photo = f.form.getPropertyDraw(f.group, "photo");
        f.reportFilters(dtos(Arrays.asList(new GPropertyFilter(new GFilter(photo), f.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS))));
        JavaScriptObject member = field(member(f.sc, "items", "filter"), "photo");
        assertRefusal("controller.items.filter.photo.change(): 'photo' is a file", refusedChange(member, "logo.png"));
        assertTrue(f.filtersCalls.isEmpty());
        callChange(member, null);
        assertEquals(Arrays.asList("changeFilters items"), f.filtersCalls);
    }

    // `filter` keeps its identity across renders of its node that change no filter - a property beside it changing
    public void testPropertyFiltersKeepTheirIdentity() {
        Fixture f = new Fixture(fixture -> fixture.filterIn(fixture.b, fixture.price)); // beside the panel property
        JavaScriptObject filters = field(field(f.snapshots[1], "items"), "filter");
        GFormChanges changes = new GFormChanges();
        put(changes, f.panel, GGroupObjectValue.EMPTY, 31);
        f.apply(changes);
        f.projection.flush();
        assertEquals(31.0, number(field(field(f.snapshots[1], "items"), "panel"), "value"), 0);
        assertSame(filters, field(field(f.snapshots[1], "items"), "filter"));
    }

    // a property's FILTER says its column's caption - its HEADER where it has one, else its design caption, the
    // property's name on the form where that is empty -, and a new HEADER value rewrites the FILTER's entry without
    // mutating the previously published `filter` object; an echoed
    // caption leaves `filter` identical, both over a React-drawn table and over a platform-drawn one, whose rows tell it
    // once a delta (GTableController.bindColumns); a panel property, no column of the table, stays static
    public void testAFilterSaysItsPropertysHeaderCaption() {
        Fixture f = new Fixture(fixture -> {
            fixture.price.hasDynamicCaption = true;
            fixture.filterIn(fixture.c, fixture.price);
        });
        JavaScriptObject initial = field(field(f.snapshots[2], "items"), "filter");
        assertEquals("Price", text(field(initial, "price"), "caption"));

        GFormChanges first = new GFormChanges();
        put(first, f.price.captionReader, GGroupObjectValue.EMPTY, "  Unit price  ");
        f.apply(first);
        JavaScriptObject updated = field(field(f.snapshots[2], "items"), "filter");
        assertNotSame(initial, updated);
        assertEquals("Price", text(field(initial, "price"), "caption"));
        assertEquals("Unit price", text(field(updated, "price"), "caption"));

        // echoing the same HEADER value leaves `filter` identical
        int pubs = f.publications[2];
        GFormChanges same = new GFormChanges();
        put(same, f.price.captionReader, GGroupObjectValue.EMPTY, "  Unit price  ");
        f.apply(same);
        assertEquals(pubs, f.publications[2]);
        assertSame(updated, field(field(f.snapshots[2], "items"), "filter"));

        // changing the filter's condition keeps the live HEADER caption, and an empty HEADER gives the property's name
        callChange(field(member(f.sc, "items", "filter"), "price"), 42.0);
        f.projection.flush();
        assertEquals("Unit price", text(field(field(field(f.snapshots[2], "items"), "filter"), "price"), "caption"));
        GFormChanges cleared = new GFormChanges();
        put(cleared, f.price.captionReader, GGroupObjectValue.EMPTY, null);
        f.apply(cleared);
        assertEquals("price", text(field(field(field(f.snapshots[2], "items"), "filter"), "price"), "caption"));

        // over a platform-drawn table a FILTER says the caption the table has for the column once it has applied a delta,
        // keeping `filter` identical when that does not change; a panel property's, no column of the table, the design's
        GPropertyDraw[] note = new GPropertyDraw[1];
        Fixture platform = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.filterIn(fixture.c, fixture.price);
            note[0] = fixture.property(95, "platformNote", fixture.group, false, fixture.form.mainContainer);
            note[0].caption = "Platform note";
            fixture.filterIn(fixture.c, note[0]);
        });
        JavaScriptObject before = field(field(platform.snapshots[2], "items"), "filter");
        assertEquals("Price", text(field(before, "price"), "caption"));
        platform.platform.columns.add(new Pair<>(new Column(platform.price, GGroupObjectValue.EMPTY), "Platform price"));
        platform.apply(new GFormChanges());
        JavaScriptObject after = field(field(platform.snapshots[2], "items"), "filter");
        assertNotSame(before, after);
        assertEquals("Platform price", text(field(after, "price"), "caption"));
        assertEquals("Platform note", text(field(after, "platformNote"), "caption"));
        int platformPubs = platform.publications[2];
        platform.apply(new GFormChanges());
        assertEquals(platformPubs, platform.publications[2]);
        callChange(field(member(platform.sc, "items", "filter"), "price"), 42.0);
        platform.projection.flush();
        assertEquals("Platform price", text(field(field(field(platform.snapshots[2], "items"), "filter"), "price"), "caption"));
    }

    // the FILTER of a tree group's property is on that group's node, as a filter group of a tree's group is - not on
    // the tree's, which carries what the platform has one of for all its groups -, named by its property's own name;
    // its value sent as the tree's user filters are, all its groups' lists in one request
    public void testATreeGroupsFilterIsOnItsGroupsNode() {
        TreeFixture tree = new TreeFixture(t -> t.filterIn(t.a, t.column(70, "name", t.item)));
        tree.apply(tree.page());
        assertNotNull(field(field(field(tree.data, "item"), "filter"), "name"));
        assertFalse(has(field(tree.data, "t"), "filter"));
        callChange(field(member(tree.sa, "item", "filter"), "name"), 5.0);
        assertEquals(Arrays.asList("cat item name="), tree.verbs.filtered);
    }

    // a FILTER with a view of its own is the filter's part on its group's node in its view; the react container it
    // stands in places that view and has its descriptor, which the view itself has not - the view is what the form
    // hides
    public void testAFilterOfItsOwnIsThePart() {
        GFilter[] filter = new GFilter[1];
        Fixture f = new Fixture(fixture -> {
            filter[0] = fixture.filterIn(fixture.c, fixture.price);
            fixture.ownView(filter[0]);
        });
        assertEquals("Price", text(field(field(field(f.ownData(filter[0]), "items"), "filter"), "price"), "caption"));
        assertEquals("price", keysOf(member(f.ownStates.get(filter[0]), "items", "filter")));
        assertFalse(has(f.ownData(filter[0]), "FILTER(price)"));
        assertNotNull(field(f.snapshots[2], "FILTER(price)"));
        assertNull(field(f.snapshots[2], "items")); // c places the view, and draws nothing of the group
    }

    // a FILTER the platform draws - custom = NULL in a react container: the platform's row of it, asked of the platform
    // where its table's user filters are made - is no part of React's: the container that places it has its descriptor
    // alone, which its SHOWIF hides
    public void testAFilterThePlatformDrawsHasItsDescriptorOnly() {
        GFilter[] filter = new GFilter[1];
        Fixture f = new Fixture(fixture -> {
            filter[0] = fixture.filterIn(fixture.c, fixture.price);
            filter[0].platformDrawn = true; // custom = NULL
        });
        PlatformFiltersDouble platform = new PlatformFiltersDouble(); // what the platform is asked to draw a row of
        f.projection.createFiltersControllers(f.group.grid, new RecordingTableController(), f.transport, new GFilterControlsToggle(() -> { }, GFilterControlsController.NONE, null), platform);
        assertEquals(Collections.singletonList(filter[0]), platform.filtersAsked);
        assertNull(field(f.snapshots[2], "items"));
        assertFalse(own(field(f.snapshots[2], "FILTER(price)"), "hidden"));
        GFormChanges hide = new GFormChanges(); put(hide, filter[0].showIfReader, GGroupObjectValue.EMPTY, true); f.apply(hide);
        f.projection.flush();
        assertTrue(flag(field(f.snapshots[2], "FILTER(price)"), "hidden"));
    }

    // ... a group's node: what the parts on it write in data.<g> and on controller.<g>
    private static void assertNodeReserved(String what, JavaScriptObject node, JavaScriptObject member, String aside, String... lists) {
        assertReserved(what + ", in data", node, aside, lists);
        assertReserved(what + ", on the controller", member, aside, lists);
    }
    // what an object of the projection carries but the names given aside - the entries its node carries, a filter
    // group -, each in one of these lists (ReactProjectionNames)
    private static void assertReserved(String what, JavaScriptObject object, String aside, String... lists) {
        List<String> reserved = new ArrayList<>();
        for (String list : lists)
            reserved.addAll(Arrays.asList(list.split(",")));
        List<String> asideNames = Arrays.asList(aside.split(","));
        for (String name : keysOf(object).split(","))
            if (!name.isEmpty() && !asideNames.contains(name))
                assertTrue(what + ": it writes '" + name + "', which the server does not reserve there", reserved.contains(name));
    }

    // CONTROLLER.FORM - `form` on every view's controller - takes names, as strings, and makes the call the member
    // it stands for makes: b, which draws a panel property only, sorts the rows a draws and chooses among them, and
    // selects in the filter group c draws - each view publishing what it draws before the call returns, as a call of
    // its own member would
    public void testTheFormsControllerChangesWhatAnotherViewDraws() {
        Fixture f = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false));
        JavaScriptObject form = field(f.sb.controller, "form");
        for (GReactFormData.ViewState state : Arrays.asList(f.sa, f.sb, f.sc)) // one object, on every view's controller
            assertTrue(field(state.controller, "form") == form);
        int a = f.publications[0];
        assertSame(f.requestPromise, call(form, "changeOrders", "items", parse("{\"property\": \"price\", \"desc\": true}"))); // as the member's
        assertEquals(" price desc", describeOrders(f.sorted));
        assertEquals(a + 1, f.publications[0]);
        assertEquals("price", text(at(field(f.node(), "orders"), 0), "property"));
        int c = f.publications[2];
        assertSame(f.requestPromise, call(form, "changeFilterGroup", "stock", 1.0));
        assertEquals(c + 1, f.publications[2]);
        assertEquals("regularFilter FILTERGROUP(stock) Out of stock", lastOf(f.edits));
        assertEquals(1.0, number(field(field(f.snapshots[2], "items"), "stock"), "value"), 0);
        assertSame(f.requestPromise, call(form, "changeObject", "items", f.row("2")));
        assertEquals(f.two, f.chosen);
    }

    // ... whoever draws it: where the platform draws the rows - no part of React's beside them -, the call goes the same
    // way, to the form, which tells what draws them - the platform's toolbar shows the update mode, its table switches
    // the view -, a row named by what a view has of it, its `objects` handle (a lookup's)
    public void testTheFormsControllerReachesWhatThePlatformDraws() {
        ListViewDouble views = new ListViewDouble();
        Fixture f = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            fixture.views = views;
        });
        JavaScriptObject form = field(f.sb.controller, "form");
        assertSame(f.requestPromise, call(form, "changeOrders", "items", parse("[{\"property\": \"quantity\", \"desc\": false}]")));
        assertEquals(" quantity", describeOrders(f.sorted));
        call(form, "changeObject", "items", objects(f.two));
        assertEquals(f.two, f.chosen);
        assertSame(f.requestPromise, call(form, "changeManual", "items", true));
        assertEquals("updateMode items MANUAL", f.toolbarCalls.get(0));
        assertEquals(Collections.singletonList(true), ((GridToolbarDouble) f.controllers.toolbars.get(f.group)).manualShown);
        assertSame(f.requestPromise, call(form, "update", "items"));
        assertEquals("updateMode items FORCE", f.toolbarCalls.get(1));
        assertSame(f.requestPromise, call(form, "changeListView", "items", "pivot"));
        assertEquals(Collections.singletonList(GListViewType.PIVOT), views.changed);
        assertSame(f.requestPromise, call(form, "export", "items"));
        assertEquals("export 10", f.toolbarCalls.get(2));
        call(form, "getStatistics", "items", "count");
        assertEquals("count items", f.toolbarCalls.get(3));
    }

    // ... but a group's view filters, which are its view's own: where the platform draws the group's rows a call has
    // none to state - a table of the platform's states those of the views it shows the rows as -, nor has one of a
    // group of a tree, and the form is handed nothing
    public void testTheFormsControllerRefusesViewFiltersWithoutReactRows() {
        Fixture f = new Fixture(Fixture::rowsByThePlatform);
        assertRefusal("controller.form.changeViewFilters('items'): 'items' has no view filters to state: a view states them for the"
                + " rows it draws, of a list group not in a tree", refusedWith(field(f.sb.controller, "form"), "changeViewFilters", "items", parse("[]")));
        assertTrue(f.filtersCalls.isEmpty());
        TreeFixture tree = new TreeFixture();
        assertRefusal("controller.form.changeViewFilters('cat'): 'cat' has no view filters to state",
                refusedWith(field(tree.sa.controller, "form"), "changeViewFilters", "cat", parse("[]")));
    }

    // a GRID's SELECTION, where a view draws its rows. Its member's change takes an edge of the rows in a row's place -
    // {to: ...}, the form's controller's HOME and END - and says what becomes of the rows selected: the form is asked
    // each as the platform's grid asks it. The current column and the range of columns selected are the grid's own:
    // properties.change and selectAll change them, each column's entry says them, and the form is told the active
    // property and what changes of the columns it reads as selected (price). The form's controller's methods make the
    // same calls
    public void testAGridsSelection() {
        Fixture f = new Fixture(fixture -> fixture.price.hasSelectProperty = true);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties"), form = field(f.sb.controller, "form");
        assertSame(f.requestPromise, call(items, "change", f.row("2"), parse("{\"selection\": \"start\"}")));
        assertEquals("current 2 MOVE", lastOf(f.edits));
        assertSame(f.requestPromise, call(items, "change", field(form, "END"), parse("{\"selection\": \"extend\"}")));
        assertEquals("end MOVEEND", lastOf(f.edits));
        call(items, "change", parse("{\"to\": \"home\"}")); // not said: a range starting from there
        assertEquals("home MOVE", lastOf(f.edits));
        call(items, "change", f.row("2"), parse("{\"selection\": \"keep\"}")); // the range stays
        assertEquals("current 2", lastOf(f.edits));
        call(form, "changeObject", "items", field(form, "HOME"), parse("{\"selection\": \"start\"}"));
        assertEquals("home MOVE", lastOf(f.edits));
        call(form, "changeObject", "items", objects(f.two), parse("{\"selection\": \"extend\"}"));
        assertEquals("current 2 MOVEEND rows 1+ 2+", lastOf(f.edits));
        // the rows selected, of those the view has, are shown at once, as the platform's table shows its own: the
        // range from the current row to the new one - and none once a move starts a range anew
        f.projection.flush();
        assertEquals("1,2", selectedRows(f.node()));
        call(items, "change", f.row("1"));
        assertEquals("current 1 MOVE rows 1- 2-", lastOf(f.edits));
        f.projection.flush();
        assertEquals("", selectedRows(f.node()));
        assertTrue(frozenEdges(form) && !own(f.sa.controller, "HOME") && !own(f.sa.controller, "END"));

        assertEquals("false false, false false", columns(f.node()));
        assertSame(f.requestPromise, call(properties, "change", "quantity", parse("{\"selection\": \"start\"}")));
        assertEquals("column quantity", lastOf(f.edits)); // the form reads no selection of it
        assertEquals("false false, true true", columns(f.node()));
        call(form, "changeColumn", "items", "price", parse("{\"selection\": \"extend\"}"));
        assertEquals("column price price+", lastOf(f.edits));
        assertEquals("true true, false true", columns(f.node()));
        call(properties, "change", "quantity", parse("{\"selection\": \"keep\"}")); // the current one alone: the range stays
        assertEquals("column quantity", lastOf(f.edits));
        assertEquals("false true, true true", columns(f.node()));
        call(properties, "change", "quantity"); // not said: a range starting from there
        assertEquals("column quantity price-", lastOf(f.edits));
        assertEquals("false false, true true", columns(f.node()));
        assertSame(f.requestPromise, call(form, "selectAll", "items"));
        assertEquals("selectAll rows 1+ 2+ price+", lastOf(f.edits));
        assertEquals("false true, true true", columns(f.node())); // the current column stays
        call(items, "selectAll");
        assertEquals("selectAll rows 1+ 2+", lastOf(f.edits)); // every column is selected already - the rows say it by the answer
        assertEquals("price,quantity", join(field(f.node(), "properties"))); // the names, as they were
    }
    // ... and a property between the ends dropped and shown again: left out of the columns selected, then taken
    // in again, the form told each - it kept one it had dropped as selected, and one shown in the range was not
    public void testAGridTellsTheColumnsSelectedAsAPropertyIsDroppedAndShownAgain() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            total[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.quantity.hasSelectProperty = true;
        });
        GFormChanges shown = new GFormChanges(); put(shown, total[0], f.one, 100); put(shown, total[0], f.two, 200);
        f.apply(shown);
        JavaScriptObject items = field(f.sa.controller, "items");
        call(field(items, "properties"), "change", "total");
        call(items, "selectAll");
        assertTrue(lastOf(f.edits).endsWith(" quantity+"));
        f.apply(drop(f.quantity));
        assertEquals("gone none current total quantity-", lastOf(f.edits));
        GFormChanges whole = new GFormChanges(); put(whole, f.quantity, f.one, 1); put(whole, f.quantity, f.two, 2);
        f.apply(whole);
        assertEquals("gone none current total quantity+", lastOf(f.edits));
    }
    // ... whereas a plain property at an end of the range dropped moves that end inward, and shown again it stays
    // outside the range - as in the platform's table
    public void testAGridMovesARangesEndInwardWhenAPlainPropertyIsDropped() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            total[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.price.hasSelectProperty = fixture.quantity.hasSelectProperty = total[0].hasSelectProperty = true;
        });
        GFormChanges shown = new GFormChanges(); put(shown, total[0], f.one, 100); put(shown, total[0], f.two, 200);
        f.apply(shown);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", "price");
        call(properties, "change", "total", parse("{\"selection\": \"extend\"}"));
        f.apply(drop(f.price));
        assertEquals("gone none current total price-", lastOf(f.edits));
        assertEquals("false false, false true", columns(f.node()));
        assertEquals("true true", columnOf(f.node(), "total"));
        int told = f.edits.size();
        GFormChanges whole = new GFormChanges(); put(whole, f.price, f.one, 10); put(whole, f.price, f.two, 20);
        f.apply(whole);
        assertEquals(told, f.edits.size());
        assertEquals("false false, false true", columns(f.node()));
        assertEquals("true true", columnOf(f.node(), "total"));
        call(items, "copy");
        assertEquals("copy '1\t100'", lastOf(f.edits));
    }
    // ... and one between the ends hidden as every column is selected (selectAll): not selected yet, then taken into
    // the range once shown again, kept as told: a second selectAll() tells nothing of it, a move off tells it is not
    public void testAGridTellsAColumnHiddenBetweenTheEndsAsAllIsSelectedOnceItIsShownAgain() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            total[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.quantity.hasSelectProperty = true;
        });
        GFormChanges shown = new GFormChanges(); put(shown, total[0], f.one, 100); put(shown, total[0], f.two, 200);
        f.apply(shown);
        JavaScriptObject items = field(f.sa.controller, "items");
        call(field(items, "properties"), "change", "total");
        f.apply(drop(f.quantity));
        call(items, "selectAll");
        assertTrue(lastOf(f.edits).startsWith("selectAll"));
        assertFalse(lastOf(f.edits).contains("quantity"));
        GFormChanges whole = new GFormChanges(); put(whole, f.quantity, f.one, 1); put(whole, f.quantity, f.two, 2);
        f.apply(whole);
        assertEquals("gone none current total quantity+", lastOf(f.edits));
        call(items, "selectAll");
        assertTrue(lastOf(f.edits).startsWith("selectAll"));
        assertFalse(lastOf(f.edits).contains("quantity"));
        call(field(items, "properties"), "change", "total");
        assertEquals("column total quantity-", lastOf(f.edits));
    }
    // the current column outside the range and every column of the range dropped leaves no range, so copy takes
    // the current cell rather than an empty text
    public void testAGridCopiesItsCurrentCellOnceTheRangeApartFromItIsDropped() {
        Fixture f = new Fixture();
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", "quantity");
        call(properties, "change", "price", parse("{\"selection\": \"keep\"}"));
        assertEquals("true false, false true", columns(f.node()));
        f.apply(drop(f.quantity));
        assertEquals("true false, false false", columns(f.node()));
        call(items, "copy");
        assertEquals("copy '10'", lastOf(f.edits));
    }
    // ... and those a delta brings into the range, once the delta is over: 7 and 8 come before its end at 6, the same
    // delta's SHOWIF hides 8 - the form told of 7 alone, not of 8 selected and then not
    public void testAGridTellsTheColumnsSelectedOncePerDelta() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.hasSelectProperty = true; });
        f.apply(f.kindsDelta(6));
        JavaScriptObject items = field(f.sa.controller, "items");
        call(field(items, "properties"), "change", "quantity");
        call(items, "selectAll");
        assertTrue(lastOf(f.edits).endsWith(" perKind@6+"));

        int from = f.edits.size();
        GFormChanges delta = f.kindsDelta(7, 8, 6);
        delta.properties.putAll(showIfs(f, true, true, null).properties);
        f.apply(delta);
        assertEquals(Collections.singletonList("gone none current quantity perKind@7+"),
                f.edits.subList(from, f.edits.size()));
    }
    // a current column gone used to leave none current. The grid goes to the first on its left that takes the
    // focus, past quantity and before one on its right - with none left that takes it, to none
    public void testAGridLosingItsCurrentColumnLooksToItsLeftFirst() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.quantity.focusable = false; });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 7}"));
        f.apply(f.kindsDelta(8));
        assertEquals("gone perKind current price", lastOf(f.edits));
        assertTrue(flag(field(f.node(), "price"), "current"));
        assertTrue(isFalse(at(field(field(f.node(), "perKind"), "columns"), 0), "current"));

        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 8}"));
        f.apply(drop(f.price));
        f.apply(drop(f.perKind));
        assertEquals("gone perKind current none", lastOf(f.edits));
        assertTrue(isFalse(field(f.node(), "quantity"), "current"));
    }
    // ... the form told which change of the selection took the current column too: it may have another property
    // active
    public void testAGridTellsTheFormWhetherItsCurrentColumnWentWithASelectedOne() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.hasSelectProperty = true; });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject items = field(f.sa.controller, "items");
        call(field(items, "properties"), "change", parse("{\"property\": \"perKind\", \"column\": 8}"));
        call(items, "selectAll");
        f.apply(f.kindsDelta(8));
        assertEquals("gone none current perKind@8 perKind@7-", lastOf(f.edits));
        f.apply(drop(f.perKind));
        assertEquals("gone perKind current quantity perKind@8-", lastOf(f.edits));
        assertTrue(flag(field(f.node(), "quantity"), "current"));
    }
    // ... and the current column gone with its neighbour in one delta: the form knew last, and is told only of
    // the move to 6
    public void testAGridTellsTheFormWhereTwoChangesOfItsCurrentColumnLeaveIt() {
        GPropertyDraw[] last = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            fixture.addColumns();
            last[0] = fixture.property(94, "last", fixture.group, true, fixture.a);
            last[0].columnGroupObjects = fixture.perKind.columnGroupObjects;
        });
        GFormChanges shown = f.kindsDelta(6, 7);
        put(shown, last[0], GGroupObjectValue.getFullKey(f.one, Fixture.kind(6)), 1);
        put(shown, last[0], GGroupObjectValue.getFullKey(f.one, Fixture.kind(7)), 1);
        f.apply(shown);
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "change", parse("{\"property\": \"last\", \"column\": 7}"));
        int from = f.edits.size();
        GFormChanges delta = drop(last[0]);
        put(delta, f.perKind.showIfReader, Fixture.kind(6), true);
        put(delta, f.perKind.showIfReader, Fixture.kind(7), null);
        f.apply(delta);
        assertEquals(Collections.singletonList("gone last current perKind@6"), f.edits.subList(from, f.edits.size()));
        JavaScriptObject perKind = field(f.node(), "perKind");
        assertEquals("6", columnKeys(perKind));
        assertTrue(flag(at(field(perKind, "columns"), 0), "current"));
    }
    // The values put 8 between 6 and 7 before the SHOWIF hides 7. Both the range's end and the current column
    // go to 6, the neighbour 7 had before the delta. The grid lost both, or took 8 for that neighbour
    public void testAGridFindsTheNeighbourOfAHiddenColumnBeforeTheSameDeltaMovesIt() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.hasSelectProperty = true; });
        f.apply(f.kindsDelta(6, 7, 8));
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 6}"));
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 7}"),
                parse("{\"selection\": \"extend\"}"));
        int from = f.edits.size();
        GFormChanges delta = f.kindsDelta(6, 8, 7);
        delta.properties.putAll(showIfs(f, true, null, true).properties);
        f.apply(delta);
        JavaScriptObject perKind = field(f.node(), "perKind"), columns = field(perKind, "columns");
        assertEquals("6,8", columnKeys(perKind));
        assertTrue(flag(at(columns, 0), "current") && flag(at(columns, 0), "selected"));
        assertTrue(isFalse(at(columns, 1), "current") && isFalse(at(columns, 1), "selected"));
        assertEquals(Collections.singletonList("gone perKind current perKind@6 perKind@7-"),
                f.edits.subList(from, f.edits.size()));
        call(items, "copy");
        assertEquals("copy '106'", lastOf(f.edits));
    }
    // ... and a neighbour the form drops in the same delta never takes the focus, whichever order the drops arrive in
    public void testAGridLosingItsCurrentColumnSkipsANeighbourDroppedInTheSameDelta() {
        Fixture f = Fixture.withColumns();
        for (List<GPropertyDraw> drops : Arrays.asList(Arrays.asList(f.perKind, f.quantity),
                Arrays.asList(f.quantity, f.perKind))) {
            GFormChanges shown = f.kindsDelta(7);
            put(shown, f.quantity, f.one, 1);
            put(shown, f.quantity, f.two, 2);
            f.apply(shown);
            JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
            call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 7}"));
            int from = f.edits.size();
            // dropProperties is a set: give the controllers the drops in each order ourselves
            f.projection.change(() -> {
                drops.forEach(f.controllers::drop);
                f.controllers.gridRows.get(f.group).update(0, drop(f.perKind, f.quantity));
            });
            assertEquals("true true, false false", columns(f.node()));
            assertEquals(Collections.singletonList("gone perKind current price"),
                    f.edits.subList(from, f.edits.size()));
        }
    }
    // ... and a plain property dropped moves the current column to its neighbour, selected alone when outside the range
    public void testAGridMovesOffAPlainPropertyDroppedAndSelectsItsNeighbourAlone() {
        Fixture f = new Fixture(fixture -> fixture.price.hasSelectProperty = fixture.quantity.hasSelectProperty = true);
        call(field(field(f.sa.controller, "items"), "properties"), "change", "price");
        f.apply(drop(f.price));
        assertEquals("false false, true true", columns(f.node()));
        assertEquals("gone price current quantity price- quantity+", lastOf(f.edits));
    }
    // ... and when the whole selected range disappears - dropped with the current column outside it, or with no
    // focusable column left - the form is still told each previously selected column left the selection, and what
    // was told is cleared so selecting it again tells the form once more
    public void testAGridUnselectsColumnsOnTheServerWhenTheWholeRangeDisappears() {
        Fixture f = new Fixture(fixture -> fixture.quantity.hasSelectProperty = true);
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "change", "quantity");
        assertEquals("column quantity quantity+", lastOf(f.edits));
        call(properties, "change", "price", parse("{\"selection\": \"keep\"}"));
        assertEquals("true false, false true", columns(f.node()));

        int from = f.edits.size();
        f.apply(drop(f.quantity));
        assertEquals(Collections.singletonList("gone none current price quantity-"), f.edits.subList(from, f.edits.size()));
        assertEquals("true false, false false", columns(f.node()));

        GFormChanges whole = new GFormChanges(); put(whole, f.quantity, f.one, 1); put(whole, f.quantity, f.two, 2);
        f.apply(whole);
        call(properties, "change", "quantity");
        assertEquals("column quantity quantity+", lastOf(f.edits));

        Fixture g = new Fixture(fixture -> {
            fixture.addColumns();
            fixture.quantity.focusable = false;
            fixture.perKind.hasSelectProperty = true;
        });
        g.apply(g.kindsDelta(8));
        g.apply(drop(g.price));
        from = g.edits.size();
        call(field(field(g.sa.controller, "items"), "properties"), "change", parse("{\"property\": \"perKind\", \"column\": 8}"));
        assertEquals(Arrays.asList("batch", "column perKind perKind@8+", "current 8", "sent"), g.edits.subList(from, g.edits.size()));
        from = g.edits.size();
        g.apply(drop(g.perKind));
        assertEquals(Collections.singletonList("gone perKind current none perKind@8-"), g.edits.subList(from, g.edits.size()));
    }
    // a move drops any column snapshot left by a delta whose updateSelection did not run (a CUSTOM view's update
    // skipped for an old request index) - a no-op move too -, so a later update does not roll the selection back
    public void testAMoveDropsASnapshotLeftByADeltaWhoseUpdateDidNotRun() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            total[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.price.hasSelectProperty = fixture.quantity.hasSelectProperty = total[0].hasSelectProperty = true;
        });
        GFormChanges shown = new GFormChanges(); put(shown, total[0], f.one, 100); put(shown, total[0], f.two, 200);
        f.apply(shown);
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "change", "price");
        assertEquals("true true, false false", columns(f.node()));

        f.projection.change(() -> f.controllers.drop(total[0]));
        call(properties, "change", "quantity");
        assertEquals("false false, true true", columns(f.node()));

        int from = f.edits.size();
        f.projection.change(() -> f.controllers.gridRows.get(f.group).update(0, new GFormChanges()));
        assertEquals("false false, true true", columns(f.node()));
        assertEquals(from, f.edits.size());

        // a no-op move drops the snapshot too, before the early return in setSelection
        Fixture noop = new Fixture(fixture -> fixture.price.hasSelectProperty = fixture.quantity.hasSelectProperty = true);
        JavaScriptObject noopProperties = field(field(noop.sa.controller, "items"), "properties");
        call(noopProperties, "change", "price");
        call(noopProperties, "change", "quantity", parse("{\"selection\": \"extend\"}"));
        assertEquals("false true, true true", columns(noop.node()));

        noop.projection.change(() -> noop.controllers.drop(noop.price));
        assertEquals("false false, true false", columns(noop.node()));
        call(noopProperties, "change", "quantity", parse("{\"selection\": \"keep\"}"));
        from = noop.edits.size();
        noop.projection.change(() -> noop.controllers.gridRows.get(noop.group).update(0, new GFormChanges()));
        assertEquals("false false, true false", columns(noop.node()));
        assertEquals(from, noop.edits.size());

        // the same through a group CUSTOM view's state, whose update is what an old request index skips
        GPropertyDraw[] viewTotal = new GPropertyDraw[1];
        Fixture custom = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            viewTotal[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.price.hasSelectProperty = fixture.quantity.hasSelectProperty = viewTotal[0].hasSelectProperty = true;
        });
        JavaScriptObject[] viewData = new JavaScriptObject[1];
        GReactFormData.GroupViewState view = custom.projection.addGroupView(custom.group.grid, custom.controllers.formController,
                data -> viewData[0] = data, rows -> null);
        viewData[0] = view.getData();
        deliverGroupView(custom, view, custom.price, custom.quantity, viewTotal[0]);
        JavaScriptObject viewProperties = field(view.controller, "properties");
        call(viewProperties, "change", "price");
        custom.projection.flush();
        assertEquals("true true, false false", columns(viewData[0]));

        custom.projection.change(() -> view.getPropertyController(viewTotal[0]).dropProperty(viewTotal[0]));
        call(viewProperties, "change", "quantity");
        custom.projection.flush();
        assertEquals("false false, true true", columns(viewData[0]));

        from = custom.edits.size();
        custom.projection.change(view::updateSelection);
        assertEquals("false false, true true", columns(viewData[0]));
        assertEquals(from, custom.edits.size());
    }
    // a group's CUSTOM view keeps its selection as its columns change once its updateSelection runs, moving the
    // current column and telling the form what went and what left the range
    public void testAGroupCustomViewUpdatesItsSelectionWhenAColumnIsDropped() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            fixture.rowsByThePlatform();
            total[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.price.hasSelectProperty = fixture.quantity.hasSelectProperty = total[0].hasSelectProperty = true;
        });
        JavaScriptObject[] viewData = new JavaScriptObject[1];
        GReactFormData.GroupViewState view = f.projection.addGroupView(f.group.grid, f.controllers.formController,
                data -> viewData[0] = data, rows -> null);
        viewData[0] = view.getData();
        deliverGroupView(f, view, f.price, f.quantity, total[0]);

        JavaScriptObject properties = field(view.controller, "properties");
        call(properties, "change", "price");
        call(properties, "change", "total", parse("{\"selection\": \"extend\"}"));
        f.projection.flush();
        assertEquals("false true, false true", columns(viewData[0]));
        assertEquals("true true", columnOf(viewData[0], "total"));

        int from = f.edits.size();
        f.projection.change(() -> {
            view.getPropertyController(total[0]).dropProperty(total[0]);
            view.updateSelection();
        });
        assertEquals(Collections.singletonList("gone total current quantity total-"), f.edits.subList(from, f.edits.size()));
        assertEquals("false true, true true", columns(viewData[0]));
        assertEquals("false false", columnOf(viewData[0], "total"));
    }
    // rows and initial values handed to a group's CUSTOM view state, as GReactCustom forwards them
    private static void deliverGroupView(Fixture f, GReactFormData.GroupViewState view, GPropertyDraw... properties) {
        f.projection.change(() -> {
            GGroupController rows = view.getTableController().getGroupController(f.group);
            rows.updateKeys(f.group, rows(f.one, f.two), null, 0);
            rows.updateCurrentKey(f.one);
            for (int i = 0; i < properties.length; i++) {
                NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
                values.put(f.one, PValue.getPValue((i + 1) * 10));
                values.put(f.two, PValue.getPValue((i + 1) * 20));
                view.getPropertyController(properties[i]).updateValue(properties[i], values, false);
            }
            view.updateSelection();
        });
    }
    // hidden plain columns stay out of the grid's columns: selectAll skips a hidden edge column (so returning it
    // leaves it unselected) and handles no shown columns, paste skips a hidden middle column for both a single value
    // and a table, and a single value pasted after a separate range disappears fills the current cell
    public void testAGridPastesAndSelectsAllOverShownColumnsOnly() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            total[0] = fixture.property(73, "total", fixture.group, true, fixture.a);
            fixture.price.hasSelectProperty = true;
        });
        GFormChanges shown = new GFormChanges(); put(shown, total[0], f.one, 100); put(shown, total[0], f.two, 200);
        f.apply(shown);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");

        f.apply(drop(f.price));
        call(items, "selectAll");
        assertTrue(lastOf(f.edits).startsWith("selectAll"));
        assertFalse(lastOf(f.edits).contains("price"));
        assertEquals("false false, false true", columns(f.node()));
        assertEquals("false true", columnOf(f.node(), "total"));
        int told = f.edits.size();
        GFormChanges restorePrice = new GFormChanges(); put(restorePrice, f.price, f.one, 10); put(restorePrice, f.price, f.two, 20);
        f.apply(restorePrice);
        assertEquals(told, f.edits.size());
        assertEquals("false false, false true", columns(f.node()));

        call(properties, "change", "price");
        call(properties, "change", "total", parse("{\"selection\": \"extend\"}"));
        f.apply(drop(f.quantity));
        call(items, "paste", "7");
        assertEquals("paste price total [[7, 7]] by [[null, null]]", lastOf(f.edits));
        call(properties, "change", "price", parse("{\"selection\": \"keep\"}"));
        call(items, "paste", "1\t2");
        assertEquals("paste price total [[1, 2]] by [[null, null]]", lastOf(f.edits));

        GFormChanges restoreQuantity = new GFormChanges(); put(restoreQuantity, f.quantity, f.one, 1); put(restoreQuantity, f.quantity, f.two, 2);
        f.apply(restoreQuantity);
        call(properties, "change", "quantity");
        call(properties, "change", "price", parse("{\"selection\": \"keep\"}"));
        f.apply(drop(f.quantity));
        call(items, "paste", "9");
        assertEquals("paste price [[9]] by [[null]]", lastOf(f.edits));

        f.apply(drop(f.price, total[0]));
        call(items, "selectAll");
        assertEquals("selectAll rows 1+ 2+", lastOf(f.edits));
    }
    // a plain list property that has never been delivered stays out of the grid's columns: it cannot be made current
    // and selectAll leaves it out
    public void testAnUndeliveredPlainColumnIsExcludedFromSelection() {
        GPropertyDraw[] extra = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            extra[0] = fixture.property(73, "extra", fixture.group, true, fixture.a);
            extra[0].hasSelectProperty = true;
        });
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        int edits = f.edits.size();
        assertRefusal("controller.items.properties.change(): 'extra' is no column of 'items' to make current",
                refusedWith(properties, "change", "extra"));
        assertEquals(edits, f.edits.size());

        call(items, "selectAll");
        assertTrue(lastOf(f.edits).startsWith("selectAll"));
        assertFalse(lastOf(f.edits).contains("extra"));
        f.projection.flush();
        assertEquals("false false", columnOf(f.node(), "extra"));
        assertEquals("false true, false true", columns(f.node()));
    }
    // GridTablePart updates the grid's selection before notifying its filter input and orders editor, so both
    // already see the moved current column rather than falling back to the first column
    public void testGridTablePartUpdatesSelectionBeforeNotifyingFilterAndOrders() {
        GPropertyDraw[] total = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> total[0] = fixture.property(73, "total", fixture.group, true, fixture.a));
        GFormChanges shown = new GFormChanges(); put(shown, total[0], f.one, 100); put(shown, total[0], f.two, 200);
        f.apply(shown);
        GGridController grid = f.controllers.gridRows.get(f.group);
        GPropertyDraw[] seenByFilter = new GPropertyDraw[1], seenByOrders = new GPropertyDraw[1];
        int[] selectedAtFilter = new int[1], selectedAtOrders = new int[1];
        grid.bindFilter(new PanelDouble() {
            @Override public void update() {
                super.update();
                seenByFilter[0] = grid.getSelectedFilterProperty();
                selectedAtFilter[0] = grid.getSelectionController().getSelectedColumn();
            }
        });
        grid.bindOrders(new GTableController.OrdersEditor() {
            @Override public void updateOrders() {
                seenByOrders[0] = grid.getSelectedFilterProperty();
                selectedAtOrders[0] = grid.getSelectionController().getSelectedColumn();
            }
            @Override public void setVisible(boolean visible) { }
            @Override public void destroy() { }
        });

        call(field(field(f.sa.controller, "items"), "properties"), "change", "total");
        f.apply(drop(total[0]));
        assertSame(f.quantity, seenByFilter[0]);
        assertSame(f.quantity, seenByOrders[0]);
        assertEquals(1, selectedAtFilter[0]);
        assertEquals(1, selectedAtOrders[0]);
    }
    // ... an action drawn in its rows is a column of it, as in the platform's grid: it can be the current column - the
    // keyboard of the view reaches a button in a row - and a range of columns holds it, but the clipboard takes none of
    // it, an action having no value
    public void testAnActionIsAGridsColumn() {
        GPropertyDraw[] approve = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            approve[0] = fixture.property(73, "approve", fixture.group, true, fixture.a);
            approve[0].valueType = GActionType.instance;
        });
        GFormChanges delivered = new GFormChanges();
        put(delivered, approve[0], f.one, true); put(delivered, approve[0], f.two, true);
        f.apply(delivered);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        assertSame(f.requestPromise, call(properties, "change", "approve"));
        assertEquals("column approve", lastOf(f.edits));
        f.projection.flush();
        assertEquals("true true", columnOf(f.node(), "approve")); // a range starting from there, as of any column
        call(properties, "change", "price");
        call(properties, "change", "approve", parse("{\"selection\": \"extend\"}"));
        f.projection.flush();
        assertEquals("false true, false true", columns(f.node()));
        assertEquals("true true", columnOf(f.node(), "approve"));
        call(items, "copy");
        assertEquals("copy '10\t1'", lastOf(f.edits));
        call(items, "paste", "7");
        assertEquals("paste price quantity [[7, 7]] by [[null, null]]", lastOf(f.edits)); // a value fills the range's properties
        call(items, "paste", "7\t8");
        assertEquals("paste [[7, 8]] by [[]]", lastOf(f.edits)); // a table goes from the current column, an action: nowhere
        call(properties, "change", "approve"); // a range of the action alone
        call(items, "paste", "7");
        assertEquals("paste [[]] by [[]]", lastOf(f.edits)); // nothing to fill
    }
    // ... and its entry says it is an action, as a panel action's does and the column of one the platform draws,
    // hidden or shown: a view draws a button for it - its type and its cells' values say nothing of it, nor does a
    // cell -, never for a property
    public void testAnActionsEntrySaysItIsOne() {
        GPropertyDraw[] actions = new GPropertyDraw[3];
        Fixture f = new Fixture(fixture -> {
            (actions[0] = fixture.property(73, "approve", fixture.group, true, fixture.a)).valueType = GActionType.instance;
            (actions[1] = fixture.property(74, "go", fixture.group, false, fixture.b)).valueType = GActionType.instance;
            GPropertyDraw placed = actions[2] = fixture.property(75, "mark", fixture.group, true, fixture.a);
            placed.platformDrawn = true;
            placed.valueType = GActionType.instance;
        });
        GPropertyDraw approve = actions[0], go = actions[1], mark = actions[2];
        f.projection.flush();
        assertActions(f);
        GFormChanges shown = new GFormChanges();
        put(shown, approve, f.one, true); put(shown, approve, f.two, true);
        put(shown, mark, f.one, true); put(shown, mark, f.two, true);
        put(shown, go, GGroupObjectValue.EMPTY, true);
        f.apply(shown);
        assertFalse(own(field(f.node(), "approve"), "hidden"));
        assertFalse(own(field(field(f.snapshots[1], "items"), "go"), "hidden"));
        assertActions(f);
        assertFalse(own(field(f.row("1"), "approve"), "action"));
        // ... and it has no value, so nothing says the kind of one: the server sends one for a shown action, which the
        // platform's button never reads
        assertFalse(own(field(f.row("1"), "approve"), "value"));
        assertFalse(own(field(field(f.snapshots[1], "items"), "go"), "value"));
    }
    private static void assertActions(Fixture f) {
        JavaScriptObject panels = field(f.snapshots[1], "items");
        assertTrue(booleanField(field(f.node(), "approve"), "action", true));
        assertTrue(booleanField(field(panels, "go"), "action", true));
        assertTrue(booleanField(field(f.node(), "mark"), "action", true));
        assertFalse(own(field(f.node(), "price"), "action"));
        assertFalse(own(field(panels, "panel"), "action"));
        for (JavaScriptObject action : new JavaScriptObject[] {field(f.node(), "approve"), field(panels, "go"), field(f.node(), "mark")})
            assertFalse(own(action, "type"));
    }

    // which entry of its group an entry is (G7): a column of the group's rows - one React draws, one the platform draws
    // in them -, or one of the group's own, drawn once - a panel property React draws, one the platform draws and React
    // places -, a property of the empty group too; a tree's column as a grid's
    public void testAnEntrySaysWhichOfItsGroupsEntriesItIs() {
        GPropertyDraw[] placed = new GPropertyDraw[2];
        Fixture f = new Fixture(fixture -> {
            placed[0] = fixture.platformPanel(46, "go", fixture.group, fixture.c);
            GPropertyDraw mark = placed[1] = fixture.property(47, "mark", fixture.group, true, fixture.a);
            mark.platformDrawn = true;
        });
        f.projection.flush();
        assertEquals("column", text(field(f.node(), "price"), "kind"));
        assertEquals("column", text(field(f.node(), "mark"), "kind"));
        assertEquals("panel", text(field(field(f.snapshots[1], "items"), "panel"), "kind"));
        assertEquals("panel", text(f.sc.entryOf(f.snapshots[2], placed[0]), "kind"));
        assertEquals("panel", text(field(f.data(), "single"), "kind"));
        TreeFixture tree = new TreeFixture(fixture -> fixture.column(63, "price", fixture.item));
        tree.apply(tree.page());
        assertEquals("column", text(field(field(tree.data, "item"), "price"), "kind"));
    }

    // a column the platform draws says what the property is - a view sorts and filters it -, not what a change of it
    // does, nor whether it asks first: no call reaches it, the platform's cell changes it and asks
    public void testAPlatformDrawnColumnSaysNothingOfItsChange() {
        GPropertyDraw[] placed = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            GPropertyDraw mark = placed[0] = fixture.property(47, "mark", fixture.group, true, fixture.a);
            mark.platformDrawn = true;
            for (GPropertyDraw property : Arrays.asList(mark, fixture.quantity)) {
                property.hasChangeAction = true;
                property.askConfirm = true;
                property.askConfirmMessage = "Sure?";
                property.notNull = true;
            }
        });
        f.projection.flush();
        JavaScriptObject quantity = field(f.node(), "quantity"), mark = field(f.node(), "mark");
        assertTrue(own(quantity, "change"));
        assertEquals("Sure?", text(quantity, "askConfirm"));
        assertFalse(own(mark, "change"));
        assertFalse(own(mark, "askConfirm"));
        assertTrue(flag(mark, "notNull")); // what the property is, its header's mark
        assertTrue(own(mark, "type"));
    }

    // a property whose value the platform shows as echo symbols (echoSymbols, a password) says so where the view shows
    // the value - not of a column the platform draws, whose cells hide it themselves -, and its change takes a value
    // with no list, as the platform's editor of it takes none: its member looks no value up, in no mode
    public void testAPropertyShownAsEchoSymbolsSaysItAndLooksNothingUp() {
        Fixture f = new Fixture(r -> {
            GStringType string = new GStringType(GExtInt.UNLIMITED, false, false);
            GPropertyDraw mark = r.property(47, "mark", r.group, true, r.a);
            mark.platformDrawn = true;
            for (GPropertyDraw property : Arrays.asList(mark, r.quantity)) {
                property.echoSymbols = true;
                property.hasChangeAction = true;
                property.cellType = property.externalChangeType = string;
                property.asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncInput(string, false,
                        new GInputList(GCompletionType.NON_STRICT, GCompare.CONTAINS), null, null)); // the values it has, as the server suggests a string's
            }
        });
        f.projection.flush();
        JavaScriptObject quantity = field(f.node(), "quantity");
        assertTrue(flag(quantity, "echoSymbols"));
        assertEquals("input", text(quantity, "change"));
        assertEquals("undefined", typeOf(field(f.node(), "price"), "echoSymbols"));
        assertFalse(own(field(f.node(), "mark"), "echoSymbols"));
        JavaScriptObject member = member(f.sa, "items", "quantity");
        for (String options : Arrays.asList(null, "{\"mode\":\"values\"}", "{\"mode\":\"change\"}"))
            assertRefusal("'quantity' shows its value as echo symbols: no values are looked up for it",
                    refusedWith(member, "getValues", "ab", options != null ? parse(options) : null));
        assertTrue(f.lookups.isEmpty());
    }
    // ... and so do what a condition can be on and a property's FILTER, whose value a condition's is: the platform's
    // editor of a condition hides it as its cell does
    public void testAConditionOnAPropertyShownAsEchoSymbolsSaysIt() {
        Fixture filters = new Fixture(r -> { r.filtersApart(); r.price.echoSymbols = true; });
        JavaScriptObject properties = field(field(filters.snapshots[2], "items"), "filterProperties");
        assertEquals("price", text(at(properties, 0), "property"));
        assertTrue(flag(at(properties, 0), "echoSymbols"));
        assertFalse(own(at(properties, 1), "echoSymbols"));
        Fixture filter = new Fixture(r -> { r.filterIn(r.c, r.price); r.price.echoSymbols = true; });
        assertTrue(flag(field(field(field(filter.snapshots[2], "items"), "filter"), "price"), "echoSymbols"));
    }

    // what typing on a column filters by where it is not the column itself (QUICKFILTER: the platform's grid starts its
    // condition on it): the property as the table's `filters` names it - a grid's by its name, a tree's by its group's
    // and its own -; none where none is set, nor where `filters` cannot name it: a property of a group of no table of
    // the column's
    public void testAColumnSaysWhatTypingOnItFiltersBy() {
        Fixture f = new Fixture(r -> {
            r.addOuter();
            r.price.quickFilterProperty = r.quantity;
            r.quantity.quickFilterProperty = r.outerName;
        });
        f.projection.flush();
        assertEquals("quantity", text(field(f.node(), "price"), "quickFilter"));
        assertFalse(own(field(f.node(), "quantity"), "quickFilter"));
        GPropertyDraw[] columns = new GPropertyDraw[2];
        TreeFixture tree = new TreeFixture(fixture -> {
            columns[0] = fixture.column(63, "price", fixture.item);
            columns[1] = fixture.column(64, "rank", fixture.cat);
            columns[0].quickFilterProperty = columns[1];
            columns[1].quickFilterProperty = columns[1]; // the column itself: typing filters by it anyway
        });
        tree.apply(tree.page());
        assertEquals("cat.rank", text(field(field(tree.data, "item"), "price"), "quickFilter"));
        assertFalse(own(field(field(tree.data, "cat"), "rank"), "quickFilter"));
    }

    // whether a cell of a grid's column is shown apart where its value is the row above's, as the platform's grid shows
    // it (the property's design, else the user's setting, as the server resolves it): the column says it, one that is
    // not says nothing; a tree's column never, as the platform's tree shows none
    public void testAGridsColumnSaysWhetherItShowsTheRowAbovesValueApart() {
        Fixture f = new Fixture(r -> r.quantity.highlightDuplicateValue = true);
        f.projection.flush();
        assertTrue(flag(field(f.node(), "quantity"), "highlightDuplicate"));
        assertFalse(own(field(f.node(), "price"), "highlightDuplicate"));
        TreeFixture tree = new TreeFixture(fixture -> fixture.column(63, "price", fixture.item).highlightDuplicateValue = true);
        tree.apply(tree.page());
        assertFalse(own(field(field(tree.data, "item"), "price"), "highlightDuplicate"));
    }
    // ... and ACTIVATE PROPERTY of one of its columns: the current column, as the platform's grid makes it - its entry
    // says it, the form is told the active property, the range of columns stays; a column the form does not show now
    // is not made current, as the platform's grid has no column of it, nor one the grid's keys skip (focusable = FALSE)
    public void testActivatePropertyOfAGridsColumn() {
        Fixture f = new Fixture(fixture -> fixture.price.hasSelectProperty = true);
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "change", "quantity", parse("{\"selection\": \"start\"}"));
        f.projection.flush();
        assertEquals("false false, true true", columns(f.node()));
        f.controller(f.price).focusProperty(f.price);
        assertEquals("column price", lastOf(f.edits));
        f.projection.flush();
        assertEquals("true false, false true", columns(f.node()));
        int edits = f.edits.size();
        f.apply(drop(f.quantity));
        f.controller(f.quantity).focusProperty(f.quantity);
        f.projection.flush();
        assertEquals(edits, f.edits.size());
        assertEquals("true false", columnOf(f.node(), "price"));

        Fixture skipped = new Fixture(fixture -> fixture.price.focusable = false);
        int skippedEdits = skipped.edits.size();
        skipped.controller(skipped.price).focusProperty(skipped.price);
        skipped.projection.flush();
        assertEquals(skippedEdits, skipped.edits.size());
        assertEquals("false false", columnOf(skipped.node(), "price"));

        GPropertyDraw[] approve = new GPropertyDraw[1]; // an action's column too (testAnActionIsAGridsColumn)
        Fixture actions = new Fixture(fixture -> {
            approve[0] = fixture.property(73, "approve", fixture.group, true, fixture.a);
            approve[0].valueType = GActionType.instance;
        });
        GFormChanges delivered = new GFormChanges();
        put(delivered, approve[0], actions.one, true); put(delivered, approve[0], actions.two, true);
        actions.apply(delivered);
        actions.controller(approve[0]).focusProperty(approve[0]);
        assertEquals("column approve", lastOf(actions.edits));
        actions.projection.flush();
        assertEquals("true false", columnOf(actions.node(), "approve"));
    }
    // ... and the view's handler of it (properties.onActivate), told the column's name first - before the form is told
    // the active property, as the platform's grid moves its focus before it changes the column -, each time, of the
    // column that is current already too; another handler given replaces it, and what a call returns takes back what
    // that call gave alone - the same function given again included; one that throws leaves the column made current all
    // the same; no handler is told of a column not made current, and what is no function is refused
    public void testActivatePropertyTellsTheViewsHandler() {
        Fixture f = new Fixture();
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        JavaScriptObject first = (JavaScriptObject) call(properties, "onActivate", recorder(f.edits, "first"));
        f.controller(f.price).focusProperty(f.price);
        assertEquals(Arrays.asList("first price", "column price"), last(f.edits, 2));
        int told = f.edits.size();
        f.controller(f.price).focusProperty(f.price);
        assertEquals(Arrays.asList("first price", "column price"), new ArrayList<>(f.edits.subList(told, f.edits.size())));

        JavaScriptObject second = (JavaScriptObject) call(properties, "onActivate", recorder(f.edits, "second"));
        invoke(first);
        JavaScriptObject again = recorder(f.edits, "again"), once = (JavaScriptObject) call(properties, "onActivate", again);
        JavaScriptObject twice = (JavaScriptObject) call(properties, "onActivate", again);
        invoke(once);
        f.controller(f.price).focusProperty(f.price);
        assertEquals(Arrays.asList("again price", "column price"), last(f.edits, 2));
        invoke(twice);
        second = (JavaScriptObject) call(properties, "onActivate", recorder(f.edits, "second"));
        f.controller(f.quantity).focusProperty(f.quantity);
        assertEquals(Arrays.asList("second quantity", "column quantity"), last(f.edits, 2));
        invoke(second);
        f.controller(f.price).focusProperty(f.price);
        assertEquals("column price", lastOf(f.edits));
        assertFalse(f.edits.contains("second price"));

        call(properties, "onActivate", thrower());
        f.controller(f.quantity).focusProperty(f.quantity);
        assertEquals("column quantity", lastOf(f.edits));
        f.projection.flush();
        assertEquals("false false, true false", columns(f.node()));

        call(properties, "onActivate", recorder(f.edits, "third"));
        int edits = f.edits.size();
        f.apply(drop(f.price));
        f.controller(f.price).focusProperty(f.price);
        assertEquals(edits, f.edits.size());
        try {
            call(properties, "onActivate", "price");
            fail();
        } catch (RuntimeException e) {
            assertTrue(e.getMessage().contains("controller.items.properties.onActivate(): takes a function"));
        }
    }
    // ... and of a property grouped in COLUMNS, the column it makes current told too, as the second argument - its
    // first shown one, named as a sorting's `column` names one -, while a plain property's handler is told its name alone
    public void testActivatePropertyTellsTheViewsHandlerTheColumnOfAPropertyInColumns() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "onActivate", argumentsRecorder(f.edits));
        int told = f.edits.size();
        f.controller(f.perKind).focusProperty(f.perKind);
        assertEquals("told perKind 7", f.edits.get(told));
        assertTrue(f.edits.subList(told, f.edits.size()).contains("column perKind"));
        f.apply(showIfs(f, null, null, true));
        told = f.edits.size();
        f.controller(f.perKind).focusProperty(f.perKind);
        assertEquals("told perKind 8", f.edits.get(told));
        f.projection.flush();
        assertTrue(flag(at(field(field(f.node(), "perKind"), "columns"), 0), "current")); // the column of 8, the first shown
        f.controller(f.price).focusProperty(f.price);
        assertEquals(Arrays.asList("told price", "column price"), last(f.edits, 2));
    }
    // a handler of ACTIVATE PROPERTY that writes every argument it is called with into the edits
    private static native JavaScriptObject argumentsRecorder(ArrayList<String> edits) /*-{
        return function () {
            edits.@java.util.ArrayList::add(Ljava/lang/Object;)('told ' + Array.prototype.join.call(arguments, ' '));
        };
    }-*/;
    // a handler of ACTIVATE PROPERTY that writes the column it is told of into the edits, where the verbs write theirs
    private static native JavaScriptObject recorder(ArrayList<String> edits, String who) /*-{
        return function (column) {
            edits.@java.util.ArrayList::add(Ljava/lang/Object;)(who + ' ' + column);
        };
    }-*/;
    private static native JavaScriptObject thrower() /*-{
        return function () { throw new Error('the view failed'); };
    }-*/;
    private static native void invoke(JavaScriptObject fn) /*-{
        fn();
    }-*/;
    private static List<String> last(List<String> list, int count) {
        return new ArrayList<>(list.subList(list.size() - count, list.size()));
    }
    private static native String columnOf(JavaScriptObject node, String name) /*-{
        return node[name].current + ' ' + node[name].selected;
    }-*/;
    private static native boolean frozenEdges(JavaScriptObject form) /*-{
        return form.HOME.to === 'home' && form.END.to === 'end' && Object.isFrozen(form.HOME) && Object.isFrozen(form.END);
    }-*/;
    // whether each of the fixture's columns is current and is selected, as its entry says it
    private static native String columns(JavaScriptObject node) /*-{
        return ['price', 'quantity'].map(function (name) { return node[name].current + ' ' + node[name].selected; }).join(', ');
    }-*/;

    // ... and its CLIPBOARD. The cells are rows in columns, each side its own: the rows selected, the server's, while
    // the view shows one as selected, else the current row; the columns of the range that the form shows, else the
    // current column. Of the current row copy is the text the view has, a line of its cells, and one value goes into
    // those cells; of the rows selected copy and paste hand the form the columns, and one value goes into every one of
    // the rows. A table goes into the columns from the current one on, as many as it is wide, as the text states it -
    // each value read by the pattern of its cell, the cell's own in a row the view has (quantity in the first), else
    // the property's. Nothing is pasted from an empty text, and what is no text is refused
    public void testAGridsClipboard() {
        Fixture f = new Fixture(fixture -> {
            fixture.quantity.patternReader = new GExtraPropReader(21, 10, GFormChanges.GPropertyReadType.PATTERN);
            fixture.quantity.pattern = "0";
        });
        GFormChanges patterns = new GFormChanges();
        put(patterns, f.quantity.patternReader, f.one, "0.0");
        f.apply(patterns);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties"), form = field(f.sb.controller, "form");
        assertSame(f.requestPromise, call(items, "copy"));
        assertEquals("copy ''", lastOf(f.edits)); // no column yet
        call(items, "paste", "7");
        assertEquals("paste [[]] by [[]]", lastOf(f.edits)); // ... so nothing to paste into
        call(properties, "change", "quantity", parse("{\"selection\": \"keep\"}")); // a current column, no range of them
        call(form, "copy", "items");
        assertEquals("copy '1.0'", lastOf(f.edits)); // the current row in it, as the form formats it - by the cell's own pattern
        call(form, "paste", "items", "7");
        assertEquals("paste quantity [[7]] by [[0.0]]", lastOf(f.edits)); // ... and into that cell
        call(properties, "change", "price");
        call(properties, "change", "quantity", parse("{\"selection\": \"extend\"}")); // a range of columns: the current row in them
        call(items, "copy");
        assertEquals("copy '10\t1.0'", lastOf(f.edits));
        call(items, "paste", "7");
        assertEquals("paste price quantity [[7, 7]] by [[null, 0.0]]", lastOf(f.edits));
        GFormChanges selected = new GFormChanges();
        put(selected, f.group.rowSelectReader, f.one, true);
        f.apply(selected); // a row shown as selected: the rows selected in them, the server's
        call(items, "copy");
        assertEquals("copy price quantity", lastOf(f.edits));
        assertSame(f.requestPromise, call(items, "paste", "7"));
        assertEquals("paste price quantity [[7, 7]] by [[null, 0.0]] into every cell", lastOf(f.edits));
        call(items, "paste", "1\t2\n3");
        assertEquals("paste quantity [[1, 2], [3]] by [[0.0], [0]]", lastOf(f.edits)); // from the current column on
        call(properties, "change", "price");
        call(items, "paste", "1\t2\t3\n4\n5");
        assertEquals("paste price quantity [[1, 2, 3], [4], [5]] by [[null, 0.0], [null, 0], [null, 0]]", lastOf(f.edits));
        f.apply(drop(f.quantity)); // the form shows it no longer
        call(items, "copy");
        assertEquals("copy price", lastOf(f.edits));
        call(items, "paste", "");
        assertEquals("paste [[]] by [[]] into every cell", lastOf(f.edits)); // nothing
        assertEquals("controller.items.paste(): takes the text to paste, as a string", refusedWith(items, "paste", parse("7")));
        assertEquals("controller.form.paste('items'): takes the text to paste, as a string", refusedWith(form, "paste", "items"));
    }

    // ... and what it does not take is refused, saying why, with nothing handed to the form: a column that is none of
    // the grid's - a panel property, an action, an unknown name, no name -, one the form does not show now, one the
    // grid's keys skip, a selection
    // or an edge that is none; and an edge or a selection asked of a group that is no grid a view draws - a tree's
    // group, by its member and by the form's controller, the platform's rows by the form's controller
    public void testAGridsSelectionRefusesWhatItDoesNotTake() {
        GPropertyDraw[] approve = new GPropertyDraw[1];
        Fixture f = new Fixture(fixture -> {
            approve[0] = fixture.property(73, "approve", fixture.group, true, fixture.a);
            approve[0].valueType = GActionType.instance;
        });
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        int edits = f.edits.size();
        for (String name : Arrays.asList("panel", "missing"))
            assertEquals("controller.items.properties.change(): '" + name + "' is no column of 'items' to make current: a property or action drawn in"
                    + " its rows now that the user can move to - one grouped in columns named by {property, column}, with a column drawn now", refusedWith(properties, "change", name));
        assertEquals("controller.items.properties.change(): takes the name of a column, as a string, or {property, column}", refusedWith(properties, "change", parse("5")));
        f.apply(drop(f.price));
        assertRefusal("controller.items.properties.change(): 'price' is no column of 'items' to make current", refusedWith(properties, "change", "price"));
        // a column the grid's keys skip, which the platform's grid does not make current either (DataGrid.isFocusable)
        Fixture skipped = new Fixture(fixture -> fixture.quantity.focusable = false);
        int skippedEdits = skipped.edits.size();
        assertRefusal("controller.items.properties.change(): 'quantity' is no column of 'items' to make current",
                refusedWith(field(field(skipped.sa.controller, "items"), "properties"), "change", "quantity"));
        assertEquals(skippedEdits, skipped.edits.size());
        assertEquals("controller.items.properties.change(): 'selection' must be 'start', 'extend' or 'keep'",
                refusedWith(properties, "change", "quantity", parse("{\"selection\": \"all\"}")));
        assertRefusal("controller.items.change(): unknown field 'column'", refusedWith(items, "change", f.row("1"), parse("{\"column\": \"price\"}")));
        assertEquals("controller.items.change(): 'to' must be 'home' or 'end'", refusedWith(items, "change", parse("{\"to\": \"last\"}")));
        // ... options that are no object, the falsy ones too
        assertEquals("controller.items.change(): the options argument must be an object {selection}", refusedWith(items, "change", f.row("1"), parse("false")));
        assertEquals("controller.items.properties.change(): the options argument must be an object {selection}", refusedWith(properties, "change", "quantity", parse("0")));
        assertEquals("controller.form.changeObject('items'): the options argument must be an object {selection}",
                refusedWith(field(f.sa.controller, "form"), "changeObject", "items", f.row("1"), parse("false")));
        assertEquals(edits, f.edits.size());
        assertEquals("false false, false false", columns(f.node()));

        TreeFixture tree = new TreeFixture();
        tree.apply(closedPage(tree));
        JavaScriptObject cat = field(tree.sa.controller, "cat");
        for (JavaScriptObject[] arguments : new JavaScriptObject[][] {{tree.row(tree.cat, tree.c2), parse("{\"selection\": \"start\"}")}, {parse("{\"to\": \"end\"}"), null}})
            assertEquals("controller.cat.change(): takes a row of 'cat': the first and the last row and a selection are a grid's",
                    refusedWith(cat, "change", arguments[0], arguments[1]));
        assertEquals("controller.form.selectAll('cat'): 'cat' has no selection: a selection is of the rows of a list group not in a tree,"
                + " where a view draws them or the platform's table shows them as a grid", refusedWith(field(tree.sa.controller, "form"), "selectAll", "cat"));
        assertTrue(tree.verbs.asked.isEmpty());
        call(cat, "change", tree.row(tree.cat, tree.c2), parse("{\"selection\": \"keep\"}")); // ... what keeps it changes none
        assertEquals(1, tree.verbs.asked.size());

        // ... nor has a table of the platform's that shows its rows as another view than the grid
        Fixture platform = new Fixture(Fixture::rowsByThePlatform);
        JavaScriptObject form = field(platform.sb.controller, "form");
        String refusal = "'items' has no selection: a selection is of the rows of a list group not in a tree, where a view draws them or the"
                + " platform's table shows them as a grid";
        assertEquals("controller.form.changeObject('items'): " + refusal, refusedWith(form, "changeObject", "items", field(form, "END")));
        assertEquals("controller.form.changeObject('items'): " + refusal,
                refusedWith(form, "changeObject", "items", objects(platform.two), parse("{\"selection\": \"start\"}")));
        assertEquals("controller.form.changeColumn('items'): " + refusal, refusedWith(form, "changeColumn", "items", "price"));
        assertEquals("controller.form.selectAll('items'): " + refusal, refusedWith(form, "selectAll", "items"));
        assertEquals("controller.form.copy('items'): " + refusal, refusedWith(form, "copy", "items"));
        assertEquals("controller.form.paste('items'): " + refusal, refusedWith(form, "paste", "items", "7"));
        assertTrue(platform.edits.isEmpty());
        call(form, "changeObject", "items", objects(platform.two)); // ... a row alone it takes, the rows selected staying
        assertEquals("current 2", lastOf(platform.edits));
    }

    // ... and where the platform's table shows the rows as a grid, the selection is the table's own
    // (GGridSelectionController): the calls are the same ones, asking the table what they ask a view's rows - here a
    // table of two rows, the first the current one, which the server has as selected and the table shows none as
    // such, and two columns, both selected. The form's controller reads the call - the row, what becomes of the
    // selection, 'start' when not given, as a view's member reads it -, the table is told what the move changes of
    // its rows, which the form sends with the move, and an edge of the rows is the form's request as it is for a
    // view's
    public void testTheFormsControllerStatesTheSelectionOfThePlatformsTable() {
        Fixture f = new Fixture(Fixture::rowsByThePlatform);
        List<String> asked = new ArrayList<>();
        GPropertyDraw[] columns = {f.price, f.quantity};
        NativeHashMap<GGroupObjectValue, PValue> selected = new NativeHashMap<>();
        selected.put(f.one, PValue.getPValue(true));
        GGridSelectionController table = new GGridSelectionController() {
            public int getRowCount() { return 2; }
            public GGroupObjectValue getRowKey(int row) { return row == 0 ? f.one : f.two; }
            public int getRow(GGroupObjectValue key) { return key.equals(f.one) ? 0 : 1; }
            public int getCurrentRow() { return 0; }
            public boolean hasRowSelection() { return false; }
            public NativeHashMap<GGroupObjectValue, PValue> getRowSelectValues() { return selected; }
            public void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) { asked.add("shown" + describeRows(values, f.form)); }
            public int getColumnCount() { return columns.length; }
            public GPropertyDraw getProperty(int column) { return columns[column]; }
            public GGroupObjectValue getColumnKey(int column) { return GGroupObjectValue.EMPTY; }
            public boolean isFocusable(int column) { return true; }
            public int getSelectedColumn() { return 0; }
            public void updateCurrentColumn(int column) { asked.add("column " + column); }
            public int getStartSelectColumn() { return 0; }
            public int getEndSelectColumn() { return 1; }
            public ArrayList<GGridTable.ColumnSelection> updateColumnSelection(int newStart, int newEnd) { asked.add("columns " + newStart + ".." + newEnd); return new ArrayList<>(); }
            public void setSelection(int current, int start, int end) { }
            public boolean isClipboardColumn(int column) { return true; }
            public PValue getValueAt(int row, int column) { return f.platform.getValueAt(columns[column], getRowKey(row)); }
            public String getPattern(int row, int column) { return column == 0 ? "0.00" : "0"; }
        };
        f.platform.selection = table;
        String anew = describeRows(GGridSelection.getRowChanges(selected, table::getRowKey, 1, 0, GChangeSelection.MOVE), f.form),
                runOn = describeRows(GGridSelection.getRowChanges(selected, table::getRowKey, 1, 0, GChangeSelection.MOVEEND), f.form);
        JavaScriptObject form = field(f.sb.controller, "form");
        assertSame(f.requestPromise, call(form, "changeObject", "items", objects(f.two)));
        assertEquals("current 2" + describe(GChangeSelection.MOVE) + anew, lastOf(f.edits));
        call(form, "changeObject", "items", objects(f.two), parse("{\"selection\": \"extend\"}"));
        assertEquals("current 2" + describe(GChangeSelection.MOVEEND) + runOn, lastOf(f.edits));
        call(form, "changeObject", "items", objects(f.two), parse("{\"selection\": \"keep\"}")); // the table not asked
        assertEquals("current 2", lastOf(f.edits));
        call(form, "changeObject", "items", field(form, "END"), parse("{\"selection\": \"extend\"}"));
        assertEquals("end" + describe(GChangeSelection.MOVEEND), lastOf(f.edits));
        assertSame(f.requestPromise, call(form, "changeColumn", "items", "quantity", parse("{\"selection\": \"extend\"}")));
        assertEquals("column quantity", lastOf(f.edits));
        call(form, "changeColumn", "items", "price", parse("{\"selection\": \"keep\"}"));
        assertSame(f.requestPromise, call(form, "selectAll", "items"));
        assertEquals("selectAll" + describeRows(GGridSelection.getAllRowChanges(selected, table::getRowKey, 2), f.form), lastOf(f.edits));
        assertSame(f.requestPromise, call(form, "copy", "items"));
        assertEquals("copy '10.00\t1'", lastOf(f.edits)); // no row selected: the current row's, each by its pattern
        assertSame(f.requestPromise, call(form, "paste", "items", "7"));
        assertEquals("paste price quantity [[7, 7]] by [[0.00, 0]]", lastOf(f.edits));
        assertEquals(Arrays.asList("shown" + anew, "shown" + runOn, "column 1", "columns 0..1", "column 0", "columns 0..1"), asked);
        assertEquals("controller.form.changeColumn('items'): 'selection' must be 'start', 'extend' or 'keep'",
                refusedWith(form, "changeColumn", "items", "price", parse("{\"selection\": \"all\"}")));
    }

    // ... and a name that names nothing the call reaches is refused, saying why - unknown, of another kind, no string -,
    // as what the member refuses is, quoted as the form's call, and nothing is handed on
    public void testTheFormsControllerRefusesWhatItsNamesDoNotReach() {
        Fixture f = new Fixture();
        JavaScriptObject form = field(f.sb.controller, "form");
        assertRefusal("controller.form.changeOrders('nope'): unknown object group or tree 'nope'", refusedWith(form, "changeOrders", "nope", parse("[]")));
        assertRefusal("controller.form.changeOrders(): takes the name of an object group or of a tree, as a string", refusedWith(form, "changeOrders", 1.0, parse("[]")));
        assertRefusal("controller.form.changeOrders('items'): order 0: unknown property 'nope' of object group 'items'",
                refusedWith(form, "changeOrders", "items", parse("[{\"property\": \"nope\", \"desc\": true}]")));
        assertEquals(0, f.sortedCalls);
        assertRefusal("controller.form.changeObject('items'): '9' is no row the form has of group 'items'",
                refusedWith(form, "changeObject", "items", "9"));
        assertRefusal("controller.form.changeObject('items'): expects a row of 'items', its objects handle, or its key",
                refusedWith(form, "changeObject", "items", true));
        assertRefusal("controller.form.changeFilterGroup('stock'): unknown filter group 'stock'", refusedWith(form, "changeFilterGroup", "stock", 0.0));
        assertRefusal("controller.form.expand('items'): 'items' is not a group of a tree", refusedWith(form, "expand", "items", f.row("1")));
        assertRefusal("controller.form.expandCurrent('items'): unknown tree 'items'", refusedWith(form, "expandCurrent", "items"));
        assertRefusal("controller.form.getStatistics('items'): unknown property 'nope' of object group 'items'", refusedWith(form, "getStatistics", "items", "sum", "nope"));
        assertTrue(f.edits.isEmpty() && f.filtersCalls.isEmpty() && f.toolbarCalls.isEmpty());
    }

    // ... a tree's too, whoever draws it: its nodes opened and closed and a level of them, by its groups' names; its
    // current node with every node under it and the tree from its group down, by the tree's name - and a group of a
    // tree has no sortings of its own: the tree's are named by the tree's name
    public void testTheFormsControllerOpensATreeWhoeverDrawsIt() {
        TreeFixture f = new TreeFixture();
        f.apply(f.page());
        JavaScriptObject form = field(f.sa.controller, "form");
        assertSame(f.verbs.requestPromise, call(form, "expand", "cat", f.row(f.cat, f.c1)));
        assertSame(f.verbs.requestPromise, call(form, "collapse", "cat", field(f.row(f.cat, f.c2), "objects")));
        assertSame(f.verbs.requestPromise, call(form, "expandAll", "item"));
        assertSame(f.verbs.requestPromise, call(form, "collapseAll", "item"));
        assertEquals(Arrays.asList("expand cat 1", "collapse cat 2", "expand all item", "collapse all item"), f.verbs.asked);
        assertRefusal("controller.form.changeOrders('cat'): 'cat' is a group of tree 't', whose sortings, user filters and toolbar are the tree's: name the tree",
                refusedWith(form, "changeOrders", "cat", parse("[]")));
        assertRefusal("controller.form.getStatistics('t'): takes the name of a list group, whose toolbar this is: 't' is a tree", refusedWith(form, "getStatistics", "t", "count"));

        TreeFixture platform = new TreeFixture(TreeFixture::treeByThePlatform);
        JavaScriptObject platformForm = field(platform.sa.controller, "form");
        assertSame(platform.verbs.requestPromise, call(platformForm, "expandCurrent", "t"));
        assertSame(platform.verbs.requestPromise, call(platformForm, "expandTree", "t"));
        assertEquals(Arrays.asList("expand current", "expand tree"), platform.controllers.platformTree);
    }

    // ... and a call of it inside a view's batch goes with the batch, as a member's does
    public void testTheFormsControllersCallsGoWithABatch() {
        Fixture f = new Fixture(fixture -> fixture.filterGroupIn(fixture.c, false));
        JavaScriptObject form = field(f.sb.controller, "form");
        batch(f.sb.controller, () -> assertSame(f.batchPromise, call(form, "changeFilterGroup", "stock", 0.0)));
        assertEquals(Arrays.asList("batch", "regularFilter FILTERGROUP(stock) In stock", "sent"), f.edits);
    }

    // ... and sorts a tree by the tree's name, each property named as the tree's lists name it, '<group>.<property>' -
    // one with a dot in its integration name too, read up to the group's dot
    public void testTheFormsControllerSortsATreeByItsName() {
        TreeFixture f = new TreeFixture(tree -> tree.column(77, "unit.price", tree.item));
        call(field(f.sa.controller, "form"), "changeOrders", "t", parse("{\"property\": \"item.unit.price\", \"desc\": true}"));
        assertEquals("cat item unit.price desc", lastOf(f.verbs.sorted));
    }

    // ... and a tree the platform draws, no view projecting its groups, by the name of a group of several objects with
    // no name of its own, theirs joined with dots; an unknown property of a group is refused as a grid's is, and of two
    // groups whose names start a name - a group named as the first object of the other is - it names the longer one's
    public void testTheFormsControllerSortsATreeByAGroupNamedWithDots() {
        Function<String, TreeFixture> fixture = catName -> new TreeFixture(tree -> {
            tree.treeByThePlatform();
            tree.cat.sID = catName;
            tree.item.sID = "i.u";
            property(tree.form, 77, "unit.price", tree.item, true, tree.form.mainContainer);
        });
        TreeFixture f = fixture.apply("cat");
        JavaScriptObject form = field(f.sa.controller, "form");
        call(form, "changeOrders", "t", parse("{\"property\": \"i.u.unit.price\", \"desc\": true}"));
        assertEquals("cat i.u unit.price desc", lastOf(f.verbs.sorted));
        assertRefusal("controller.form.changeOrders('t'): unknown property 'nope' of object group 'i.u'",
                refusedWith(form, "changeOrders", "t", parse("{\"property\": \"i.u.nope\", \"desc\": true}")));

        TreeFixture longer = fixture.apply("i");
        call(field(longer.sa.controller, "form"), "changeOrders", "t", parse("{\"property\": \"i.u.unit.price\", \"desc\": true}"));
        assertEquals("i i.u unit.price desc", lastOf(longer.verbs.sorted));
    }

    // ... and a table's user filters, whoever draws them, as their members state them: changeFilters by the table's
    // name - an array the list, one condition in the place of the first on its property -, changeFilter by its
    // property's name, its group's and its own, as a <Platform> names it: the FILTER's condition, in its slot, which
    // the view drawing the FILTER shows - each written into the table's model, sent as a member's write is; and the
    // apply and the reset, with no filter input controller here, the model's own: nothing waits, the list emptied
    public void testTheFormsControllerChangesTheUserFilters() {
        Fixture f = new Fixture(fixture -> fixture.filterIn(fixture.c, fixture.price));
        JavaScriptObject form = field(f.sb.controller, "form");
        assertSame(f.requestPromise, call(form, "changeFilters", "items", parse("[{\"property\": \"quantity\", \"compare\": \"=\", \"value\": 2}]")));
        assertEquals("changeFilters items quantity=", lastOf(f.filtersCalls));
        call(form, "changeFilters", "items", parse("{\"property\": \"price\", \"value\": 3}"));
        assertEquals("changeFilters items quantity= price" + f.price.getDefaultCompare(), lastOf(f.filtersCalls));
        assertSame(f.requestPromise, call(form, "changeFilter", "items.price", 4.0, parse("{\"compare\": \">\"}")));
        assertEquals("changeFilters items quantity= price>", lastOf(f.filtersCalls));
        f.projection.flush();
        assertEquals(4.0, number(field(field(field(f.snapshots[2], "items"), "filter"), "price"), "value"), 0);
        call(form, "changeFilter", "items.price", null);
        assertEquals("changeFilters items quantity=", lastOf(f.filtersCalls));
        int calls = f.filtersCalls.size();
        assertSame(f.requestPromise, call(form, "applyFilters", "items"));
        assertEquals(calls, f.filtersCalls.size()); // nothing waits: no request
        assertSame(f.requestPromise, call(form, "resetFilters", "items"));
        assertEquals("changeFilters items", lastOf(f.filtersCalls));
    }

    // ... a tree's by the tree's name, each property named as the tree's lists name it, and a FILTER of a property of a
    // group of a tree by its group's name and its own, the tree's model one for all its groups
    public void testTheFormsControllerFiltersATreeByItsNames() {
        TreeFixture f = new TreeFixture(tree -> tree.filterIn(tree.a, tree.column(63, "price", tree.item)));
        JavaScriptObject form = field(f.sa.controller, "form");
        call(form, "changeFilters", "t", parse("{\"property\": \"item.price\", \"compare\": \">\", \"value\": 9}"));
        assertEquals("cat item price>", lastOf(f.verbs.filtered));
        call(form, "changeFilter", "item.price", 7.0, parse("{\"compare\": \"<\"}"));
        assertEquals("cat item price<", lastOf(f.verbs.filtered));
        assertRefusal("controller.form.changeFilters('item'): 'item' is a group of tree 't'", refusedWith(form, "changeFilters", "item", parse("[]")));
    }

    // ... and names that reach no user filters are refused, saying why, nothing written: a FILTER's property - unknown,
    // with no FILTER the table's user filters keep (the design removes quantity's) -, a table as changeOrders names one;
    // and the add and the controls' showing where the platform makes no filter input controller to give them to
    public void testTheFormsControllerRefusesWhatItsFilterNamesDoNotReach() {
        Fixture f = new Fixture(fixture -> {
            fixture.filterIn(fixture.c, fixture.price);
            GFilter removed = fixture.filterIn(fixture.c, fixture.quantity);
            fixture.c.children.remove(removed); removed.container = null;
        });
        JavaScriptObject form = field(f.sb.controller, "form");
        assertRefusal("controller.form.changeFilter('items.nope'): unknown property 'nope' of object group 'items'", refusedWith(form, "changeFilter", "items.nope", 1.0));
        // ... with the names like it the group draws, as the call names a property: with its group's name
        assertRefusal("controller.form.changeFilter('items.PRICE'): unknown property 'PRICE' of object group 'items'; the group draws 'items.price'",
                refusedWith(form, "changeFilter", "items.PRICE", 1.0));
        assertRefusal("controller.form.changeFilter('items.quantity'): 'items.quantity' has no FILTER: a condition on it is stated as the"
                + " table's, through changeFilters", refusedWith(form, "changeFilter", "items.quantity", 1.0));
        assertRefusal("controller.form.changeFilter(): takes the name of a property", refusedWith(form, "changeFilter", 1.0, 1.0));
        assertRefusal("controller.form.changeFilter('items.price'): unknown field 'nope'", refusedWith(form, "changeFilter", "items.price", 1.0, parse("{\"nope\": 1}")));
        assertRefusal("controller.form.changeFilters('nope'): unknown object group or tree 'nope'", refusedWith(form, "changeFilters", "nope", parse("[]")));
        assertRefusal("controller.form.changeFilters('items'): condition 0: unknown property 'nope' of object group 'items'",
                refusedWith(form, "changeFilters", "items", parse("[{\"property\": \"nope\", \"value\": 1}]")));
        assertRefusal("controller.form.addFilter('items'): has nothing to give its commands to", refusedWith(form, "addFilter", "items"));
        assertRefusal("controller.form.changeFilterControlsVisible('items'): has no filter controls of the platform's to show",
                refusedWith(form, "changeFilterControlsVisible", "items", true));
        assertTrue(f.filtersCalls.isEmpty());
    }

    // a FILTER removed with a container that holds it is no FILTER for changeFilter to write: the form refuses it,
    // sending nothing. Its property still takes a condition through the table's changeFilters
    public void testTheFormsControllerRefusesAFilterInARemovedContainer() {
        GFilter[] filter = new GFilter[1];
        Fixture f = new Fixture(fixture -> {
            GContainer holder = container(6);
            fixture.c.add(holder);
            filter[0] = fixture.filterIn(holder, fixture.price);
            fixture.c.removeFromChildren(holder);
        });
        assertNotNull(filter[0].container);
        assertFalse(filter[0].isInForm());
        JavaScriptObject form = field(f.sb.controller, "form");
        assertRefusal("controller.form.changeFilter('items.price'): 'items.price' has no FILTER: a condition on it is stated as the"
                + " table's, through changeFilters", refusedWith(form, "changeFilter", "items.price", 1.0));
        assertTrue(f.filtersCalls.isEmpty());
        assertTrue(f.userFilters().getConditions().isEmpty());

        call(form, "changeFilters", "items", parse("{\"property\": \"price\", \"compare\": \"=\", \"value\": 2}"));
        assertEquals(Collections.singletonList("changeFilters items price="), f.filtersCalls);
        assertSame(f.price, f.stated.get(0).column.property);
        assertTrue(PValue.getPValue(2).equals(f.stated.get(0).value.value));
    }


    // ===== A PROPERTY GROUPED IN COLUMNS: its entry lists its columns, a row carries a cell per column

    private static native JavaScriptObject cellIn(JavaScriptObject row, String name, Object column) /*-{ return row[name][column]; }-*/;
    private static native String columnKeys(JavaScriptObject entry) /*-{
        return entry.columns.map(function (column) { return column.key; }).join(",");
    }-*/;
    private static native JavaScriptObject boxed(double number) /*-{ return number; }-*/;

    // the entry of a list property grouped in COLUMNS says its columns - one per row of its column group, in their
    // order, each with its key, its handle and what is read by the column, its caption -, and a row carries a cell per
    // column, by the column's key, each what a property's cell is; a property not in columns stays as it is
    public void testAPropertyInColumnsListsItsColumnsAndARowCarriesACellPerColumn() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject entry = field(f.node(), "perKind");
        assertEquals("7,8", columnKeys(entry));
        JavaScriptObject columns = field(entry, "columns");
        assertEquals("Kind 7", text(at(columns, 0), "caption"));
        assertEquals("Kind 8", text(at(columns, 1), "caption"));
        assertEquals(Fixture.kind(8), GGroupObjectValue.resolveObject(at(columns, 1)));
        assertEquals("{\"kind\":8}", GwtClientUtils.jsonStringify(field(at(columns, 1), "objectValues"))); // as a row's
        assertEquals("number", text(entry, "type")); // what the property is, once
        assertFalse(has(entry, "caption"));
        JavaScriptObject cells = field(f.row("1"), "perKind");
        assertTrue(bare(cells));
        assertEquals("7,8", keysOf(cells));
        assertEquals(107.0, number(cellIn(f.row("1"), "perKind", "7"), "value"), 0.0);
        assertEquals(208.0, number(cellIn(f.row("2"), "perKind", "8"), "value"), 0.0);
        assertFalse(has(field(f.node(), "price"), "columns")); // ... and any other as it was
        assertEquals(10.0, value(f.row("1"), "price"), 0.0);
    }

    // a column's key is data, even where it names a cell's field or the prototype setter of an ordinary object
    public void testAColumnKeyCanNameACellFieldOrThePrototype() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.kinds.objects.get(0).type = new GStringType(); });
        GFormChanges delta = new GFormChanges();
        ArrayList<GGroupObjectValue> kinds = new ArrayList<>();
        for (String key : Arrays.asList("value", "loading", "__proto__")) {
            GGroupObjectValue kind = new GGroupObjectValue(f.kinds.ID, key);
            kinds.add(kind);
            put(delta, f.perKind, GGroupObjectValue.getFullKey(f.one, kind), kinds.size());
        }
        delta.gridObjects.put(f.kinds, kinds);
        f.apply(delta);
        assertEquals("value,loading,__proto__", columnKeys(field(f.node(), "perKind")));
        JavaScriptObject cells = field(f.row("1"), "perKind");
        assertTrue(bare(cells));
        assertEquals("__proto__,loading,value", keysOf(cells));
        assertEquals(1.0, value(cells, "value"), 0.0);
        assertEquals(2.0, value(cells, "loading"), 0.0);
        assertEquals(3.0, value(cells, "__proto__"), 0.0);
    }

    // whether the server holds back the values of a property grouped in COLUMNS - sent once under the empty key for all
    // its columns (GPendingReader) - is said by its entry, a list one's and a panel one's, as any property's
    public void testAPropertyInColumnsSaysOnItsEntryThatItsValuesAreHeldBack() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        GFormChanges held = new GFormChanges();
        put(held, f.perKind.pendingReader, GGroupObjectValue.EMPTY, true);
        put(held, f.kindLimit.pendingReader, GGroupObjectValue.EMPTY, true);
        f.apply(held);
        assertTrue(flag(field(f.node(), "perKind"), "pending"));
        assertTrue(flag(field(f.node(), "kindLimit"), "pending"));
        GFormChanges read = new GFormChanges();
        put(read, f.perKind.pendingReader, GGroupObjectValue.EMPTY, null);
        put(read, f.kindLimit.pendingReader, GGroupObjectValue.EMPTY, null);
        f.apply(read);
        assertFalse(flag(field(f.node(), "perKind"), "pending"));
        assertFalse(flag(field(f.node(), "kindLimit"), "pending"));
    }

    // ... and so it is of one whose column groups are all in PANEL, which has one column, of the empty key - the key the
    // server sends it under: said by its entry, and by no column
    public void testAPropertyInColumnsOfAPanelGroupSaysOnItsEntryAloneThatItsValuesAreHeldBack() {
        Fixture f = Fixture.withColumns();
        f.kinds.viewType = GClassViewType.PANEL;
        GFormChanges held = new GFormChanges();
        put(held, f.perKind, f.one, 1);
        put(held, f.kindLimit, GGroupObjectValue.EMPTY, 2);
        put(held, f.perKind.pendingReader, GGroupObjectValue.EMPTY, true);
        put(held, f.kindLimit.pendingReader, GGroupObjectValue.EMPTY, true);
        f.apply(held);
        for (String name : Arrays.asList("perKind", "kindLimit")) {
            JavaScriptObject entry = field(f.node(), name);
            assertTrue(name, flag(entry, "pending"));
            assertEquals(name, 1, length(field(entry, "columns")));
            assertFalse(name, has(at(field(entry, "columns"), 0), "pending"));
        }
    }

    // a cell's value and what it is drawn with change that cell alone, in its row; what is read by the column, the
    // column's entry, no row touched
    public void testACellOfAColumnChangesAloneAndAColumnsCaptionTouchesNoRow() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject rowTwo = f.row("2");
        GFormChanges delta = new GFormChanges();
        put(delta, f.perKind, GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), 5);
        delta.updateProperties.add(f.perKind);
        put(delta, f.perKind.backgroundReader, GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), "#ff0000");
        f.apply(delta);
        assertEquals(5.0, number(cellIn(f.row("1"), "perKind", "8"), "value"), 0.0);
        assertEquals("#ff0000", text(cellIn(f.row("1"), "perKind", "8"), "background"));
        assertEquals(107.0, number(cellIn(f.row("1"), "perKind", "7"), "value"), 0.0);
        assertSame(rowTwo, f.row("2"));
        JavaScriptObject list = field(f.node(), "list");
        delta = new GFormChanges();
        put(delta, f.perKind.captionReader, Fixture.kind(7), "Seven"); put(delta, f.perKind.captionReader, Fixture.kind(8), "Kind 8");
        f.apply(delta);
        assertEquals("Seven", text(at(field(field(f.node(), "perKind"), "columns"), 0), "caption"));
        assertSame(list, field(f.node(), "list"));
    }

    // the columns follow the rows of the column group as the property's values come with them: another order with the
    // same values, a column gone, one more - the rows the view has rebuilt with them
    public void testTheColumnsFollowTheRowsOfTheColumnGroup() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        f.apply(f.kindsDelta(8, 7));
        assertEquals("8,7", columnKeys(field(f.node(), "perKind")));
        assertEquals("7,8", keysOf(field(f.row("1"), "perKind")));
        f.apply(f.kindsDelta(8, 9));
        assertEquals("8,9", columnKeys(field(f.node(), "perKind")));
        assertEquals("8,9", keysOf(field(f.row("2"), "perKind")));
        assertEquals(209.0, number(cellIn(f.row("2"), "perKind", "9"), "value"), 0.0);
        assertEquals("8,9", columnKeys(field(f.node(), "kindLimit")));
    }

    // a column its SHOWIF hides is no column: not in the entry's list, no cell of it in a row - with no value sent
    // again -, and back once the SHOWIF shows it
    public void testAColumnItsShowIfHidesIsNoColumn() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        GFormChanges delta = new GFormChanges();
        put(delta, f.perKind.showIfReader, Fixture.kind(7), null); put(delta, f.perKind.showIfReader, Fixture.kind(8), true);
        f.apply(delta);
        assertEquals("8", columnKeys(field(f.node(), "perKind")));
        assertEquals("8", keysOf(field(f.row("1"), "perKind")));
        assertRefusal("that is no column the form shows of it now", refusedWith(member(f.sa, "items", "perKind"), "change", boxed(1), f.row("1"), boxed(7)));
        delta = new GFormChanges();
        put(delta, f.perKind.showIfReader, Fixture.kind(7), true); put(delta, f.perKind.showIfReader, Fixture.kind(8), true);
        f.apply(delta);
        assertEquals("7,8", columnKeys(field(f.node(), "perKind")));
        assertEquals(107.0, number(cellIn(f.row("1"), "perKind", "7"), "value"), 0.0);
        // ... and a property the form shows no column of is dropped, with no word of its columns: it has none
        f.apply(drop(f.perKind));
        assertTrue(flag(field(f.node(), "perKind"), "hidden"));
        assertEquals("", columnKeys(field(f.node(), "perKind")));
        assertEquals("", keysOf(field(f.row("1"), "perKind")));
    }

    // a panel property grouped in COLUMNS: each column of its entry is what the entry of a property not in columns is
    // - its value, its caption -, with the column's key and handle
    public void testAPanelPropertyInColumnsHasItsValuePerColumn() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject entry = field(f.node(), "kindLimit");
        assertEquals("7,8", columnKeys(entry));
        assertEquals(8.0, number(at(field(entry, "columns"), 1), "value"), 0.0);
        assertEquals("Limit 8", text(at(field(entry, "columns"), 1), "caption"));
        assertFalse(hasValue(entry));
        assertEquals("number", text(entry, "type"));
    }

    // the member names the cell: change(value, row, column), the column named as a row is - the column of the entry,
    // its handle, its key, as a number or a string, its objects' values -, the row left out the current one; the cell shows the value and
    // says it is loading, alone. A panel one's names no row, change(value, null, column). exec names it the same way,
    // its options after it; getValues names it in its options, {row, column}
    public void testAMemberOfAPropertyInColumnsNamesTheColumn() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject member = member(f.sa, "items", "perKind");
        JavaScriptObject column = at(field(field(f.node(), "perKind"), "columns"), 1);
        GGroupObjectValue twoEight = GGroupObjectValue.getFullKey(f.two, Fixture.kind(8));
        for (Object named : Arrays.asList(column, field(column, "objects"), boxed(8), "8", parse("{\"kind\": 8}"))) {
            f.changed = null;
            assertSame(f.changePromise, call(member, "change", boxed(5), f.row("2"), named));
            assertEquals(twoEight, f.changed);
        }
        call(member, "change", boxed(6), null, column); // no row: the current one's, which the form adds
        assertEquals(Fixture.kind(8), f.changed);
        call(member, "exec", f.row("2"), column);
        assertEquals(twoEight, f.changed);
        call(member, "getValues", "ab", columnOptions(f.row("2"), column));
        assertEquals("lookup items.perKind.getValues() perKind@" + twoEight.toKeyString(f.form) + " ab objects 0", lastOf(f.lookups));
        // ... the cell the form shows the change in
        f.setValue(f.perKind, twoEight, 5);
        f.projection.flush();
        assertEquals(5.0, number(cellIn(f.row("2"), "perKind", "8"), "value"), 0.0);
        assertTrue(flag(cellIn(f.row("2"), "perKind", "8"), "loading"));
        assertFalse(flag(cellIn(f.row("2"), "perKind", "7"), "loading"));
        assertEquals(207.0, number(cellIn(f.row("2"), "perKind", "7"), "value"), 0.0);
        // ... a panel one's
        JavaScriptObject limit = member(f.sa, "items", "kindLimit");
        call(limit, "change", boxed(3), null, boxed(7));
        assertEquals(Fixture.kind(7), f.changed);
        call(limit, "exec", null, column);
        assertEquals(Fixture.kind(8), f.changed);
        // ... its getValues names no row either: a row named there is refused
        call(limit, "getValues", "ab", columnOptions(null, boxed(7)));
        assertEquals("lookup items.kindLimit.getValues() kindLimit@" + Fixture.kind(7).toKeyString(f.form) + " ab objects 0", lastOf(f.lookups));
        assertRefusal("is a panel property", refusedWith(limit, "getValues", "ab", columnOptions(boxed(7), boxed(7))));
        f.setValue(f.kindLimit, Fixture.kind(7), 3);
        f.projection.flush();
        assertEquals(3.0, number(at(field(field(f.node(), "kindLimit"), "columns"), 0), "value"), 0.0);
        assertTrue(flag(at(field(field(f.node(), "kindLimit"), "columns"), 0), "loading"));
    }
    private static native JavaScriptObject columnOptions(JavaScriptObject row, JavaScriptObject column) /*-{ return {row: row, column: column}; }-*/;
    private static native JavaScriptObject lookupOptions(JavaScriptObject row, JavaScriptObject column, String mode) /*-{ return {row: row, mode: mode, column: column}; }-*/;

    // ... exec's options after the column: exec(row, column, {event}) runs that event in that column's cell - a panel
    // one's exec(null, column, {event}) -, the second argument of such a call being always its column, an object of
    // the options' fields too; a property not in columns takes its options after the row, each argument read in its
    // place - options in the row's place are a row, options naming no event are refused -, three arguments naming a
    // column, which such a property refuses but for none, and no more than the row, the column and the options; a panel
    // one's call naming its column in the row's place is refused, as a row is; a cell component's member, whose cell is
    // its own (ReactCellRenderer), runs exec(null, {event}) of such a property in its cell. format and parse name the cell as change does - its row and its column, a panel one's
    // after a null row -, read by that cell's pattern, and refuse a call that names no column
    public void testAMemberOfAPropertyInColumnsNamesTheColumnBeforeExecsOptionsAndToFormat() {
        Fixture f = new Fixture(fixture -> {
            fixture.addColumns();
            LinkedHashMap<String, String> menu = new LinkedHashMap<>(); // as the server gives a property's
            menu.put(GEditBindingMap.GROUP_CHANGE, "Change for all");
            for (GPropertyDraw property : Arrays.asList(fixture.perKind, fixture.kindLimit, fixture.quantity))
                property.editBindingMap = new GEditBindingMap(new HashMap<>(), menu, null);
            fixture.perKind.externalChangeType = GDoubleType.instance;
            fixture.kindLimit.externalChangeType = GIntegerType.instance;
            fixture.perKind.patternReader = new GExtraPropReader(91, 10, GFormChanges.GPropertyReadType.PATTERN);
            fixture.perKind.pattern = "0";
        });
        GGroupObjectValue twoEight = GGroupObjectValue.getFullKey(f.two, Fixture.kind(8));
        GFormChanges delta = f.kindsDelta(7, 8);
        put(delta, f.perKind.patternReader, twoEight, "0.0 kg");
        f.apply(delta);
        JavaScriptObject member = member(f.sa, "items", "perKind"), limit = member(f.sa, "items", "kindLimit");
        JavaScriptObject column = at(field(field(f.node(), "perKind"), "columns"), 1);
        JavaScriptObject groupChange = parse("{\"event\": \"groupChange\"}");
        call(member, "exec", f.row("2"), column, groupChange);
        assertEquals("cell perKind groupChange@" + twoEight.toKeyString(f.form), lastOf(f.edits));
        call(limit, "exec", null, boxed(7), groupChange);
        assertEquals("cell kindLimit groupChange@" + Fixture.kind(7).toKeyString(f.form), lastOf(f.edits));
        // ... which names no row: a column in the row's place is refused, as a row is
        int edits = f.edits.size();
        assertRefusal("'kindLimit' is a panel property", refusedWith(limit, "change", boxed(3), boxed(7)));
        assertRefusal("'kindLimit' is a panel property", refusedWith(limit, "exec", boxed(7)));
        assertRefusal("'kindLimit' is a panel property", refusedWith(limit, "exec", boxed(7), parse("{\"event\": \"groupChange\"}")));
        assertRefusal("'kindLimit' is a panel property", refusedWith(limit, "format", boxed(7), boxed(7)));
        assertRefusal("'kindLimit' is a panel property", refusedWith(limit, "parse", "7", boxed(7)));
        assertEquals(edits, f.edits.size());
        JavaScriptObject quantity = member(f.sa, "items", "quantity");
        call(quantity, "exec", f.row("2"), groupChange); // not in columns: the options after the row
        assertEquals("cell quantity groupChange@" + f.two.toKeyString(f.form), lastOf(f.edits));
        int sent = f.edits.size();
        call(quantity, "exec", f.row("2"), null, groupChange); // three arguments: the place of a column left empty
        assertEquals(sent + 1, f.edits.size());
        assertEquals("cell quantity groupChange@" + f.two.toKeyString(f.form), lastOf(f.edits));
        int refusedAt = f.edits.size();
        assertRefusal("controller.items.quantity.exec(): 'quantity' is not grouped in columns, so there is no column to name",
                refusedWith(quantity, "exec", f.row("2"), boxed(7), groupChange));
        assertRefusal("controller.items.quantity.exec(): 'quantity' is not grouped in columns, so there is no column to name",
                refusedWith(quantity, "exec", f.row("2"), groupChange, null)); // the options in the column's place
        // ... read in their places, none told by its type: options in the row's place are a row, options naming no event
        // are refused, as before COLUMNS
        assertRefusal("controller.items.quantity.exec(): expects a row of 'items'", refusedWith(quantity, "exec", groupChange));
        assertRefusal("controller.items.quantity.exec(): 'event' must be the name of an event, as a string",
                refusedWith(quantity, "exec", f.row("2"), parse("{}")));
        assertRefusal("controller.items.quantity.exec(): takes no more than the row, the column and the options",
                refusedWith(quantity, "exec", f.row("2"), null, groupChange, groupChange));
        assertEquals(refusedAt, f.edits.size());
        // ... of a property grouped in COLUMNS the argument after the row is always the column, an object of the options'
        // fields too; a lookup names it in its options
        assertRefusal("controller.items.perKind.exec(): 'perKind' is grouped in columns: that is no column the form shows of it now",
                refusedWith(member, "exec", f.row("2"), groupChange));
        call(member, "getValues", "ab", lookupOptions(f.row("2"), column, "values"));
        assertEquals("lookup items.perKind.getValues() perKind@" + twoEight.toKeyString(f.form) + " ab values 0", lastOf(f.lookups));
        JavaScriptObject cell = GReactFormData.makePropertyMember(new GReactFormData.PropertyMember() {
            public GPropertyDraw getProperty() { return f.perKind; }
            public GReactFormData.Verbs getVerbs() { return f.verbs; }
            public boolean isShown() { return true; }
            public boolean namesColumn() { return false; }
            public GGroupObjectValue getMemberKey(String errorPrefix, JavaScriptObject objectOrKey, JavaScriptObject column) {
                if (!GwtClientUtils.isUndefinedOrNull(objectOrKey) || !GwtClientUtils.isUndefinedOrNull(column))
                    throw new IllegalStateException("a cell's member names no row and no column");
                return twoEight;
            }
            public PValue getCellValue(String errorPrefix, GGroupObjectValue key) { return null; }
            public String getCellPattern(GGroupObjectValue key) { return null; }
        }, "");
        call(cell, "exec", null, groupChange);
        assertEquals("cell perKind groupChange@" + twoEight.toKeyString(f.form), lastOf(f.edits));
        // ... the pattern of the cell named: its own in that row and column, else the property's
        assertEquals("5.0 kg", formatAt(member, 5, f.row("2"), column));
        assertEquals("5", formatAt(member, 5, f.row("2"), boxed(7)));
        assertEquals(50.0, parseAt(member, "50 kg", f.row("2"), column), 0.0);
        assertRefusal("controller.items.perKind.parse(): '50 kg' is not a value of 'perKind'",
                refusedWith(member, "parse", "50 kg", f.row("2"), boxed(7)));
        assertEquals("7", formatAt(limit, 7, null, boxed(7)));
        assertRefusal("controller.items.perKind.format(): 'perKind' is grouped in columns: name the column",
                refusedWith(member, "format", boxed(5), f.row("2")));
        assertRefusal("controller.items.perKind.parse(): 'perKind' is grouped in columns: name the column",
                refusedWith(member, "parse", "5", f.row("2")));
    }
    // ... and a column named by its objects' values where its object has an option's name: exec's argument after the
    // row is the column, not the options; a lookup's `column` the column, not its `count`
    public void testAColumnNamedByAnObjectOfAnOptionsNameIsTheColumn() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.kinds.objects.get(0).sID = "count"; });
        f.apply(f.kindsDelta(7, 8));
        GGroupObjectValue twoEight = GGroupObjectValue.getFullKey(f.two, Fixture.kind(8));
        JavaScriptObject member = member(f.sa, "items", "perKind");
        call(member, "getValues", "ab", columnOptions(f.row("2"), parse("{\"count\": 8}")));
        assertEquals("lookup items.perKind.getValues() perKind@" + twoEight.toKeyString(f.form) + " ab objects 0", lastOf(f.lookups));
        call(member, "exec", f.row("2"), parse("{\"count\": 8}"));
        assertEquals(twoEight, f.changed);
    }
    private static native String formatAt(JavaScriptObject member, double value, JavaScriptObject row, JavaScriptObject column) /*-{ return member.format(value, row, column); }-*/;
    private static native double parseAt(JavaScriptObject member, String text, JavaScriptObject row, JavaScriptObject column) /*-{ return member.parse(text, row, column); }-*/;

    // the keys of a property grouped in COLUMNS are pressed in the first column the form shows of it, in the current
    // row, as the platform's grid takes a property's keys on its first column - none while it shows no column
    public void testTheKeysOfAPropertyInColumnsArePressedInItsFirstShownColumn() {
        Fixture f = Fixture.withColumns();
        GPropertyController controller = f.controllers.properties.get(f.perKind);
        assertNull(controller.getBindingWidget(f.perKind)); // not shown yet
        f.apply(f.kindsDelta(7, 8));
        assertSame(f.viewWidget(f.a), controller.getBindingWidget(f.perKind));
        controller.onBinding(f.perKind, null);
        assertEquals("press perKind@7", lastOf(f.edits));
        GFormChanges delta = new GFormChanges();
        put(delta, f.perKind.showIfReader, Fixture.kind(7), null); put(delta, f.perKind.showIfReader, Fixture.kind(8), true);
        f.apply(delta);
        controller.onBinding(f.perKind, null);
        assertEquals("press perKind@8", lastOf(f.edits));
    }

    // wherever a property is named, a property grouped in COLUMNS is named with its column: a sorting and a condition
    // - listed with the column's key, so what a view reads it hands back -, a view filter, a sum
    public void testASortingAConditionAndASumNameTheColumn() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.filtersBesideRows(); fixture.toolbarIn(fixture.a); });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject items = field(f.sa.controller, "items");
        Column eight = new Column(f.perKind, Fixture.kind(8));
        callChange(field(items, "orders"), parse("{\"property\": \"perKind\", \"column\": 8, \"desc\": true}"));
        assertEquals(Collections.singletonList(eight), new ArrayList<>(f.sorted.keySet()));
        f.projection.flush();
        assertEquals(8.0, number(at(field(f.node(), "orders"), 0), "column"), 0.0);
        callChange(field(items, "filters"), parse("{\"property\": \"perKind\", \"column\": \"8\", \"value\": 5}"));
        assertEquals(eight, f.stated.get(0).column);
        f.projection.flush();
        JavaScriptObject listed = at(field(f.node(), "filters"), 0);
        assertEquals("perKind", text(listed, "property"));
        assertEquals(8.0, number(listed, "column"), 0.0);
        callChange(field(items, "filters"), field(f.node(), "filters")); // ... handed back as it is listed
        assertEquals(eight, f.stated.get(0).column);
        assertRefusal("'perKind' is grouped in columns: name the column", refusedChange(field(items, "filters"), parse("{\"property\": \"perKind\", \"value\": 5}")));
        callChange(field(items, "viewFilters"), parse("[{\"property\": \"perKind\", \"column\": 7, \"value\": 1}]"));
        f.projection.flush();
        assertEquals(7.0, number(at(field(f.node(), "viewFilters"), 0), "column"), 0.0);
        assertSame(f.statisticsPromise, call(items, "getStatistics", "sum", "perKind", boxed(8)));
        assertEquals("sum items perKind@8", lastOf(f.toolbarCalls));
        assertRefusal("controller.items.getStatistics(): 'perKind' is grouped in columns: name the column", refusedWith(items, "getStatistics", "sum", "perKind"));
        assertSame(f.statisticsPromise, call(field(f.sb.controller, "form"), "getStatistics", "items", "all", "perKind", boxed(7)));
        assertEquals("all items perKind@7", lastOf(f.toolbarCalls));
    }
    // ... and a sorting or a condition at the current objects of its column groups - the empty key, no column's, where
    // the form's ORDERS sorts by such a property - is listed with that key, '', and handed back as it is
    public void testASortingAtTheCurrentObjectsOfTheColumnGroupsIsHandedBack() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.filtersBesideRows(); });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject items = field(f.sa.controller, "items");
        Column current = new Column(f.perKind, GGroupObjectValue.EMPTY);
        callChange(field(items, "orders"), parse("{\"property\": \"perKind\", \"column\": \"\", \"desc\": true}"));
        assertEquals(Collections.singletonList(current), new ArrayList<>(f.sorted.keySet()));
        f.projection.flush();
        assertEquals("", text(at(field(f.node(), "orders"), 0), "column"));
        callChange(field(items, "orders"), field(f.node(), "orders")); // ... handed back as it is listed
        assertEquals(Collections.singletonList(current), new ArrayList<>(f.sorted.keySet()));
        callChange(field(items, "filters"), parse("{\"property\": \"perKind\", \"column\": \"\", \"value\": 5}"));
        assertEquals(current, f.stated.get(0).column);
        f.projection.flush();
        callChange(field(items, "filters"), field(f.node(), "filters"));
        assertEquals(current, f.stated.get(0).column);
    }

    // ... while a column whose key is that text too - of one string object whose value is empty - is listed by its
    // objects' values, which hand it back
    public void testASortingOfAColumnOfAnEmptyStringIsHandedBackByItsObjectsValues() {
        Fixture f = new Fixture(fixture -> {
            fixture.addColumns();
            fixture.kinds.objects.get(0).type = new GStringType();
        });
        GGroupObjectValue empty = new GGroupObjectValue(90, ""), other = new GGroupObjectValue(90, "x");
        GFormChanges delta = new GFormChanges();
        delta.gridObjects.put(f.kinds, new ArrayList<>(Arrays.asList(empty, other)));
        put(delta, f.perKind, GGroupObjectValue.getFullKey(f.one, empty), 1);
        put(delta, f.perKind, GGroupObjectValue.getFullKey(f.one, other), 2);
        f.apply(delta);
        JavaScriptObject items = field(f.sa.controller, "items");
        Column column = new Column(f.perKind, empty);
        callChange(field(items, "orders"),
                parse("{\"property\": \"perKind\", \"column\": {\"kind\": \"\"}, \"desc\": true}"));
        assertEquals(Collections.singletonList(column), new ArrayList<>(f.sorted.keySet()));
        f.projection.flush();
        assertEquals("", text(field(at(field(f.node(), "orders"), 0), "column"), "kind"));
        callChange(field(items, "orders"), field(f.node(), "orders"));
        assertEquals(Collections.singletonList(column), new ArrayList<>(f.sorted.keySet()));
    }

    // a grid's columns are its properties' columns: each column of a property grouped in COLUMNS is one, in its place
    // among them, and says whether it is the current one and whether the range selected holds it; made current -
    // named by {property, column} -, it makes the object of its column group current too, as the platform's table
    // does. The clipboard is of those columns, and the form is told of those it reads as selected as they come and go
    public void testAGridSelectsTheColumnsOfAPropertyInColumns() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.hasSelectProperty = true; });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        int from = f.edits.size();
        assertSame(f.batchPromise, call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 8}")));
        assertEquals(Arrays.asList("batch", "column perKind perKind@8+", "current 8", "sent"), f.edits.subList(from, f.edits.size()));
        assertEquals(Fixture.kind(8), f.chosen);
        f.projection.flush();
        JavaScriptObject columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(isFalse(at(columns, 0), "current") && isFalse(at(columns, 0), "selected"));
        assertTrue(flag(at(columns, 1), "current") && flag(at(columns, 1), "selected"));
        assertFalse(has(field(f.node(), "perKind"), "current")); // a column's, not the property's
        assertRefusal("controller.items.properties.change(): 'perKind' is no column of 'items'", refusedWith(properties, "change", "perKind"));
        // a range from a column not in columns over them
        call(properties, "change", "quantity");
        assertEquals("column quantity perKind@8-", lastOf(f.edits));
        call(field(f.sb.controller, "form"), "changeColumn", "items", parse("{\"property\": \"perKind\", \"column\": 8}"), parse("{\"selection\": \"extend\"}"));
        f.projection.flush();
        columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(flag(at(columns, 0), "selected") && flag(at(columns, 1), "selected") && isFalse(at(columns, 0), "current"));
        // ... the current row in them, and the rows selected, which the server copies, each column by its key
        call(items, "copy");
        assertEquals("copy '1\t107\t108'", lastOf(f.edits));
        call(items, "paste", "3");
        assertEquals("paste quantity perKind@7 perKind@8 [[3, 3, 3]] by [[null, null, null]]", lastOf(f.edits));
        GFormChanges selected = new GFormChanges();
        put(selected, f.group.rowSelectReader, f.one, true);
        f.apply(selected);
        call(items, "copy");
        assertEquals("copy quantity perKind@7 perKind@8", lastOf(f.edits));
        GFormChanges unselected = new GFormChanges();
        put(unselected, f.group.rowSelectReader, f.one, null);
        f.apply(unselected);
        // a column that comes or goes between the ends is in the range while it is shown - the form told it is
        // selected, and that it is not once it goes
        f.apply(f.kindsDelta(7, 9, 8));
        assertEquals("gone none current perKind@8 perKind@9+", lastOf(f.edits));
        call(items, "copy");
        assertEquals("copy '1\t107\t109\t108'", lastOf(f.edits));
        assertTrue(flag(at(field(field(f.node(), "perKind"), "columns"), 1), "selected"));
        f.apply(f.kindsDelta(7, 8));
        assertEquals("gone none current perKind@8 perKind@9-", lastOf(f.edits));
        call(items, "copy");
        assertEquals("copy '1\t107\t108'", lastOf(f.edits));
        // the end gone leaves the range up to 7, now current too - the form told of 8 alone and of 7's column key.
        // The grid dropped the range and the current column together
        from = f.edits.size();
        f.apply(f.kindsDelta(7));
        assertEquals(Collections.singletonList("gone perKind current perKind@7 perKind@8-"),
                f.edits.subList(from, f.edits.size()));
        assertEquals("7", columnKeys(field(f.node(), "perKind")));
        call(items, "copy");
        assertEquals("copy '1\t107'", lastOf(f.edits));
        f.projection.flush();
        columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(flag(at(columns, 0), "selected") && flag(at(columns, 0), "current"));
        assertTrue(flag(field(f.node(), "quantity"), "selected"));
        call(properties, "change", "price");
        assertEquals("column price perKind@7-", lastOf(f.edits));
    }

    // a range and a table pasted from its first column take the properties under one COLUMNS name in turn for
    // each key, skipping only the property whose SHOWIF hides that column
    public void testAGridInterleavesPropertiesInTheSameNamedColumns() {
        GPropertyDraw[] price = new GPropertyDraw[1];
        Fixture f = new Fixture(r -> {
            r.addColumns();
            price[0] = r.property(94, "pricePerKind", r.group, true, r.a);
            price[0].columnGroupObjects = new ArrayList<>(Arrays.asList(r.kinds));
            price[0].columnsName = r.perKind.columnsName = "byKind";
        });
        GFormChanges delta = f.kindsDelta(7, 8);
        put(delta, price[0], GGroupObjectValue.getFullKey(f.one, Fixture.kind(7)), 17);
        put(delta, price[0], GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), 18);
        f.apply(delta);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 7}"));
        call(items, "paste", "1\t2\t3\t4");
        assertEquals("paste perKind@7 pricePerKind@7 perKind@8 pricePerKind@8 [[1, 2, 3, 4]] by [[null, null, null, null]]", lastOf(f.edits));
        call(properties, "change", parse("{\"property\": \"pricePerKind\", \"column\": 8}"), parse("{\"selection\": \"extend\"}"));
        call(items, "copy");
        assertEquals("copy '107\t17\t108\t18'", lastOf(f.edits));
        f.apply(showIfs(f, null, true, null));
        call(items, "copy");
        assertEquals("copy '107\t17\t18'", lastOf(f.edits));
    }

    // ... and a range whose ends stay says which columns it holds as the columns of a name move: the first property of
    // the name dropped, the others' columns go to their own place, past a property the range holds now
    public void testARangeSaysTheColumnsItHoldsAsTheColumnsOfANameMove() {
        GPropertyDraw[] added = new GPropertyDraw[2];
        Fixture f = new Fixture(r -> {
            r.addColumns();
            added[0] = r.property(95, "middle", r.group, true, r.a);
            added[1] = r.property(94, "pricePerKind", r.group, true, r.a);
            added[1].columnGroupObjects = new ArrayList<>(Arrays.asList(r.kinds));
            added[1].columnsName = r.perKind.columnsName = "byKind";
        });
        GFormChanges delta = f.kindsDelta(7, 8);
        put(delta, added[0], f.one, 5);
        put(delta, added[1], GGroupObjectValue.getFullKey(f.one, Fixture.kind(7)), 17);
        put(delta, added[1], GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), 18);
        f.apply(delta);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", "quantity");
        call(properties, "change", parse("{\"property\": \"pricePerKind\", \"column\": 8}"), parse("{\"selection\": \"extend\"}"));
        f.projection.flush();
        assertTrue(isFalse(field(f.node(), "middle"), "selected"));
        f.apply(drop(f.perKind));
        f.projection.flush();
        assertTrue(flag(field(f.node(), "middle"), "selected"));
        call(items, "copy");
        assertEquals("copy '1\t5\t17\t18'", lastOf(f.edits));
    }

    // ... and are those of each property's own copy of its keys: a key the form's list loses before the server answers
    // stays the columns' of the properties that show it, the current one among them; a column the rows have not is
    // never the current one
    public void testTheColumnsOfANameAreThoseItsPropertiesHave() {
        GPropertyDraw[] price = new GPropertyDraw[1];
        Fixture f = new Fixture(r -> {
            r.addColumns();
            price[0] = r.property(94, "pricePerKind", r.group, true, r.a);
            price[0].columnGroupObjects = new ArrayList<>(Arrays.asList(r.kinds));
            price[0].columnsName = r.perKind.columnsName = "byKind";
        });
        GFormChanges delta = f.kindsDelta(7, 8);
        put(delta, price[0], GGroupObjectValue.getFullKey(f.one, Fixture.kind(7)), 17);
        put(delta, price[0], GGroupObjectValue.getFullKey(f.one, Fixture.kind(8)), 18);
        f.apply(delta);
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", parse("{\"property\": \"pricePerKind\", \"column\": 8}"));
        // the platform's table removes the row of 8 before the server answers, and perKind's column of 7 is hidden
        // meanwhile: the columns are rebuilt
        f.gridObjects.get(f.kinds).remove(Fixture.kind(8));
        f.apply(showIfs(f, true, null, true));
        f.projection.flush();
        JavaScriptObject perKind = field(f.node(), "perKind"), pricePerKind = field(f.node(), "pricePerKind");
        assertEquals("8", columnKeys(perKind));
        assertTrue(isFalse(at(field(perKind, "columns"), 0), "current"));
        assertTrue(flag(at(field(pricePerKind, "columns"), 1), "current"));
        call(items, "copy");
        assertEquals("copy '18'", lastOf(f.edits));
    }

    // ... and whether its cells are shown apart where their value is the row above's, as the platform's grid shows
    // each of its columns: said once, on its entry, as of any column - not on each of its columns; a property the
    // grid's keys skip (focusable = FALSE) has no column to make current
    public void testAGridsPropertyInColumnsSaysOnItsEntryWhetherItShowsTheRowAbovesValueApart() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.highlightDuplicateValue = true; fixture.perKind.focusable = false; });
        f.apply(f.kindsDelta(7, 8));
        f.projection.flush();
        JavaScriptObject entry = field(f.node(), "perKind");
        assertTrue(flag(entry, "highlightDuplicate"));
        assertFalse(own(at(field(entry, "columns"), 0), "highlightDuplicate"));
        int edits = f.edits.size();
        assertRefusal("controller.items.properties.change(): 'perKind' is no column of 'items' to make current",
                refusedWith(field(field(f.sa.controller, "items"), "properties"), "change", parse("{\"property\": \"perKind\", \"column\": 8}")));
        assertEquals(edits, f.edits.size());
    }

    // a property still shown after the column group loses all its rows gives a saved key no column to make current
    public void testAChangeColumnRefusesAPropertyWithNoColumns() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.showIfReader = null; });
        f.apply(f.kindsDelta(7));
        assertEquals("7", columnKeys(field(f.node(), "perKind")));
        GFormChanges delta = f.kindsDelta();
        delta.properties.put(f.perKind, new NativeHashMap<>());
        f.apply(delta);
        JavaScriptObject entry = field(f.node(), "perKind");
        assertFalse(flag(entry, "hidden"));
        assertEquals("", columnKeys(entry));

        JavaScriptObject form = field(f.sb.controller, "form");
        assertRefusal("controller.form.changeColumn('items'): 'perKind' is no column of 'items'",
                refusedWith(form, "changeColumn", "items", parse("{\"property\": \"perKind\", \"column\": 7}")));
    }

    // A condition follows the current column's key. ACTIVATE PROPERTY names only the property, so it starts
    // at its first shown column, even when another column of that property is current.
    public void testActivateAndFilterAPropertyInColumns() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(6, 7, 8));
        f.apply(showIfs(f, null, true, true));
        GTableController rows = f.controllers.gridRows.get(f.group);
        JavaScriptObject properties = field(field(f.sa.controller, "items"), "properties");
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 8}"));
        assertSame(f.perKind, rows.getSelectedFilterProperty());
        assertEquals(Fixture.kind(8), rows.getSelectedColumnKey());

        call(properties, "onActivate", recorder(f.edits, "activate"));
        f.controller(f.perKind).focusProperty(f.perKind);
        assertEquals(Arrays.asList("activate perKind", "batch", "column perKind", "current 7", "sent"), last(f.edits, 5));
        assertSame(f.perKind, rows.getSelectedFilterProperty());
        assertEquals(Fixture.kind(7), rows.getSelectedColumnKey());
        f.projection.flush();
        JavaScriptObject columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(flag(at(columns, 0), "current") && flag(at(columns, 1), "selected"));

        f.apply(drop(f.perKind));
        assertEquals("gone perKind current quantity", lastOf(f.edits));
        int edits = f.edits.size();
        f.controller(f.perKind).focusProperty(f.perKind);
        assertEquals(edits, f.edits.size());
        assertSame(f.quantity, rows.getSelectedFilterProperty());
        assertEquals(GGroupObjectValue.EMPTY, rows.getSelectedColumnKey());
    }

    // the grid keeps its columns as the platform's table does, as those of a property grouped in COLUMNS change: the
    // current column and the ends of the range selected follow their columns - swapped, or with one come before them -,
    // the server told nothing: the same columns are selected. An end hidden by its SHOWIF used to leave no range -
    // it goes to the other end here, and stays there when its column comes back. With that one gone too the
    // column to its left becomes current and starts a range
    public void testAGridKeepsItsColumnsAsThoseOfAPropertyInColumnsChange() {
        Fixture f = new Fixture(fixture -> { fixture.addColumns(); fixture.perKind.hasSelectProperty = true; });
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject items = field(f.sa.controller, "items"), properties = field(items, "properties");
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 7}"));
        call(properties, "change", parse("{\"property\": \"perKind\", \"column\": 8}"), parse("{\"selection\": \"extend\"}"));
        call(items, "copy");
        assertEquals("copy '107\t108'", lastOf(f.edits));
        int told = f.edits.size();
        f.apply(f.kindsDelta(8, 7));
        assertEquals(told, f.edits.size());
        call(items, "copy");
        assertEquals("copy '108\t107'", lastOf(f.edits));
        told = f.edits.size();
        f.apply(f.kindsDelta(6, 8, 7));
        assertEquals(told, f.edits.size());
        call(items, "copy");
        assertEquals("copy '108\t107'", lastOf(f.edits));
        f.projection.flush();
        JavaScriptObject columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(isFalse(at(columns, 0), "selected") && flag(at(columns, 1), "current") && flag(at(columns, 2), "selected"));

        f.apply(showIfs(f, true, null, true)); // 7, the range's start, hidden: 8 alone selected
        assertEquals("gone none current perKind@8 perKind@7-", lastOf(f.edits));
        call(items, "copy");
        assertEquals("copy '108'", lastOf(f.edits));
        f.projection.flush();
        columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(flag(at(columns, 1), "current") && flag(at(columns, 1), "selected"));
        told = f.edits.size();
        f.apply(showIfs(f, true, true, true));
        assertEquals(told, f.edits.size());
        call(items, "copy");
        assertEquals("copy '108'", lastOf(f.edits));
        f.projection.flush();
        columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(isFalse(at(columns, 2), "selected") && flag(at(columns, 1), "current"));
        int from = f.edits.size();
        f.apply(showIfs(f, true, true, null)); // ... and 8 hidden: 6 current and alone selected
        assertEquals(Collections.singletonList("gone perKind current perKind@6 perKind@8- perKind@6+"),
                f.edits.subList(from, f.edits.size()));
        assertEquals("6,7", columnKeys(field(f.node(), "perKind")));
        columns = field(field(f.node(), "perKind"), "columns");
        assertTrue(flag(at(columns, 0), "current") && flag(at(columns, 0), "selected"));
        assertTrue(isFalse(at(columns, 1), "current") && isFalse(at(columns, 1), "selected"));
        call(items, "copy");
        assertEquals("copy '106'", lastOf(f.edits));
    }
    // the SHOWIF of perKind in the columns of 6, 7 and 8
    private static GFormChanges showIfs(Fixture f, Boolean six, Boolean seven, Boolean eight) {
        GFormChanges delta = new GFormChanges();
        put(delta, f.perKind.showIfReader, Fixture.kind(6), six);
        put(delta, f.perKind.showIfReader, Fixture.kind(7), seven);
        put(delta, f.perKind.showIfReader, Fixture.kind(8), eight);
        return delta;
    }

    // ... and has to: a call that names none is refused, as one naming what is no column of it is - and a column
    // named to a property not grouped in columns
    public void testAMemberOfAPropertyInColumnsRefusesACallThatNamesNoColumn() {
        Fixture f = Fixture.withColumns();
        f.apply(f.kindsDelta(7, 8));
        JavaScriptObject member = member(f.sa, "items", "perKind");
        f.changed = null;
        assertRefusal("controller.items.perKind.change(): 'perKind' is grouped in columns: name the column", refusedWith(member, "change", boxed(5), f.row("2")));
        assertRefusal("that is no column the form shows of it now", refusedWith(member, "change", boxed(5), f.row("2"), boxed(9)));
        assertRefusal("that is no column the form shows of it now", refusedWith(member, "change", boxed(5), f.row("2"), f.row("1")));
        // ... by objects' values that name none - of no column, with an object it has not, or none -, saying what they are
        assertRefusal("that is no column the form shows of it now - one of its entry's `columns`, its objects handle, its key, or its"
                + " objects' values, {kind}", refusedWith(member, "change", boxed(5), f.row("2"), parse("{\"kind\": 9}")));
        assertRefusal("that is no column the form shows of it now", refusedWith(member, "change", boxed(5), f.row("2"), parse("{\"kind\": 8, \"item\": 2}")));
        assertRefusal("that is no column the form shows of it now", refusedWith(member, "change", boxed(5), f.row("2"), parse("{}")));
        assertRefusal("that is no column the form shows of it now", refusedWith(member, "change", boxed(5), f.row("2"), parse("{\"kind\": \"eight\"}")));
        assertRefusal("name the column", refusedWith(member, "exec", f.row("2")));
        assertRefusal("name the column", refusedWith(member(f.sa, "items", "kindLimit"), "change", boxed(5)));
        assertRefusal("is a panel property", refusedWith(member(f.sa, "items", "kindLimit"), "change", boxed(5), f.row("1"), boxed(7)));
        assertRefusal("'price' is not grouped in columns, so there is no column to name", refusedWith(member(f.sa, "items", "price"), "change", boxed(5), f.row("2"), boxed(7)));
        assertNull(f.changed);
    }

    // the last of a log
    private static String lastOf(List<String> log) {
        return log.get(log.size() - 1);
    }
}
