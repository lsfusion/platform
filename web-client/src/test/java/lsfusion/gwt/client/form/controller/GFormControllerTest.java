package lsfusion.gwt.client.form.controller;

import com.google.gwt.dom.client.Document;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GColorType;
import lsfusion.gwt.client.classes.data.GTextType;
import lsfusion.gwt.client.form.filter.user.controller.GFilterInputController;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterController;
import lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterInputController;
import lsfusion.gwt.client.form.property.cell.classes.view.InputBasedCellRenderer;
import lsfusion.gwt.client.view.MainFrame;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.UnsafeNativeLong;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.dom.client.Node;
import com.google.gwt.dom.client.NodeList;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.ComplexPanel;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.RequiresResize;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.GFormChanges;
import lsfusion.gwt.client.GFormChangesDTO;
import lsfusion.gwt.client.GFormChangesTest;
import lsfusion.gwt.client.RemoteDispatchAsync;
import lsfusion.gwt.client.action.GControllerExceptionAction;
import lsfusion.gwt.client.action.GRequestUserInputAction;
import lsfusion.gwt.client.action.GProcessFormChangesAction;
import lsfusion.gwt.client.base.AppStaticImage;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.base.GAsync;
import lsfusion.gwt.client.form.property.panel.view.ActionOrPropertyValueController;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.result.ListResult;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.base.view.FlexPanel;
import lsfusion.gwt.client.base.view.GFlexAlignment;
import lsfusion.gwt.client.base.view.SizedWidget;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.base.view.grid.cell.Cell;
import lsfusion.gwt.client.base.view.popup.PopupMenuItem;
import lsfusion.gwt.client.base.view.popup.PopupMenuPanel;
import lsfusion.gwt.client.classes.GActionType;
import lsfusion.gwt.client.classes.GClass;
import lsfusion.gwt.client.classes.GInputType;
import lsfusion.gwt.client.classes.data.GCustomStaticFormatFileType;
import lsfusion.gwt.client.classes.data.GDataType;
import lsfusion.gwt.client.classes.data.GDateTimeType;
import lsfusion.gwt.client.classes.data.GDateType;
import lsfusion.gwt.client.classes.data.GExcelType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GLongType;
import lsfusion.gwt.client.classes.data.GRichTextType;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GTimeType;
import lsfusion.gwt.client.classes.data.GZDateTimeType;
import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.action.GConfirmAction;
import lsfusion.gwt.client.action.GMessageAction;
import lsfusion.gwt.client.action.GMessageType;
import lsfusion.gwt.client.action.printer.GPrintFileAction;
import lsfusion.gwt.client.controller.remote.action.RequestCountingAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ContinueInvocation;
import lsfusion.gwt.client.controller.remote.action.form.ThrowInInvocation;
import lsfusion.gwt.client.controller.remote.action.form.CopyExternalTable;
import lsfusion.gwt.client.controller.remote.action.form.CopyExternalTableResult;
import lsfusion.gwt.client.controller.remote.action.form.ControllerExecAction;
import lsfusion.gwt.client.controller.remote.action.form.GetStatistics;
import lsfusion.gwt.client.controller.remote.action.form.GroupReport;
import lsfusion.gwt.client.controller.remote.action.form.GroupReportResult;
import lsfusion.gwt.client.controller.remote.action.form.TableReport;
import lsfusion.gwt.client.controller.remote.action.form.TreeGroupReport;
import lsfusion.gwt.client.controller.remote.action.form.ChangeMode;
import lsfusion.gwt.client.controller.remote.action.form.ChangeGroupObject;
import lsfusion.gwt.client.controller.remote.action.form.ChangePropertyActive;
import lsfusion.gwt.client.controller.remote.action.form.ExpandGroupObject;
import lsfusion.gwt.client.controller.remote.action.form.ExpandGroupObjectRecursive;
import lsfusion.gwt.client.controller.remote.action.form.CollapseGroupObject;
import lsfusion.gwt.client.controller.remote.action.form.CollapseGroupObjectRecursive;
import lsfusion.gwt.client.controller.remote.action.form.ExecuteBatch;
import lsfusion.gwt.client.controller.remote.action.form.ScrollToEnd;
import lsfusion.gwt.client.controller.remote.action.form.SelectAll;
import lsfusion.gwt.client.controller.remote.action.form.SetViewFilters;
import lsfusion.gwt.client.controller.remote.action.form.FormRequestCountingAction;
import lsfusion.gwt.client.controller.remote.action.form.ExecuteEventAction;
import lsfusion.gwt.client.controller.remote.action.form.SetUserFilters;
import lsfusion.gwt.client.controller.remote.action.form.SetPropertyOrders;
import lsfusion.gwt.client.controller.remote.action.form.FormAction;
import lsfusion.gwt.client.controller.remote.action.form.FormRequestAction;
import lsfusion.gwt.client.controller.remote.action.form.GetAsyncValues;
import lsfusion.gwt.client.controller.remote.action.form.GetPriorityAsyncValues;
import lsfusion.gwt.client.controller.remote.action.form.PasteExternalTable;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.controller.remote.action.navigator.ExecuteNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorRequestAction;
import lsfusion.gwt.client.controller.remote.action.logics.GenerateID;
import lsfusion.gwt.client.controller.remote.action.logics.GenerateIDResult;
import lsfusion.gwt.client.controller.dispatch.LogicsDispatchAsync;
import lsfusion.gwt.client.form.controller.dispatch.FormDispatchAsync;
import lsfusion.gwt.client.form.controller.dispatch.GFormActionDispatcher;
import lsfusion.gwt.client.controller.remote.DeferredRunner;
import lsfusion.gwt.client.form.GUpdateMode;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.design.view.GReactFormData;
import lsfusion.gwt.client.form.design.view.CaptionWidget;
import lsfusion.gwt.client.form.design.view.ComponentViewWidget;
import lsfusion.gwt.client.form.event.GBindingEnv;
import lsfusion.gwt.client.form.event.GBindingEvent;
import lsfusion.gwt.client.form.event.GChangeSelection;
import lsfusion.gwt.client.form.event.GInputBindingEvent;
import lsfusion.gwt.client.form.event.GKeyInputEvent;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.form.event.GMouseInputEvent;
import lsfusion.gwt.client.form.filter.GRegularFilter;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.filter.user.GFilter;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.filter.user.GPropertyFilterDTO;
import lsfusion.gwt.client.form.filter.user.GUserFilter;
import lsfusion.gwt.client.form.filter.user.GUserFiltersController;
import lsfusion.gwt.client.form.filter.user.GFilterControls;
import lsfusion.gwt.client.form.filter.user.view.GFilterConditionView;
import lsfusion.gwt.client.form.filter.user.view.GDataFilterPropertyValue;
import lsfusion.gwt.client.form.filter.user.view.GFilterCompareSelector;
import lsfusion.gwt.client.form.filter.user.view.GFilterOptionSelector;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.GGroupObjectValueBuilder;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GColumnStatistics;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GStatisticsType;
import lsfusion.gwt.client.form.object.GObject;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.object.panel.controller.GPlatformRowsPanelController;
import lsfusion.gwt.client.form.object.table.GToolbar;
import lsfusion.gwt.client.form.object.table.grid.GGrid;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.view.GToolbarButton;
import lsfusion.gwt.client.form.property.GClassViewType;
import lsfusion.gwt.client.form.property.GCaptionReader;
import lsfusion.gwt.client.form.property.GExtraPropReader;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.property.GExtInt;
import lsfusion.gwt.client.form.property.GLoadingReader;
import lsfusion.gwt.client.form.property.GPendingReader;
import lsfusion.gwt.client.form.property.GCaptionReader;
import lsfusion.gwt.client.form.property.GBackgroundReader;
import lsfusion.gwt.client.form.property.GFooterReader;
import lsfusion.gwt.client.form.property.GReadOnlyReader;
import lsfusion.gwt.client.form.property.GGridElementClassReader;
import lsfusion.gwt.client.form.property.GValueElementClassReader;
import lsfusion.gwt.client.form.property.GForegroundReader;
import lsfusion.gwt.client.form.property.GImageReader;
import lsfusion.gwt.client.form.property.GCommentReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.panel.view.PropertyPanelRenderer;
import lsfusion.gwt.client.form.property.GPropertyReaderDTO;
import lsfusion.gwt.client.form.property.GRowSelectReader;
import lsfusion.gwt.client.form.property.GShowIfReader;
import lsfusion.gwt.client.form.property.GEventSource;
import lsfusion.gwt.client.form.property.GSelect;
import lsfusion.gwt.client.form.property.async.GAsyncAddRemove;
import lsfusion.gwt.client.form.property.async.GAsyncCloseForm;
import lsfusion.gwt.client.form.property.async.GAsyncEventExec;
import lsfusion.gwt.client.form.property.async.GAsyncInput;
import lsfusion.gwt.client.form.property.async.GAsyncNoWaitExec;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.async.GPushAsyncInput;
import lsfusion.gwt.client.form.property.cell.classes.controller.suggest.GCompletionType;
import lsfusion.gwt.client.form.property.panel.view.ActionOrPropertyPanelValue;
import lsfusion.gwt.client.form.property.panel.view.PanelRenderer;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.property.cell.controller.ExecContext;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.controller.CancelReason;
import lsfusion.gwt.client.form.property.cell.controller.EndReason;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;
import lsfusion.interop.action.ServerResponse;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.object.table.controller.GListViewController;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTableController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;
import lsfusion.gwt.client.form.object.table.controller.GTableController;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.GOrders;
import lsfusion.gwt.client.form.order.user.controller.GPlatformOrdersController;
import lsfusion.gwt.client.form.order.user.GUserOrdersController;
import lsfusion.gwt.client.form.object.table.grid.view.GGridTable;
import lsfusion.gwt.client.form.object.table.grid.view.GReactCustom;
import lsfusion.gwt.client.form.object.table.view.GridDataRecord;
import lsfusion.gwt.client.form.order.user.GPropertyOrderDTO;
import lsfusion.gwt.client.form.object.table.grid.view.GListViewType;
import lsfusion.gwt.client.form.object.table.grid.view.GPivot;
import lsfusion.gwt.client.form.object.table.grid.view.GSimpleStateTableView;
import lsfusion.gwt.client.form.object.table.grid.view.GStateTableView;
import lsfusion.gwt.client.form.property.cell.classes.GFilesDTO;
import lsfusion.gwt.client.form.property.cell.classes.controller.FileCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.GDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.GZDateTimeDTO;
import lsfusion.gwt.client.form.property.cell.classes.view.HTMLTextCellRenderer;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.object.table.tree.controller.GTreeController;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.view.GToolbarButton;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.gwt.client.form.view.FormContainer;
import lsfusion.gwt.client.navigator.controller.GAsyncFormController;
import lsfusion.gwt.client.navigator.controller.dispatch.GNavigatorActionDispatcher;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.navigator.window.GModalityWindowFormType;
import lsfusion.gwt.client.navigator.window.GWindowFormType;
import lsfusion.gwt.client.navigator.window.view.WindowsController;
import net.customware.gwt.dispatch.client.standard.StandardDispatchServiceAsync;
import net.customware.gwt.dispatch.shared.Action;
import net.customware.gwt.dispatch.shared.Result;

import java.io.Serializable;
import java.math.BigDecimal;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static lsfusion.gwt.client.GFormChanges.GPropertyReadType.DRAW;
import static lsfusion.gwt.client.base.GwtClientUtils.jsonStringify;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.batch;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.call;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.field;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.objects;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.own;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.parse;
import static lsfusion.gwt.client.base.jsni.JsniTestSupport.then;

// A form's controller as it is made, over a form given whole with nothing behind it - no server, no window: what its
// constructor builds is what a test reads, and what it is given then is what the server would send. The React view of
// a grid of its own is built with the form's containers, before the controllers, and is sized by the grid's columns,
// which the form counts before it builds the layout. A delta goes to the controller of each owner it carries something
// of, and what React keeps nothing of has one that keeps nothing: what the delta carries of it is dropped, and the
// rest of the delta applied. An input the server asks for with no cell to enter it in opens a modal dialog. A key is
// pressed in the page, and handed to the form's bindings as the form's listener hands it (press). The form's
// dispatcher is told of requests sent and answered, with nothing sent, and its timer runs as it does (inTurn). A
// property's lookup is the Promise of its own answers, given as the server gives them (LookupServer), and a view's change
// and batch the Promise of their request (ChangeServer)
public class GFormControllerTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override protected void gwtSetUp() {
        JsniTestSupport.installMapDelete();
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup();
        installPageHelpers();
    }
    @Override protected void gwtTearDown() {
        if (server != null)
            replaceService(server.pageService);
        uninstallFlutter();
    }

    // Clearing a diff or an HTML cell deletes even 0, "", false, and never assigns a global value in either window.
    public void testClearDiffDeletesFalsyPrevList() {
        Element element = Document.get().createDivElement();
        for (Object value : new Object[] {0.0, "", false}) {
            GwtClientUtils.setField(element, "prevList", value);
            assertTrue(own(element, "prevList"));
            GSimpleStateTableView.clearDiff(element);
            assertFalse("clearDiff kept falsy prevList: " + value, own(element, "prevList"));
        }
    }

    public void testHtmlTextClearDeletesFalsyController() {
        Element element = Document.get().createDivElement();
        HTMLTextCellRenderer renderer = new HTMLTextCellRenderer(new GPropertyDraw(), true);
        for (Object value : new Object[] {0.0, "", false}) {
            GwtClientUtils.setField(element, "controller", value);
            assertTrue(own(element, "controller"));
            renderer.clearRenderContent(element, null);
            assertFalse("clearRenderContent kept falsy controller: " + value, own(element, "controller"));
        }
    }

    public void testClearDiffDoesNotLeakGlobalValue() {
        Element element = Document.get().createDivElement();
        GwtClientUtils.setField(element, "prevList", GwtClientUtils.newObject());
        assertNoGlobalValue("before clearDiff");
        try {
            GSimpleStateTableView.clearDiff(element);
            assertNoGlobalValue("clearDiff leaked");
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.moduleWindow(), "value");
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "value");
        }
    }

    private static final String NO_DATE = "\"december\" is not a date: a date is given as a Date, or as its ISO string, '2026-11-15'";

    // A custom view's change of a property to a value its type refuses - a date's text of another format - is refused
    // before the view's diff list is changed: the next diff of the same rows reports no change (GSimpleStateTableView's
    // controller.changeProperty)
    public void testACustomViewsValueItsTypeRefusesLeavesItsDiffAsItWas() {
        JsniTestSupport.installDates();
        installDiffHelpers();
        GForm form = form("customView");
        GGroupObject group = platformGrid(form, 90, "items");
        group.listViewType = GListViewType.CUSTOM; group.customRenderFunction = "refusedValueView"; // CUSTOM 'refusedValueView'
        GPropertyDraw date = column(form, 95, "date", group);
        date.valueType = date.cellType = date.externalChangeType = GDateType.instance;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        JavaScriptObject view = installCustomView("refusedValueView");
        try {
            GFormController controller = controllerApart(form);
            GGroupObjectValue row = new GGroupObjectValue(90, 1);
            GFormChanges shown = new GFormChanges(); // a row, with no date
            shown.gridObjects.put(group, new ArrayList<>(Collections.singletonList(row)));
            shown.objects.put(group, row);
            shown.properties.put(date, new NativeHashMap<>());
            controller.applyRemoteChanges(shown, 1);
            assertEquals("add 0", diff(view));

            assertEquals(NO_DATE, changeRefused(view, "date", "december"));
            assertEquals("", diff(view));
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "refusedValueView");
        }
    }
    // a classic view's lookup for a property shown as echo symbols (a password) fails, the reason on the console, as a
    // React view's and the form's controller's are refused
    public void testACustomViewLooksUpNoValuesForAPassword() {
        GForm form = form("customLookup");
        GGroupObject group = platformGrid(form, 90, "items");
        group.listViewType = GListViewType.CUSTOM; group.customRenderFunction = "passwordView"; // CUSTOM 'passwordView'
        GPropertyDraw password = column(form, 95, "password", group);
        password.cellType = password.valueType;
        password.echoSymbols = true;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        JavaScriptObject view = installCustomView("passwordView");
        try {
            GFormController controller = controllerApart(form);
            GGroupObjectValue row = new GGroupObjectValue(90, 1);
            GFormChanges shown = new GFormChanges();
            shown.gridObjects.put(group, new ArrayList<>(Collections.singletonList(row)));
            shown.objects.put(group, row);
            shown.properties.put(password, new NativeHashMap<>());
            controller.applyRemoteChanges(shown, 1);

            boolean[] failed = new boolean[1];
            assertEquals("controller.items.password.getValues(): 'password' shows its value as echo symbols: no values are looked up for it",
                    consoleErrorsOf(() -> lookUp(view, "password", () -> failed[0] = true)));
            assertTrue(failed[0]);
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "passwordView");
        }
    }
    // ... a lookup by the view's controller, for its failure
    private static native void lookUp(JavaScriptObject view, String property, Runnable fail) /*-{
        view.controller.getValues(property, "", function () { }, function () { fail.@java.lang.Runnable::run()(); });
    }-*/;
    // ... and the deprecated changeProperties with such a value at its second cell changes no cell: the first cell keeps
    // its value, and its batch sends nothing (GSimpleStateTableView.changeJSProperties); on a closed form it is refused
    // as every batch is, not thrown
    public void testACustomViewsChangePropertiesWithAValueItsTypeRefusesChangesNoCell() {
        JsniTestSupport.installDates();
        GForm form = form("customChanges");
        form.sessionID = "customChanges" + (++changesForms);
        GGroupObject group = platformGrid(form, 90, "items");
        group.listViewType = GListViewType.CUSTOM; group.customRenderFunction = "refusedValuesView"; // CUSTOM 'refusedValuesView'
        GPropertyDraw qty = column(form, 94, "qty", group);
        qty.cellType = qty.externalChangeType = GIntegerType.instance;
        GPropertyDraw date = column(form, 95, "date", group);
        date.valueType = date.cellType = date.externalChangeType = GDateType.instance;
        for (GPropertyDraw property : new GPropertyDraw[] {qty, date}) {
            property.hasChangeAction = true; property.asyncExecMap = Collections.emptyMap();
        }
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        JavaScriptObject view = installCustomView("refusedValuesView");
        try {
            ChangeServer changes = new ChangeServer(new GFormController(formsController(), null, formContainer(), form, false, "customChanges", 0, null), qty);
            server = changes;
            GGroupObjectValue row = new GGroupObjectValue(90, 1);
            GFormChanges shown = new GFormChanges(); // a row, its qty 1, with no date
            shown.gridObjects.put(group, new ArrayList<>(Collections.singletonList(row)));
            shown.objects.put(group, row);
            NativeHashMap<GGroupObjectValue, PValue> qtys = new NativeHashMap<>();
            qtys.put(row, PValue.getPValue(1));
            shown.properties.put(qty, qtys);
            shown.properties.put(date, new NativeHashMap<>());
            changes.controller.applyRemoteChanges(shown, 1);
            assertEquals("1", firstRowValue(view, "qty"));

            assertEquals(NO_DATE, changePropertiesRefused(view, "qty", 2, "date", "december"));
            assertEquals("1", firstRowValue(view, "qty"));
            assertTrue(changes.actions.isEmpty());

            closeForm(changes.controller); // ... and on a closed form the batch is refused as a whole, before any value is read
            assertNull(changePropertiesRefused(view, "qty", 2, "date", "december"));
            assertTrue(changes.actions.isEmpty());
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "refusedValuesView");
        }
    }
    // Of two columns of the same property, ORDERS offers only the one SHOWIF leaves in the custom view.
    // Both columns remain available to filters.
    public void testACustomViewsOrdersOfferOnlyShownColumns() {
        GForm form = form("customOrders");
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        i.listViewType = GListViewType.CUSTOM; i.customRenderFunction = "ordersView";
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.cellType = qty.valueType;
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.captionReader = new GCaptionReader(qty.ID, i.ID);
        qty.showIfReader = new GShowIfReader(qty.ID, i.ID);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        installCustomView("ordersView");
        try {
            GFormController controller = controllerApart(form);
            GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), d2 = new GGroupObjectValue(d.ID, 2);
            GFormChanges shown = new GFormChanges();
            shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2)));
            shown.properties.put(qty, new NativeHashMap<>());
            NativeHashMap<GGroupObjectValue, PValue> showIf = new NativeHashMap<>();
            showIf.put(d1, null);
            showIf.put(d2, PValue.getPValue(true));
            shown.properties.put(qty.showIfReader, showIf);
            controller.applyRemoteChanges(shown, 1);

            GTableController rows = tableController(controller, i.grid);
            assertEquals(2, rows.getFilterColumns().size());
            assertEquals(Collections.singletonList(qty.getFilterColumn(d2, null)), rows.getOrderColumns());
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "ordersView");
        }
    }

    // a custom view's changeProperty names a cell of its grid's property grouped in COLUMNS by the row's field, or by
    // {property, column}, which goes to the form's controller; the name alone is the cell of the current column
    public void testACustomViewsChangeNamesTheRowAndTheColumn() {
        GForm form = form("customColumns");
        form.sessionID = "customColumns" + (++changesForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        i.listViewType = GListViewType.CUSTOM; i.customRenderFunction = "changeColumnsView"; // CUSTOM 'changeColumnsView'
        GPropertyDraw qty = column(form, 85, "qty", i), price = column(form, 86, "price", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        for (GPropertyDraw property : Arrays.asList(qty, price)) {
            property.cellType = property.externalChangeType = GIntegerType.instance;
            property.hasChangeAction = true; property.asyncExecMap = Collections.emptyMap();
        }
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        JavaScriptObject view = installCustomView("changeColumnsView");
        try {
            ChangeServer edits = new ChangeServer(new GFormController(formsController(), null, formContainer(), form, false, "customColumns", 0, null), qty);
            server = edits;
            GGroupObjectValue d1 = new GGroupObjectValue(60, 1), d2 = new GGroupObjectValue(60, 2), i1 = new GGroupObjectValue(80, 1), i2 = new GGroupObjectValue(80, 2);
            GFormChanges shown = new GFormChanges(); // d2 and i1 the current ones
            shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2))); shown.objects.put(d, d2);
            shown.gridObjects.put(i, new ArrayList<>(Arrays.asList(i1, i2))); shown.objects.put(i, i1);
            for (GPropertyDraw property : Arrays.asList(qty, price))
                shown.properties.put(property, new NativeHashMap<>());
            edits.controller.applyRemoteChanges(shown, 1);

            changeRow(view, "qty_0", 1, 5);
            assertCellChange(edits.actions.get(0), qty, GGroupObjectValue.getFullKey(i2, d1), 5);
            JavaScriptObject inD1 = parse("{\"property\": \"i.qty\", \"column\": 1}");
            changeRow(view, inD1, 1, 6);
            assertCellChange(edits.actions.get(1), qty, GGroupObjectValue.getFullKey(i2, d1), 6);
            changeRow(view, "qty", 1, 7);
            assertCellChange(edits.actions.get(2), qty, GGroupObjectValue.getFullKey(i2, d2), 7);
            // a value given with no row - undefined, as with null - is set on the current one, of a property named for the
            // form's controller too: with its group, or by {property, column}
            changeNoRow(view, "i.price", 8);
            assertCellChange(edits.actions.get(3), price, GGroupObjectValue.getFullKey(i1, d2), 8);
            changeNoRow(view, inD1, 9);
            assertCellChange(edits.actions.get(4), qty, GGroupObjectValue.getFullKey(i1, d1), 9);
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "changeColumnsView");
        }
    }

    // a custom view of this name in the page's window, drawn by its render / update / clear; its controller and the rows
    // it was last given are kept in what is returned
    private static native JavaScriptObject installCustomView(String name) /*-{
        var drawn = {};
        $wnd[name] = function () {
            return {
                render: function (element, controller) { drawn.controller = controller; },
                update: function (element, controller, list) { drawn.list = list; },
                clear: function () { }
            };
        };
        return drawn;
    }-*/;
    // ... the changes the view's controller.diff reports of the rows it was last given, "<type> <index>" each
    private static native String diff(JavaScriptObject view) /*-{
        var changes = [];
        view.controller.diff(view.list, function (type, index) { changes.push(type + " " + index); });
        return changes.join(", ");
    }-*/;
    // ... and a property of its first row changed to a value - the refusal's message, null if the change is not refused
    private static native String changeRefused(JavaScriptObject view, String property, String value) /*-{
        try {
            view.controller.changeProperty(property, view.list[0], value);
            return null;
        } catch (e) {
            return e.message;
        }
    }-*/;
    // ... or a property, named as the view's changeProperty takes it, of the row given by its index
    private static native void changeRow(JavaScriptObject view, Object property, int row, int value) /*-{
        view.controller.changeProperty(property, view.list[row], value);
    }-*/;
    // ... or with no row
    private static native void changeNoRow(JavaScriptObject view, Object property, int value) /*-{
        view.controller.changeProperty(property, undefined, value);
    }-*/;
    // ... two properties of its first row changed by the deprecated changeProperties, each to its value - the refusal's
    // message, null if the change is not refused
    private static native String changePropertiesRefused(JavaScriptObject view, String property1, int value1, String property2, String value2) /*-{
        try {
            view.controller.changeProperties([property1, property2], [view.list[0], view.list[0]], [value1, value2]);
            return null;
        } catch (e) {
            return e.message;
        }
    }-*/;
    // ... and a property's value of its first row, as the view's controller gives it
    private static native String firstRowValue(JavaScriptObject view, String property) /*-{
        return String(view.controller.getValue(property, view.list[0]));
    }-*/;
    // what the client's page gives a custom view's diff list (webapp/static/js/utils.js) and a test's page does not
    private static native void installDiffHelpers() /*-{
        var helpers = {
            replaceField: function (object, propertyName, newValue) {
                var replaced = {};
                for (var name in object)
                    replaced[name] = object[name];
                replaced[propertyName] = newValue;
                return replaced;
            },
            replaceObjectFieldInArray: function (array, test, propertyName, newValue) {
                return array.map(function (object) { return test(object) ? $wnd.replaceField(object, propertyName, newValue) : object; });
            },
            plainEquals: function (object1, object2, ignoreFields) {
                if (object1 === object2)
                    return true;
                var keys1 = Object.keys(object1), keys2 = Object.keys(object2);
                return keys1.length === keys2.length && keys1.every(function (key) { return ignoreFields.indexOf(key) >= 0 || object1[key] === object2[key]; });
            }
        };
        for (var name in helpers)
            if (!$wnd[name])
                $wnd[name] = helpers[name];
    }-*/;

    public void testHtmlTextClearDoesNotLeakGlobalValue() {
        Element element = Document.get().createDivElement();
        HTMLTextCellRenderer renderer = new HTMLTextCellRenderer(new GPropertyDraw(), true);
        GwtClientUtils.setField(element, "controller", GwtClientUtils.newObject());
        assertNoGlobalValue("before clearRenderContent");
        try {
            renderer.clearRenderContent(element, null);
            assertNoGlobalValue("clearRenderContent leaked");
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.moduleWindow(), "value");
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "value");
        }
    }

    private static void assertNoGlobalValue(String message) {
        assertFalse(message + " window.value", own(JsniTestSupport.moduleWindow(), "value"));
        assertFalse(message + " $wnd.value", own(JsniTestSupport.pageWindow(), "value"));
    }

    // what the client's page gives it and a test's page does not (webapp/static/js/utils.js): its text and element
    // helpers the layout calls as it builds the views - here doing nothing, or answering as for plain text, a caption
    // set as its text: a dialog's text is what an agent's call waiting for it is told (WebMCP.dialogWait) -, and jQuery
    // UI, which a modal window is made draggable and resizable with (ModalWindow), its plugins on $.fn too, as jQuery
    // has them: the window uses them only if they are there (#2053)
    public static native void installPageHelpers() /*-{
        var noop = function () { };
        var jQueryUI = {draggable: noop, resizable: noop};
        var jQuery = function () { return jQueryUI; };
        jQuery.fn = jQueryUI;
        // HtmlUnit lacks Node.isConnected, which a refused host's takeover checks before placing into it,
        // and input.validity, which TextBasedCellEditor.isPatternMismatch reads on commit.
        if (!("isConnected" in $doc.documentElement))
            Object.defineProperty($wnd.Node.prototype, "isConnected", {
                get: function () { return $doc.documentElement.contains(this); }
            });
        if (!("validity" in $doc.createElement("input"))) {
            var valid = { patternMismatch: false };
            Object.defineProperty($wnd.HTMLInputElement.prototype, "validity", { get: function () { return valid; } });
            Object.defineProperty($wnd.HTMLTextAreaElement.prototype, "validity", { get: function () { return valid; } });
        }
        var helpers = {
            initCaptionHtmlOrText: noop, setCaptionHtmlOrText: function (element, value) { element.textContent = value; },
            setCaptionNodeText: noop, initDataHtmlOrText: noop,
            setDataHtmlOrText: noop, clearDataHtmlOrText: noop, initHtmlOrText: noop, clearHtmlOrText: noop,
            setHtmlOrText: noop, setNodeText: noop, fixHyphens: noop, setAttributeOrStyle: noop,
            removeAttributeOrStyle: noop, setGlobalClassName: noop, setReadonlyNative: noop, setReadonlyClass: noop,
            setReadonlyHeur: noop, setReadonlyType: noop, setDisabledNative: noop, setDisabledClass: noop,
            setDisabledType: noop, addShowCollapsedContainerEvent: noop, showFocusNotification: noop,
            containsHtmlTag: function () { return null; },
            hasLongStringWithoutSpacesAndHTMLTags: function () { return false; },
            createPlainObject: function () { return {}; },
            createFocusElement: function (tag) { return $doc.createElement(tag); },
            createFocusElementType: function (tag) { return $doc.createElement(tag); },
            $: jQuery
        };
        for (var name in helpers)
            if (!$wnd[name])
                $wnd[name] = helpers[name];
    }-*/;

    // a real form's requests asked of the server, answered by the test as the server answers them: the page's RPC
    // service replaced for the requests a kind takes and the rest passed on to it - the other tests' requests among
    // them, which a page with no server behind it retries -, and the form's requests sent apart (dispatchApart)
    private Server server;
    private static abstract class Server implements StandardDispatchServiceAsync {
        final StandardDispatchServiceAsync pageService = getPageService();
        final ArrayList<Action<?>> actions = new ArrayList<>();
        final ArrayList<AsyncCallback<Result>> callbacks = new ArrayList<>();
        final GFormController controller;

        Server(GFormController controller) {
            this.controller = controller;
            replaceService(this);
            dispatchApart(controller);
        }
        @Override
        public void execute(Action<?> action, AsyncCallback<Result> callback) {
            if (takes(action)) {
                actions.add(action);
                callbacks.add(callback);
            } else
                pageService.execute(action, callback);
        }
        abstract boolean takes(Action<?> action);
        // the server's answer to the request asked index-th: the actions it brings, and the request over, or the client
        // to go on with it
        void answer(int index, boolean resumeInvocation, GAction... answerActions) {
            callbacks.get(index).onSuccess(new ServerResponseResult(answerActions, ((FormRequestAction<?>) actions.get(index)).requestIndex, resumeInvocation));
        }
        void answerChanges(int index) {
            GFormChangesDTO changes = GFormChangesTest.noChanges();
            changes.requestIndex = (int) ((FormRequestAction<?>) actions.get(index)).requestIndex;
            callbacks.get(index).onSuccess(new ServerResponseResult(new GAction[] {new GProcessFormChangesAction(changes)}, changes.requestIndex, false));
        }
    }
    // ... a property's lookups
    private LookupServer lookups() {
        LookupServer lookups = new LookupServer(new FiltersForm(false));
        server = lookups;
        return lookups;
    }
    private static final class LookupServer extends Server {
        final FiltersForm form;

        LookupServer(FiltersForm form) {
            super(form.controller());
            this.form = form;
        }
        @Override
        boolean takes(Action<?> action) {
            return action instanceof GetPriorityAsyncValues || action instanceof GetAsyncValues;
        }
        // the price's suggestions for the query, as its member asks for them
        JavaScriptObject getValues(String query) {
            return controller.getPropertyValues("items.price.getValues()", form.price, GGroupObjectValue.EMPTY, query, "objects", 0);
        }
        // ... and as the form's controller asks for them, by the property's name
        JavaScriptObject getValuesByName(String query) {
            return (JavaScriptObject) call(controller.controller, "getValues", "items.price", query);
        }
        // the server's answer to the request asked index-th: its suggestions, and what it marks them with (RECHECK,
        // CANCELED, NEEDMORE)
        void answer(int index, GAsync... values) {
            callbacks.get(index).onSuccess(new ListResult(new ArrayList<>(Arrays.asList(values))));
        }
    }
    // ... and the toolbar's asks, answered without changing the form's state.
    private AskServer asks() {
        return asks(new FiltersForm(false));
    }
    private AskServer asks(FiltersForm form) {
        form.form.sessionID = "asks" + (++asksForms);
        AskServer asks = new AskServer(form);
        server = asks;
        return asks;
    }
    private static int asksForms;
    private static final class AskServer extends Server {
        final FiltersForm form;

        AskServer(FiltersForm form) {
            super(form.controller());
            this.form = form;
        }
        @Override
        boolean takes(Action<?> action) {
            return (action instanceof GetPriorityAsyncValues || action instanceof GetAsyncValues
                    || action instanceof GetStatistics || action instanceof TableReport || action instanceof ChangeMode
                    || action instanceof ExecuteBatch || action instanceof SetViewFilters)
                    && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
        }
        void answerReport(int index, String file, String download) {
            TableReport report = (TableReport) actions.get(index);
            callbacks.get(index).onSuccess(new GroupReportResult(report.returnFile ? file : download));
        }
    }

    // ... and the requests of the changes a view's calls make - a property's change, a batch, an exec on the form's
    // controller, a continuation of any -, of a form that sends nothing as it opens, so an answer is taken in as it
    // comes, nothing before it in the form's queue, and named apart, the other tests' forms asking the same requests
    private ChangeServer changes() {
        return changes(form -> { });
    }
    private ChangeServer changes(Consumer<GForm> design) {
        GForm form = form("changes");
        form.sessionID = "changes" + (++changesForms);
        GContainer board = container(2, "board", form.mainContainer); // NEW board { custom = 'Board'; MOVE PROPERTY(note()); }
        board.custom = "Board"; board.react = true;
        GPropertyDraw note = column(form, 20, "note", null);
        note.isList = false;
        note.container = board; board.children.add(note);
        design.accept(form);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        ChangeServer changes = new ChangeServer(new GFormController(formsController(), null, formContainer(), form, false, "changes", 0, null), note);
        server = changes;
        return changes;
    }
    private static int changesForms;
    private static final class ChangeServer extends Server {
        final GPropertyDraw note;

        ChangeServer(GFormController controller, GPropertyDraw note) {
            super(controller);
            this.note = note;
        }
        @Override
        boolean takes(Action<?> action) {
            return action instanceof GenerateID || ((action instanceof ExecuteEventAction || action instanceof ExecuteBatch || action instanceof ControllerExecAction
                    || action instanceof ContinueInvocation || action instanceof ThrowInInvocation) && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID));
        }
        // a change of the note, as its member makes it: the Promise of its request
        JavaScriptObject change(int value) {
            return controller.changeProperty(note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.getPValue(value), PValue.getPValue(value));
        }
    }
    // ... and the requests of a table's filter commands - the user filters set, a batch of them -, of a form whose
    // filter panel the platform draws
    private FilterServer filters() {
        FiltersForm form = new FiltersForm(true);
        form.form.sessionID = "filters" + (++filtersForms);
        FilterServer filters = new FilterServer(form);
        server = filters;
        return filters;
    }
    private static int filtersForms;
    private static final class FilterServer extends Server {
        final FiltersForm form;

        FilterServer(FiltersForm form) {
            super(form.controller());
            this.form = form;
        }
        @Override
        boolean takes(Action<?> action) {
            return (action instanceof SetUserFilters || action instanceof ExecuteBatch)
                    && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
        }
    }
    // ... and the requests of a group's current object and sortings, answered apart from other tests' forms
    private GroupServer groups() {
        GForm form = form("groups");
        form.sessionID = "groups" + (++groupsForms);
        addTree(form);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GroupServer groups = new GroupServer(new GFormController(formsController(), null, formContainer(), form, false, "groups", 0, null));
        server = groups;
        return groups;
    }
    private static void addTree(GForm form) {
        GTreeGroup tree = platformTree(form);
        for (int id : new int[] {90, 100}) {
            GGroupObject group = new GGroupObject();
            group.ID = id; group.nativeSID = "g" + id; group.sID = "g" + id; group.viewType = GClassViewType.LIST;
            group.objects.add(new GObject(group, group.sID, id, group.sID, GIntegerType.instance));
            group.parent = tree; group.upTreeGroups.addAll(tree.groups);
            tree.groups.add(group); form.groupObjects.add(group);
            GPropertyDraw property = column(form, id + 5, "name" + id, group);
            property.cellType = property.valueType;
        }
    }
    private static int groupsForms;
    private static final class GroupServer extends Server {
        GroupServer(GFormController controller) {
            super(controller);
        }
        @Override
        boolean takes(Action<?> action) {
            return (action instanceof SetPropertyOrders || action instanceof ChangeGroupObject || action instanceof ExecuteBatch
                    || action instanceof SetUserFilters || action instanceof ExpandGroupObject || action instanceof ExpandGroupObjectRecursive
                    || action instanceof CollapseGroupObject || action instanceof CollapseGroupObjectRecursive)
                    && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
        }
    }
    // the forms' controller, as far as a form's answers ask it: told of each, which opens and hides no form here
    private static FormsController formsController() {
        return new FormsController(new WindowsController() {
            public Widget getWindowView(GAbstractWindow window) { return null; }
        }) {
            public <T extends Result> long syncDispatch(NavigatorRequestAction<T> action, RequestCountingAsyncCallback<T> callback) { return -1; }
            public long asyncDispatch(ExecuteNavigatorAction action, RequestCountingAsyncCallback<ServerResponseResult> callback) { return -1; }
            public GNavigatorActionDispatcher getDispatcher() { return null; }
        };
    }
    private static native StandardDispatchServiceAsync getPageService() /*-{
        return @lsfusion.gwt.client.controller.dispatch.GWTDispatch::getRealServiceInstance()();
    }-*/;
    private static native void replaceService(StandardDispatchServiceAsync service) /*-{
        @lsfusion.gwt.client.controller.dispatch.GWTDispatch::realService = service;
    }-*/;
    private static GAsync suggestion(String raw) {
        return new GAsync(raw.toUpperCase(), raw, "{\"id\":17}");
    }
    // ... and an answer of it, as JSON: the Promise of the final answer, `more`, an object there
    private static String answer(String raw, boolean preliminary) {
        return "{\"data\":[{\"displayString\":\"" + raw.toUpperCase() + "\",\"rawString\":\"" + raw + "\",\"objects\":{\"id\":17}}]"
                + (preliminary ? ",\"more\":{}" : "") + "}";
    }

    // a member's lookup is the Promise of the server's answer: the suggestions
    public void testALookupIsThePromiseOfItsAnswer() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("ab");
        GetPriorityAsyncValues request = (GetPriorityAsyncValues) lookups.actions.get(0);
        assertEquals("ab objects 0", request.value + " " + request.actionSID + " " + request.increaseValuesNeededCount);
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            assertEquals(answer("ab", false), jsonStringify(answer));
            finishTest();
        }, error -> fail(error));
        lookups.answer(0, suggestion("ab"));
    }

    // ... the form's controller's lookup by the property's name is the same request, and the same Promise of its answer
    public void testTheFormsControllersLookupByNameIsThePromiseOfItsAnswer() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValuesByName("ab");
        GetPriorityAsyncValues request = (GetPriorityAsyncValues) lookups.actions.get(0);
        assertEquals("ab objects 0", request.value + " " + request.actionSID + " " + request.increaseValuesNeededCount);
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            assertEquals(answer("ab", false), jsonStringify(answer));
            finishTest();
        }, error -> fail(error));
        lookups.answer(0, suggestion("ab"));
    }

    // a suggestion of the objects mode is of a row of the property's group: beside the row's handle it has the row's
    // key, as the form's state gives a row, by which JSON, which has no handle, names the row
    public void testALookupsRowHasItsKey() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValuesByName("ab");
        GGroupObjectValue row = new GGroupObjectValue(lookups.form.group.ID, 17);
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            JavaScriptObject suggestion = field(field(answer, "data"), "0");
            assertEquals("17", jsonStringify(field(suggestion, "key")));
            assertSame(row, GGroupObjectValue.resolveObject(suggestion));
            finishTest();
        }, error -> fail(error));
        lookups.answer(0, new GAsync("AB", "ab", row));
    }

    // a query too short for the server to search by is rejected with what the platform's editor says then, as exec and
    // eval are with the server's message
    public void testAQueryTooShortToSearchByIsRejectedWithThePlatformsMessage() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("a");
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> fail("answered " + jsonStringify(answer)), error -> {
            assertEquals(ClientMessages.Instance.get().needMoreSymbols(), error);
            finishTest();
        });
        lookups.answer(0, GAsync.NEEDMORE);
    }

    // an answer the server gave before it was sure of the form's changes (RECHECK) is asked again through the form's
    // queue: it carries the Promise of that answer, so a view can show both
    public void testAPreliminaryAnswerCarriesThePromiseOfTheFinalOne() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("ab");
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            assertEquals(answer("fast", true), jsonStringify(answer));
            assertTrue(lookups.actions.get(1) instanceof GetAsyncValues);
            then(field(answer, "more"), (JavaScriptObject last) -> {
                assertEquals(answer("checked", false), jsonStringify(last));
                finishTest();
            }, error -> fail(error));
            lookups.answer(1, suggestion("checked"));
        }, error -> fail(error));
        lookups.answer(0, suggestion("fast"), GAsync.RECHECK);
    }

    // ... and once the form is closed, the Promise of that answer is rejected as a call on a closed form is: the form
    // asks nothing more
    public void testAPreliminaryAnswerAfterTheFormClosesRejectsTheFinalOne() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("ab");
        closeForm(lookups.controller);
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            assertEquals(answer("fast", true), jsonStringify(answer));
            then(field(answer, "more"), (JavaScriptObject last) -> fail("answered " + jsonStringify(last)), error -> {
                assertEquals("Form is closed", error);
                assertEquals(1, lookups.actions.size());
                finishTest();
            });
        }, error -> fail(error));
        lookups.answer(0, suggestion("fast"), GAsync.RECHECK);
    }

    // a lookup with no list in its mode - a change of a property that cannot be changed - is rejected, not cancelled
    public void testALookupWithNoListIsRejected() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("ab");
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> fail("answered " + jsonStringify(answer)), error -> {
            assertEquals("controller.items.price.getValues(): 'price' has no values to offer in mode 'objects'", error);
            finishTest();
        });
        lookups.answer(0, GAsync.CANCELED);
    }

    public void testAFailedLookupIsRejected() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("ab");
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> fail("answered " + jsonStringify(answer)), error -> {
            assertEquals("the server failed", error);
            finishTest();
        });
        lookups.callbacks.get(0).onFailure(new RuntimeException("the server failed"));
    }

    // the server looks values up one lookup of a form at a time, a later one cancelling an earlier one: its Promise is
    // rejected `cancelled` whenever the answer comes - after the later lookup's too, which checkLast would drop
    public void testALookupALaterOneCancelledIsRejectedCancelled() {
        LookupServer lookups = lookups();
        JavaScriptObject first = lookups.getValues("a");
        lookups.getValues("ab");
        delayTestFinish(5000);
        then(first, (JavaScriptObject answer) -> fail("answered " + jsonStringify(answer)), error -> {
            assertEquals("controller.items.price.getValues(): a later lookup of the form replaced it: the form looks values up one at a time (cancelled)", error);
            finishTest();
        });
        lookups.answer(1, suggestion("ab"));
        lookups.answer(0, GAsync.CANCELED);
    }

    // ... and so is the final answer a preliminary one carries, asked through the queue as a lookup of the same index -
    // after the later lookup's answer too
    public void testAFinalAnswerALaterLookupCancelledIsRejectedCancelled() {
        LookupServer lookups = lookups();
        JavaScriptObject promise = lookups.getValues("a");
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            lookups.getValues("ab");
            then(field(answer, "more"), (JavaScriptObject last) -> fail("answered " + jsonStringify(last)), error -> {
                assertTrue(error, error.endsWith("(cancelled)"));
                finishTest();
            });
            lookups.answer(2, suggestion("ab"));
            lookups.answer(1, GAsync.CANCELED);
        }, error -> fail(error));
        lookups.answer(0, suggestion("a"), GAsync.RECHECK);
    }

    // ... but a lookup the server answered before the later one came keeps its answer, whichever comes first
    public void testAnEarlierLookupKeepsItsOwnAnswer() {
        LookupServer lookups = lookups();
        JavaScriptObject first = lookups.getValues("a");
        lookups.getValues("ab");
        delayTestFinish(5000);
        then(first, (JavaScriptObject answer) -> {
            assertEquals(answer("a", false), jsonStringify(answer));
            finishTest();
        }, error -> fail(error));
        lookups.answer(1, suggestion("ab"));
        lookups.answer(0, suggestion("a"));
    }

    // the editor's lookups and the classic views', which drop an earlier lookup's answer once a later one's has come
    // (checkLast), drop it after a member's answer too - else it would come marked as one more answers follow
    public void testAMembersAnswerDropsAnEarlierLookupOfTheEditor() {
        LookupServer lookups = lookups();
        ArrayList<String> answered = new ArrayList<>();
        lookups.controller.getAsyncValues("a", lookups.form.price, GGroupObjectValue.EMPTY, "objects", new AsyncCallback<GFormController.GAsyncResult>() {
            public void onFailure(Throwable caught) {
                answered.add("failed");
            }
            public void onSuccess(GFormController.GAsyncResult result) {
                answered.add("answered, more: " + result.moreRequests);
            }
        }, 0);
        lookups.getValues("ab");
        lookups.answer(1, suggestion("ab"));
        lookups.answer(0, suggestion("a"));
        assertTrue(String.valueOf(answered), answered.isEmpty());
    }

    // The count and the sum are the statistics of their type, asked by the one call - the count of no column -: each
    // the Promise of its own answer, the fields not asked null.
    public void testTheToolbarsCountAndSumWaitForTheirAnswers() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        JavaScriptObject count = controller.getStatistics("items.getStatistics()", asks.form.group, GStatisticsType.COUNT, null, GGroupObjectValue.EMPTY, GValueFormat.JS);
        JavaScriptObject sum = controller.getStatistics("items.getStatistics()", asks.form.group, GStatisticsType.SUM, asks.form.price, GGroupObjectValue.EMPTY, GValueFormat.JS);
        assertEquals(2, asks.actions.size());
        GetStatistics counting = (GetStatistics) asks.actions.get(0), summing = (GetStatistics) asks.actions.get(1);
        assertEquals(GStatisticsType.COUNT, counting.type);
        assertNull(counting.propertyID);
        assertEquals(GStatisticsType.SUM, summing.type);
        assertEquals(Integer.valueOf(asks.form.price.ID), summing.propertyID);
        ArrayList<String> settled = new ArrayList<>();
        then(count, (JavaScriptObject answer) -> {
            assertEquals("{\"rows\":7,\"filled\":null,\"checked\":null,\"distinct\":null,\"mostFrequent\":null,\"mostFrequentCount\":null,\"min\":null,"
                    + "\"max\":null,\"range\":null,\"sum\":null,\"average\":null,\"median\":null,\"negative\":null,\"minLength\":null,\"maxLength\":null}", jsonStringify(answer));
            settled.add("count");
        }, error -> fail(error));
        then(sum, (JavaScriptObject answer) -> {
            assertEquals("{\"rows\":null,\"filled\":null,\"checked\":null,\"distinct\":null,\"mostFrequent\":null,\"mostFrequentCount\":null,\"min\":null,"
                    + "\"max\":null,\"range\":null,\"sum\":12.5,\"average\":null,\"median\":null,\"negative\":null,\"minLength\":null,\"maxLength\":null}", jsonStringify(answer));
            settled.add("sum");
        }, error -> fail(error));
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertTrue(settled.isEmpty());
            GColumnStatistics counted = new GColumnStatistics();
            counted.rows = 7L;
            asks.callbacks.get(0).onSuccess(counted);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.singletonList("count"), settled);
                GColumnStatistics summed = new GColumnStatistics();
                summed.sum = 12.5;
                asks.callbacks.get(1).onSuccess(summed);
                Scheduler.get().scheduleDeferred(() -> {
                    assertEquals(Arrays.asList("count", "sum"), settled);
                    finishTest();
                });
            });
        });
    }

    // A FORM'S STATE is what the form's controllers of its groups and properties have, whoever draws them: a grid's rows,
    // their cells and its current row are the same where React draws the rows and where the platform does, and so are
    // its columns, the FILTERs of its properties, what a condition can be on and whether anything waits for an apply;
    // only the views the platform's table may switch to are the platform's alone. A filter narrows it to the groups it
    // names and to a window of their rows - the current row there all the same -, and one that is no filter is
    // refused, as what a call is given is
    public void testAFormsStateIsWhatItsControllersHaveWhoeverDrawsTheRows() {
        String[] rows = new String[2], columns = new String[2], userFilters = new String[2];
        JavaScriptObject form = null;
        for (int i = 0; i < 2; i++) {
            boolean react = i == 0;
            FiltersForm filters = new FiltersForm(false);
            filters.form.sessionID = "state" + i;
            if (react) // the cells' types, as the server gives them, which platformRows gives the platform's grid
                for (GPropertyDraw column : Arrays.asList(filters.price, filters.quantity))
                    column.cellType = column.valueType;
            else // GRID(items) with no custom of its own: the platform's grid draws the rows
                filters.platformRows();
            filters.deliver(true);
            form = filters.controller().controller;
            JavaScriptObject state = (JavaScriptObject) call(form, "state");
            assertEquals("{}", jsonStringify(field(state, "trees")));
            JavaScriptObject items = field(field(state, "groups"), "items");
            rows[i] = jsonStringify(field(items, "rows"));
            columns[i] = jsonStringify(field(items, "properties"));
            // each row named by its key and by the values of its objects, which a server call takes for their parameters
            assertTrue(rows[i], rows[i].startsWith("[{\"key\":1,\"objectValues\":{\"item\":1},\"current\":true,\"cells\":{\"price\":{\"value\":5"));
            assertTrue(rows[i], rows[i].contains("{\"key\":2,\"objectValues\":{\"item\":2},\"cells\":{\"price\":{\"value\":7"));
            assertEquals("2", jsonStringify(field(items, "rowCount")));
            assertEquals(react ? null : "\"grid\"", jsonStringify(field(items, "listView"))); // no view to switch where React draws the rows
            userFilters[i] = jsonStringify(field(items, "filter")) + jsonStringify(field(items, "filterProperties"));
            assertTrue(userFilters[i], userFilters[i].startsWith("{\"price\":{\"caption\":") && userFilters[i].contains("},\"quantity\":{")
                    && !userFilters[i].contains("\"active\":true") && userFilters[i].contains("{\"property\":\"price\","));
            assertEquals("[false,false,false]", jsonStringify(parse("[" + jsonStringify(field(items, "filtersManual")) + ","
                    + jsonStringify(field(items, "filtersPending")) + "," + jsonStringify(field(items, "updatePending")) + "]")));
            assertEquals("{}", jsonStringify(field(state, "filterGroups"))); // none of the form level
            // a window of the rows, the current row given all the same
            JavaScriptObject window = field(field((JavaScriptObject) call(form, "state", parse("{\"groups\": [\"items\"], \"offset\": 1, \"count\": 1}")), "groups"), "items");
            assertEquals(rows[i], "[" + jsonStringify(field(window, "current")) + "," + jsonStringify(field(window, "rows")).substring(1));
        }
        assertEquals(rows[0], rows[1]);
        assertEquals(columns[0], columns[1]);
        assertEquals(userFilters[0], userFilters[1]);
        JavaScriptObject controller = form; // a filter is read before anything is written of the rows, whoever draws them
        assertTrue(refusalOf(() -> call(controller, "state", parse("{\"rows\": 1}"))).contains("controller.form.state(): unknown field 'rows'; the filter has groups, offset, count"));
        assertTrue(refusalOf(() -> call(controller, "state", parse("{\"groups\": [\"nope\"]}"))).contains("controller.form.state(): unknown object group 'nope'"));
        assertTrue(refusalOf(() -> call(controller, "state", parse("{\"count\": 1.5}"))).contains("controller.form.state(): 'count' must be a whole number, 0 or more"));
    }

    // THE STATE HAS WHAT A REACT VIEW IS GIVEN of a group - its rows and its columns, its user filters and what a
    // condition can be on, a FILTER with its condition, its filter controls, its filter group and its toolbar, each part
    // where a view draws it -, and says no more: every field of each view's node is the state's, under the state's name,
    // with the same value, and every field of the state's is a view's, but what one of them leaves out, for the reason
    // said (drift) - so what either is given anew is the other's too, or said not to be -, and each of those parts is
    // drawn, so none is let through for want of a view that draws it
    public void testTheStateHasWhatAReactViewIsGiven() {
        FiltersForm filters = new FiltersForm(true);
        filters.partsInBoard();
        for (GPropertyDraw column : Arrays.asList(filters.price, filters.quantity)) // as the server gives them
            column.cellType = column.valueType;
        filters.quantity.echoSymbols = true; // a fact of the property the agent reads too
        filters.deliver(true);
        GFormController controller = filters.controller();
        filters.change(controller, "price", 5.0); // a FILTER with a condition: its value, and the list of conditions
        JavaScriptObject state = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items");
        JavaScriptObject nodes = viewNodes(controller, filters.group.grid, filters.view(controller));
        // what the views draw, as the fixture makes it, so that nothing is left out by both sides at once: the two
        // columns, in two rows with a cell of each, and the FILTER of price with its condition
        assertEquals("[[\"price\",\"quantity\"],2,true,true]", drawn(nodes));
        JavaScriptObject row = GwtClientUtils.jsArrayGet(field(GwtClientUtils.jsArrayGet(nodes, 0), "list"), 0);
        assertEquals("2", jsonStringify(field(field(row, "quantity"), "value"))); // a view is given a password, which it draws
        assertEquals("", drift(state, nodes,
                "list,viewFilters,orders,orderProperties,filter,filters,filterProperties,filtersManual,filtersPending,filterControlsVisible,manual,updatePending,listView,listViews,stock"));
    }
    // the form's state says which entry of its group a property's is, as a React view's entry says it - a column of
    // the group's rows here -; an action's says it is one, with no kind of a value, as it has none, but the kind of the
    // value its change asks for (an action's INPUT), which the agent's call gives it, and the question its change asks
    // first, the message itself; a property whose value the platform shows as echo symbols (a password) says so
    public void testTheStateSaysWhatAnEntryIsAndWhatAnActionsChangeTakes() {
        ColumnsForm columns = new ColumnsForm("a", "run");
        columns.property("a").echoSymbols = true;
        GPropertyDraw run = columns.property("run");
        run.valueType = run.cellType = GActionType.instance;
        run.hasChangeAction = true;
        run.externalChangeType = new GStringType(GExtInt.UNLIMITED, false, false);
        run.askConfirm = true;
        run.askConfirmMessage = "Run it?";
        JavaScriptObject properties = field(field(field((JavaScriptObject) call(columns.controller.controller, "state"), "groups"), "r"), "properties");
        assertEquals("\"column\"", jsonStringify(field(field(properties, "a"), "kind")));
        assertNull(jsonStringify(field(field(properties, "a"), "askConfirm"))); // asks nothing: says nothing
        assertEquals("true", jsonStringify(field(field(properties, "a"), "echoSymbols")));
        JavaScriptObject entry = field(properties, "run");
        assertNull(jsonStringify(field(entry, "echoSymbols")));
        assertEquals("\"column\"", jsonStringify(field(entry, "kind")));
        assertEquals("true", jsonStringify(field(entry, "action")));
        assertNull(jsonStringify(field(entry, "type")));
        assertEquals("\"exec\"", jsonStringify(field(entry, "change")));
        assertEquals("\"string\"", jsonStringify(field(entry, "changeType")));
        assertEquals("\"Run it?\"", jsonStringify(field(entry, "askConfirm")));
        assertNull(jsonStringify(field(entry, "askConfirmMessage")));
    }
    // ... and gives no value of such a property, which the user does not see either, in no cell of it - of a row, of the
    // panel, of a column of COLUMNS -, while its neighbours have theirs; a change of it is sent all the same
    public void testTheStateGivesNoValueOfAPassword() {
        FiltersForm filters = new FiltersForm(false);
        filters.form.sessionID = "echoSymbols" + (++changesForms);
        filters.inColumns(false);
        filters.platformRows();
        for (GPropertyDraw password : Arrays.asList(filters.quantity, filters.perKind, filters.limit)) {
            password.echoSymbols = true;
            password.hasChangeAction = true;
            password.asyncExecMap = Collections.emptyMap();
            password.externalChangeType = GIntegerType.instance;
        }
        filters.deliver(true);
        ChangeServer edits = new ChangeServer(filters.controller(), filters.quantity);
        server = edits;
        GFormController controller = edits.controller;
        filters.deliverColumns(controller);
        DataGrid.flushUpdateDOM(); // the platform's table draws its cells, which a change says it waits in
        JavaScriptObject items = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items");
        JavaScriptObject cells = field(GwtClientUtils.jsArrayGet(field(items, "rows"), 0), "cells"), properties = field(items, "properties");
        assertEquals("5", jsonStringify(field(field(cells, "price"), "value")));
        JavaScriptObject[] passwords = {field(cells, "quantity"), field(field(cells, "perKind"), "7"),
                GwtClientUtils.jsArrayGet(field(field(properties, "limit"), "columns"), 0)};
        for (JavaScriptObject cell : passwords) {
            assertNotNull(cell);
            assertFalse(jsonStringify(cell), GwtClientUtils.hasOwnField(cell, "value"));
        }
        for (String name : new String[] {"quantity", "perKind", "limit"})
            assertEquals(name, "true", jsonStringify(field(field(properties, name), "echoSymbols")));

        call(controller.controller, "changeProperty", "items.quantity", parse("9"));
        assertEquals(1, edits.actions.size());
        assertCellChange(edits.actions.get(0), filters.quantity, GGroupObjectValue.getFullKey(new GGroupObjectValue(filters.group.ID, 1),
                new GGroupObjectValue(filters.columnKinds.ID, 7)), 9); // the other groups' current objects go with it
    }
    // the form's state lists what a sorting or a condition can be on - and the sortings and the conditions - as a React
    // view's lists do, on the properties those lists name (GReactFormData.hasListName): one whose integration name has a
    // dot too, which no entry of the state's has - the classic changeProperty splits a name there -, but none whose name
    // its group carries twice, which no list names
    public void testTheStateListsWhatAReactViewsListsName() {
        ColumnsForm columns = new ColumnsForm("plain", "dotted", "twice", "twiceToo");
        columns.property("dotted").integrationSID = "with.dot";
        columns.property("twiceToo").integrationSID = "twice";
        JavaScriptObject group = field(field((JavaScriptObject) call(columns.controller.controller, "state"), "groups"), "r");
        for (String list : new String[] {"orderProperties", "filterProperties"}) {
            String listed = jsonStringify(field(group, list));
            assertTrue(list + ": " + listed, listed.contains("\"property\":\"plain\"") && listed.contains("\"property\":\"with.dot\"")
                    && !listed.contains("\"property\":\"twice\""));
        }
        JavaScriptObject properties = field(group, "properties");
        assertNotNull(jsonStringify(field(properties, "plain")));
        assertNull(jsonStringify(field(properties, "with.dot")));
        assertNull(jsonStringify(field(properties, "twice")));
    }
    // ... and a tree's name what its calls read back, each property with its group: TREE t (i, i.u), the second a group
    // of several objects, named by their names joined with dots, the first named as one of them is. i.u.x is x of the
    // group i.u, for the lists, their calls and the call of its FILTER alike, and u.x of the group i, whose name would
    // be the same, is in no list
    public void testATreesListsNameWhatItsCallsReadBack() {
        GFormController controller = catalogTree(form -> {
            GPropertyDraw name = form.propertyDraws.get(0), x = form.propertyDraws.get(1);
            name.groupObject.sID = "i"; x.groupObject.sID = "i.u";
            x.integrationSID = "x";
            GPropertyDraw dotted = column(form, 21, "u.x", name.groupObject);
            dotted.cellType = dotted.valueType;
            filterIn(35, x, form.mainContainer, x.groupObject.parent);
        });
        GPropertyDraw x = controller.getForm().propertyDraws.get(1);
        JavaScriptObject form = controller.controller;
        for (String list : new String[] {"orderProperties", "filterProperties"}) {
            String listed = jsonStringify(field(treeState(form), list));
            assertEquals(listed, 3, listed.split("\"property\":").length); // two of them
            assertTrue(listed, listed.contains("\"property\":\"i.catName\"") && listed.contains("\"property\":\"i.u.x\""));
        }

        String orders = "[{\"property\":\"i.catName\",\"desc\":false},{\"property\":\"i.u.x\",\"desc\":true}]";
        call(form, "changeOrders", "t", parse(orders));
        assertEquals(Boolean.FALSE, controller.getUserOrdersController(x.groupObject).getDirection(new Column(x, GGroupObjectValue.EMPTY)));
        assertEquals(orders, jsonStringify(field(treeState(form), "orders")));
        call(form, "changeOrders", "t", field(treeState(form), "orders")); // and as the state gives them
        assertEquals(orders, jsonStringify(field(treeState(form), "orders")));

        call(form, "changeFilters", "t", parse("[{\"property\": \"i.u.x\", \"compare\": \">\", \"value\": 6}]"));
        call(form, "changeFilters", "t", field(treeState(form), "filters"));
        String filters = jsonStringify(field(treeState(form), "filters"));
        assertTrue(filters, filters.startsWith("[{\"property\":\"i.u.x\",\"compare\":\">\",\"value\":6,"));
        call(form, "changeFilter", "i.u.x", 4.0);
        filters = jsonStringify(field(treeState(form), "filters"));
        assertTrue(filters, filters.contains("\"property\":\"i.u.x\"") && filters.contains("\"value\":4,"));
    }
    private static JavaScriptObject treeState(JavaScriptObject form) {
        return field(field((JavaScriptObject) call(form, "state"), "trees"), "t");
    }
    // A PROPERTY GROUPED IN COLUMNS is in the state by column, as the form's controllers of it have it, whoever draws
    // it: its entry lists the columns the form has of it - each named as a row is, by its key and its objects' values,
    // and `hidden` where its SHOWIF hides it -, each with what is read by the column, of a panel one its value too; a
    // row carries a cell of a list one per column, by the column's key, a hidden column's with no value.
    // The same where React draws the rows and the panel property, and where the platform does
    public void testAPropertyInColumnsIsInTheStateByColumnWhoeverDrawsIt() {
        String[] perKinds = new String[2], limits = new String[2], rows = new String[2];
        for (int i = 0; i < 2; i++) {
            boolean react = i == 0;
            FiltersForm filters = new FiltersForm(false);
            filters.form.sessionID = "stateColumns" + i;
            filters.inColumns(react);
            if (react)
                for (GPropertyDraw column : Arrays.asList(filters.price, filters.quantity))
                    column.cellType = column.valueType;
            else
                filters.platformRows();
            filters.deliver(true);
            GFormController controller = filters.controller();
            filters.deliverColumns(controller);
            JavaScriptObject items = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items");
            perKinds[i] = jsonStringify(field(field(items, "properties"), "perKind"));
            limits[i] = jsonStringify(field(field(items, "properties"), "limit"));
            rows[i] = jsonStringify(field(items, "rows"));
            // the values held back said once, by the entry, as the captions are said by each column - of a panel one by
            // each column too, whose value it is, as a row's cells say it below
            assertTrue(perKinds[i], perKinds[i].startsWith("{\"pending\":true,\"columns\":[{\"key\":7,\"objectValues\":{\"kinds\":7},")
                    && perKinds[i].contains("\"caption\":\"Kind 7\"") && perKinds[i].contains("},{\"key\":8,\"objectValues\":{\"kinds\":8},\"hidden\":true,")
                    && perKinds[i].contains("\"caption\":\"Kind 8\"") && perKinds[i].indexOf("\"pending\"") == perKinds[i].lastIndexOf("\"pending\"")
                    && perKinds[i].contains("\"type\":\"number\""));
            assertTrue(limits[i], limits[i].startsWith("{\"pending\":true,\"columns\":[{\"key\":7,\"objectValues\":{\"kinds\":7},\"value\":7,")
                    && limits[i].contains("\"background\":\"#00ff00\"") && limits[i].contains("\"caption\":\"Kind 7\"")
                    && limits[i].contains("},{\"key\":8,\"objectValues\":{\"kinds\":8},\"hidden\":true,") && !limits[i].contains("\"value\":8")
                    && limits[i].contains("\"value\":7,\"pending\":true,") && limits[i].contains("\"hidden\":true,\"pending\":true,"));
            assertTrue(rows[i], rows[i].contains("\"perKind\":{\"7\":{\"value\":107,\"pending\":true") && rows[i].contains("\"7\":{\"value\":207,\"pending\":true,\"background\":\"#ff0000\"")
                    && rows[i].contains("},\"8\":{") && !rows[i].contains("\"8\":{\"value\""));

            // ... and of one the form drops every column is hidden, whatever its SHOWIF last said of it
            GFormChanges dropped = new GFormChanges();
            dropped.dropProperties.addAll(Arrays.asList(filters.perKind, filters.limit));
            controller.applyRemoteChanges(dropped, 1);
            items = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items");
            for (String name : new String[] {"perKind", "limit"})
                assertEquals(name + (react ? " (React)" : ""), "[true,true,true]", hiddenOf(field(field(items, "properties"), name)));
        }
        assertEquals(perKinds[0], perKinds[1]);
        assertEquals(limits[0], limits[1]);
        assertEquals(rows[0], rows[1]);
    }
    // whether an entry is hidden, and each of its columns
    private static native String hiddenOf(JavaScriptObject entry) /*-{
        return JSON.stringify([entry].concat(entry.columns).map(function (item) { return item.hidden === true; }));
    }-*/;
    // ... and its orderProperties and filterProperties list the table's columns of a property grouped in COLUMNS - those
    // a SHOWIF hides in filterProperties alone, `columns` in place of `caption` -, each `{key, objectValues, caption}` in
    // JSON, and the live caption of a plain property, whoever draws the property
    public void testTheStateListsAColumnsPropertysShownColumnsAndLiveCaptions() {
        String[] orders = new String[2], filtersList = new String[2];
        for (int i = 0; i < 2; i++) {
            boolean react = i == 0;
            FiltersForm filters = new FiltersForm(false);
            filters.form.sessionID = "stateColumnsLists" + i;
            filters.inColumns(react);
            filters.price.caption = "Price";
            filters.price.hasDynamicCaption = true;
            attributeReaders(filters.price, filters.group.ID);
            if (react)
                for (GPropertyDraw column : Arrays.asList(filters.price, filters.quantity))
                    column.cellType = column.valueType;
            else
                filters.platformRows();
            filters.deliver(true);
            GFormController controller = filters.controller();
            filters.deliverColumns(controller);
            GFormChanges priceCaption = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> captions = new NativeHashMap<>();
            captions.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live price"));
            priceCaption.properties.put(filters.price.captionReader, captions);
            controller.applyRemoteChanges(priceCaption, 2);

            JavaScriptObject items = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items");
            orders[i] = jsonStringify(field(items, "orderProperties"));
            filtersList[i] = jsonStringify(field(items, "filterProperties"));
            for (String list : new String[] {"orderProperties", "filterProperties"}) {
                JavaScriptObject properties = field(items, list);
                JavaScriptObject perKind = findByProperty(properties, "perKind");
                JavaScriptObject price = findByProperty(properties, "price");
                assertFalse(list, own(perKind, "caption"));
                assertEquals(list, tableColumns(list), jsonStringify(field(perKind, "columns")));
                assertEquals(list, "\"Live price\"", jsonStringify(field(price, "caption")));
                assertFalse(list, own(price, "columns"));
            }
        }
        assertEquals(orders[0], orders[1]);
        assertEquals(filtersList[0], filtersList[1]);
    }
    // a group's React CUSTOM view built at form opening or switched to at runtime starts from design captions and empty
    // `columns` (matching its own fresh entries), updates as the server delivers to it, and stops receiving updates once
    // switched back to GRID
    public void testReactCustomListsShownColumnsAtFormOpeningAndOnRuntimeSwitch() {
        JavaScriptObject restore = installReactView("ReactCards");
        try {
            // form opening in CUSTOM: starts from design captions and empty columns until the first delivery arrives
            FiltersForm opening = new FiltersForm(false);
            opening.form.sessionID = "reactCustomOpening";
            opening.inColumns(false);
            opening.platformRows();
            opening.group.listViewType = GListViewType.CUSTOM;
            opening.group.customRenderFunction = "ReactCards";
            opening.price.caption = "Price";
            opening.price.hasDynamicCaption = true;
            attributeReaders(opening.price, opening.group.ID);
            opening.deliver(true);
            GFormController openController = opening.controller();
            dispatchApart(openController);
            JavaScriptObject openProperties = field(reactCustomData(openController, opening.group.grid), "orderProperties");
            assertEquals("\"Price\"", jsonStringify(field(findByProperty(openProperties, "price"), "caption")));
            assertEquals("[]", jsonStringify(field(findByProperty(openProperties, "perKind"), "columns")));

            opening.deliverColumns(openController);
            GFormChanges openCaption = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> openCaptions = new NativeHashMap<>();
            openCaptions.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live price"));
            openCaption.properties.put(opening.price.captionReader, openCaptions);
            openController.applyRemoteChanges(openCaption, 2);
            openProperties = field(reactCustomData(openController, opening.group.grid), "orderProperties");
            assertEquals("\"Live price\"", jsonStringify(field(findByProperty(openProperties, "price"), "caption")));
            assertEquals("[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"}]",
                    withoutObjects(field(findByProperty(openProperties, "perKind"), "columns")));

            // runtime switch from GRID to CUSTOM: starts static/empty until the server's forceRefresh delivers to the new view
            FiltersForm runtime = new FiltersForm(false);
            runtime.form.sessionID = "reactCustomRuntime";
            runtime.inColumns(false);
            runtime.platformRows();
            runtime.group.customRenderFunction = "ReactCards";
            runtime.price.caption = "Price";
            runtime.price.hasDynamicCaption = true;
            attributeReaders(runtime.price, runtime.group.ID);
            runtime.deliver(true);
            GFormController controller = runtime.controller();
            dispatchApart(controller);
            runtime.deliverColumns(controller);

            GListViewController views = (GListViewController) tableController(controller, runtime.group.grid);
            long[] switched = new long[1];
            views.changeListView(GListViewType.CUSTOM, requestIndex -> switched[0] = requestIndex);
            Object customView = tableView(controller, runtime.group.grid);
            JavaScriptObject initial = field(reactCustomData(customView), "orderProperties");
            assertEquals("\"Price\"", jsonStringify(field(findByProperty(initial, "price"), "caption")));
            assertEquals("[]", jsonStringify(field(findByProperty(initial, "perKind"), "columns")));

            // a delta older than the switch reaches the entries of the new view, and its list says their columns
            GFormChanges older = new GFormChanges();
            older.properties.put(runtime.perKind, new NativeHashMap<>());
            controller.applyRemoteChanges(older, (int) switched[0] - 1);
            JavaScriptObject early = reactCustomData(customView);
            String entryColumns = withoutObjects(field(field(early, "perKind"), "columns"));
            assertTrue(entryColumns, entryColumns.contains("\"key\":8"));
            assertEquals("[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"perKind\"},{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"perKind\"}]",
                    withoutObjects(field(findByProperty(field(early, "orderProperties"), "perKind"), "columns")));

            runtime.deliverColumns(controller);
            GFormChanges liveCaption = new GFormChanges(); // ... the price's values too, which the view is new to
            NativeHashMap<GGroupObjectValue, PValue> captions = new NativeHashMap<>(), prices = new NativeHashMap<>();
            captions.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live price"));
            prices.put(new GGroupObjectValue(runtime.group.ID, 1), PValue.getPValue(5));
            liveCaption.properties.put(runtime.price, prices);
            liveCaption.properties.put(runtime.price.captionReader, captions);
            controller.applyRemoteChanges(liveCaption, 2);
            JavaScriptObject replaced = reactCustomData(customView);
            JavaScriptObject properties = field(replaced, "orderProperties");
            assertEquals("\"Live price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
            assertEquals("[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"}]",
                    withoutObjects(field(findByProperty(properties, "perKind"), "columns")));

            // switching back to GRID drops the replaced GReactCustom view so later deltas do not touch it
            views.changeListView(GListViewType.GRID, requestIndex -> {});
            GFormChanges afterSwitch = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> afterCaptions = new NativeHashMap<>();
            afterCaptions.put(GGroupObjectValue.EMPTY, PValue.getPValue("After switch"));
            afterSwitch.properties.put(runtime.price.captionReader, afterCaptions);
            controller.applyRemoteChanges(afterSwitch, 3);
            assertSame(replaced, reactCustomData(customView));
        } finally {
            GwtClientUtils.call(restore);
        }
    }
    // a platform-drawn grid's list properties stay live in a separate React view's filterProperties and orderProperties:
    // COLUMNS properties list their shown columns (following delivery, SHOWIF, HEADER and drop, reading the view's own
    // column keys rather than optimistically mutated currentGridObjects), HEADER captions on plain properties follow,
    // panel properties drawn by the platform outside React stay static, and unchanged deltas preserve array identity
    public void testPlatformGridListPropertiesUpdateInReactFiltersAndOrders() {
        FiltersForm filters = new FiltersForm(false);
        filters.form.sessionID = "platformGridListProperties";
        filters.inColumns(false);
        filters.platformRows();
        filters.boxInBoard();
        filters.ordersInBoard();
        filters.price.caption = "Price";
        filters.price.hasDynamicCaption = true;
        attributeReaders(filters.price, filters.group.ID);
        filters.deliver(true);
        GFormController controller = filters.controller();

        JavaScriptObject items = field(published(filters.view(controller)), "items");
        JavaScriptObject ordersBefore = field(items, "orders");
        String[] lists = {"filterProperties", "orderProperties"};
        for (String list : lists) {
            JavaScriptObject properties = field(items, list);
            assertEquals(list, "\"Price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
            assertEquals(list, "[]", withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            assertEquals(list, "[]", withoutObjects(field(findByProperty(properties, "limit"), "columns")));
        }

        // first delivery: perKind lists column 7, and 8, hidden by SHOWIF, to filter by alone; platform panel property limit
        // stays static
        filters.deliverColumns(controller);
        items = field(published(filters.view(controller)), "items");
        assertSame(ordersBefore, field(items, "orders"));
        for (String list : lists) {
            JavaScriptObject properties = field(items, list);
            JavaScriptObject perKind = findByProperty(properties, "perKind");
            assertFalse(list, own(perKind, "caption"));
            assertEquals(list, tableColumns(list), withoutObjects(field(perKind, "columns")));
            assertEquals(list, "[]", withoutObjects(field(findByProperty(properties, "limit"), "columns")));
        }

        // SHOWIF only: column 8 becomes shown in both lists
        GGroupObjectValue one = new GGroupObjectValue(filters.group.ID, 1),
                seven = new GGroupObjectValue(filters.columnKinds.ID, 7),
                eight = new GGroupObjectValue(filters.columnKinds.ID, 8),
                nine = new GGroupObjectValue(filters.columnKinds.ID, 9);
        GFormChanges showEight = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> showIfs = new NativeHashMap<>();
        showIfs.put(seven, PValue.getPValue(true));
        showIfs.put(eight, PValue.getPValue(true));
        showEight.properties.put(filters.perKind.showIfReader, showIfs);
        controller.applyRemoteChanges(showEight, 2);
        items = field(published(filters.view(controller)), "items");
        String bothKinds = "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8\"}]";
        for (String list : lists)
            assertEquals(list, bothKinds, withoutObjects(field(findByProperty(field(items, list), "perKind"), "columns")));

        // HEADER captions on a plain list property and on a COLUMNS column update both lists
        GFormChanges captionsDelta = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> priceCaptions = new NativeHashMap<>();
        priceCaptions.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live price"));
        captionsDelta.properties.put(filters.price.captionReader, priceCaptions);
        NativeHashMap<GGroupObjectValue, PValue> perKindCaptions = new NativeHashMap<>();
        perKindCaptions.put(seven, PValue.getPValue("Kind 7 live"));
        perKindCaptions.put(eight, PValue.getPValue("Kind 8"));
        captionsDelta.properties.put(filters.perKind.captionReader, perKindCaptions);
        controller.applyRemoteChanges(captionsDelta, 3);
        items = field(published(filters.view(controller)), "items");
        String bothLive = "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7 live\"},{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8\"}]";
        for (String list : lists) {
            JavaScriptObject properties = field(items, list);
            assertEquals(list, "\"Live price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
            assertEquals(list, bothLive, withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
        }

        // an optimistic remove on the column group mutates currentGridObjects in place, yet a delta on items keeps
        // both columns because the list reads the table's own columns rather than currentGridObjects
        controller.getGroupController(filters.columnKinds).modifyGroupObject(eight, false, -1);
        assertEquals(Collections.singletonList(seven), controller.getColumnKeys(filters.perKind));
        GFormChanges priceAgain = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> priceCaptions2 = new NativeHashMap<>();
        priceCaptions2.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live price 2"));
        priceAgain.properties.put(filters.price.captionReader, priceCaptions2);
        controller.applyRemoteChanges(priceAgain, 4);
        items = field(published(filters.view(controller)), "items");
        for (String list : lists) {
            JavaScriptObject properties = field(items, list);
            assertEquals(list, "\"Live price 2\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
            assertEquals(list, bothLive, withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
        }
        controller.getGroupController(filters.columnKinds).modifyGroupObject(eight, true, 1);

        // a partial cell delivery and an empty delta leave both list property arrays and orders identical
        JavaScriptObject filtersBeforeUnchanged = field(items, "filterProperties");
        JavaScriptObject ordersPropsBeforeUnchanged = field(items, "orderProperties");
        GFormChanges partial = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> cell = new NativeHashMap<>();
        cell.put(GGroupObjectValue.getFullKey(one, seven), PValue.getPValue(999));
        partial.properties.put(filters.perKind, cell);
        partial.updateProperties.add(filters.perKind);
        controller.applyRemoteChanges(partial, 5);
        controller.applyRemoteChanges(new GFormChanges(), 6);
        items = field(published(filters.view(controller)), "items");
        assertSame(filtersBeforeUnchanged, field(items, "filterProperties"));
        assertSame(ordersPropsBeforeUnchanged, field(items, "orderProperties"));
        assertSame(ordersBefore, field(items, "orders"));

        // dropProperties clears perKind's columns; a whole delivery with a new column key restores and extends them
        GFormChanges drop = new GFormChanges();
        drop.dropProperties.add(filters.perKind);
        controller.applyRemoteChanges(drop, 7);
        items = field(published(filters.view(controller)), "items");
        for (String list : lists)
            assertEquals(list, "[]", withoutObjects(field(findByProperty(field(items, list), "perKind"), "columns")));

        GFormChanges restore = new GFormChanges();
        restore.gridObjects.put(filters.columnKinds, new ArrayList<>(Arrays.asList(seven, eight, nine)));
        NativeHashMap<GGroupObjectValue, PValue> restoredValues = new NativeHashMap<>();
        restoredValues.put(GGroupObjectValue.getFullKey(one, seven), PValue.getPValue(107));
        restoredValues.put(GGroupObjectValue.getFullKey(one, eight), PValue.getPValue(108));
        restoredValues.put(GGroupObjectValue.getFullKey(one, nine), PValue.getPValue(109));
        restore.properties.put(filters.perKind, restoredValues);
        NativeHashMap<GGroupObjectValue, PValue> threeShowIfs = new NativeHashMap<>();
        threeShowIfs.put(seven, PValue.getPValue(true));
        threeShowIfs.put(eight, PValue.getPValue(true));
        threeShowIfs.put(nine, PValue.getPValue(true));
        restore.properties.put(filters.perKind.showIfReader, threeShowIfs);
        NativeHashMap<GGroupObjectValue, PValue> threeCaptions = new NativeHashMap<>();
        threeCaptions.put(seven, PValue.getPValue("Kind 7"));
        threeCaptions.put(eight, PValue.getPValue("Kind 8"));
        threeCaptions.put(nine, PValue.getPValue("Kind 9"));
        restore.properties.put(filters.perKind.captionReader, threeCaptions);
        controller.applyRemoteChanges(restore, 8);
        items = field(published(filters.view(controller)), "items");
        String threeKinds = "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8\"},{\"key\":9,\"objectValues\":{\"kinds\":9},\"caption\":\"Kind 9\"}]";
        for (String list : lists)
            assertEquals(list, threeKinds, withoutObjects(field(findByProperty(field(items, list), "perKind"), "columns")));
    }
    // ... and when the platform grid shows a group's React CUSTOM (GReactCustom), a separate React FILTERS / ORDERS
    // view reads its columns and captions through GReactCustom, from the rows of its own part
    public void testPlatformGridListPropertiesOverReactCustomReadGroupViewEntries() {
        JavaScriptObject restore = installReactView("ReactCards");
        try {
            FiltersForm filters = new FiltersForm(false);
            filters.form.sessionID = "platformCustomListProperties";
            filters.inColumns(false);
            filters.platformRows();
            filters.boxInBoard();
            filters.ordersInBoard();
            filters.group.listViewType = GListViewType.CUSTOM;
            filters.group.customRenderFunction = "ReactCards";
            filters.price.caption = "Price";
            filters.price.hasDynamicCaption = true;
            attributeReaders(filters.price, filters.group.ID);
            filters.deliver(true);
            GFormController controller = filters.controller();

            filters.deliverColumns(controller);
            GGroupObjectValue seven = new GGroupObjectValue(filters.columnKinds.ID, 7),
                    eight = new GGroupObjectValue(filters.columnKinds.ID, 8);
            JavaScriptObject items = field(published(filters.view(controller)), "items");
            String[] lists = {"filterProperties", "orderProperties"};
            for (String list : lists) {
                assertEquals(list, tableColumns(list), withoutObjects(field(findByProperty(field(items, list), "perKind"), "columns")));
                assertEquals(list, "[]", withoutObjects(field(findByProperty(field(items, list), "limit"), "columns")));
            }

            GFormChanges showEight = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> showIfs = new NativeHashMap<>();
            showIfs.put(seven, PValue.getPValue(true));
            showIfs.put(eight, PValue.getPValue(true));
            showEight.properties.put(filters.perKind.showIfReader, showIfs);
            NativeHashMap<GGroupObjectValue, PValue> priceCaptions = new NativeHashMap<>();
            priceCaptions.put(GGroupObjectValue.EMPTY, PValue.getPValue("Card price"));
            showEight.properties.put(filters.price.captionReader, priceCaptions);
            controller.applyRemoteChanges(showEight, 2);
            items = field(published(filters.view(controller)), "items");
            for (String list : lists) {
                JavaScriptObject properties = field(items, list);
                assertEquals(list, "\"Card price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
                assertEquals(list, "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8\"}]",
                        withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            }

            GFormChanges drop = new GFormChanges();
            drop.dropProperties.add(filters.perKind);
            controller.applyRemoteChanges(drop, 3);
            items = field(published(filters.view(controller)), "items");
            for (String list : lists)
                assertEquals(list, "[]", withoutObjects(field(findByProperty(field(items, list), "perKind"), "columns")));
        } finally {
            GwtClientUtils.call(restore);
        }
    }
    // a platform-drawn tree's HEADER captions across upper and lower groups stay live in a React view's
    // filterProperties and orderProperties, keeping array identity on unchanged deltas
    public void testPlatformTreeListPropertiesTrackHeaderCaptionsInReactFiltersAndOrders() {
        GContainer[] controls = new GContainer[1];
        GFormController controller = catalogTree(form -> {
            form.sessionID = "platformTreeListProperties";
            GGroupObject cat = form.groupObjects.get(0), item = form.groupObjects.get(1);
            GTreeGroup tree = cat.parent;
            controls[0] = container(50, "controls", form.mainContainer);
            controls[0].custom = "TreeControls";
            controls[0].react = true;
            tree.filtersContainer.container = controls[0];
            controls[0].children.add(tree.filtersContainer);
            tree.orders.nativeSID = "c" + tree.orders.ID;
            tree.orders.sID = "ORDERS(TREE " + tree.name + ")";
            layout(tree.orders);
            controls[0].add(tree.orders);
            GPropertyDraw catName = form.propertyDraws.get(0), itemName = form.propertyDraws.get(1);
            catName.caption = "Category";
            catName.hasDynamicCaption = true;
            attributeReaders(catName, cat.ID);
            itemName.caption = "Item";
            itemName.hasDynamicCaption = true;
            attributeReaders(itemName, item.ID);
        });
        Object view = controller.getFormLayout().getContainerView(controls[0]);
        JavaScriptObject treeNode = field(published(view), "t");
        String[] lists = {"filterProperties", "orderProperties"};
        for (String list : lists) {
            JavaScriptObject properties = field(treeNode, list);
            assertEquals(list, "\"Category\"", jsonStringify(field(findByProperty(properties, "c.catName"), "caption")));
            assertEquals(list, "\"Item\"", jsonStringify(field(findByProperty(properties, "i.itemName"), "caption")));
        }

        GPropertyDraw catName = controller.getForm().propertyDraws.get(0), itemName = controller.getForm().propertyDraws.get(1);
        GFormChanges liveCaptions = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> catCap = new NativeHashMap<>(), itemCap = new NativeHashMap<>();
        catCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live category"));
        itemCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live item"));
        liveCaptions.properties.put(catName.captionReader, catCap);
        liveCaptions.properties.put(itemName.captionReader, itemCap);
        controller.applyRemoteChanges(liveCaptions, 2);

        treeNode = field(published(view), "t");
        for (String list : lists) {
            JavaScriptObject properties = field(treeNode, list);
            assertEquals(list, "\"Live category\"", jsonStringify(field(findByProperty(properties, "c.catName"), "caption")));
            assertEquals(list, "\"Live item\"", jsonStringify(field(findByProperty(properties, "i.itemName"), "caption")));
        }

        // echoing the same captions and an empty delta leave both list property arrays identical
        JavaScriptObject filtersBefore = field(treeNode, "filterProperties");
        JavaScriptObject ordersBefore = field(treeNode, "orderProperties");
        controller.applyRemoteChanges(liveCaptions, 3);
        controller.applyRemoteChanges(new GFormChanges(), 4);
        treeNode = field(published(view), "t");
        assertSame(filtersBefore, field(treeNode, "filterProperties"));
        assertSame(ordersBefore, field(treeNode, "orderProperties"));
    }
    // on a runtime view switch (GRID -> PIVOT -> CUSTOM -> GRID) over a React FILTERS / ORDERS view listing a COLUMNS
    // and a HEADER property, an older delta arriving after the switch (requestIndex < view.getSetRequestIndex()) does
    // not wipe filterProperties / orderProperties to empty / static; the switch's own answer fills them from the new view
    public void testRuntimeViewSwitchSkipsStaleDeltaBeforeFillingReactListProperties() {
        JavaScriptObject restore = installReactView("ReactCards");
        JavaScriptObject previousDollar = installPivotStub();
        try {
            FiltersForm filters = new FiltersForm(false);
            filters.form.sessionID = "runtimeSwitchListProperties";
            filters.inColumns(false);
            filters.platformRows();
            filters.boxInBoard();
            filters.ordersInBoard();
            filters.group.customRenderFunction = "ReactCards";
            filters.price.caption = "Price";
            filters.price.hasDynamicCaption = true;
            attributeReaders(filters.price, filters.group.ID);
            pivotReady(filters.form);
            filters.deliver(true);
            GFormController controller = filters.controller();
            dispatchApart(controller);

            GGroupObjectValue one = new GGroupObjectValue(filters.group.ID, 1),
                    seven = new GGroupObjectValue(filters.columnKinds.ID, 7),
                    eight = new GGroupObjectValue(filters.columnKinds.ID, 8);
            filters.deliverColumns(controller);
            GFormChanges gridPrice = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> gridPriceCap = new NativeHashMap<>();
            gridPriceCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Grid price"));
            gridPrice.properties.put(filters.price.captionReader, gridPriceCap);
            controller.applyRemoteChanges(gridPrice, 0);

            String[] lists = {"filterProperties", "orderProperties"};
            JavaScriptObject items = field(published(filters.view(controller)), "items");
            for (String list : lists) {
                JavaScriptObject properties = field(items, list);
                assertEquals(list, "\"Grid price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
                assertEquals(list, tableColumns(list), withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            }

            // switch GRID -> PIVOT: an older delta before the switch's answer leaves both lists untouched
            GListViewController views = (GListViewController) tableController(controller, filters.group.grid);
            long[] switchReq = new long[1];
            views.changeListView(GListViewType.PIVOT, requestIndex -> switchReq[0] = requestIndex);
            assertTrue(stateView(controller, filters.group.grid) instanceof GPivot);

            JavaScriptObject filtersBefore = field(items, "filterProperties");
            JavaScriptObject ordersBefore = field(items, "orderProperties");
            controller.applyRemoteChanges(new GFormChanges(), (int) switchReq[0] - 1);
            items = field(published(filters.view(controller)), "items");
            assertSame(filtersBefore, field(items, "filterProperties"));
            assertSame(ordersBefore, field(items, "orderProperties"));
            for (String list : lists) {
                JavaScriptObject properties = field(items, list);
                assertEquals(list, "\"Grid price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
                assertEquals(list, tableColumns(list), withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            }

            // the switch's own answer fills the pivot and updates both lists with its columns
            GFormChanges pivotAnswer = new GFormChanges();
            pivotAnswer.gridObjects.put(filters.group, new ArrayList<>(Collections.singletonList(one)));
            pivotAnswer.objects.put(filters.group, one);
            pivotAnswer.gridObjects.put(filters.columnKinds, new ArrayList<>(Arrays.asList(seven, eight)));
            pivotAnswer.objects.put(filters.columnKinds, seven);
            NativeHashMap<GGroupObjectValue, PValue> pivotValues = new NativeHashMap<>();
            pivotValues.put(GGroupObjectValue.getFullKey(one, seven), PValue.getPValue(107));
            pivotValues.put(GGroupObjectValue.getFullKey(one, eight), PValue.getPValue(108));
            pivotAnswer.properties.put(filters.perKind, pivotValues);
            NativeHashMap<GGroupObjectValue, PValue> bothShowIfs = new NativeHashMap<>();
            bothShowIfs.put(seven, PValue.getPValue(true));
            bothShowIfs.put(eight, PValue.getPValue(true));
            pivotAnswer.properties.put(filters.perKind.showIfReader, bothShowIfs);
            NativeHashMap<GGroupObjectValue, PValue> pivotCaptions = new NativeHashMap<>();
            pivotCaptions.put(seven, PValue.getPValue("Kind 7"));
            pivotCaptions.put(eight, PValue.getPValue("Kind 8"));
            pivotAnswer.properties.put(filters.perKind.captionReader, pivotCaptions);
            NativeHashMap<GGroupObjectValue, PValue> priceVals = new NativeHashMap<>();
            priceVals.put(one, PValue.getPValue(10));
            pivotAnswer.properties.put(filters.price, priceVals);
            NativeHashMap<GGroupObjectValue, PValue> pivotPriceCap = new NativeHashMap<>();
            pivotPriceCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Pivot price"));
            pivotAnswer.properties.put(filters.price.captionReader, pivotPriceCap);
            controller.applyRemoteChanges(pivotAnswer, (int) switchReq[0]);

            items = field(published(filters.view(controller)), "items");
            String bothKinds = "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"},{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8\"}]";
            for (String list : lists) {
                JavaScriptObject properties = field(items, list);
                assertEquals(list, "\"Pivot price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
                assertEquals(list, bothKinds, withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            }

            // switch PIVOT -> CUSTOM (a group's React CUSTOM): an older delta leaves both lists untouched
            views.changeListView(GListViewType.CUSTOM, requestIndex -> switchReq[0] = requestIndex);
            filtersBefore = field(items, "filterProperties");
            ordersBefore = field(items, "orderProperties");
            controller.applyRemoteChanges(new GFormChanges(), (int) switchReq[0] - 1);
            items = field(published(filters.view(controller)), "items");
            assertSame(filtersBefore, field(items, "filterProperties"));
            assertSame(ordersBefore, field(items, "orderProperties"));

            GFormChanges customAnswer = new GFormChanges();
            customAnswer.gridObjects.put(filters.group, new ArrayList<>(Collections.singletonList(one)));
            customAnswer.objects.put(filters.group, one);
            customAnswer.gridObjects.put(filters.columnKinds, new ArrayList<>(Collections.singletonList(eight)));
            customAnswer.objects.put(filters.columnKinds, eight);
            NativeHashMap<GGroupObjectValue, PValue> customValues = new NativeHashMap<>();
            customValues.put(GGroupObjectValue.getFullKey(one, eight), PValue.getPValue(208));
            customAnswer.properties.put(filters.perKind, customValues);
            NativeHashMap<GGroupObjectValue, PValue> eightShown = new NativeHashMap<>();
            eightShown.put(eight, PValue.getPValue(true));
            customAnswer.properties.put(filters.perKind.showIfReader, eightShown);
            NativeHashMap<GGroupObjectValue, PValue> customCaptions = new NativeHashMap<>();
            customCaptions.put(eight, PValue.getPValue("Kind 8 custom"));
            customAnswer.properties.put(filters.perKind.captionReader, customCaptions);
            customAnswer.properties.put(filters.price, priceVals);
            NativeHashMap<GGroupObjectValue, PValue> customPriceCap = new NativeHashMap<>();
            customPriceCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Custom price"));
            customAnswer.properties.put(filters.price.captionReader, customPriceCap);
            controller.applyRemoteChanges(customAnswer, (int) switchReq[0]);

            items = field(published(filters.view(controller)), "items");
            String kind8Custom = "[{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8 custom\"}]";
            for (String list : lists) {
                JavaScriptObject properties = field(items, list);
                assertEquals(list, "\"Custom price\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
                assertEquals(list, kind8Custom, withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            }

            // switch CUSTOM -> GRID: an older delta leaves both lists untouched even if it carries property values
            // (GGridTable has not run updateColumns yet); the switch's own answer fills them
            views.changeListView(GListViewType.GRID, requestIndex -> switchReq[0] = requestIndex);
            filtersBefore = field(items, "filterProperties");
            ordersBefore = field(items, "orderProperties");
            GFormChanges staleGridDelta = new GFormChanges();
            staleGridDelta.properties.put(filters.perKind, customValues);
            controller.applyRemoteChanges(staleGridDelta, (int) switchReq[0] - 1);
            items = field(published(filters.view(controller)), "items");
            assertSame(filtersBefore, field(items, "filterProperties"));
            assertSame(ordersBefore, field(items, "orderProperties"));

            GFormChanges gridAnswer = new GFormChanges();
            gridAnswer.gridObjects.put(filters.group, new ArrayList<>(Collections.singletonList(one)));
            gridAnswer.objects.put(filters.group, one);
            gridAnswer.gridObjects.put(filters.columnKinds, new ArrayList<>(Collections.singletonList(seven)));
            gridAnswer.objects.put(filters.columnKinds, seven);
            NativeHashMap<GGroupObjectValue, PValue> gridValues = new NativeHashMap<>();
            gridValues.put(GGroupObjectValue.getFullKey(one, seven), PValue.getPValue(307));
            gridAnswer.properties.put(filters.perKind, gridValues);
            NativeHashMap<GGroupObjectValue, PValue> sevenShown = new NativeHashMap<>();
            sevenShown.put(seven, PValue.getPValue(true));
            gridAnswer.properties.put(filters.perKind.showIfReader, sevenShown);
            NativeHashMap<GGroupObjectValue, PValue> gridCaptions = new NativeHashMap<>();
            gridCaptions.put(seven, PValue.getPValue("Kind 7 grid"));
            gridAnswer.properties.put(filters.perKind.captionReader, gridCaptions);
            gridAnswer.properties.put(filters.price, priceVals);
            NativeHashMap<GGroupObjectValue, PValue> gridBackCap = new NativeHashMap<>();
            gridBackCap.put(GGroupObjectValue.EMPTY, PValue.getPValue("Grid again"));
            gridAnswer.properties.put(filters.price.captionReader, gridBackCap);
            controller.applyRemoteChanges(gridAnswer, (int) switchReq[0]);

            items = field(published(filters.view(controller)), "items");
            String kind7Grid = "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7 grid\"}]";
            for (String list : lists) {
                JavaScriptObject properties = field(items, list);
                assertEquals(list, "\"Grid again\"", jsonStringify(field(findByProperty(properties, "price"), "caption")));
                assertEquals(list, kind7Grid, withoutObjects(field(findByProperty(properties, "perKind"), "columns")));
            }
        } finally {
            restorePivotStub(previousDollar);
            GwtClientUtils.call(restore);
        }
    }
    // perKind's columns as deliverColumns brings them: 7, and 8, which its SHOWIF hides, to filter by alone
    private static String tableColumns(String list) {
        return "[{\"key\":7,\"objectValues\":{\"kinds\":7},\"caption\":\"Kind 7\"}"
                + ("filterProperties".equals(list) ? ",{\"key\":8,\"objectValues\":{\"kinds\":8},\"caption\":\"Kind 8\"}]" : "]");
    }
    private static void pivotReady(GForm form) {
        for (GPropertyDraw property : form.propertyDraws) {
            if (property.lastReaders == null)
                property.lastReaders = new ArrayList<>();
            if (property.pivotOrderReaders == null)
                property.pivotOrderReaders = new ArrayList<>();
            if (property.showIfReader == null)
                property.showIfReader = new GShowIfReader(property.ID, property.groupObject != null ? property.groupObject.ID : -1);
            if (property.captionReader == null)
                property.captionReader = new GCaptionReader(property.ID, property.groupObject != null ? property.groupObject.ID : -1);
            if (property.propertyFormName == null)
                property.propertyFormName = property.sID;
        }
    }
    private static native JavaScriptObject installPivotStub() /*-{
        var previous = $wnd.$;
        var stub = function (el) {
            return {
                pivotUI: function () {},
                find: function (selector) {
                    return {
                        append: function () {},
                        get: function () { return selector === ".pvtRendererArea" ? el : null; },
                        each: function () {}
                    };
                }
            };
        };
        stub.extend = function () { return {}; };
        stub.pivotUtilities = {
            subtotal_renderers: {},
            plotly_renderers: {},
            SubtotalPivotData: {},
            PivotData: {},
            sortAs: function () { return function () { return 0; }; }
        };
        $wnd.$ = stub;
        return previous;
    }-*/;
    private static native void restorePivotStub(JavaScriptObject previous) /*-{
        if (previous === undefined)
            delete $wnd.$;
        else
            $wnd.$ = previous;
    }-*/;
    private static native void enter(Runnable run) /*-{
        $entry(function () {
            run.@java.lang.Runnable::run()();
        })();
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
    private static JavaScriptObject findByProperty(JavaScriptObject properties, String name) {
        for (int i = 0, size = GwtClientUtils.jsArrayLength(properties); i < size; i++) {
            JavaScriptObject item = GwtClientUtils.jsArrayGet(properties, i);
            if (name.equals(GwtClientUtils.getOwnString(item, "property")))
                return item;
        }
        return null;
    }
    // ... and says what a change of it is, the question it asks first, the kind of value it takes, as of a property not
    // in columns: the page's agent changes it, changeProperty naming its column with it (readClassicProperty)
    public void testTheStateSaysAChangeOfAPropertyInColumns() {
        FiltersForm filters = new FiltersForm(false);
        filters.form.sessionID = "stateColumnsChange";
        filters.inColumns(false);
        filters.platformRows();
        for (GPropertyDraw property : Arrays.asList(filters.perKind, filters.limit, filters.price)) {
            property.hasChangeAction = true;
            property.asyncExecMap = Collections.emptyMap();
            property.externalChangeType = new GStringType(GExtInt.UNLIMITED, false, false);
            property.askConfirm = true;
            property.askConfirmMessage = "Sure?";
        }
        filters.deliver(true);
        GFormController controller = filters.controller();
        filters.deliverColumns(controller);
        JavaScriptObject properties = field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "properties");
        for (String name : new String[] {"price", "perKind", "limit"}) {
            JavaScriptObject property = field(properties, name);
            assertEquals(name, "\"input\"", jsonStringify(field(property, "change")));
            assertEquals(name, "\"Sure?\"", jsonStringify(field(property, "askConfirm")));
            assertEquals(name, "\"string\"", jsonStringify(field(property, "changeType")));
        }
    }
    // the form's changeProperty changes a property grouped in COLUMNS named with its column, {property, column}: the
    // cell of the row given - or of the current one - in that column, named by its key or its objects' values, one its
    // SHOWIF hides too, as a property the form hides is changed; refused, saying why: the name alone of such a property,
    // a column of any other, a column the form has none of, a field it does not know
    public void testChangePropertyChangesAPropertyInColumnsByItsColumn() {
        FiltersForm filters = new FiltersForm(false);
        filters.form.sessionID = "classicColumns" + (++changesForms);
        filters.inColumns(false);
        filters.platformRows();
        for (GPropertyDraw property : Arrays.asList(filters.perKind, filters.limit, filters.price)) {
            property.hasChangeAction = true;
            property.asyncExecMap = Collections.emptyMap();
            property.externalChangeType = GIntegerType.instance;
        }
        filters.deliver(true);
        ChangeServer edits = new ChangeServer(filters.controller(), filters.perKind);
        server = edits;
        GFormController controller = edits.controller;
        filters.deliverColumns(controller); // kinds 7 and 8, 7 the current one, 8 hidden by the SHOWIFs
        DataGrid.flushUpdateDOM(); // the platform's table draws its cells, which a change says it waits in
        JavaScriptObject form = controller.controller;
        GGroupObjectValue one = new GGroupObjectValue(filters.group.ID, 1), two = new GGroupObjectValue(filters.group.ID, 2),
                seven = new GGroupObjectValue(filters.columnKinds.ID, 7), eight = new GGroupObjectValue(filters.columnKinds.ID, 8);

        call(form, "changeProperty", parse("{\"property\": \"items.perKind\", \"column\": 8}"), parse("\"2\""), parse("5"));
        call(form, "changeProperty", parse("{\"property\": \"items.perKind\", \"column\": {\"kinds\": 7}}"), parse("6"));
        call(form, "changeProperty", parse("{\"property\": \"items.limit\", \"column\": \"8\"}"), parse("9"));
        // ... and by its name alone, its row and column as with its group's
        call(form, "changeProperty", parse("{\"property\": \"perKind\", \"column\": 8}"), parse("\"2\""), parse("4"));
        assertEquals(4, edits.actions.size());
        assertCellChange(edits.actions.get(0), filters.perKind, GGroupObjectValue.getFullKey(two, eight), 5);
        assertCellChange(edits.actions.get(1), filters.perKind, GGroupObjectValue.getFullKey(one, seven), 6);
        assertCellChange(edits.actions.get(2), filters.limit, GGroupObjectValue.getFullKey(one, eight), 9);
        assertCellChange(edits.actions.get(3), filters.perKind, GGroupObjectValue.getFullKey(two, eight), 4);

        String prefix = "controller.form.changeProperty('items.perKind'): ";
        assertEquals(prefix + "'perKind' is grouped in columns: name the column - one of its entry's `columns`, its objects handle,"
                + " its key, or its objects' values, {kinds}", refusalOf(() -> call(form, "changeProperty", "items.perKind", parse("5"))));
        assertEquals(prefix + "'perKind' is grouped in columns: that is no column the form shows of it now - one of its entry's"
                + " `columns`, its objects handle, its key, or its objects' values, {kinds}",
                refusalOf(() -> call(form, "changeProperty", parse("{\"property\": \"items.perKind\", \"column\": 9}"), parse("5"))));
        assertEquals(prefix + "unknown field 'colum'; a property has property, column",
                refusalOf(() -> call(form, "changeProperty", parse("{\"property\": \"items.perKind\", \"colum\": 7}"), parse("5"))));
        assertEquals("controller.form.changeProperty('items.price'): 'price' is not grouped in columns, so there is no column to name",
                refusalOf(() -> call(form, "changeProperty", parse("{\"property\": \"items.price\", \"column\": 7}"), parse("\"2\""), parse("5"))));
        assertEquals("controller.form.changeProperty(): takes the name of a property, as a string, or {property, column}",
                refusalOf(() -> call(form, "changeProperty", parse("7"), parse("5"))));
        assertEquals(4, edits.actions.size()); // none of them sent
    }
    // ... a cell's change, as a change of its value sends it: the property, its cell's full key, the value pushed
    private static void assertCellChange(Action<?> action, GPropertyDraw property, GGroupObjectValue fullKey, int value) {
        ExecuteEventAction request = (ExecuteEventAction) action;
        assertEquals(GEditBindingMap.CHANGE, request.actionSID);
        assertEquals(1, request.propertyIds.length);
        assertEquals(property.ID, request.propertyIds[0]);
        assertEquals(fullKey, request.fullKeys[0]);
        assertValue(value, ((GPushAsyncInput) request.pushAsyncResults[0]).result.getPValue());
    }
    // ... and the value of a selection grouped in COLUMNS picks among the options of the column named; in one its SHOWIF
    // hides, whose options are not on the page, it is refused
    public void testChangePropertyPicksInAColumnOfASelectionTheFormShows() {
        FiltersForm filters = new FiltersForm(false);
        filters.form.sessionID = "classicColumnSelect" + (++changesForms);
        filters.inColumns(true);
        GPropertyDraw limit = filters.limit;
        limit.select = new GSelect(false, false, false, true, null); // a pick sends the option's view
        limit.cellType = GJSONType.instance;
        limit.differentValue = true;
        limit.valueType = limit.externalChangeType = new GStringType(GExtInt.UNLIMITED, false, false);
        limit.hasChangeAction = true;
        limit.asyncExecMap = Collections.emptyMap();
        filters.deliver(true);
        ChangeServer edits = new ChangeServer(filters.controller(), limit);
        server = edits;
        GGroupObjectValue seven = new GGroupObjectValue(filters.columnKinds.ID, 7), eight = new GGroupObjectValue(filters.columnKinds.ID, 8),
                nine = new GGroupObjectValue(filters.columnKinds.ID, 9);
        GFormChanges shown = new GFormChanges(); // kinds 7, 8 and 9, 7 the current one, 8 hidden by the SHOWIF
        shown.gridObjects.put(filters.columnKinds, new ArrayList<>(Arrays.asList(seven, eight, nine))); shown.objects.put(filters.columnKinds, seven);
        NativeHashMap<GGroupObjectValue, PValue> options = new NativeHashMap<>(), showIfs = new NativeHashMap<>();
        for (GGroupObjectValue kind : Arrays.asList(seven, eight, nine)) { // each kind with an option of its own
            options.put(kind, PValue.getPValue("[{\"name\": \"none\", \"objects\": {\"level\": 0}, \"selected\": true},"
                    + " {\"name\": \"level " + kind.getValue(0) + "\", \"objects\": {\"level\": " + kind.getValue(0) + "}}]"));
            showIfs.put(kind, kind == eight ? null : PValue.getPValue(true));
        }
        shown.properties.put(limit, options);
        shown.properties.put(limit.showIfReader, showIfs);
        edits.controller.applyRemoteChanges(shown, 1);
        JavaScriptObject form = edits.controller.controller;

        call(form, "changeProperty", parse("{\"property\": \"items.limit\", \"column\": 9}"), "level 9");
        assertEquals(1, edits.actions.size());
        ExecuteEventAction request = (ExecuteEventAction) edits.actions.get(0);
        assertEquals(limit.ID, request.propertyIds[0]);
        assertEquals(GGroupObjectValue.getFullKey(new GGroupObjectValue(filters.group.ID, 1), nine), request.fullKeys[0]);
        assertEquals("level 9", PValue.getStringValue(((GPushAsyncInput) request.pushAsyncResults[0]).result.getPValue()));

        String prefix = "controller.form.changeProperty('items.limit'): ";
        assertEquals(prefix + "'limit' is a selection the form does not show now, so its options are not on the page",
                refusalOf(() -> call(form, "changeProperty", parse("{\"property\": \"items.limit\", \"column\": 8}"), "level 8")));
        assertEquals(prefix + "'limit' has no option \"level 7\" among those the form offers - its filters may leave one out",
                refusalOf(() -> call(form, "changeProperty", parse("{\"property\": \"items.limit\", \"column\": 9}"), "level 7")));
        assertEquals(1, edits.actions.size());
    }
    // ... and of one grouped in COLUMNS of two groups, the first of which the form has no rows of - none got yet, as of a
    // grid not shown, or none at all -, no column, as the server has no cell of it (GPropertyDraw.getColumnKeys): no
    // column on its entry, no cell of it in a row
    public void testTheStateHasNoColumnOfAPropertyWhoseColumnGroupHasNoRows() {
        GForm form = form("columnsPartial");
        GGroupObject d = platformGrid(form, 60, "d"), s = platformGrid(form, 70, "s"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Arrays.asList(d, s));
        attributeReaders(qty, i.ID);
        qty.cellType = qty.valueType;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue s1 = new GGroupObjectValue(70, 1), i1 = new GGroupObjectValue(80, 1);
        GFormChanges shown = new GFormChanges(); // no rows of d
        shown.gridObjects.put(s, new ArrayList<>(Collections.singletonList(s1))); shown.objects.put(s, s1);
        shown.gridObjects.put(i, new ArrayList<>(Collections.singletonList(i1))); shown.objects.put(i, i1);
        NativeHashMap<GGroupObjectValue, PValue> captions = new NativeHashMap<>();
        captions.put(s1, PValue.getPValue("S1"));
        shown.properties.put(qty, new NativeHashMap<>());
        shown.properties.put(qty.captionReader, captions);
        for (boolean got : new boolean[] {false, true}) {
            if (got) // ... the rows of d got: none
                shown.gridObjects.put(d, new ArrayList<>());
            controller.applyRemoteChanges(shown, 1);
            JavaScriptObject items = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "i");
            assertEquals("[]", jsonStringify(field(field(field(items, "properties"), "qty"), "columns")));
            String cell = jsonStringify(field(field(GwtClientUtils.jsArrayGet(field(items, "rows"), 0), "cells"), "qty"));
            assertEquals("{}", cell);
        }
    }
    // ... and it has what a React view is given of it: of each column of its entry, of each cell of a row - with no
    // column hidden, which a view lists none of -, and what a change of it is, which changeProperty makes by its column
    public void testTheStateHasWhatAReactViewIsGivenOfAPropertyInColumns() {
        // (pending, captions, colors delivered: deliverColumns)
        FiltersForm filters = new FiltersForm(false);
        filters.partsInBoard();
        filters.inColumns(true);
        for (GPropertyDraw column : Arrays.asList(filters.price, filters.quantity))
            column.cellType = column.valueType;
        for (GPropertyDraw inColumns : Arrays.asList(filters.perKind, filters.limit)) { // a change, which a view's member
            inColumns.hasChangeAction = true;                                            // makes, and the agent
            inColumns.asyncExecMap = Collections.emptyMap();
            inColumns.externalChangeType = new GStringType(GExtInt.UNLIMITED, false, false); // no kind of its value's
            inColumns.askConfirm = true;
            inColumns.askConfirmMessage = "Sure?";
        }
        filters.deliver(true);
        GFormController controller = filters.controller();
        filters.columnsShown = true;
        filters.deliverColumns(controller);
        JavaScriptObject state = field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items");
        JavaScriptObject nodes = viewNodes(controller, filters.group.grid, filters.view(controller));
        assertEquals("[2,2]", columnsDrawn(nodes));
        assertEquals("[\"input\",\"string\",\"input\",\"string\"]", changesDrawn(nodes));
        assertEquals("", drift(state, nodes, "list"));
    }
    // ... what the views draw of it: the columns of perKind's entry, of limit's
    private static native String columnsDrawn(JavaScriptObject nodes) /*-{
        return JSON.stringify([nodes[0].perKind.columns.length, nodes[1].limit.columns.length]);
    }-*/;
    // ... and what a change of each is, and the kind of the value it takes
    private static native String changesDrawn(JavaScriptObject nodes) /*-{
        var perKind = nodes[0].perKind, limit = nodes[1].limit;
        return JSON.stringify([perKind.change, perKind.changeType, limit.change, limit.changeType]);
    }-*/;

    // the nodes of a group in the views that draw its parts: the rows' view, and the board
    private static native JavaScriptObject viewNodes(GFormController controller, GGrid grid, Object board) /*-{
        var projection = controller.@lsfusion.gwt.client.form.controller.GFormController::reactData;
        var rows = projection.@lsfusion.gwt.client.form.design.view.GReactFormData::views.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(grid);
        var state = board.@lsfusion.gwt.client.form.design.view.ReactContainerView::state;
        return [rows.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items,
                state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items];
    }-*/;
    // ... and what they draw of it: the rows' columns, how many rows, whether each row has a cell of each, whether the
    // board's FILTER of price has a condition
    private static native String drawn(JavaScriptObject nodes) /*-{
        var rows = nodes[0];
        return JSON.stringify([rows.properties, rows.list.length,
                rows.list.every(function (row) { return 'price' in row && 'quantity' in row; }), nodes[1].filter.price.active]);
    }-*/;
    // what each view's node of a group says that the form's state of it does not, and what the state says that no view's
    // node does, one line each - none where they say the same: a node's field under the state's name - its property
    // entries under `properties`, its rows (`list`) under `rows`, a row's cells under `cells`, a filter group under
    // `filterGroups` -, with the same value, of an entry, a row, a cell and a filter group field by field, but what one
    // of them leaves out, for the reason said; and a line for each of the parts named that no view drew
    private static native String drift(JavaScriptObject state, JavaScriptObject nodes, String parts) /*-{
        var nodeOnly = { // what the state leaves out of a group's node, and why
            byKey: "the rows by their keys: the state's rows carry their keys",
            keys: "the same",
            options: "the group's display options, for a view's own drawing: no call takes them"
        };
        var columnOnly = { // ... of a column's entry
            current: "whether the grid's selection is on the column: the drawn grid's, which a call moves (changeColumn) before it copies or pastes",
            selected: "the same, of the columns selected",
            width: "how the platform's grid lays the column out, for a view's own drawing: no call takes it",
            flex: "the same",
            sticky: "the same",
            align: "the same",
            contextMenu: "the events of its context menu a view's member runs (exec): the page's tools take no event",
            quickFilter: "what typing on the column filters by, for a view's own keys: the page's tools state conditions by name",
            highlightDuplicate: "how the platform's grid shows a cell of the row above's value, for a view's own drawing: no call takes it"
        };
        var rowOnly = { objects: "the row's handle, no JSON: its key names it" };
        var cellOnly = { loading: "a value the server is reading: the state is read once a call's answer is in" };
        var echoCellOnly = Object.assign({ value: "a password, which a view is to hide as the platform does: the state has what the user sees" }, cellOnly);
        var stateOnly = { // the fields the state alone has, and why: a view says it another way, or is not given it
            group: {
                rows: "a view's `list`",
                filterGroups: "each is on a view's node under its own name",
                rowCount: "how many rows there are: the state may be asked for some of them, a view has them all",
                current: "the current row, which the rows asked for may leave out: a view's is marked in its `list`"
            },
            // ... an entry of its kind (`kind`)
            panel: { debugInfo: "where the code declares the property, for an agent that reads the code" },
            column: {
                debugInfo: "the same",
                readOnly: "whether its cells can be changed where their READONLYIF says nothing: a view reads it of a cell"
            },
            row: { cells: "on a view's row, each under its property's name" },
            // ... a cell, of a row or of a panel's column
            cell: { pending: "a value the server holds back: a view reads it of the property's entry, an agent may read a row alone" },
            filterGroup: { conditions: "each filter's as the code writes it, for an agent that reads the code" }
        };
        var drift = [], drawn = {};
        // a value as JSON, an object's fields in the order of their names - which writer wrote one first is no
        // difference, and a handle (`objects`, rowOnly) left out -, an array's items in theirs
        var canon = function (value) {
            if (Array.isArray(value))
                return value.map(canon);
            if (value === null || typeof value !== 'object')
                return value;
            var sorted = {};
            Object.keys(value).sort().forEach(function (key) {
                if (!(key in rowOnly))
                    sorted[key] = canon(value[key]);
            });
            return sorted;
        };
        var same = function (what, view, state) {
            var a = JSON.stringify(canon(view)), b = JSON.stringify(canon(state));
            if (a !== b)
                drift.push(what + ": " + a + " in a view, " + b + " in the state");
        };
        var stateAlone = function (what, state, view, only) { // each field of the state's that is no view's
            for (var field in state)
                if (!(field in view) && !(only && field in only))
                    drift.push(what + field + ": none in a view");
        };
        var entry = function (what, view, state, only, alone) { // an entry, a cell: each field of a view's, and of the state's
            if (!state)
                return drift.push(what + ": none in the state");
            for (var field in view)
                if (field === 'columns') { // ... of a property grouped in COLUMNS, each column an entry of its own
                    same(what + ".columns, how many", view.columns.length, state.columns && state.columns.length);
                    view.columns.forEach(function (column, i) {
                        entry(what + ".columns[" + i + "]", column, (state.columns || [])[i], Object.assign({}, columnOnly, rowOnly),
                                view.kind === 'panel' ? stateOnly.cell : alone);
                    });
                } else if (!(field in only) || field in state)
                    same(what + "." + field, view[field], state[field]);
            stateAlone(what + ".", state, view, alone);
        };
        nodes.forEach(function (node) {
            var names = node.properties || [];
            for (var field in node) {
                var value = node[field];
                drawn[field] = true;
                if (field in nodeOnly && !(field in state))
                    continue;
                if (field === 'properties')
                    names.forEach(function (name) {
                        if (!(name in state.properties))
                            drift.push(name + ": no property of the state's");
                    });
                else if (field === 'list') {
                    same("the rows' keys", value.map(function (row) { return row.key; }), state.rows.map(function (row) { return row.key; }));
                    value.forEach(function (row, i) {
                        var stated = state.rows[i] || { cells: {} };
                        for (var rowField in row) {
                            if (rowField in rowOnly)
                                continue;
                            if (names.indexOf(rowField) >= 0) {
                                var what = "rows[" + i + "]." + rowField, cell = row[rowField], other = stated.cells[rowField];
                                var only = node[rowField].echoSymbols ? echoCellOnly : cellOnly;
                                if (node[rowField].columns) { // a column key may itself be a cell field, even 'loading'
                                    for (var key in cell)
                                        entry(what + "." + key, cell[key], other && other[key], only, stateOnly.cell);
                                    stateAlone(what + ".", other, cell);
                                } else
                                    entry(what, cell, other, only, stateOnly.cell);
                            } else
                                same("rows[" + i + "]." + rowField, row[rowField], stated[rowField]);
                        }
                        stateAlone("rows[" + i + "].", stated, row, stateOnly.row);
                        stateAlone("rows[" + i + "].", stated.cells, row);
                    });
                } else if (names.indexOf(field) >= 0)
                    entry(field, value, state.properties[field], columnOnly, stateOnly[value.kind]);
                else if (field in state.filterGroups)
                    entry(field, value, state.filterGroups[field], {}, stateOnly.filterGroup);
                else if (field === 'filter') {
                    for (var name in value)
                        entry("filter." + name, value[name], state.filter && state.filter[name], {});
                    stateAlone("filter.", state.filter, value);
                } else if (field in state)
                    same(field, value, state[field]);
                else
                    drift.push(field + ": none in the state");
            }
        });
        stateAlone("", state, drawn, stateOnly.group);
        stateAlone("", state.properties, drawn);
        stateAlone("", state.filterGroups, drawn);
        parts.split(",").forEach(function (part) {
            if (!drawn[part])
                drift.push(part + ": no view drew it");
        });
        return drift.join("\n");
    }-*/;

    // A ZDATETIME a call gives as a string with an offset is the moment it names, which the state writes in UTC: each
    // field as it is written - a year below 100 too -, an offset up to 18 hours
    public void testAZonedDateTimeIsTheMomentItsStringNames() throws ParseException {
        GZDateTimeType type = GZDateTimeType.instance;
        for (String[] moment : new String[][] {{"2026-10-25T02:30:00.250+02:00", "2026-10-25T00:30:00.250Z"},
                                               {"0099-01-01T00:00:00.2-00:00", "0099-01-01T00:00:00.200Z"},
                                               {"2026-10-25T00:30:00Z", "2026-10-25T00:30:00.000Z"},
                                               {"2026-10-25T00:30:00.250+18:00", "2026-10-24T06:30:00.250Z"}})
            assertEquals(moment[0], moment[1], type.formatISOString(type.parseISOString(moment[0])));
    }

    // A ZDATETIME beyond the last moment a JS Date has - the server keeps ones up to the year 294276 - is null in the
    // state, as an invalid Date is in JSON: it failed the reading of the whole state.
    public void testAZonedDateTimeBeyondJSDatesIsNull() {
        GZDateTimeType type = GZDateTimeType.instance;
        assertEquals("+275760-09-13T00:00:00.000Z", type.formatISOString(PValue.getPValue(new GZDateTimeDTO(8640000000000000L))));
        assertNull(type.formatISOString(PValue.getPValue(new GZDateTimeDTO(8640000000000001L))));
    }

    // The statistics of a column answer the object of their fields - a value of the property's by its class, a field
    // the property's class has none of null, a BOOLEAN's least value too -, null for a late request the server did not
    // run, as the sum's, and a failed request rejects them.
    public void testTheToolbarsStatisticsAnswerTheirFieldsOrTheFailure() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        asks.form.quantity.valueType = GLogicalType.instance;
        JavaScriptObject numbers = controller.getStatistics("items.getStatistics()", asks.form.group, GStatisticsType.ALL, asks.form.price, GGroupObjectValue.EMPTY, GValueFormat.JS);
        JavaScriptObject flags = controller.getStatistics("items.getStatistics()", asks.form.group, GStatisticsType.ALL, asks.form.quantity, GGroupObjectValue.EMPTY, GValueFormat.JS);
        JavaScriptObject late = controller.getStatistics("items.getStatistics()", asks.form.group, GStatisticsType.ALL, asks.form.price, GGroupObjectValue.EMPTY, GValueFormat.JS);
        JavaScriptObject failed = controller.getStatistics("items.getStatistics()", asks.form.group, GStatisticsType.ALL, asks.form.price, GGroupObjectValue.EMPTY, GValueFormat.JS);
        assertEquals(4, asks.actions.size());
        assertTrue(asks.actions.get(0) instanceof GetStatistics);
        ArrayList<String> settled = new ArrayList<>();
        then(numbers, (JavaScriptObject answer) -> {
            assertEquals("{\"rows\":4,\"filled\":3,\"checked\":null,\"distinct\":2,\"mostFrequent\":5,\"mostFrequentCount\":2,\"min\":5,\"max\":7,"
                    + "\"range\":2,\"sum\":17,\"average\":5.67,\"median\":5,\"negative\":0,\"minLength\":null,\"maxLength\":null}", jsonStringify(answer));
            settled.add("numbers");
        }, error -> fail(error));
        then(flags, (JavaScriptObject answer) -> {
            assertEquals("{\"rows\":4,\"filled\":1,\"checked\":1,\"distinct\":null,\"mostFrequent\":null,\"mostFrequentCount\":null,\"min\":null,"
                    + "\"max\":null,\"range\":null,\"sum\":null,\"average\":null,\"median\":null,\"negative\":null,\"minLength\":null,\"maxLength\":null}", jsonStringify(answer));
            settled.add("flags");
        }, error -> fail(error));
        then(late, answer -> {
            assertNull(answer);
            settled.add("late");
        }, error -> fail(error));
        then(failed, answer -> fail("resolved"), error -> {
            assertEquals("the statistics failed", error);
            assertEquals(Arrays.asList("numbers", "flags", "late"), settled);
            assertTrue(closeDialog("the statistics failed"));
            finishTest();
        });
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertTrue(settled.isEmpty());
            GColumnStatistics prices = new GColumnStatistics();
            prices.rows = 4L; prices.filled = 3L; prices.distinct = 2L;
            prices.mostFrequent = 5; prices.mostFrequentCount = 2L; prices.min = 5; prices.max = 7;
            prices.range = new BigDecimal(2); prices.sum = new BigDecimal(17); prices.average = new BigDecimal("5.67"); prices.median = 5.0; prices.negative = 0L;
            asks.callbacks.get(0).onSuccess(prices);
            GColumnStatistics checks = new GColumnStatistics();
            checks.rows = 4L; checks.filled = 1L; checks.checked = 1L;
            asks.callbacks.get(1).onSuccess(checks);
            asks.callbacks.get(2).onSuccess(null);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Arrays.asList("numbers", "flags", "late"), settled);
                asks.callbacks.get(3).onFailure(new RuntimeException("the statistics failed"));
            });
        });
    }

    // Export has its own answer callback, rather than a form-changes response.
    public void testAnExportWaitsForItsAnswerAndRejectsItsFailure() {
        AskServer asks = asks();
        JavaScriptObject first = asks.controller.runTableReport("items.export()", asks.form.group.grid);
        JavaScriptObject second = asks.controller.runTableReport("items.export()", asks.form.group.grid);
        assertEquals(2, asks.actions.size());
        ArrayList<String> settled = new ArrayList<>();
        then(first, answer -> {
            assertNull(answer);
            settled.add("first");
        }, error -> fail(error));
        then(second, answer -> fail("resolved"), error -> {
            assertEquals("the export failed", error);
            assertEquals(Collections.singletonList("first"), settled);
            assertTrue(closeDialog("the export failed"));
            finishTest();
        });
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertTrue(settled.isEmpty());
            asks.callbacks.get(0).onSuccess(new GroupReportResult());
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.singletonList("first"), settled);
                asks.callbacks.get(1).onFailure(new RuntimeException("the export failed"));
            });
        });
    }

    // The operation has ended by the time the report comes back. Only the user's export opens a window, even
    // when it was asked for before either of the agent's exports was answered.
    public void testAnAgentsExportAnswersTheFileWithoutOpeningIt() {
        FiltersForm form = new FiltersForm(false);
        addTree(form.form);
        AskServer asks = asks(form);
        JavaScriptObject grid = agentExport(asks.controller, "items");
        JavaScriptObject tree = agentExport(asks.controller, "t");
        JavaScriptObject user = asks.controller.runTableReport(form.group.grid);
        assertEquals(3, asks.actions.size());
        assertTrue(asks.actions.get(0) instanceof GroupReport);
        assertTrue(asks.actions.get(1) instanceof TreeGroupReport);
        String file = "{\"type\":\"file\",\"base64\":\"AQ==\"}";
        String link = "{\"type\":\"file\",\"url\":\"file/static/tree.xlsx\"}";
        String download = "file/temp/grid.xlsx";
        ArrayList<String> answers = new ArrayList<>(), opened = new ArrayList<>();
        for (JavaScriptObject promise : new JavaScriptObject[] {grid, tree, user})
            then(promise, (JavaScriptObject answer) -> answers.add(jsonStringify(answer)), error -> fail(error));
        delayTestFinish(5000);
        recordWindows(opened::add, () -> {
            asks.answerReport(0, file, download);
            asks.answerReport(1, link, "file/temp/tree.xlsx");
            asks.answerReport(2, file, download);
        });
        later(() -> {
            assertEquals(Arrays.asList(file, "{\"type\":\"file\",\"url\":\"" + GwtClientUtils.getAppStaticWebURL("file/static/tree.xlsx") + "\"}", null), answers);
            assertEquals(Collections.singletonList(GwtClientUtils.getAppDownloadURL(download)), opened);
            finishTest();
        });
    }
    private static native JavaScriptObject agentExport(GFormController form, String table) /*-{
        var dispatcher = form.@lsfusion.gwt.client.form.controller.GFormController::actionDispatcher;
        return dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::runOperation(*)({}, function () {
            return form.@lsfusion.gwt.client.form.controller.GFormController::controller['export'](table);
        });
    }-*/;

    // RAWFILE admits any file, but the chooser has always had its single empty extension.
    public void testTheRawFileChooserKeepsItsEmptyExtension() {
        GCustomStaticFormatFileType type = new GCustomStaticFormatFileType();
        type.validExtensions = Collections.singletonList("");
        assertNull(type.getValidExtensions());
        assertEquals(".", fileInput(new FileCellEditor(null, false, type)).getAttribute("accept"));
    }
    private static native Element fileInput(FileCellEditor editor) /*-{
        return editor.@lsfusion.gwt.client.form.property.cell.classes.controller.FileCellEditor::createFileInputElement()();
    }-*/;
    private static native void recordWindows(Consumer<String> opened, Runnable run) /*-{
        var open = $wnd.open;
        $wnd.open = function (url) { opened.@java.util.function.Consumer::accept(*)(url); return {}; };
        try {
            run.@java.lang.Runnable::run()();
        } finally {
            $wnd.open = open;
        }
    }-*/;

    // The platform's export button calls this overload directly: a closed form must keep neither a queued report
    // nor its sync count, and must reject the report's own Promise.
    public void testThePlatformsExportOfAClosedFormIsRejectedWithoutQueuingARequest() {
        AskServer asks = asks();
        FormDispatchAsync dispatcher = closeForm(asks.controller);
        int queued = queuedRequests(dispatcher), sync = dispatcher.syncCount, async = dispatcher.asyncCount;
        long next = nextRequestIndex(asks.controller);
        JavaScriptObject promise = asks.controller.runTableReport(asks.form.group.grid);
        assertTrue(asks.actions.isEmpty());
        assertEquals(queued, queuedRequests(dispatcher));
        assertEquals(sync, dispatcher.syncCount);
        assertEquals(async, dispatcher.asyncCount);
        assertEquals(next, nextRequestIndex(asks.controller));
        delayTestFinish(5000);
        then(promise, answer -> fail("resolved"), error -> {
            assertEquals("Form is closed", error);
            finishTest();
        });
    }

    // Update and view changes wait for their own responses; keeping their state sends nothing and resolves at once.
    public void testUpdateAndListViewPromisesWaitForTheirOwnAnswers() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        GGroupObject group = asks.form.group;
        GListViewController views = new GListViewController() {
            GListViewType shown = GListViewType.GRID;
            public List<GListViewType> getListViews() { return Arrays.asList(GListViewType.GRID, GListViewType.PIVOT); }
            public GListViewType getListView() { return shown; }
            public void changeListView(GListViewType view, ExecCallback onExec) { // as the platform's: the view shown is no switch
                if (view == shown) {
                    onExec.onCancel();
                    return;
                }
                shown = view;
                onExec.onSuccess(controller.changeListViewType(group, 20, view, null));
            }
        };
        JavaScriptObject sameMode = controller.changeUpdateMode(group, GUpdateMode.AUTO);
        JavaScriptObject sameView = controller.changeListView(views, GListViewType.GRID);
        assertTrue(asks.actions.isEmpty());
        JavaScriptObject manual = controller.changeUpdateMode(group, GUpdateMode.MANUAL);
        JavaScriptObject view = controller.changeListView(views, GListViewType.PIVOT);
        JavaScriptObject update = controller.changeUpdateMode(group, GUpdateMode.FORCE);
        assertEquals(3, asks.actions.size());
        ArrayList<String> settled = new ArrayList<>();
        then(sameMode, answer -> settled.add("same mode"), error -> fail(error));
        then(sameView, answer -> settled.add("same view"), error -> fail(error));
        then(manual, answer -> settled.add("manual"), error -> fail(error));
        then(view, answer -> settled.add("view"), error -> fail(error));
        then(update, answer -> settled.add("update"), error -> fail(error));
        delayTestFinish(5000);
        inTurn(() -> {
            assertEquals(Arrays.asList("same mode", "same view"), settled);
            asks.answer(0, false);
        }, () -> {
            assertEquals(Arrays.asList("same mode", "same view", "manual"), settled);
            asks.answer(1, false);
        }, () -> {
            assertEquals(Arrays.asList("same mode", "same view", "manual", "view"), settled);
            asks.answer(2, false);
        }, () -> {
            assertEquals(Arrays.asList("same mode", "same view", "manual", "view", "update"), settled);
            finishTest();
        });
    }

    // The update mode and the view go with a batch: made at once, their requests sent in its one request, its Promise
    // theirs; on a closed form refused before they run.
    public void testTheUpdateModeAndTheViewGoWithABatch() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        GGroupObject group = asks.form.group;
        GListViewController views = new GListViewController() {
            GListViewType shown = GListViewType.GRID;
            public List<GListViewType> getListViews() { return Arrays.asList(GListViewType.GRID, GListViewType.PIVOT); }
            public GListViewType getListView() { return shown; }
            public void changeListView(GListViewType view, ExecCallback onExec) { // as the platform's: the view shown is no switch
                if (view == shown) {
                    onExec.onCancel();
                    return;
                }
                shown = view;
                onExec.onSuccess(controller.changeListViewType(group, 20, view, null));
            }
        };
        ArrayList<JavaScriptObject> promises = new ArrayList<>();
        JavaScriptObject batch = controller.batch(() -> {
            promises.add(controller.changeUpdateMode(group, GUpdateMode.MANUAL));
            promises.add(controller.changeListView(views, GListViewType.PIVOT));
            promises.add(controller.changeUpdateMode(group, GUpdateMode.FORCE));
            assertTrue(controller.isManualUpdate(group));
            assertEquals(GListViewType.PIVOT, views.getListView());
            assertTrue(asks.actions.isEmpty());
        });
        assertEquals(1, asks.actions.size());
        ArrayList<FormRequestCountingAction<?>> requests = ((ExecuteBatch) asks.actions.get(0)).requests;
        assertEquals(3, requests.size());
        for (FormRequestCountingAction<?> request : requests)
            assertTrue(request instanceof ChangeMode);
        for (JavaScriptObject promise : promises)
            assertSame(batch, promise);
        ArrayList<String> settled = new ArrayList<>();
        then(batch, answer -> settled.add("batch"), error -> fail(error));
        delayTestFinish(5000);
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            asks.answer(0, false);
        }, () -> {
            assertEquals(Collections.singletonList("batch"), settled);
            closeForm(controller);
            then(controller.changeUpdateMode(group, GUpdateMode.AUTO), answer -> fail("resolved"), error -> {
                assertEquals("Form is closed", error);
                assertTrue(controller.isManualUpdate(group));
                assertEquals(1, asks.actions.size());
                finishTest();
            });
        });
    }

    // A classic view's view filters are the Promise of their request, sent with their group and the view's page size:
    // pending till its answer; with no column of the view's to filter by - no request to make - resolved at once; in a
    // batch the batch's; on a closed form refused before they run.
    public void testViewFiltersAreThePromiseOfTheirRequest() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        GGroupObject group = asks.form.group;
        ArrayList<GPropertyFilter> filters = new ArrayList<>(Collections.singletonList(asks.form.condition(asks.form.quantity, PValue.getPValue(2), GCompare.EQUALS)));
        ArrayList<String> settled = new ArrayList<>();
        then(controller.changeViewFilters(group, filters, 1000), answer -> settled.add("filtered"), error -> fail(error));
        then(controller.noRequestPromise(), answer -> settled.add("none"), error -> fail(error));
        assertEquals(1, asks.actions.size());
        assertTrue(asks.actions.get(0) instanceof SetViewFilters);
        assertEquals(group.ID, ((SetViewFilters) asks.actions.get(0)).groupObjectID);
        assertEquals(Integer.valueOf(1000), ((SetViewFilters) asks.actions.get(0)).pageSize);
        JavaScriptObject[] inBatch = new JavaScriptObject[1];
        JavaScriptObject batch = controller.batch(() -> {
            inBatch[0] = controller.changeViewFilters(group, filters, 1000);
            assertSame(inBatch[0], controller.noRequestPromise());
        });
        assertSame(batch, inBatch[0]);
        assertEquals(2, asks.actions.size());
        assertTrue(asks.actions.get(1) instanceof ExecuteBatch);
        delayTestFinish(5000);
        inTurn(() -> {
            assertEquals(Collections.singletonList("none"), settled);
            asks.answer(0, false);
        }, () -> {
            assertEquals(Arrays.asList("none", "filtered"), settled);
            closeForm(controller);
            then(controller.changeViewFilters(group, filters, 1000), answer -> fail("resolved"), error -> {
                assertEquals("Form is closed", error);
                assertEquals(2, asks.actions.size());
                finishTest();
            });
        });
    }

    // A React view's view filters are sent with their group and no page size - an empty list too, which takes them
    // off -, and the rows' view, GRID(items)'s own, shows them at once, told by the form; on a closed form they are
    // neither shown nor sent. The form's state gives them as the view shows them, as a condition of `filters`
    public void testAViewsViewFiltersAreShownByItsRowsAndSentWithTheirGroup() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        GGroupObject group = asks.form.group;
        List<GPropertyFilter> filters = Collections.singletonList(asks.form.condition(asks.form.quantity, PValue.getPValue(2), GCompare.EQUALS));
        assertEquals("", rowsViewFilters(controller, group));
        assertEquals("[]", stateViewFilters(controller, group));
        controller.changeViewFilters(group, filters, null);
        assertEquals("quantity=2", rowsViewFilters(controller, group));
        String stated = stateViewFilters(controller, group);
        assertTrue(stated, stated.startsWith("[{\"property\":\"quantity\",\"compare\":\"=\",\"value\":2,") && stated.endsWith("}]"));
        controller.changeViewFilters(group, new ArrayList<>(), null);
        assertEquals("", rowsViewFilters(controller, group));
        assertEquals("[]", stateViewFilters(controller, group));
        assertEquals(2, asks.actions.size());
        assertEquals(1, ((SetViewFilters) asks.actions.get(0)).filters.size());
        SetViewFilters none = (SetViewFilters) asks.actions.get(1);
        assertEquals(group.ID, none.groupObjectID);
        assertTrue(none.filters.isEmpty());
        assertNull(none.pageSize);
        closeForm(controller);
        delayTestFinish(5000);
        then(controller.changeViewFilters(group, filters, null), answer -> fail("resolved"), error -> {
            assertEquals("Form is closed", error);
            assertEquals("", rowsViewFilters(controller, group));
            assertEquals(2, asks.actions.size());
            finishTest();
        });
    }
    // the view filters of a group's rows, as the view of its grid that draws them is given them now: each one's
    // property, comparison and value
    private static native String rowsViewFilters(GFormController controller, GGroupObject group) /*-{
        var projection = controller.@lsfusion.gwt.client.form.controller.GFormController::reactData;
        var state = projection.@lsfusion.gwt.client.form.design.view.GReactFormData::views.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group.@lsfusion.gwt.client.form.object.GGroupObject::grid);
        return state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items.viewFilters.map(function (condition) {
            return condition.property + condition.compare + condition.value;
        }).join(' ');
    }-*/;
    // ... and as the form's state gives them
    private static String stateViewFilters(GFormController controller, GGroupObject group) {
        return jsonStringify(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), group.getSID()), "viewFilters"));
    }

    // A grid's SELECTION, where a view draws its rows, is the platform's own requests, as its grid makes them, each the
    // Promise of its request: a row and what becomes of the rows selected (ChangeGroupObject), an edge of the rows
    // (ScrollToEnd), every row (SelectAll), the current column (ChangePropertyActive) - that one made only where the
    // form follows what changes of the columns, the active property or a column it reads as selected (quantity):
    // following none of it, the call is the Promise of no request, resolved at once. In a batch they go in its one
    // request, in the order they are made, each the batch's Promise; on a closed form they are refused
    public void testAGridsSelectionIsTheFormsOwnRequests() {
        FiltersForm filters = new FiltersForm(false);
        filters.deliver(true);
        filters.form.sessionID = "selection" + (++asksForms);
        filters.quantity.hasSelectProperty = true;
        filters.group.rowSelectReader = new GRowSelectReader(filters.group.ID); // the rows selected, as every group of a form reads them
        GFormController controller = filters.controller();
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof FormRequestCountingAction && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject form = controller.controller;
        GGroupObjectValue one = new GGroupObjectValue(filters.group.ID, 1), two = new GGroupObjectValue(filters.group.ID, 2);
        ArrayList<String> settled = new ArrayList<>();
        then((JavaScriptObject) call(form, "changeColumn", "items", "price", parse("{\"selection\": \"start\"}")), answer -> settled.add("price"), error -> fail(error));
        assertTrue(requests.actions.isEmpty()); // the form follows nothing of price
        call(form, "changeObject", "items", objects(two), parse("{\"selection\": \"extend\"}"));
        ChangeGroupObject row = (ChangeGroupObject) requests.actions.get(0);
        assertEquals(two, row.keyValues);
        assertEquals(GChangeSelection.MOVEEND, row.changeSelection);
        call(form, "changeObject", "items", field(form, "END"), parse("{\"selection\": \"keep\"}"));
        ScrollToEnd end = (ScrollToEnd) requests.actions.get(1);
        assertTrue(end.toEnd && end.changeSelection == null);
        then((JavaScriptObject) call(form, "changeColumn", "items", "quantity", parse("{\"selection\": \"extend\"}")), answer -> settled.add("quantity"), error -> fail(error));
        ChangePropertyActive column = (ChangePropertyActive) requests.actions.get(2);
        assertEquals(filters.quantity.ID, column.propertyId);
        assertTrue(Arrays.equals(new int[] {filters.quantity.ID}, column.changeSelectionProps) && column.changeSelectionValues[0]);

        JavaScriptObject[] inBatch = new JavaScriptObject[3];
        JavaScriptObject batch = controller.batch(() -> {
            inBatch[0] = (JavaScriptObject) call(form, "changeObject", "items", objects(one), parse("{\"selection\": \"start\"}"));
            inBatch[1] = (JavaScriptObject) call(form, "changeColumn", "items", "price", parse("{\"selection\": \"start\"}"));
            inBatch[2] = (JavaScriptObject) call(form, "selectAll", "items");
        });
        for (JavaScriptObject promise : inBatch)
            assertSame(batch, promise);
        assertEquals(4, requests.actions.size());
        ArrayList<FormRequestCountingAction<?>> sent = ((ExecuteBatch) requests.actions.get(3)).requests;
        assertEquals(3, sent.size());
        assertEquals(GChangeSelection.MOVE, ((ChangeGroupObject) sent.get(0)).changeSelection);
        assertEquals(filters.price.ID, ((ChangePropertyActive) sent.get(1)).propertyId);
        assertFalse(((ChangePropertyActive) sent.get(1)).changeSelectionValues[0]); // quantity is selected no longer
        assertTrue(((SelectAll) sent.get(2)).changeSelectionValues[0]); // ... and is again
        delayTestFinish(5000);
        inTurn(() -> {
            assertEquals(Collections.singletonList("price"), settled);
            for (int i = 0; i < 4; i++)
                requests.answer(i, false);
        }, () -> {
            assertEquals(Arrays.asList("price", "quantity"), settled);
            closeForm(controller);
            then((JavaScriptObject) call(form, "selectAll", "items"), answer -> fail("resolved"), error -> {
                assertEquals("Form is closed", error);
                assertEquals(4, requests.actions.size());
                finishTest();
            });
        });
    }

    // ... and the rows a move selects are HELD as the platform's table's are, by the form's own way with a row's
    // selection - the move's request waited for (changeGroupObjectLater), the deliveries made meanwhile and its answer
    // set right by it (modifyFormChangesWithChangePropertyAsyncs): shown at once; kept through a delivery that comes
    // before the request is answered and says them not selected; kept by the answer that says them; and, the rows a
    // move leaves out, shown again where its answer says nothing of them - the server left them selected
    public void testTheRowsAGridsMoveSelectsAreHeldUntilItsRequestIsAnswered() {
        FiltersForm filters = new FiltersForm(false);
        filters.deliver(true);
        filters.form.sessionID = "held" + (++asksForms);
        filters.group.rowSelectReader = new GRowSelectReader(filters.group.ID); // the rows selected, as every group of a form reads them
        GFormController controller = filters.controller();
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof ChangeGroupObject && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject form = controller.controller;
        GGroupObject group = filters.group;
        GGroupObjectValue one = new GGroupObjectValue(group.ID, 1), two = new GGroupObjectValue(group.ID, 2);
        call(form, "changeObject", "items", objects(two), parse("{\"selection\": \"extend\"}"));
        assertEquals("1,2", rowsSelected(controller, group)); // at once
        int extended = (int) ((FormRequestAction<?>) requests.actions.get(0)).requestIndex;
        GFormChanges before = new GFormChanges(); // the rows as the server had them before the move: none selected
        before.properties.put(group.rowSelectReader, new NativeHashMap<>());
        controller.applyRemoteChanges(before, extended - 1);
        assertEquals("1,2", rowsSelected(controller, group));
        GFormChanges answer = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> selected = new NativeHashMap<>();
        selected.put(one, PValue.getPValue(true));
        selected.put(two, PValue.getPValue(true));
        answer.properties.put(group.rowSelectReader, selected);
        controller.applyRemoteChanges(answer, extended);
        assertEquals("1,2", rowsSelected(controller, group));

        call(form, "changeObject", "items", objects(one)); // a range anew: none selected
        assertEquals("", rowsSelected(controller, group));
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) requests.actions.get(1)).requestIndex);
        assertEquals("1,2", rowsSelected(controller, group)); // the answer says nothing of them: they are as they were
        requests.answer(0, false);
        requests.answer(1, false);
    }
    // ... and two moves, the second made before the first is answered, both failing - a request that fails is answered
    // with no changes (onServerInvocationFailed) -, leave the rows as they were before the first: the second went back to
    // the rows the first selected, which the server never had
    public void testTwoMovesBothFailingLeaveTheRowsAsTheyWereBeforeTheFirst() {
        FiltersForm filters = new FiltersForm(false);
        filters.deliver(true);
        filters.form.sessionID = "failed" + (++asksForms);
        filters.group.rowSelectReader = new GRowSelectReader(filters.group.ID); // the rows selected, as every group of a form reads them
        GFormController controller = filters.controller();
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof ChangeGroupObject && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject form = controller.controller;
        GGroupObject group = filters.group;
        call(form, "changeObject", "items", objects(new GGroupObjectValue(group.ID, 2)), parse("{\"selection\": \"extend\"}"));
        call(form, "changeObject", "items", objects(new GGroupObjectValue(group.ID, 1))); // a range anew: none selected
        assertEquals("", rowsSelected(controller, group));
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) requests.actions.get(0)).requestIndex);
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) requests.actions.get(1)).requestIndex);
        assertEquals("", rowsSelected(controller, group));
        requests.answer(0, false);
        requests.answer(1, false);
    }
    // ... while selecting every row holds its rows alone, moving no current row: a current row the server gives in the answer
    // to an earlier request, which selecting all follows, is taken, and was dropped as older than a move
    public void testSelectingEveryRowLeavesTheCurrentRowOfAnEarlierAnswer() {
        FiltersForm filters = new FiltersForm(false);
        filters.deliver(true);
        filters.form.sessionID = "all" + (++asksForms);
        filters.group.rowSelectReader = new GRowSelectReader(filters.group.ID); // the rows selected, as every group of a form reads them
        GFormController controller = filters.controller();
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof SelectAll && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        GGroupObject group = filters.group;
        GGroupObjectValue two = new GGroupObjectValue(group.ID, 2);
        assertFalse(two.equals(controller.getGroupController(group).getSelectedKey()));
        call(controller.controller, "selectAll", "items");
        GFormChanges earlier = new GFormChanges(); // the server had moved the current row, and had no row selected
        earlier.objects.put(group, two);
        earlier.properties.put(group.rowSelectReader, new NativeHashMap<>());
        controller.applyRemoteChanges(earlier, (int) ((FormRequestAction<?>) requests.actions.get(0)).requestIndex - 1);
        assertEquals(two, controller.getGroupController(group).getSelectedKey());
        assertEquals("1,2", rowsSelected(controller, group));
        requests.answer(0, false);
    }
    // ... and rows of one hash - of two objects, (1, 32) and (2, 1): a key's hash is of 31 times the first and the second -
    // selected by one request are all let go by its answer, which is applied: going over them failed, and neither the
    // rows nor the values of the answer came
    public void testTheAnswerToASelectionOfRowsOfOneHashIsApplied() {
        FiltersForm filters = new FiltersForm(false);
        filters.deliver(false);
        filters.form.sessionID = "hash" + (++asksForms);
        GGroupObject group = filters.group;
        group.objects.add(new GObject(group, "lot", 50, "lot", GIntegerType.instance));
        group.rowSelectReader = new GRowSelectReader(group.ID); // the rows selected, as every group of a form reads them
        GFormController controller = filters.controller();
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof SelectAll && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        GGroupObjectValue one = twoObjects(group, 1, 32), two = twoObjects(group, 2, 1);
        assertEquals(one.hashCode(), two.hashCode());
        GFormChanges rows = new GFormChanges();
        rows.gridObjects.put(group, new ArrayList<>(Arrays.asList(one, two)));
        rows.objects.put(group, one);
        controller.applyRemoteChanges(rows, 1);
        call(controller.controller, "selectAll", "items");
        int requestIndex = (int) ((FormRequestAction<?>) requests.actions.get(0)).requestIndex;
        GFormChanges earlier = new GFormChanges(); // the server had no row selected
        earlier.properties.put(group.rowSelectReader, new NativeHashMap<>());
        controller.applyRemoteChanges(earlier, requestIndex - 1);
        assertEquals("1|32,2|1", rowsSelected(controller, group)); // held

        GFormChanges answer = new GFormChanges(); // ... and has none after it, the current row moved
        answer.properties.put(group.rowSelectReader, new NativeHashMap<>());
        answer.objects.put(group, two);
        controller.applyRemoteChanges(answer, requestIndex);
        assertEquals("", rowsSelected(controller, group)); // neither is held any more
        assertEquals(two, controller.getGroupController(group).getSelectedKey());
        requests.answer(0, false);
    }
    // the key of a group of two objects
    private static GGroupObjectValue twoObjects(GGroupObject group, int first, int second) {
        return new GGroupObjectValueBuilder().put(group.objects.get(0).ID, first).put(group.objects.get(1).ID, second).toGroupObjectValue();
    }
    // a panel property in COLUMNS stands in the order of its columns where the keys of the first two have one hash: the
    // third came before the second
    public void testAPanelPropertysColumnsOfOneHashStandInTheirOrder() {
        FiltersForm filters = new FiltersForm(false);
        filters.inColumns(false);
        GGroupObject kinds = filters.columnKinds;
        kinds.objects.add(new GObject(kinds, "lot", 70, "lot", GIntegerType.instance));
        GFormController controller = filters.controller();
        GGroupObjectValue first = twoObjects(kinds, 1, 32), second = twoObjects(kinds, 2, 1), third = twoObjects(kinds, 3, 3);
        assertEquals(first.hashCode(), second.hashCode());
        GFormChanges changes = new GFormChanges();
        changes.gridObjects.put(kinds, new ArrayList<>(Arrays.asList(first, second, third)));
        changes.objects.put(kinds, first);
        changes.properties.put(filters.limit, new NativeHashMap<>());
        controller.applyRemoteChanges(changes, 1);
        ArrayList<String> columns = new ArrayList<>(); // as they stand
        NodeList<Element> elements = controller.getFormLayout().getElement().getElementsByTagName("*");
        for (int i = 0; i < elements.getLength(); i++)
            if ("items.limit".equals(elements.getItem(i).getAttribute("lsfusion-property")))
                columns.add(elements.getItem(i).getAttribute("lsfusion-column"));
        assertEquals(Arrays.asList("1|32", "2|1", "3|3"), columns);
    }
    // the rows of a group that say they are selected, by their keys, as the view of its grid that draws them is given
    // them now
    private static native String rowsSelected(GFormController controller, GGroupObject group) /*-{
        var projection = controller.@lsfusion.gwt.client.form.controller.GFormController::reactData;
        var state = projection.@lsfusion.gwt.client.form.design.view.GReactFormData::views.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group.@lsfusion.gwt.client.form.object.GGroupObject::grid);
        return state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items.list.filter(function (row) {
            return row.selected;
        }).map(function (row) { return row.key; }).join(',');
    }-*/;

    // ... and its CLIPBOARD. With no row selected it is the current row's, in the columns selected: copy is the Promise of
    // the text the view has, with no request, and a value is pasted into those cells of it. With rows selected - shown so at once by the move
    // that selects them - copy asks the server for the cells selected (CopyExternalTable) and is the Promise of their
    // text - the values as the form formats them, a row a line, tabs between its cells; paste reads its values as the
    // platform's grid reads them and is the Promise of its request (PasteExternalTable), one value pasted by a group
    // change. A batch carries neither, and with no column there is nothing to ask
    public void testAGridsClipboardIsTheFormsOwnRequests() {
        FiltersForm filters = new FiltersForm(false);
        filters.deliver(true);
        filters.form.sessionID = "clipboard" + (++asksForms);
        filters.group.rowSelectReader = new GRowSelectReader(filters.group.ID); // the rows selected, as every group of a form reads them
        GFormController controller = filters.controller();
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return (action instanceof CopyExternalTable || action instanceof PasteExternalTable || action instanceof ChangeGroupObject) && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject form = controller.controller;
        ArrayList<String> settled = new ArrayList<>();
        then((JavaScriptObject) call(form, "copy", "items"), text -> settled.add("copied '" + text + "'"), error -> fail(error));
        then((JavaScriptObject) call(form, "paste", "items", "7"), answer -> settled.add("pasted nothing"), error -> fail(error));
        assertTrue(requests.actions.isEmpty()); // no column yet
        call(form, "changeColumn", "items", "quantity");
        then((JavaScriptObject) call(form, "copy", "items"), text -> settled.add("copied '" + text + "'"), error -> fail(error));
        assertTrue(requests.actions.isEmpty()); // the current cell: the view has it
        then((JavaScriptObject) call(form, "paste", "items", "7"), answer -> settled.add("pasted into the cell"), error -> fail(error));
        PasteExternalTable cell = (PasteExternalTable) requests.actions.get(0);
        assertEquals(Collections.singletonList(filters.quantity.ID), cell.propertyIdList);
        assertFalse(cell.forceGroupChange);
        requests.answer(0, false);
        call(form, "changeObject", "items", objects(new GGroupObjectValue(filters.group.ID, 2)), parse("{\"selection\": \"extend\"}")); // both rows
        call(form, "changeColumn", "items", "price");
        call(form, "changeColumn", "items", "quantity", parse("{\"selection\": \"extend\"}"));
        then((JavaScriptObject) call(form, "copy", "items"), text -> settled.add("copied '" + text + "'"), error -> fail(error));
        assertEquals(Arrays.asList(filters.price.ID, filters.quantity.ID), ((CopyExternalTable) requests.actions.get(2)).propertyIdList);
        then((JavaScriptObject) call(form, "paste", "items", "7"), answer -> settled.add("pasted"), error -> fail(error));
        PasteExternalTable one = (PasteExternalTable) requests.actions.get(3);
        assertEquals(Arrays.asList(filters.price.ID, filters.quantity.ID), one.propertyIdList);
        assertEquals(Collections.singletonList(Arrays.asList(7, 7)), one.values);
        assertTrue(one.forceGroupChange);
        call(form, "paste", "items", "1\tx\n3");
        PasteExternalTable table = (PasteExternalTable) requests.actions.get(4);
        assertEquals(Collections.singletonList(filters.quantity.ID), table.propertyIdList); // from the current column on
        assertEquals(Arrays.asList(Collections.singletonList(1), Collections.singletonList(3)), table.values);
        assertFalse(table.forceGroupChange);
        String[] refused = new String[2];
        controller.batch(() -> {
            then((JavaScriptObject) call(form, "copy", "items"), text -> fail("copied"), error -> refused[0] = error);
            then((JavaScriptObject) call(form, "paste", "items", "7"), answer -> fail("pasted"), error -> refused[1] = error);
        });
        assertEquals(5, requests.actions.size());
        delayTestFinish(5000);
        inTurn(() -> {
            assertEquals(Arrays.asList("copied ''", "pasted nothing", "copied '2'", "pasted into the cell"), settled);
            String refusal = "a batch is running, which carries changes only: make this call before the batch or after it";
            assertEquals("controller.form.copy('items'): " + refusal, refused[0]);
            assertEquals("controller.form.paste('items'): " + refusal, refused[1]);
            ArrayList<ArrayList<Object>> values = new ArrayList<>();
            values.add(new ArrayList<>(Arrays.asList(5, 2)));
            values.add(new ArrayList<>(Arrays.asList(null, 4)));
            ArrayList<ArrayList<String>> rawValues = new ArrayList<>();
            rawValues.add(new ArrayList<>(Arrays.asList("5", "2")));
            rawValues.add(new ArrayList<>(Arrays.asList(null, "4")));
            requests.callbacks.get(2).onSuccess(new CopyExternalTableResult(values, rawValues));
            for (int i : new int[] {1, 3, 4})
                requests.answer(i, false);
        }, () -> {
            assertEquals(Arrays.asList("copied ''", "pasted nothing", "copied '2'", "pasted into the cell", "copied '5\t2\n\t4'", "pasted"), settled);
            finishTest();
        });
    }

    // Asks refuse inside the form: no request or state change, their Promise rejected with the reason.
    public void testAsksAreRefusedInABatchAndOnAClosedForm() {
        AskServer asks = asks();
        GFormController controller = asks.controller;
        GGroupObject group = asks.form.group;
        ArrayList<JavaScriptObject> promises = new ArrayList<>();
        Runnable ask = () -> {
            promises.add(controller.getStatistics("items.getStatistics()", group, GStatisticsType.ALL, asks.form.price, GGroupObjectValue.EMPTY, GValueFormat.JS));
            promises.add(controller.getPropertyValues("items.price.getValues()", asks.form.price, GGroupObjectValue.EMPTY, "ab", "objects", 0));
            promises.add((JavaScriptObject) call(controller.controller, "getStatistics", "items", "all", "price"));
            promises.add((JavaScriptObject) call(controller.controller, "getValues", "items.price", "ab", null));
            promises.add(controller.runTableReport("items.export()", group.grid));
            promises.add((JavaScriptObject) call(controller.controller, "export", "items"));
            assertTrue(refusalOf(() -> call(controller.controller, "getValues", "items.price", null, parse("{\"typo\":true}"))).contains("takes the query"));
            assertTrue(refusalOf(() -> call(controller.controller, "getValues", "items.price", "ab", parse("{\"typo\":true}"))).contains("unknown field 'typo'"));
            assertTrue(refusalOf(() -> call(controller.controller, "getStatistics", "items", "sum", "missing")).contains("unknown property 'missing'"));
            assertTrue(refusalOf(() -> call(controller.controller, "changeListView", "items", "unknown")).contains("has no view to switch to"));
        };
        assertEquals("", consoleErrorsOf(() -> controller.batch(ask)));
        assertTrue(asks.actions.isEmpty());
        closeForm(controller);
        assertEquals("", consoleErrorsOf(ask));
        assertTrue(asks.actions.isEmpty());
        List<String> reasons = new ArrayList<>();
        for (String surface : Arrays.asList("items.getStatistics()", "items.price.getValues()", "form.getStatistics('items')",
                "form.getValues('items.price')", "items.export()", "form.export('items')"))
            reasons.add("controller." + surface + ": a batch is running, which carries changes only: make this call before the batch or after it");
        reasons.addAll(Collections.nCopies(reasons.size(), "Form is closed"));
        int[] rejected = {0};
        delayTestFinish(5000);
        for (int i = 0; i < promises.size(); i++) {
            String reason = reasons.get(i);
            then(promises.get(i), answer -> fail("resolved"), error -> {
                assertEquals(reason, error);
                if (++rejected[0] == reasons.size())
                    finishTest();
            });
        }
    }

    private static native String refusalOf(Runnable run) /*-{
        try { run.@java.lang.Runnable::run()(); return null; } catch (e) { return e.message; }
    }-*/;

    // a view's change of a property is the Promise of its request: resolved when the request is over - the server's
    // answer taken in, and the answer to the continuation it asked the client for -, not before
    public void testAChangeIsThePromiseOfItsRequest() {
        ChangeServer changes = changes();
        ArrayList<String> settled = new ArrayList<>();
        then(changes.change(5), answer -> settled.add("resolved"), error -> settled.add("rejected: " + error));
        assertTrue(changes.actions.get(0) instanceof ExecuteEventAction);
        delayTestFinish(5000);
        changes.answer(0, true); // the server asks the client to go on with the request
        assertTrue(changes.actions.get(1) instanceof ContinueInvocation);
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(Collections.emptyList(), settled); // ... so it is not over
            changes.answer(1, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.singletonList("resolved"), settled);
                finishTest();
            });
        });
    }

    // a file printed on the client (Printer.printFile), which the server does not wait for - the dispatching paused
    // until the client has printed -: the answer to a change made meanwhile waits for the print, and is taken in then,
    // once - not taken for the print's end, its own actions lost
    public void testAnAnswerWaitsForAPrintOnTheClient() {
        ChangeServer changes = changes();
        ArrayList<String> prints = installFlutter();
        ArrayList<String> settled = new ArrayList<>();
        int[] dispatched = {0};
        then(changes.change(1), answer -> settled.add("printing"), error -> settled.add("printing: " + error));
        then(changes.change(2), answer -> settled.add("changed"), error -> settled.add("changed: " + error));
        delayTestFinish(5000);
        changes.answer(0, false, new GPrintFileAction("file", null, null)); // the first prints, the server waiting for nothing
        assertEquals(1, prints.size());
        changes.answer(1, false, d -> { dispatched[0]++; return null; }); // the second's answer comes while the client prints
        later(() -> {
            assertEquals(Collections.emptyList(), settled); // neither is over,
            assertEquals(0, dispatched[0]); // ... the second's action not run
            GwtClientUtils.onFlutterCallback(JsniTestSupport.parse("{\"result\": \"printed\"}"), prints.get(0));
            later(() -> {
                assertEquals(Arrays.asList("printing", "changed"), settled);
                assertEquals(1, dispatched[0]);
                assertEquals(2, changes.actions.size()); // nothing more sent,
                RemoteDispatchAsync dispatcher = dispatcher(changes.controller);
                assertEquals(0, queuedRequests(dispatcher)); // ... left queued
                assertEquals(0, dispatcher.flushCount); // ... or counted
                finishTest();
            });
        });
    }
    // ... and one that fails, before what the server asks after it: its failure ends the dispatching, as a failure at once
    // does - sent to the server for what it asks, which is not asked then -, not lost with the question asked as if the
    // file printed
    public void testAPrintFailingOnTheClientEndsTheAnswer() {
        ChangeServer changes = changes();
        ArrayList<String> prints = installFlutter();
        changes.change(1);
        changes.answer(0, true, new GPrintFileAction("file", null, null), new GConfirmAction("Print a copy?", "Test", false, 0, 0));
        assertEquals(1, prints.size()); // the client prints, the question waiting for it
        GwtClientUtils.onFlutterCallback(JsniTestSupport.parse("{\"error\": \"no printer\"}"), prints.get(0));
        assertEquals(2, changes.actions.size()); // the server told at once, nothing asked
        assertTrue(changes.actions.get(1) instanceof ThrowInInvocation);
        String failure = ((ThrowInInvocation) changes.actions.get(1)).throwable.getMessage();
        assertTrue(failure, failure.contains("no printer"));
        changes.answer(1, false);
        RemoteDispatchAsync dispatcher = dispatcher(changes.controller);
        assertEquals(0, queuedRequests(dispatcher)); // ... nothing left queued
        assertEquals(0, dispatcher.flushCount); // ... or counted
    }
    private void later(Runnable run) {
        JsniTestSupport.later(this::reportUncaughtException, run);
    }
    // two calls of a Flutter client made at once - two forms printing, say - get ids of their own, so each answer
    // reaches its call: one that reached no call would leave that call's dispatching paused for good
    public void testFlutterCallsGetIdsOfTheirOwn() {
        ArrayList<String> posted = installFlutter();
        ArrayList<String> answered = new ArrayList<>();
        JavaScriptObject flutter = GwtClientUtils.getFlutterObject();
        JavaScriptObject now = pinTime(); // both in one millisecond
        try {
            GwtClientUtils.executeFlutter(flutter, "print", new Object[0], result -> answered.add("first"));
            GwtClientUtils.executeFlutter(flutter, "print", new Object[0], result -> answered.add("second"));
        } finally {
            unpinTime(now);
        }
        assertEquals(2, posted.size());
        assertFalse("one id for two calls: " + posted.get(0), posted.get(0).equals(posted.get(1)));
        GwtClientUtils.onFlutterCallback(JsniTestSupport.parse("{}"), posted.get(1));
        GwtClientUtils.onFlutterCallback(JsniTestSupport.parse("{}"), posted.get(0));
        assertEquals(Arrays.asList("second", "first"), answered);
    }
    // two calls wait for one search of the web agent, which finds none: both are told, though the first one told throws -
    // as a print in a form's final answer does, its failure thrown on -: the second never told would leave its form's
    // dispatching paused, and with it every later answer of that form
    public void testEveryCallWaitingForTheWebAgentIsTold() {
        JavaScriptObject search = failWebAgentSearch();
        try {
            ArrayList<String> told = new ArrayList<>();
            GwtClientUtils.withWebAgent(agent -> {
                told.add("first");
                throw new RuntimeException("the first failed");
            });
            GwtClientUtils.withWebAgent(agent -> told.add("second"));
            assertEquals(Collections.emptyList(), told); // the search goes on
            failSearchRequests(search); // ... and finds none
            assertEquals(Arrays.asList("first", "second"), told);
            assertTrue(thrown(search), thrown(search).contains("the first failed")); // ... the first one's failure thrown on
        } finally {
            restoreWebAgentSearch(search);
        }
    }
    // the module's XMLHttpRequest, which the search of the web agent takes (the page's RPC takes the page's), replaced by
    // one that keeps the requests sent, and the page made to know of no web agent - restoreWebAgentSearch puts both back
    private static native JavaScriptObject failWebAgentSearch() /*-{
        var search = { xhr: window.XMLHttpRequest, agent: $wnd.lsfWebAgent, missing: $wnd.lsfWebAgentMissing,
            waiting: $wnd.lsfWebAgentWaiting, sent: [], thrown: null };
        delete $wnd.lsfWebAgent;
        delete $wnd.lsfWebAgentMissing;
        delete $wnd.lsfWebAgentWaiting;
        window.XMLHttpRequest = function () {};
        window.XMLHttpRequest.prototype.open = function () {};
        window.XMLHttpRequest.prototype.send = function () {
            search.sent.push(this);
        };
        return search;
    }-*/;
    // each request sent failing, as a refused connection does - the next port tried, until the search finds none -, what
    // its handler throws kept
    private static native void failSearchRequests(JavaScriptObject search) /*-{
        while (search.sent.length > 0) {
            var xhr = search.sent.shift();
            xhr.readyState = 4;
            xhr.status = 0;
            try {
                xhr.onreadystatechange();
            } catch (e) {
                search.thrown = e;
            }
        }
    }-*/;
    private static native String thrown(JavaScriptObject search) /*-{
        return search.thrown ? String(search.thrown.message || search.thrown) : "nothing thrown";
    }-*/;
    private static native void restoreWebAgentSearch(JavaScriptObject search) /*-{
        window.XMLHttpRequest = search.xhr;
        $wnd.lsfWebAgent = search.agent;
        $wnd.lsfWebAgentMissing = search.missing;
        $wnd.lsfWebAgentWaiting = search.waiting;
    }-*/;
    // Date.now, which System.currentTimeMillis reads, pinned to the time it gives now - the function returned, to put back
    private static native JavaScriptObject pinTime() /*-{
        var now = Date.now, time = now.call(Date);
        Date.now = function () { return time; };
        return now;
    }-*/;
    private static native void unpinTime(JavaScriptObject now) /*-{
        Date.now = now;
    }-*/;
    // the platform's bridge of a Flutter client (GwtClientUtils.getFlutterObject), which prints: the id of each message
    // it is posted, which GwtClientUtils.onFlutterCallback answers
    private static native ArrayList<String> installFlutter() /*-{
        var ids = @java.util.ArrayList::new()();
        $wnd.Flutter = { postMessage: function (message) { ids.@java.util.ArrayList::add(Ljava/lang/Object;)(JSON.parse(message).id); } };
        return ids;
    }-*/;
    private static native void uninstallFlutter() /*-{
        delete $wnd.Flutter;
    }-*/;

    // ... and over once the form is closed: a request made before the close and answered after it, the answer asking
    // the client to go on with it - with a question's answer, with the failure of what the client ran -, fails, its
    // continuation not sent, and its Promise is rejected as a call on a closed form is - a member's change, and an exec
    // on the form's controller -, with nothing left queued or counted (the busy dialog stayed up) and nothing shown
    public void testAContinuationDueAfterTheFormClosesRejectsItsRequest() {
        ChangeServer changes = changes();
        JavaScriptObject change = changes.change(5);
        JavaScriptObject exec = (JavaScriptObject) call(changes.controller.controller, "exec", "act");
        assertEquals(2, changes.actions.size());
        FormDispatchAsync dispatcher = closeForm(changes.controller);
        ArrayList<String> settled = new ArrayList<>();
        then(change, answer -> fail("resolved"), error -> settled.add("change: " + error));
        // the exec's continuation fails a deferred turn after the change's, which it waits behind in the queue: the checks
        // wait for that failure, not for a time a slow turn can outlast
        then(exec, answer -> fail("resolved"), error -> {
            settled.add("exec: " + error);
            inTurn(() -> {
                assertEquals(Arrays.asList("change: Form is closed", "exec: Form is closed"), settled);
                assertEquals(2, changes.actions.size()); // nothing sent,
                assertEquals(0, queuedRequests(dispatcher)); // ... left queued
                assertEquals(0, dispatcher.syncCount); // ... or counted
                assertFalse(closeDialog("Form is closed")); // ... or shown
                assertNoPendingPropertyRequests(changes.controller);
                finishTest();
            });
        });
        delayTestFinish(5000);
        changes.answer(0, true); // the server asks the client to go on with the change
        GAction failing = d -> { throw new RuntimeException("the client failed"); };
        changes.callbacks.get(1).onSuccess(new ServerResponseResult(new GAction[] {failing},
                ((FormRequestAction<?>) changes.actions.get(1)).requestIndex, true)); // ... and with the exec, what it asked the client to run failing
    }

    // ... but a form only off the page, its dispatcher not closed yet, still goes on with it - the server hides a form
    // and may ask before it closes it -, the Promise resolved once the continuation is answered
    public void testAContinuationDueAfterTheFormLeftThePageIsSent() {
        ChangeServer changes = changes();
        ArrayList<String> settled = new ArrayList<>();
        then(changes.change(5), answer -> settled.add("resolved"), error -> fail(error));
        delayTestFinish(5000);
        hide(changes.controller);
        changes.answer(0, true); // the server asks the client to go on with the change
        assertEquals(2, changes.actions.size());
        assertTrue(changes.actions.get(1) instanceof ContinueInvocation);
        changes.answer(1, false);
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(Collections.singletonList("resolved"), settled);
            finishTest();
        });
    }

    // ... and any request made once the form's dispatcher is closed fails, as it is not sent - the platform's own, which
    // nothing refuses before it is made: a dialog of the form's answered after it closed; a classic view's lookup -,
    // told to whoever waits for it, with nothing left queued or counted (a sync one kept the busy dialog up) and nothing
    // shown
    public void testARequestMadeOnAClosedFormFails() {
        LookupServer lookups = lookups();
        FormDispatchAsync dispatcher = closeForm(lookups.controller);
        ArrayList<String> told = new ArrayList<>();
        lookups.controller.executeVoidAction(); // a sync request
        lookups.controller.getRemoteChanges(false); // ... an async one
        lookups.controller.getAsyncValues("ab", lookups.form.price, GGroupObjectValue.EMPTY, "objects", new AsyncCallback<GFormController.GAsyncResult>() {
            @Override public void onFailure(Throwable caught) { told.add(caught.getMessage()); }
            @Override public void onSuccess(GFormController.GAsyncResult result) { told.add("answered"); }
        }, 0); // ... and a lookup
        delayTestFinish(5000);
        inTurn(() -> {
            assertEquals(Collections.singletonList("Form is closed"), told);
            assertTrue(lookups.actions.isEmpty());
            assertEquals(0, queuedRequests(dispatcher));
            assertEquals(0, dispatcher.syncCount);
            assertEquals(0, dispatcher.asyncCount);
            assertFalse(dispatcher.getBusyDialogDisplayer().isVisible());
            assertFalse(closeDialog("Form is closed"));
            finishTest();
        });
    }

    // an exec shares the change's Promise path, including the synchronous event's answer
    public void testAnExecIsThePromiseOfItsRequest() {
        ChangeServer changes = changes();
        changes.note.asyncExecMap = new HashMap<>(); // no asynchronous exec of its own: the event goes as the request it is
        JavaScriptObject promise = changes.controller.executePropertyEventAction(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED, index -> { });
        assertEquals(1, changes.actions.size());
        assertTrue(changes.actions.get(0) instanceof ExecuteEventAction);
        ArrayList<String> settled = new ArrayList<>();
        then(promise, answer -> settled.add("resolved"), error -> fail(error));
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertTrue(settled.isEmpty());
            changes.answer(0, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.singletonList("resolved"), settled);
                finishTest();
            });
        });
    }

    // A declined close makes no request: its Promise resolves after No, without marking the property as loading.
    public void testADeclinedCloseResolvesItsPromise() {
        ChangeServer changes = changes();
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncCloseForm());
        GFormChanges confirm = new GFormChanges();
        confirm.needConfirm = true;
        changes.controller.applyRemoteChanges(confirm, -1);
        JavaScriptObject promise = changes.controller.changeProperty(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED, PValue.UNDEFINED);
        ArrayList<String> settled = new ArrayList<>();
        then(promise, answer -> settled.add("resolved"), error -> fail(error));
        delayTestFinish(5000);
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            assertTrue(changes.actions.isEmpty());
            assertTrue(answerDialog(ClientMessages.Instance.get().doYouReallyWantToCloseForm(), ClientMessages.Instance.get().no()));
        }, () -> {
            assertEquals(Collections.singletonList("resolved"), settled);
            assertTrue(changes.actions.isEmpty());
            assertNoPendingPropertyRequests(changes.controller);
            finishTest();
        });
    }

    // A DELETE with no row has no request to await, including through the form's classic changeProperty.
    public void testADeleteWithNoRowResolvesItsPromise() {
        ChangeServer changes = changes(form -> platformGrid(form, 90, "items"));
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncAddRemove(90, false));
        JavaScriptObject promise = (JavaScriptObject) call(changes.controller.controller, "changeProperty", "note");
        assertTrue(changes.actions.isEmpty());
        delayTestFinish(5000);
        then(promise, answer -> {
            assertNoPendingPropertyRequests(changes.controller);
            finishTest();
        }, error -> fail(error));
    }

    // A failed ID lookup sends no NEW event: the platform shows its error, and the exec's Promise is rejected with it.
    public void testANewWithoutAnIdRejectsItsPromise() {
        ChangeServer changes = changes(form -> platformGrid(form, 90, "items"));
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncAddRemove(90, true));
        LogicsDispatchAsync pageLogics = MainFrame.logicsDispatchAsync;
        MainFrame.logicsDispatchAsync = new LogicsDispatchAsync(null, null, null);
        dispatchApart(MainFrame.logicsDispatchAsync);
        JavaScriptObject promise;
        try {
            promise = changes.controller.executePropertyEventAction(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED,
                    index -> fail("no event request was made"));
        } finally {
            MainFrame.logicsDispatchAsync = pageLogics;
        }
        assertEquals(1, changes.actions.size());
        assertTrue(changes.actions.get(0) instanceof GenerateID);
        ArrayList<String> settled = new ArrayList<>();
        then(promise, answer -> fail("resolved"), error -> settled.add(error));
        delayTestFinish(5000);
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            changes.callbacks.get(0).onFailure(new RuntimeException("no new object id"));
            assertTrue(closeDialog("no new object id"));
        }, () -> {
            assertEquals(Collections.singletonList("no new object id"), settled);
            assertEquals(1, changes.actions.size());
            assertNoPendingPropertyRequests(changes.controller);
            finishTest();
        });
    }

    // Closing during ID generation must reject NEW without queuing its request or predicting a row it cannot clear.
    public void testANewWhoseIdArrivesAfterTheFormClosesIsRejected() {
        ChangeServer changes = changes(form -> platformGrid(form, 90, "items"));
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncAddRemove(90, true));
        LogicsDispatchAsync pageLogics = MainFrame.logicsDispatchAsync;
        MainFrame.logicsDispatchAsync = new LogicsDispatchAsync(null, null, null);
        dispatchApart(MainFrame.logicsDispatchAsync);
        JavaScriptObject promise;
        try {
            promise = changes.controller.changeProperty(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED, PValue.UNDEFINED);
        } finally {
            MainFrame.logicsDispatchAsync = pageLogics;
        }
        assertEquals(1, changes.actions.size());
        assertTrue(changes.actions.get(0) instanceof GenerateID);
        FormDispatchAsync dispatcher = (FormDispatchAsync) dispatcher(changes.controller);
        int queued = queuedRequests(dispatcher), async = dispatcher.asyncCount;
        GGroupObject group = changes.controller.getForm().groupObjects.get(0);
        ArrayList<String> settled = new ArrayList<>();
        then(promise, answer -> fail("resolved"), error -> settled.add(error));
        delayTestFinish(5000);
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            closeForm(changes.controller);
            changes.callbacks.get(0).onSuccess(new GenerateIDResult(123));
        }, () -> {
            assertEquals(queued, queuedRequests(dispatcher));
            assertEquals(async, dispatcher.asyncCount);
            assertTrue(rowKeys(platformGridView(changes.controller, group)).isEmpty());
            assertNull(sentAt(changes.controller, group));
            assertEquals(Collections.singletonList("Form is closed"), settled);
            assertEquals(1, changes.actions.size());
            assertNoPendingPropertyRequests(changes.controller);
            finishTest();
        });
    }

    // ... but a form only off the page, its dispatcher not closed yet, still makes it - an editor's form commits its
    // input as it closes -, the Promise its request's
    public void testANewWhoseIdArrivesAfterTheFormLeftThePageIsSent() {
        ChangeServer changes = changes(form -> platformGrid(form, 90, "items"));
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncAddRemove(90, true));
        LogicsDispatchAsync pageLogics = MainFrame.logicsDispatchAsync;
        MainFrame.logicsDispatchAsync = new LogicsDispatchAsync(null, null, null);
        dispatchApart(MainFrame.logicsDispatchAsync);
        JavaScriptObject promise;
        try {
            promise = changes.controller.changeProperty(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED, PValue.UNDEFINED);
        } finally {
            MainFrame.logicsDispatchAsync = pageLogics;
        }
        assertEquals(1, changes.actions.size());
        assertTrue(changes.actions.get(0) instanceof GenerateID);
        ArrayList<String> settled = new ArrayList<>();
        then(promise, answer -> settled.add("resolved"), error -> fail(error));
        delayTestFinish(5000);
        inTurn(() -> {
            hide(changes.controller);
            changes.callbacks.get(0).onSuccess(new GenerateIDResult(123));
        }, () -> {
            assertTrue(settled.isEmpty());
            assertEquals(2, changes.actions.size());
            assertTrue(changes.actions.get(1) instanceof ExecuteEventAction);
            changes.answer(1, false);
        }, () -> {
            assertEquals(Collections.singletonList("resolved"), settled);
            finishTest();
        });
    }

    // In a batch the same calls are plain event requests and share its Promise until the batch's answer.
    public void testNoRequestExecsInABatchWaitForItsAnswer() {
        ChangeServer changes = changes(form -> platformGrid(form, 90, "items"));
        GFormChanges confirm = new GFormChanges();
        confirm.needConfirm = true;
        changes.controller.applyRemoteChanges(confirm, -1);
        ArrayList<JavaScriptObject> made = new ArrayList<>();
        JavaScriptObject promise = changes.controller.batch(() -> {
            for (GAsyncEventExec exec : new GAsyncEventExec[] {new GAsyncCloseForm(), new GAsyncAddRemove(90, false), new GAsyncAddRemove(90, true)}) {
                changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, exec);
                made.add(changes.controller.changeProperty(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED, PValue.UNDEFINED));
            }
        });
        for (JavaScriptObject member : made)
            assertSame(promise, member);
        assertEquals(1, changes.actions.size());
        assertTrue(changes.actions.get(0) instanceof ExecuteBatch);
        assertEquals(3, ((ExecuteBatch) changes.actions.get(0)).requests.size());
        ArrayList<String> settled = new ArrayList<>();
        then(promise, answer -> settled.add("resolved"), error -> fail(error));
        delayTestFinish(5000);
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            assertFalse(answerDialog(ClientMessages.Instance.get().doYouReallyWantToCloseForm(), ClientMessages.Instance.get().no()));
            changes.answerChanges(0);
        }, () -> {
            assertEquals(Collections.singletonList("resolved"), settled);
            assertNoPendingPropertyRequests(changes.controller);
            finishTest();
        });
    }

    private static native void assertNoPendingPropertyRequests(GFormController controller) /*-{
        @junit.framework.Assert::assertTrue(Z)(controller.@lsfusion.gwt.client.form.controller.GFormController::pendingLoadingPropertyRequests.@lsfusion.gwt.client.base.jsni.NativeSIDMap::isEmpty()());
        @junit.framework.Assert::assertTrue(Z)(controller.@lsfusion.gwt.client.form.controller.GFormController::pendingChangePropertyRequests.@lsfusion.gwt.client.base.jsni.NativeSIDMap::isEmpty()());
        @junit.framework.Assert::assertTrue(Z)(controller.@lsfusion.gwt.client.form.controller.GFormController::pendingModifyObjectRequests.@java.util.ArrayList::isEmpty()());
        @junit.framework.Assert::assertTrue(Z)(controller.@lsfusion.gwt.client.form.controller.GFormController::actionDispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::requestPromises.@lsfusion.gwt.client.base.jsni.NativeHashMap::isEmpty()());
    }-*/;

    // A deferred change gets its own request index; an earlier independent answer must not settle it.
    public void testADeferredChangeWaitsForItsLateRequestsAnswer() {
        ChangeServer changes = changes();
        JavaScriptObject earlier = changes.change(1);
        changes.note.asyncExecMap = new HashMap<>();
        changes.note.asyncExecMap.put(GEditBindingMap.CHANGE, new GAsyncEventExec() {
            @Override
            public void exec(GFormController formController, EventHandler handler, EditContext editContext, ExecContext execContext,
                             String actionSID, GPushAsyncInput pushAsyncResult, GEventSource eventSource, ExecCallback onExec) {
                Scheduler.get().scheduleDeferred(() -> formController.syncExecutePropertyEventAction(editContext, handler,
                        execContext.getProperty(), execContext.getFullKey(), pushAsyncResult, actionSID, eventSource, onExec));
            }
        });
        JavaScriptObject late = changes.controller.changeProperty(changes.note, GGroupObjectValue.EMPTY, GEditBindingMap.CHANGE, PValue.UNDEFINED, PValue.UNDEFINED);
        assertEquals(1, changes.actions.size()); // the change's request has not been made yet
        ArrayList<String> settled = new ArrayList<>();
        then(earlier, answer -> settled.add("earlier"), error -> fail(error));
        then(late, answer -> settled.add("late"), error -> fail(error));
        delayTestFinish(5000);
        changes.answer(0, false);
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(2, changes.actions.size());
            assertTrue(((FormRequestAction<?>) changes.actions.get(0)).requestIndex < ((FormRequestAction<?>) changes.actions.get(1)).requestIndex);
            assertEquals(Collections.singletonList("earlier"), settled);
            changes.answer(1, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Arrays.asList("earlier", "late"), settled);
                finishTest();
            });
        });
    }

    // A renderer's change has no call waiting for the answer. The user sees an error, but a cancelled input is as
    // silent as one the user cancelled.
    public void testACancellationNoCallWaitsForShowsNoError() {
        GFormActionDispatcher dispatcher = new GFormActionDispatcher(changes().controller);
        dispatcher.execute(new GControllerExceptionAction("the input is cancelled", true, 0));
        assertFalse(closeDialog("the input is cancelled"));
        dispatcher.execute(new GControllerExceptionAction("the change failed", false, 0));
        assertTrue(closeDialog("the change failed"));
    }

    // a batch's one Promise is rejected once the request is over, with the last refusal and all of them in order,
    // even where one came before the server asked the client to go on with the request
    public void testABatchIsRejectedWithEveryRefusal() {
        ChangeServer changes = changes();
        JavaScriptObject promise = changes.controller.batch(() -> {
            changes.change(5);
            changes.change(6);
        });
        ArrayList<String> settled = new ArrayList<>();
        then(batchRejection(promise), (JavaScriptObject answer) -> settled.add(jsonStringify(answer)), error -> fail(error));
        delayTestFinish(5000);
        changes.answer(0, true, new GControllerExceptionAction("no such row", false, 0));
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            changes.answer(1, false, new GControllerExceptionAction("input cancelled", true, 1));
        }, () -> {
            assertEquals(Collections.singletonList("[\"input cancelled\",true,[[0,\"no such row\",false],[1,\"input cancelled\",true]]]"), settled);
            finishTest();
        });
    }
    // ... and the request's failure, a continuation's after a refusal, rejects it with the failure and the refusal kept
    public void testAFailedContinuationKeepsTheRefusalsBeforeIt() {
        ChangeServer changes = changes();
        JavaScriptObject promise = changes.controller.batch(() -> changes.change(5));
        ArrayList<String> settled = new ArrayList<>();
        then(batchRejection(promise), (JavaScriptObject answer) -> settled.add(jsonStringify(answer)), error -> fail(error));
        delayTestFinish(5000);
        changes.answer(0, true, new GControllerExceptionAction("no such row", false, 0));
        inTurn(() -> {
            assertTrue(settled.isEmpty());
            changes.callbacks.get(1).onFailure(new RuntimeException("the continuation failed"));
        }, () -> {
            assertEquals(Collections.singletonList("[\"the continuation failed\",false,[[0,\"no such row\",false]]]"), settled);
            closeDialog("the continuation failed");
            finishTest();
        });
    }
    private static native JavaScriptObject batchRejection(JavaScriptObject promise) /*-{
        return promise.then(null, function (error) {
            return [error.message, error.cancelled, error.refusals.map(function (refusal) { return [refusal.batchIndex, refusal.message, refusal.cancelled]; })];
        });
    }-*/;

    // a request that fails rejects its Promise with the reason, which the platform shows the user, as it does a failed
    // edit's
    public void testAFailedChangeIsRejectedWithTheReason() {
        ChangeServer changes = changes();
        JavaScriptObject promise = changes.change(5);
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> fail("resolved"), error -> {
            assertEquals("the server failed", error);
            assertTrue(closeDialog("the server failed"));
            finishTest();
        });
        changes.callbacks.get(0).onFailure(new RuntimeException("the server failed"));
    }

    // ... an exec on the form's controller too, when it is a continuation of the request that fails
    public void testAFailedContinuationRejectsAnExecOnTheFormsController() {
        ChangeServer changes = changes();
        JavaScriptObject exec = (JavaScriptObject) call(changes.controller.controller, "exec", "act");
        delayTestFinish(5000);
        then(exec, answer -> fail("resolved"), error -> {
            assertEquals("the continuation failed", error);
            assertTrue(closeDialog("the continuation failed"));
            finishTest();
        });
        changes.answer(0, true); // the server asks the client to go on with the exec
        assertTrue(changes.actions.get(1) instanceof ContinueInvocation);
        changes.callbacks.get(1).onFailure(new RuntimeException("the continuation failed"));
    }
    // a dialog the client shows, saying the text, closed as a user closes it - whether there was one
    public static boolean closeDialog(String text) {
        return answerDialog(text, ClientMessages.Instance.get().close());
    }
    private static native boolean answerDialog(String text, String answer) /*-{
        var dialogs = $doc.querySelectorAll('.modal-content');
        for (var i = 0; i < dialogs.length; i++)
            if (dialogs[i].textContent.indexOf(text) >= 0) {
                var buttons = dialogs[i].querySelectorAll('button');
                for (var j = 0; j < buttons.length; j++)
                    if (buttons[j].textContent === answer) {
                        buttons[j].click();
                        return true;
                    }
            }
        return false;
    }-*/;

    // the calls of a batch make one request, so each returns the batch's Promise - a batch begun inside it too -,
    // resolved when that request is over
    public void testTheCallsOfABatchReturnItsPromise() {
        ChangeServer changes = changes();
        JavaScriptObject[] made = new JavaScriptObject[3];
        JavaScriptObject promise = changes.controller.batch(() -> {
            made[0] = changes.change(5);
            made[1] = changes.controller.batch(() -> made[2] = changes.change(6));
        });
        assertSame(promise, made[0]);
        assertSame(promise, made[1]);
        assertSame(promise, made[2]);
        assertEquals(1, changes.actions.size());
        assertTrue(changes.actions.get(0) instanceof ExecuteBatch);
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> finishTest(), error -> fail(error));
        changes.answer(0, false);
    }

    // a batch that makes no request has nothing to wait for: resolved at once, and nothing sent
    public void testABatchThatSendsNothingIsResolved() {
        ChangeServer changes = changes();
        JavaScriptObject promise = changes.controller.batch(() -> { });
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> {
            assertTrue(changes.actions.isEmpty());
            finishTest();
        }, error -> fail(error));
    }

    // a throw still sends the preceding changes and clears the batch before the next independent request
    public void testAThrowInABatchLeavesTheNextRequestsPromiseIndependent() {
        FilterServer filters = filters();
        GUserFiltersController model = filters.form.model(filters.controller);
        JavaScriptObject[] made = new JavaScriptObject[1];
        RuntimeException failure = new RuntimeException("the view failed");
        try {
            filters.controller.batch(() -> {
                made[0] = filters.controller.batch(() -> model.changeFilter(filters.form.drawn, filters.form.condition(null)));
                throw failure;
            });
            fail("not thrown");
        } catch (RuntimeException caught) {
            assertSame(failure, caught);
        }
        JavaScriptObject next = filters.controller.batch(model::reset);
        assertNotSame(made[0], next);
        assertEquals(2, filters.actions.size());
        assertTrue(filters.actions.get(0) instanceof ExecuteBatch);
        assertTrue(filters.actions.get(1) instanceof ExecuteBatch);
        ArrayList<String> settled = new ArrayList<>();
        then(made[0], answer -> settled.add("batch"), error -> fail(error));
        then(next, answer -> settled.add("next"), error -> fail(error));
        delayTestFinish(5000);
        filters.answer(0, false);
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(Collections.singletonList("batch"), settled);
            filters.answer(1, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Arrays.asList("batch", "next"), settled);
                finishTest();
            });
        });
    }

    // a closed form sends no request, so a change and a batch are refused - their Promise rejected, as a server call on
    // the form's controller is -, and the batch's function is not run
    public void testAChangeAndABatchOfAClosedFormAreRejected() {
        ChangeServer changes = changes();
        closeForm(changes.controller);
        boolean[] ran = {false};
        JavaScriptObject batch = changes.controller.batch(() -> ran[0] = true);
        delayTestFinish(5000);
        then(changes.change(5), answer -> fail("resolved"), error -> {
            assertEquals("Form is closed", error);
            then(batch, answer -> fail("resolved"), batchError -> {
                assertEquals("Form is closed", batchError);
                assertFalse(ran[0]);
                assertTrue(changes.actions.isEmpty());
                finishTest();
            });
        });
    }

    // a filter command - the apply of what waits in the manual apply mode, the platform's panel's - is the Promise of
    // the request it makes, resolved when that request is over
    public void testAFilterCommandIsThePromiseOfItsRequest() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FilterServer filters = filters();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(filters.controller, filters.form.group);
            panel.setControlsVisible(true); // the panel's apply button shown: its manual apply mode
            GUserFiltersController model = filters.form.model(filters.controller);
            model.changeFilter(filters.form.drawn, filters.form.condition(null)); // waits for the apply
            assertTrue(filters.actions.isEmpty());
            JavaScriptObject first = (JavaScriptObject) call(filters.controller.controller, "applyFilters", "items");
            assertSame(first, filters.controller.changeUserFilters(Collections.singletonList(filters.form.group), () -> { }));
            assertSame(first, call(filters.controller.controller, "applyFilters", "items")); // nothing waiting to send
            model.changeFilter(filters.form.drawn, filters.form.condition(PValue.getPValue(5))); // waits again
            JavaScriptObject second = (JavaScriptObject) call(filters.controller.controller, "applyFilters", "items");
            assertSame(second, filters.controller.changeUserFilters(Collections.singletonList(filters.form.group), () -> { }));
            assertSame(second, call(filters.controller.controller, "applyFilters", "items"));
            assertEquals(2, filters.actions.size());
            assertTrue(filters.actions.get(1) instanceof SetUserFilters);
            ArrayList<String> settled = new ArrayList<>();
            then(first, answer -> settled.add("first"), error -> settled.add("rejected: " + error));
            then(second, answer -> settled.add("second"), error -> settled.add("rejected: " + error));
            delayTestFinish(5000);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.emptyList(), settled); // not before the answer
                filters.answerChanges(0);
                Scheduler.get().scheduleDeferred(() -> {
                    assertEquals(Collections.singletonList("first"), settled); // each by its own request's answer
                    assertSame(second, filters.controller.changeUserFilters(Collections.singletonList(filters.form.group), () -> { }));
                    filters.answerChanges(1);
                    Scheduler.get().scheduleDeferred(() -> {
                        assertEquals(Arrays.asList("first", "second"), settled);
                        then((JavaScriptObject) call(filters.controller.controller, "applyFilters", "items"), answer -> finishTest(), error -> fail(error));
                    });
                });
            });
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // With no filters in flight, an apply that sends nothing resolves at once, and one made in a batch is the
    // batch's Promise, whether the call makes a request of its own or not
    public void testAFilterCommandMakingNoRequestIsResolvedAndInABatchItIsTheBatchs() {
        FilterServer filters = filters();
        GUserFiltersController model = filters.form.model(filters.controller);
        JavaScriptObject none = (JavaScriptObject) call(filters.controller.controller, "applyFilters", "items");
        assertTrue(filters.actions.isEmpty());
        JavaScriptObject[] made = new JavaScriptObject[2];
        JavaScriptObject batch = filters.controller.batch(() -> {
            made[0] = (JavaScriptObject) call(filters.controller.controller, "applyFilters", "items"); // nothing waits: no request of its own
            model.changeFilter(filters.form.drawn, filters.form.condition(null)); // sent at once: a request the batch carries
            made[1] = (JavaScriptObject) call(filters.controller.controller, "resetFilters", "items");
        });
        assertSame(batch, made[0]);
        assertSame(batch, made[1]);
        assertEquals(1, filters.actions.size());
        assertTrue(filters.actions.get(0) instanceof ExecuteBatch);
        ArrayList<String> settled = new ArrayList<>();
        then(none, answer -> settled.add("none"), error -> fail(error));
        then(batch, answer -> settled.add("batch"), error -> fail(error));
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(Collections.singletonList("none"), settled); // the batch's waits for its request
            filters.answer(0, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Arrays.asList("none", "batch"), settled);
                finishTest();
            });
        });
    }

    // ... one whose request fails is rejected with the reason, which the platform shows, as a failed change's is
    public void testAFailedFilterCommandIsRejectedWithTheReason() {
        FilterServer filters = filters();
        GUserFiltersController model = filters.form.model(filters.controller);
        model.changeFilter(filters.form.drawn, filters.form.condition(null)); // sent at once
        JavaScriptObject promise = (JavaScriptObject) call(filters.controller.controller, "resetFilters", "items");
        assertEquals(2, filters.actions.size());
        delayTestFinish(5000);
        then(promise, answer -> fail("resolved"), error -> {
            assertEquals("the server failed", error);
            assertTrue(closeDialog("the server failed"));
            finishTest();
        });
        filters.answer(0, false);
        filters.callbacks.get(1).onFailure(new RuntimeException("the server failed"));
    }

    // A successful request may carry no delta; a later read must not wait for that request again.
    public void testFiltersAnsweredWithoutChangesCanBeReadAgain() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        List<GGroupObject> tableGroups = controller.getForm().groupObjects;
        controller.changeFilters(tableGroups, new ArrayList<>());
        JavaScriptObject first = controller.changeUserFilters(tableGroups, () -> { });
        controller.changeFilters(tableGroups, new ArrayList<>());
        JavaScriptObject second = controller.changeUserFilters(tableGroups, () -> { });
        assertNotSame(first, second);
        delayTestFinish(5000);
        then(first, answer -> {
            assertSame(second, controller.changeUserFilters(tableGroups, () -> { }));
            groups.answer(1, false);
        }, error -> fail(error));
        then(second, answer -> {
            JavaScriptObject read = controller.changeUserFilters(tableGroups, () -> { });
            assertNotSame(second, read);
            then(read, readAnswer -> then(controller.changeUserFilters(tableGroups, () -> { }), repeated -> {
                assertEquals(2, groups.actions.size());
                finishTest();
            }, error -> fail(error)), error -> fail(error));
        }, error -> fail(error));
        groups.answer(0, false);
    }

    // A publication subscriber must read the original Promise until the request finishes, even after its delta
    // has been applied: clearing the pending maps there made the subscriber read a new, resolved Promise.
    public void testStateReadsDuringPublicationKeepTheRequestsPromise() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        List<GGroupObject> tableGroups = controller.getForm().groupObjects;
        JavaScriptObject promise = controller.batch(() -> {
            controller.changeFilters(tableGroups, new ArrayList<>());
            controller.expandAll(tableGroups.get(0));
        });
        boolean[] published = {false};
        controller.addReactView(controller.getForm().mainContainer, data -> {
            published[0] = true;
            assertSame(promise, controller.changeUserFilters(tableGroups, () -> { }));
            assertSame(promise, controller.expandNodes(tableGroups, () -> { }));
        });
        delayTestFinish(5000);
        then(promise, answer -> {
            assertTrue(published[0]);
            assertNotSame(promise, controller.changeUserFilters(tableGroups, () -> { }));
            assertNotSame(promise, controller.expandNodes(tableGroups, () -> { }));
            finishTest();
        }, error -> fail(error));
        groups.answerChanges(0);
    }

    // Failure reconciliation publishes before rejecting the request: a subscriber must receive that same rejection.
    public void testStateReadsDuringFailurePublicationKeepTheRequestsPromise() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        List<GGroupObject> tableGroups = controller.getForm().groupObjects;
        JavaScriptObject promise = controller.batch(() -> {
            controller.changeFilters(tableGroups, new ArrayList<>());
            controller.expandAll(tableGroups.get(0));
        });
        boolean[] published = {false};
        controller.addReactView(controller.getForm().mainContainer, data -> {
            published[0] = true;
            assertSame(promise, controller.changeUserFilters(tableGroups, () -> { }));
            assertSame(promise, controller.expandNodes(tableGroups, () -> { }));
        });
        delayTestFinish(5000);
        then(promise, answer -> fail("resolved"), error -> {
            assertEquals("the server failed", error);
            assertTrue(published[0]);
            assertNotSame(promise, controller.changeUserFilters(tableGroups, () -> { }));
            assertNotSame(promise, controller.expandNodes(tableGroups, () -> { }));
            assertTrue(closeDialog("the server failed"));
            finishTest();
        });
        groups.callbacks.get(0).onFailure(new RuntimeException("the server failed"));
    }

    // A closed form refuses a filter command before it runs: what was to reset is still there, nothing more asked.
    public void testAFilterCommandOfAClosedFormIsRejected() {
        FilterServer filters = filters();
        GUserFiltersController model = filters.form.model(filters.controller);
        model.changeFilter(filters.form.drawn, filters.form.condition(null)); // sent at once
        closeForm(filters.controller);
        JavaScriptObject promise = (JavaScriptObject) call(filters.controller.controller, "resetFilters", "items");
        assertTrue(filters.form.filters(filters.controller, filters.form.price));
        assertEquals(1, filters.actions.size());
        delayTestFinish(5000);
        then(promise, answer -> fail("resolved"), error -> {
            assertEquals("Form is closed", error);
            finishTest();
        });
    }

    // A table waits for the latest filter request among its groups, while even an empty batch owns its Promise.
    public void testFiltersOfSeveralGroupsWaitForTheLatestRequest() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        List<GGroupObject> tableGroups = controller.getForm().groupObjects;
        List<GGroupObject> top = Collections.singletonList(tableGroups.get(0)), bottom = Collections.singletonList(tableGroups.get(1));
        controller.changeFilters(top, new ArrayList<>());
        JavaScriptObject first = controller.changeUserFilters(top, () -> { });
        controller.changeFilters(bottom, new ArrayList<>());
        JavaScriptObject second = controller.changeUserFilters(bottom, () -> { });
        assertNotSame(first, second);
        assertSame(second, controller.changeUserFilters(tableGroups, () -> { }));
        assertSame(second, controller.changeUserFilters(Arrays.asList(tableGroups.get(1), tableGroups.get(0)), () -> { }));
        JavaScriptObject[] made = new JavaScriptObject[1];
        JavaScriptObject batch = controller.batch(() -> made[0] = controller.changeUserFilters(tableGroups, () -> { }));
        assertSame(batch, made[0]);
        assertNotSame(second, batch);
        assertEquals(2, groups.actions.size());
        ArrayList<String> settled = new ArrayList<>();
        then(first, answer -> settled.add("first"), error -> fail(error));
        then(second, answer -> settled.add("second"), error -> fail(error));
        then(batch, answer -> settled.add("batch"), error -> fail(error));
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertEquals(Collections.singletonList("batch"), settled);
            groups.answerChanges(0);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Arrays.asList("batch", "first"), settled);
                assertSame(second, controller.changeUserFilters(tableGroups, () -> { }));
                groups.answerChanges(1);
                Scheduler.get().scheduleDeferred(() -> {
                    assertEquals(Arrays.asList("batch", "first", "second"), settled);
                    then(controller.changeUserFilters(tableGroups, () -> { }), answer -> finishTest(), error -> fail(error));
                });
            });
        });
    }

    // A platform tree's command waits for its expansion request without making a batch for it.
    public void testATreeOpeningWaitsForItsExpansionRequest() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GTreeGroup tree = group.parent;
        GGroupObjectValue key = new GGroupObjectValue(group.ID, 1);
        GFormChanges shown = new GFormChanges();
        shown.gridObjects.put(group, new ArrayList<>(Collections.singletonList(key)));
        shown.parentObjects.put(group, new ArrayList<>(Collections.singletonList(GGroupObjectValue.EMPTY)));
        shown.objects.put(group, key);
        NativeHashMap<GGroupObjectValue, Integer> expandables = new NativeHashMap<>();
        expandables.put(key, 1);
        shown.expandables.put(group, expandables);
        controller.applyRemoteChanges(shown, -1);
        Widget page = controller.getFormLayout();
        RootPanel.get().add(page);
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            JavaScriptObject first, second;
            try {
                first = controller.expandNode(group, key);
                assertSame(first, controller.expandNodes(tree.groups, () -> { }));
                second = (JavaScriptObject) call(controller.controller, "expandTree", "t");
                assertEquals(2, groups.actions.size());
                assertTrue(groups.actions.get(0) instanceof ExpandGroupObject);
                assertTrue(groups.actions.get(1) instanceof ExpandGroupObjectRecursive);
                assertNotSame(first, second);
                assertSame(second, controller.expandNodes(tree.groups, () -> { }));
            } finally {
                RootPanel.get().remove(page);
            }
            ArrayList<String> settled = new ArrayList<>();
            then(first, answer -> settled.add("first"), error -> fail(error));
            then(second, answer -> settled.add("second"), error -> fail(error));
            Scheduler.get().scheduleDeferred(() -> {
                assertTrue(settled.isEmpty());
                groups.answerChanges(0);
                Scheduler.get().scheduleDeferred(() -> {
                    assertEquals(Collections.singletonList("first"), settled);
                    assertSame(second, controller.expandNodes(tree.groups, () -> { }));
                    groups.answerChanges(1);
                    Scheduler.get().scheduleDeferred(() -> {
                        assertEquals(Arrays.asList("first", "second"), settled);
                        then(controller.expandNodes(tree.groups, () -> { }), answer -> finishTest(), error -> fail(error));
                    });
                });
            });
        });
    }

    // An opening with no node resolves, shares an enclosing batch's Promise, and rejects on a closed form.
    public void testATreeOpeningWithNoRequestAndOnAClosedForm() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        JavaScriptObject none = (JavaScriptObject) call(controller.controller, "expandCurrent", "t");
        JavaScriptObject[] made = new JavaScriptObject[1];
        JavaScriptObject batch = controller.batch(() -> made[0] = (JavaScriptObject) call(controller.controller, "expandTree", "t"));
        assertSame(batch, made[0]);
        assertTrue(groups.actions.isEmpty());
        closeForm(controller);
        JavaScriptObject closed = (JavaScriptObject) call(controller.controller, "expandCurrent", "t");
        delayTestFinish(5000);
        then(none, answer -> then(batch, batchAnswer -> then(closed, closedAnswer -> fail("resolved"), error -> {
            assertEquals("Form is closed", error);
            finishTest();
        }), error -> fail(error)), error -> fail(error));
    }

    // An expansion can finish without reporting rows; keep only requests that are still in flight.
    public void testExpansionsAnsweredWithoutChangesCanBeReadAgain() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GGroupObject group = controller.getForm().groupObjects.get(0);
        List<GGroupObject> tableGroups = group.parent.groups;
        JavaScriptObject first = controller.expandAll(group);
        JavaScriptObject second = controller.collapseAll(group);
        assertNotSame(first, second);
        assertSame(second, controller.expandNodes(tableGroups, () -> { }));
        delayTestFinish(5000);
        then(first, answer -> {
            assertSame(second, controller.expandNodes(tableGroups, () -> { }));
            groups.answer(1, false);
        }, error -> fail(error));
        then(second, answer -> {
            JavaScriptObject read = controller.expandNodes(tableGroups, () -> { });
            assertNotSame(second, read);
            then(read, readAnswer -> then(controller.expandNodes(tableGroups, () -> { }), repeated -> {
                assertEquals(2, groups.actions.size());
                finishTest();
            }, error -> fail(error)), error -> fail(error));
        }, error -> fail(error));
        groups.answer(0, false);
    }

    // a level of a tree the form shows no property of - SHOWIF hides its one property, of which the server then sends
    // nothing - is in the form's state, its property hidden: the tree made a level's list of its properties with the
    // first one that came, and the state, asking whether the property was shown, failed (a NullPointerException)
    public void testAFormsStateHasATreeLevelNoPropertyOfWhichIsShown() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GForm form = controller.getForm();
        GFormChanges shown = new GFormChanges(); // the top level's property, the one shown
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(new GGroupObjectValue(90, 1), PValue.getPValue(5));
        shown.properties.put(form.getProperty(95), values);
        controller.applyRemoteChanges(shown, -1);
        JavaScriptObject state = field((JavaScriptObject) call(controller.controller, "state"), "groups");
        assertNull(jsonStringify(field(field(field(field(state, "g90"), "properties"), "name90"), "hidden")));
        assertEquals("true", jsonStringify(field(field(field(field(state, "g100"), "properties"), "name100"), "hidden")));
    }

    // members' ordinary requests are answered without an event action callback, each Promise by its own index
    public void testAGroupMembersPromiseWaitsForItsOwnAnswer() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GGroupObject group = controller.getForm().groupObjects.get(0);
        Column column = new Column(controller.getForm().propertyDraws.get(0), GGroupObjectValue.EMPTY);
        JavaScriptObject sorted = controller.changeUserOrders(Collections.singletonList(group),
                () -> controller.getUserOrdersController(group).changeOrder(column, true));
        JavaScriptObject chosen = controller.changeCurrentObject(group, new GGroupObjectValue(group.ID, 1), null, null);
        assertEquals(2, groups.actions.size());
        assertTrue(groups.actions.get(0) instanceof SetPropertyOrders); // its own request, no batch
        assertTrue(groups.actions.get(1) instanceof ChangeGroupObject);
        ArrayList<String> settled = new ArrayList<>();
        then(sorted, answer -> settled.add("sorted"), error -> fail(error));
        then(chosen, answer -> settled.add("chosen"), error -> fail(error));
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            assertTrue(settled.isEmpty());
            groups.answer(0, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.singletonList("sorted"), settled);
                groups.answer(1, false);
                Scheduler.get().scheduleDeferred(() -> {
                    assertEquals(Arrays.asList("sorted", "chosen"), settled);
                    finishTest();
                });
            });
        });
    }

    private static void placeOrders(GGridProperty table) {
        GOrders orders = table.orders;
        orders.nativeSID = "c" + orders.ID;
        orders.sID = "ORDERS(" + table.match(grid -> grid.groupObject.sID, tree -> "TREE " + tree.name) + ")";
        layout(orders);
        table.container.add(orders);
    }
    private static native GPlatformOrdersController ordersEditor(GTableController rows) /*-{
        return rows.@lsfusion.gwt.client.form.object.table.controller.GPlatformTableController::ordersEditor;
    }-*/;

    // ORDERS has a place of its own, but the platform hides its editor with a grid that lost its last column.
    public void testAnOrdersEditorIsShownAndHiddenWithItsTable() {
        ColumnsForm columns = new ColumnsForm(GFormControllerTest::placeOrders, "price");
        GFormController controller = columns.controller;
        GGrid table = columns.group.grid;
        Widget grid = controller.getFormLayout().getBaseComponentViews().get(table).getShowingWidget();
        Widget editor = controller.getFormLayout().getBaseComponentViews().get(table.orders).getShowingWidget();
        assertTrue(grid.isVisible());
        assertTrue(editor.isVisible());

        columns.hide("price");
        assertFalse(grid.isVisible());
        assertFalse(editor.isVisible());

        GFormChanges shown = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> showIf = new NativeHashMap<>();
        showIf.put(GGroupObjectValue.EMPTY, PValue.getPValue(true));
        shown.properties.put(columns.property("price").showIfReader, showIf);
        controller.applyRemoteChanges(shown, 3);
        assertTrue(grid.isVisible());
        assertTrue(editor.isVisible());

        // The menu lives outside the editor. Its own SHOWIF must close the menu even while the grid stays visible.
        GPlatformOrdersController orders = ordersEditor(tableController(controller, table));
        try {
            orders.showMenu();
            PopupMenuItem item = selectedOrder(ordersMenu(orders));
            assertTrue(item.isAttached());
            controller.getFormLayout().setShowIfVisible(table.orders, false);
            controller.applyRemoteChanges(new GFormChanges(), 4);
            assertTrue(grid.isVisible());
            assertFalse(editor.isVisible());
            assertFalse(item.isAttached());
        } finally {
            orders.destroy();
        }
    }

    private static FlexPanel orderChips(GFormController controller, GGridProperty table) {
        FlexPanel editor = (FlexPanel) controller.getFormLayout().getBaseComponentViews().get(table.orders).getShowingWidget();
        return (FlexPanel) editor.getWidget(0);
    }

    // The last level gives the tree one column. The top level's second property is still available
    // to filters, and its sorting keeps its priority when the user turns or removes the visible one.
    public void testAnOrdersEditorKeepsSortingsItDoesNotShow() {
        GFormController controller = catalogTree(form -> {
            form.sessionID = "treeOrders" + (++groupsForms);
            GGroupObject group = form.groupObjects.get(0);
            placeOrders(group.parent);
            form.propertyDraws.get(1).noSort = true;
            GPropertyDraw rank = column(form, 21, "rank", group);
            rank.cellType = rank.valueType;
        });
        server = new GroupServer(controller);
        GForm form = controller.getForm();
        GGroupObject group = form.groupObjects.get(0), other = form.groupObjects.get(1);
        GPropertyDraw rank = form.getProperty(21);
        Column visible = new Column(form.propertyDraws.get(0), GGroupObjectValue.EMPTY);
        Column hidden = new Column(rank, GGroupObjectValue.EMPTY);
        Column noSort = new Column(form.propertyDraws.get(1), GGroupObjectValue.EMPTY);
        LinkedHashMap<Column, Boolean> initial = new LinkedHashMap<>(), otherOrders = new LinkedHashMap<>();
        initial.put(hidden, false);
        initial.put(visible, true);
        otherOrders.put(noSort, true);
        GFormChanges reported = new GFormChanges();
        reported.properties.put(rank, new NativeHashMap<>());
        reported.userOrders.put(group, initial);
        reported.userOrders.put(other, otherOrders);
        controller.applyRemoteChanges(reported, 2);

        GTableController rows = tableController(controller, group.parent);
        List<Pair<Column, String>> filters = rows.getFilterColumns(), sortings = rows.getOrderColumns();
        assertEquals(3, filters.size());
        assertEquals(hidden, filters.get(1).first);
        assertEquals(2, sortings.size());
        assertEquals(visible, sortings.get(0).first);
        assertEquals(noSort, sortings.get(1).first);
        FlexPanel chips = orderChips(controller, group.parent);
        assertEquals(1, chips.getWidgetCount());
        GUserOrdersController model = controller.getUserOrdersController(group);
        assertSame(model, controller.getUserOrdersController(other));

        ((FlexPanel) chips.getWidget(0)).getWidget(0).fireEvent(new ClickEvent() {});
        SetPropertyOrders sent = (SetPropertyOrders) server.actions.get(0);
        assertEquals(Collections.singleton(group.ID), sent.orders.keySet());
        List<GPropertyOrderDTO> changed = sent.orders.get(group.ID);
        assertEquals(2, changed.size());
        assertEquals(rank.ID, changed.get(0).propertyID);
        assertFalse(changed.get(0).ascending);
        assertEquals(visible.property.ID, changed.get(1).propertyID);
        assertFalse(changed.get(1).ascending);
        assertTrue(initial.get(visible)); // the form's former list was not mutated
        assertSame(otherOrders, model.getOrders(other));

        ((FlexPanel) chips.getWidget(0)).getWidget(1).fireEvent(new ClickEvent() {});
        assertEquals(0, chips.getWidgetCount());
        List<GPropertyOrderDTO> remaining = ((SetPropertyOrders) server.actions.get(1)).orders.get(group.ID);
        assertEquals(1, remaining.size());
        assertEquals(rank.ID, remaining.get(0).propertyID);
        assertFalse(remaining.get(0).ascending);
        assertEquals(Collections.singletonList(hidden), new ArrayList<>(model.getOrders(group).keySet()));
    }

    // React owns the rows. Dropping and showing a column changes the platform's chips
    // without the server sending the sortings again.
    public void testAnOrdersEditorFollowsTheColumnsOfReactRows() {
        GForm form = leafGridForm();
        GGroupObject group = form.groupObjects.get(0);
        placeOrders(group.grid);
        GPropertyDraw price = form.propertyDraws.get(0);
        GFormController controller = controllerApart(form);
        GFormChanges shown = new GFormChanges();
        shown.properties.put(price, new NativeHashMap<>());
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(new Column(price, GGroupObjectValue.EMPTY), true);
        shown.userOrders.put(group, orders);
        controller.applyRemoteChanges(shown, 1);
        FlexPanel chips = orderChips(controller, group.grid);
        assertEquals(1, chips.getWidgetCount());

        GFormChanges hidden = new GFormChanges();
        hidden.dropProperties.add(price);
        controller.applyRemoteChanges(hidden, 2);
        assertEquals(0, chips.getWidgetCount());

        GFormChanges back = new GFormChanges();
        back.properties.put(price, new NativeHashMap<>());
        controller.applyRemoteChanges(back, 3);
        assertEquals(1, chips.getWidgetCount());
        assertSame(orders, controller.getUserOrdersController(group).getOrders(group));
    }

    // The table is switched to another view, which has no columns yet. A delta older than the switch, a row change in
    // flight, leaves the chips as they are.
    public void testAnOrdersEditorKeepsItsSortingsOverADeltaOlderThanAViewSwitch() {
        ColumnsForm columns = new ColumnsForm(grid -> {
            placeOrders(grid);
            grid.groupObject.isMap = true;
        }, "price");
        columns.form.sessionID = "ordersViewSwitch";
        GFormController controller = columns.controller;
        GGrid table = columns.group.grid;
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(new Column(columns.property("price"), GGroupObjectValue.EMPTY), true);
        GFormChanges sorted = new GFormChanges();
        sorted.userOrders.put(columns.group, orders);
        controller.applyRemoteChanges(sorted, 2);
        FlexPanel chips = orderChips(controller, table);
        assertEquals(1, chips.getWidgetCount());

        long[] switched = new long[1];
        ((GListViewController) tableController(controller, table)).changeListView(GListViewType.MAP, requestIndex -> switched[0] = requestIndex);
        controller.applyRemoteChanges(new GFormChanges(), (int) switched[0] - 1);
        assertEquals(1, chips.getWidgetCount());
    }
    // a SHOWIF that comes with none of its property's values, in an answer older than the switch to a group's React CUSTOM,
    // of a property the platform draws in the view's rows (PROPERTY(perKind(i)) { custom = NULL; }): the panel it is
    // drawn in is made with the view and has no such property yet - the switch's own answer brings it, with its SHOWIF
    public void testAShowIfOlderThanAViewSwitchComesBeforeThePropertyThePlatformDraws() {
        JavaScriptObject restore = installReactView("ReactCards");
        try {
            FiltersForm filters = new FiltersForm(false);
            filters.form.sessionID = "showIfOlderThanSwitch";
            filters.inColumns(false);
            filters.platformRows();
            filters.group.customRenderFunction = "ReactCards";
            RowsForm.perRow(filters.perKind, new GInputBindingEvent(null, ANY));
            filters.perKind.platformDrawn = false; // ... in a group's CUSTOM, not in the grid the group is in first
            filters.perKind.explicitCustom = true;
            filters.deliver(true);
            GFormController controller = filters.controller();
            dispatchApart(controller);
            filters.deliverColumns(controller);

            long[] switched = new long[1];
            ((GListViewController) tableController(controller, filters.group.grid)).changeListView(GListViewType.CUSTOM, requestIndex -> switched[0] = requestIndex);
            GPlatformRowsPanelController panel = controller.getRowsPanelController(filters.perKind);
            GGroupObjectValue one = new GGroupObjectValue(filters.group.ID, 1), seven = new GGroupObjectValue(filters.columnKinds.ID, 7), eight = new GGroupObjectValue(filters.columnKinds.ID, 8);
            GFormChanges older = new GFormChanges(); // it shows both columns
            NativeHashMap<GGroupObjectValue, PValue> showIfs = new NativeHashMap<>();
            showIfs.put(seven, PValue.getPValue(true));
            showIfs.put(eight, PValue.getPValue(true));
            older.properties.put(filters.perKind.showIfReader, showIfs);
            controller.applyRemoteChanges(older, (int) switched[0] - 1);
            assertFalse(panel.isPropertyShown(filters.perKind));

            GFormChanges own = new GFormChanges(); // the switch's own: the rows, and the property, its SHOWIF hiding 8
            own.gridObjects.put(filters.group, new ArrayList<>(Arrays.asList(one, new GGroupObjectValue(filters.group.ID, 2))));
            own.objects.put(filters.group, one);
            controller.applyRemoteChanges(own, (int) switched[0]);
            filters.deliverColumns(controller, (int) switched[0]);
            assertTrue(panel.isPropertyShown(filters.perKind));
            assertTrue(panel.isColumnShown(filters.perKind, seven));
            assertFalse(panel.isColumnShown(filters.perKind, eight));
        } finally {
            GwtClientUtils.call(restore);
        }
    }
    private static native Object tableView(GFormController controller, GGrid grid) /*-{
        var rows = @lsfusion.gwt.client.form.controller.GFormControllerTest::tableController(*)(controller, grid);
        return rows.@lsfusion.gwt.client.form.object.table.controller.GPlatformTableController::view;
    }-*/;
    private static JavaScriptObject reactCustomData(GFormController controller, GGrid grid) {
        return reactCustomData(tableView(controller, grid));
    }
    private static native JavaScriptObject reactCustomData(Object view) /*-{
        return view.@lsfusion.gwt.client.form.object.table.grid.view.GReactCustom::root.@lsfusion.gwt.client.base.view.ReactRoot::lastData;
    }-*/;

    // With ORDERS placed the header shows no direction. The same key matches the first row
    // in the first column and the second row in the sorted column.
    public void testQuickSearchUsesTheSortedColumnWithOrdersPlaced() {
        ColumnsForm columns = new ColumnsForm(GFormControllerTest::placeOrders, "price", "qty");
        GGroupObject group = columns.group;
        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> prices = new NativeHashMap<>(), quantities = new NativeHashMap<>();
        prices.put(new GGroupObjectValue(group.ID, 1), PValue.getPValue(7));
        quantities.put(new GGroupObjectValue(group.ID, 2), PValue.getPValue(7));
        changes.properties.put(columns.property("price"), prices);
        changes.properties.put(columns.property("qty"), quantities);
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        orders.put(new Column(columns.property("qty"), GGroupObjectValue.EMPTY), false);
        changes.userOrders.put(group, orders);
        columns.controller.applyRemoteChanges(changes, 2);
        GGridTable grid = columns.grid();
        assertNull(grid.sortableHeaderManager.getSortDirection(1));
        assertEquals(0, grid.getSelectedRow());
        quickSearch(grid, Document.get().createKeyPressEvent(false, false, false, false, '7'));
        assertEquals(1, grid.getSelectedRow());
    }
    private static native void quickSearch(GGridTable grid, NativeEvent key) /*-{
        grid.@lsfusion.gwt.client.form.object.table.grid.view.GGridTable::quickSearch(*)(key);
    }-*/;

    // A column offered by the open menu may have disappeared or acquired a descending sorting in the meantime.
    // Choosing it then leaves the server's sortings alone and sends no request.
    public void testAnOrdersMenuChecksItsColumnAgainWhenChosen() {
        ColumnsForm columns = new ColumnsForm(GFormControllerTest::placeOrders, "price", "qty", "amount");
        columns.form.sessionID = "ordersMenu" + (++groupsForms);
        GFormController controller = columns.controller;
        server = new GroupServer(controller);
        GGroupObject group = columns.group;
        GUserOrdersController model = controller.getUserOrdersController(group);
        GPlatformOrdersController editor = ordersEditor(tableController(controller, group.grid));
        PopupMenuPanel menu = ordersMenu(editor);
        try {
            editor.showMenu();
            columns.hide("price");
            selectedOrder(menu).getCommand().execute();
            assertTrue(model.getOrders(group).isEmpty());

            editor.showMenu();
            Column qty = new Column(columns.property("qty"), GGroupObjectValue.EMPTY);
            GFormChanges reported = new GFormChanges();
            LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
            orders.put(qty, false);
            reported.userOrders.put(group, orders);
            controller.applyRemoteChanges(reported, 3);
            selectedOrder(menu).getCommand().execute();
            assertEquals(Boolean.FALSE, model.getDirection(qty));
            assertTrue(server.actions.isEmpty());

            editor.showMenu();
            selectedOrder(menu).getCommand().execute();
            assertEquals(Boolean.TRUE, model.getDirection(new Column(columns.property("amount"), GGroupObjectValue.EMPTY)));
            assertEquals(1, server.actions.size());

            // All the remaining columns are sorted. The add button must not open an empty popup.
            editor.showMenu();
            assertFalse(menu.isShowing());
        } finally {
            editor.destroy();
        }
    }
    private static native PopupMenuPanel ordersMenu(GPlatformOrdersController editor) /*-{
        var view = editor.@lsfusion.gwt.client.form.order.user.controller.GPlatformOrdersController::view;
        return view.@lsfusion.gwt.client.form.order.user.view.GOrdersView::menu;
    }-*/;
    private static native PopupMenuItem selectedOrder(PopupMenuPanel menu) /*-{
        return menu.@lsfusion.gwt.client.base.view.popup.PopupMenuPanel::selectedItem;
    }-*/;

    // A tree's groups are sorted in ONE request, each group's whole list in it - its sortings, of its properties -, the
    // Promise settled by its answer; in a batch the batch's.
    public void testOrdersOfSeveralGroupsGoInOneRequestAndJoinABatch() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GForm form = controller.getForm();
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>();
        for (GPropertyDraw property : form.propertyDraws)
            orders.put(new Column(property, GGroupObjectValue.EMPTY), true);
        GUserOrdersController model = controller.getUserOrdersController(form.groupObjects.get(0));
        JavaScriptObject sorted = controller.changeUserOrders(form.groupObjects, () -> model.changeOrders(orders));
        JavaScriptObject[] made = new JavaScriptObject[1];
        JavaScriptObject batch = controller.batch(() -> made[0] = controller.changeUserOrders(form.groupObjects, () -> model.changeOrders(orders)));
        assertSame(batch, made[0]);
        assertNotSame(sorted, batch);
        assertEquals(2, groups.actions.size());
        SetPropertyOrders order = (SetPropertyOrders) groups.actions.get(0);
        assertEquals(Arrays.asList(form.groupObjects.get(0).ID, form.groupObjects.get(1).ID), new ArrayList<>(order.orders.keySet()));
        for (int i = 0; i < 2; i++) {
            List<GPropertyOrderDTO> groupOrders = order.orders.get(form.groupObjects.get(i).ID);
            assertEquals(1, groupOrders.size());
            assertEquals(form.propertyDraws.get(i).ID, groupOrders.get(0).propertyID);
            assertTrue(groupOrders.get(0).ascending);
        }
        assertEquals(1, ((ExecuteBatch) groups.actions.get(1)).requests.size());
        ArrayList<String> settled = new ArrayList<>();
        then(sorted, answer -> settled.add("sorted"), error -> fail(error));
        then(batch, answer -> settled.add("batch"), error -> fail(error));
        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            groups.answer(0, false);
            Scheduler.get().scheduleDeferred(() -> {
                assertEquals(Collections.singletonList("sorted"), settled);
                groups.answer(1, false);
                Scheduler.get().scheduleDeferred(() -> {
                    assertEquals(Arrays.asList("sorted", "batch"), settled);
                    finishTest();
                });
            });
        });
    }

    // A failed sorting request rejects the operation's Promise with the platform's error - a tree's too: its groups'
    // lists go in that one request, so no later answer covers the failure of its first group's.
    public void testAFailedSortingRequestRejectsItsPromise() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        List<GGroupObject> tree = controller.getForm().groupObjects;
        GUserOrdersController model = controller.getUserOrdersController(tree.get(0));
        JavaScriptObject sorted = controller.changeUserOrders(tree, () -> model.changeOrders(new LinkedHashMap<>()));
        delayTestFinish(5000);
        then(sorted, answer -> fail("resolved"), error -> {
            assertEquals("the sorting failed", error);
            assertTrue(closeDialog("the sorting failed"));
            assertEquals(1, groups.actions.size());
            finishTest();
        });
        groups.callbacks.get(0).onFailure(new RuntimeException("the sorting failed"));
        for (int i = 1; i < groups.callbacks.size(); i++) // a request of a later group, if any, answered
            groups.answer(i, false);
    }

    // An operation that sends nothing resolves at once: a selection still held back is not waited for.
    public void testAnOperationMakingNoRequestDoesNotWaitForAnEarlierDelayedSelection() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GGroupObject group = controller.getForm().groupObjects.get(0);
        controller.changeGroupObjectLater(group, new GGroupObjectValue(group.ID, 1), null, null);
        assertTrue(groups.actions.isEmpty());
        JavaScriptObject none = controller.changeUserOrders(Collections.emptyList(), () -> GUserOrdersController.NONE.changeOrders(new LinkedHashMap<>()));
        assertTrue(groups.actions.isEmpty()); // no request of its own: the selection still held back, not waited for
        delayTestFinish(5000);
        then(none, answer -> finishTest(), error -> fail(error));
    }

    // A closed form refuses an operation before it changes the form's state.
    public void testAnOperationOfAClosedFormIsRejectedBeforeItRuns() {
        GroupServer groups = groups();
        GFormController controller = groups.controller;
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GGroupObjectValue before = controller.getGroupController(group).getSelectedKey();
        closeForm(controller);
        JavaScriptObject chosen = controller.changeCurrentObject(group, new GGroupObjectValue(group.ID, 1), null, null);
        assertEquals(before, controller.getGroupController(group).getSelectedKey());
        assertTrue(groups.actions.isEmpty());
        delayTestFinish(5000);
        then(chosen, answer -> fail("resolved"), error -> {
            assertEquals("Form is closed", error);
            finishTest();
        });
    }

    public void testAGridOfItsOwnIsSizedByItsColumns() {
        GForm form = leafGridForm();
        GGrid grid = form.groupObjects.get(0).grid;

        // no window to open it in: no forms controller
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "leafGrid", 0, null);

        // the grid's view as the main container lays it out: its base size along the container, a vertical one - the
        // grid's height, its rows' by its columns' (a style here keeps no calc() size to read the width from)
        Widget view = controller.getFormLayout().getBaseComponentViews().get(grid).getShowingWidget();
        while (!(view.getLayoutData() instanceof FlexPanel.WidgetLayoutData))
            view = view.getParent();
        GSize laidOut = ((FlexPanel.WidgetLayoutData) view.getLayoutData()).flex.baseFlexBasis;
        assertEquals(grid.getHeight().getString(), laidOut.getString());
    }

    // the count a list group gets for its pivot, COUNT(<group>), shown only in the pivot, of a group whose rows a React
    // view draws, which is never in it: React keeps nothing of it, and the server sends nothing of it (#1892). A delta
    // that carries its values all the same - as the server's answer to a CANCEL did, for such a group on a page a tab
    // strip does not show - is applied without them; it used to fail the whole answer, the client actions after it too
    public void testAValueOfACountReactKeepsNothingOfIsDropped() {
        GForm form = leafGridForm();
        GPropertyDraw count = count(form, 22, form.groupObjects.get(0));
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "leafGrid", 0, null);

        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(new GGroupObjectValue(10, 1), null); // the values of a property not read yet: none
        changes.properties.put(count, values);
        changes.needConfirm = true; // what the form takes after the values: the rest of the delta
        controller.applyRemoteChanges(changes, 1);
        assertTrue(controller.needConfirm());
    }

    // ... and its drop, as the answer that showed that page then sent, the count having been taken as shown there
    public void testADropOfACountReactKeepsNothingOfIsDropped() {
        GForm form = leafGridForm();
        GPropertyDraw count = count(form, 22, form.groupObjects.get(0));
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "leafGrid", 0, null);

        GFormChanges changes = new GFormChanges();
        changes.dropProperties.add(count);
        changes.needConfirm = true;
        controller.applyRemoteChanges(changes, 1);
        assertTrue(controller.needConfirm());
    }

    // ... and a component React draws that the design does not name: React keeps nothing of it either, nothing of it is
    // sent, and a delta that carries its class all the same is applied without it
    public void testAClassOfAComponentReactKeepsNothingOfIsDropped() {
        GForm form = form("board");
        GContainer board = new GContainer(); // NEW board { custom = 'Board'; ... }
        board.ID = 2; board.nativeSID = "c2"; board.sID = "board"; board.custom = "Board"; board.react = true;
        board.container = form.mainContainer; form.mainContainer.children.add(board);
        layout(board);
        GContainer unnamed = new GContainer(); // ... with a container in it the design does not name
        unnamed.ID = 3; unnamed.nativeSID = "c3";
        unnamed.container = board; board.children.add(unnamed);
        layout(unnamed);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "board", 0, null);

        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, null);
        changes.properties.put(unnamed.elementClassReader, values);
        changes.needConfirm = true;
        controller.applyRemoteChanges(changes, 1);
        assertTrue(controller.needConfirm());
    }

    // a tree React takes down and draws again where it is - a development React's strict effects, which run no host's
    // ref in between - keeps what it placed: told that its tree is gone and that it is drawn, a container's view
    // parks nothing and forgets no host. It is the host's own cleanup that gives the view up
    public void testAReactTreeDrawnAgainWhereItIsKeepsWhatItPlaced() {
        GForm form = form("strict");
        GContainer board = container(2, "board", form.mainContainer), inner = container(3, "inner", board);
        board.custom = "Board"; board.react = true; // NEW board { custom = 'Board'; NEW inner { custom = NULL; } }
        inner.platformDrawn = true;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "strict", 0, null);
        JavaScriptObject placement = placement(controller.getFormLayout().getContainerView(board));
        Element host = Document.get().createDivElement();
        try {
            JavaScriptObject unmount = place(placement, "inner", host, null, null);
            assertEquals(1, host.getChildCount());
            takeDown(placement);
            drawAgain(placement);
            assertEquals(1, host.getChildCount());
            GwtClientUtils.call(unmount);
            assertEquals(0, host.getChildCount());
        } finally {
            takeDown(placement); // ... and with it what the tree drawn again asked to tell the server, which is not there
        }
    }
    // ... and two <Platform>s given one element - their refs merged - each take their own view down: a host's cleanup
    // undoes the placement of its own name
    public void testTwoPlatformsGivenOneElementEachTakeTheirOwnViewDown() {
        GForm form = form("merged");
        GContainer board = container(2, "board", form.mainContainer), first = container(3, "first", board), second = container(4, "second", board);
        board.custom = "Board"; board.react = true; // NEW board { custom = 'Board'; NEW first { custom = NULL; } NEW second { custom = NULL; } }
        first.platformDrawn = true;
        second.platformDrawn = true;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "merged", 0, null);
        JavaScriptObject placement = placement(controller.getFormLayout().getContainerView(board));
        Element host = Document.get().createDivElement();
        try {
            JavaScriptObject unmountFirst = place(placement, "first", host, null, null);
            Node firstView = host.getChild(0);
            JavaScriptObject unmountSecond = place(placement, "second", host, null, null);
            assertEquals(2, host.getChildCount());
            GwtClientUtils.call(unmountFirst);
            assertEquals(1, host.getChildCount());
            assertNotSame(firstView, host.getChild(0));
            GwtClientUtils.call(unmountSecond);
            assertEquals(0, host.getChildCount());
        } finally {
            takeDown(placement);
        }
    }
    // what a React container's view hands its component's tree to place with and to be told by (ReactRoot's context)
    private static native JavaScriptObject placement(Object view) /*-{
        return view.@lsfusion.gwt.client.form.design.view.ReactContainerView::root.@lsfusion.gwt.client.base.view.ReactRoot::context.view;
    }-*/;
    // ... the placement a <Platform> asks for: its unmount
    private static native JavaScriptObject place(JavaScriptObject placement, String name, Element host, JavaScriptObject row, JavaScriptObject column) /*-{
        return placement.mount(name, host, row, column);
    }-*/;
    private static native void takeDown(JavaScriptObject placement) /*-{ placement.gone(); }-*/;
    private static native void drawAgain(JavaScriptObject placement) /*-{ placement.drawn(); }-*/;

    // the form waiting for the server, on its Refresh button React draws - the property that shows it, drawAsync -, as
    // on the platform's button of it: the button's entry says `loading` from the moment an asynchronous request of the
    // form's has waited the dispatcher's timeout - one answered sooner shows nothing -, until its answer comes; a view
    // that does not draw the button is not given anything anew (#1669)
    public void testTheRefreshButtonReactDrawsSaysWhileTheFormWaitsForTheServer() {
        GForm form = form("busy");
        GContainer board = container(2, "board", form.mainContainer), other = container(3, "other", form.mainContainer);
        board.custom = "Board"; board.react = true; // NEW board { custom = 'Board'; MOVE PROPERTY(formRefresh()); }
        other.custom = "Other"; other.react = true; // NEW other { custom = 'Other'; }
        GPropertyDraw refresh = column(form, 20, "formRefresh", null);
        refresh.isList = false; refresh.valueType = GActionType.instance; refresh.drawAsync = true;
        refresh.container = board; board.children.add(refresh);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "busy", 0, null);
        Object view = controller.getFormLayout().getContainerView(board);
        Object otherView = controller.getFormLayout().getContainerView(other);
        JavaScriptObject otherData = published(otherView);
        RemoteDispatchAsync dispatcher = dispatcher(controller);
        assertEquals(0, dispatcher.asyncCount); // nothing sent yet

        dispatcher.onAsyncStarted(); // a request answered before the timeout
        dispatcher.onAsyncFinished();
        delayTestFinish(5000);
        inTurn(() -> {
            assertNull(loading(published(view), "formRefresh")); // ... shows nothing
            dispatcher.onAsyncStarted(); // one that waits
        }, () -> {
            assertEquals(Boolean.TRUE, loading(published(view), "formRefresh"));
            dispatcher.onAsyncFinished(); // ... and its answer
        }, () -> {
            assertNull(loading(published(view), "formRefresh"));
            assertSame(otherData, published(otherView));
            finishTest();
        });
    }
    // the steps, each well after the one before - past the time the form's dispatcher lets a request wait before it
    // shows it (RemoteDispatchAsync.ASYNC_TIME_OUT) -, in a GWT entry of its own, as a timer runs: what a step writes
    // outside a change is published when it exits
    private static void inTurn(Runnable... steps) {
        new Timer() {
            int next;
            @Override
            public void run() {
                steps[next++].run();
                if (next < steps.length)
                    schedule(200);
            }
        }.schedule(200);
    }
    // the form's dispatcher, which counts its requests, what a React container's view was last given, and the
    // `loading` of an entry in it, null where there is none - read where the client keeps them
    // a form closed as the server closes it: hidden (hideForm), then its dispatcher closed (destroyForm)
    public static FormDispatchAsync closeForm(GFormController controller) {
        hide(controller);
        FormDispatchAsync dispatcher = (FormDispatchAsync) dispatcher(controller);
        dispatcher.close();
        return dispatcher;
    }
    private static native void hide(GFormController controller) /*-{
        controller.@lsfusion.gwt.client.form.controller.GFormController::formHidden = true;
    }-*/;
    public static native RemoteDispatchAsync dispatcher(GFormController controller) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::dispatcher;
    }-*/;
    private static native int queuedRequests(RemoteDispatchAsync dispatcher) /*-{
        return dispatcher.@lsfusion.gwt.client.RemoteDispatchAsync::q.@java.util.LinkedList::size()();
    }-*/;
    private static native JavaScriptObject published(Object view) /*-{
        return view.@lsfusion.gwt.client.form.design.view.ReactContainerView::state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::lastPublished;
    }-*/;
    private static native Boolean loading(JavaScriptObject data, String name) /*-{ return data[name].loading; }-*/;

    // a change of a property React draws, made while the form does not show it - the change of another property
    // predicted for it, the classic changeProperty -, marks no `loading`, as the platform's panel, which has no view of
    // it then, marks none: the answer takes `loading` off only what the form shows, so a mark made while it was hidden
    // stayed once it was shown
    public void testAPropertyReactDrawsMarksNoLoadingWhileHidden() {
        GForm form = form("hiddenLoading");
        GContainer board = container(2, "board", form.mainContainer); // NEW board { custom = 'Board'; MOVE PROPERTY(note()); }
        board.custom = "Board"; board.react = true;
        GPropertyDraw note = column(form, 20, "note", null);
        note.isList = false;
        note.container = board; board.children.add(note);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges()); // the form does not show it yet
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "hiddenLoading", 0, null);
        Object view = controller.getFormLayout().getContainerView(board);

        controller.setLoadingValueAt(note, GGroupObjectValue.EMPTY, PValue.UNDEFINED, 1); // a change of it, request 1
        controller.applyRemoteChanges(new GFormChanges(), 1); // ... answered
        GFormChanges shown = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue(5));
        shown.properties.put(note, values);
        controller.applyRemoteChanges(shown, 2); // ... and then shown
        assertNull(loading(published(view), "note"));
    }

    // a change whose answer says the server holds the property's values back (GPendingReader) stays in the cell - the
    // answer brings none of them, and what the server made of the change is not read yet -, while one whose answer says
    // nothing of the property goes back to the value before it
    public void testAChangeStaysWhenItsAnswerHoldsTheValuesBack() {
        ChangeServer changes = changes();
        GFormController controller = changes.controller;
        GPropertyDraw note = changes.note;
        Object view = controller.getFormLayout().getContainerView(note.container);
        controller.applyRemoteChanges(read(note, 1, new GFormChanges()), -1);
        changes.change(5);
        controller.applyRemoteChanges(pending(note, true), (int) ((FormRequestAction<?>) changes.actions.get(0)).requestIndex);
        assertEquals("5", value(published(view), "note"));
        changes.answer(0, false);

        changes.change(7);
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) changes.actions.get(1)).requestIndex);
        assertEquals("5", value(published(view), "note"));
        changes.answer(1, false);
    }
    // ... a delta in which the server holds the property's values back, or holds them back no longer
    private static GFormChanges pending(GPropertyDraw property, boolean pending) {
        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, pending ? PValue.getPValue(true) : null);
        changes.properties.put(property.pendingReader, values);
        return changes;
    }
    // ... and one that brings its value, with what `changes` brings
    private static GFormChanges read(GPropertyDraw property, int value, GFormChanges changes) {
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, PValue.getPValue(value));
        changes.properties.put(property, values);
        return changes;
    }
    private static native String value(JavaScriptObject data, String name) /*-{ return data[name].value == null ? null : '' + data[name].value; }-*/;

    // ... and the property keeps the values it has meanwhile, and says `pending` on its entry where React draws it: from
    // the delta that says so, which brings no values, to the one that reads them
    public void testAPropertyReactDrawsSaysPendingWhileItsValuesAreHeldBack() {
        ChangeServer changes = changes();
        GFormController controller = changes.controller;
        GPropertyDraw note = changes.note;
        Object view = controller.getFormLayout().getContainerView(note.container);
        controller.applyRemoteChanges(read(note, 1, new GFormChanges()), -1);
        assertNull(pending(published(view), "note"));
        controller.applyRemoteChanges(pending(note, true), -1);
        assertEquals("1", value(published(view), "note"));
        assertEquals(Boolean.TRUE, pending(published(view), "note"));
        controller.applyRemoteChanges(read(note, 2, pending(note, false)), -1);
        assertEquals("2", value(published(view), "note"));
        assertNull(pending(published(view), "note"));
    }
    private static native Boolean pending(JavaScriptObject data, String name) /*-{ return data[name].pending; }-*/;

    // two changes of a cell, the second sent before the first is answered, both refused - the server changes nothing -,
    // go back to the value before the first: the second went back to the first's value, which the server never had
    public void testTwoChangesOfACellBothRefusedGoBackToTheValueBeforeTheFirst() {
        ChangeServer changes = changes();
        GFormController controller = changes.controller;
        GPropertyDraw note = changes.note;
        Object view = controller.getFormLayout().getContainerView(note.container);
        controller.applyRemoteChanges(read(note, 1, new GFormChanges()), -1);
        changes.change(5);
        changes.change(7);
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) changes.actions.get(0)).requestIndex);
        changes.answer(0, false);
        assertEquals("7", value(published(view), "note"));
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) changes.actions.get(1)).requestIndex);
        changes.answer(1, false);
        assertEquals("1", value(published(view), "note"));
    }
    // ... and the second alone refused goes back to the value the answer to the first brings - what the server made of
    // the first change, 6 of 5 here -, not to the value the first change showed
    public void testTheSecondOfTwoChangesOfACellRefusedGoesBackToTheValueTheFirstsAnswerBrings() {
        ChangeServer changes = changes();
        GFormController controller = changes.controller;
        GPropertyDraw note = changes.note;
        Object view = controller.getFormLayout().getContainerView(note.container);
        controller.applyRemoteChanges(read(note, 1, new GFormChanges()), -1);
        changes.change(5);
        changes.change(7);
        controller.applyRemoteChanges(read(note, 6, new GFormChanges()), (int) ((FormRequestAction<?>) changes.actions.get(0)).requestIndex);
        changes.answer(0, false);
        assertEquals("7", value(published(view), "note"));
        controller.applyRemoteChanges(new GFormChanges(), (int) ((FormRequestAction<?>) changes.actions.get(1)).requestIndex);
        changes.answer(1, false);
        assertEquals("6", value(published(view), "note"));
    }

    // a changeProperty with no value of a property whose change asks for one left the agent with a call that only runs.
    // Ask the tools the page registers for both answers: what the agent is told to give, and what the change answers then
    public void testThePagesChangeWithNoValueAsksTheAgentForAString() {
        ChangeServer changes = changes();
        GStringType type = new GStringType(GExtInt.UNLIMITED, false, false);
        changes.note.hasChangeAction = true;
        changes.note.cellType = changes.note.externalChangeType = type;
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncInput(type, false, null, null, null));
        JavaScriptObject tools = pageTools();
        JavaScriptObject promise = pageChange(tools, changes.controller);
        changes.answer(0, true, new GRequestUserInputAction(type, null, false, false, null, null, null));
        assertFalse(changes.controller.isEditing());
        delayTestFinish(5000);
        then(promise, (JavaScriptObject answer) -> later(() -> {
            assertFalse(changes.controller.isEditing());
            assertNotNull("lsfusion_client returned " + jsonStringify(answer) + ", editing=" + changes.controller.isEditing(), field(answer, "waiting"));
            assertTrue(MainFrame.isModalPopup());
            assertEquals("{\"input\":{\"type\":\"string\"},\"answers\":[\"cancel\"]}", jsonStringify(field(answer, "waiting")));
            JavaScriptObject result = pageValue(tools, field(answer, "operation"), "renamed");
            assertFalse(MainFrame.isModalPopup());
            GUserInputResult entered = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
            assertEquals("renamed", entered.getValues()[0]);
            changes.answer(1, false);
            then(result, (JavaScriptObject done) -> later(() -> {
                assertEquals("{}", jsonStringify(done));
                finishTest();
            }), error -> later(() -> fail(error)));
        }), error -> later(() -> fail(error)));
    }
    // the page's own tools are there as soon as it registers them, before the server answers with its catalog
    private static native JavaScriptObject pageTools() /*-{
        var tools = {}, fetch = $wnd.fetch, context = $doc.modelContext;
        try {
            $doc.modelContext = {registerTool: function (tool) { tools[tool.name] = tool; }};
            $wnd.fetch = function () { return new $wnd.Promise(function () {}); };
            @lsfusion.gwt.client.form.controller.WebMCP::register(*)('mcp', null, null);
            return tools;
        } finally {
            $doc.modelContext = context;
            $wnd.fetch = fetch;
        }
    }-*/;
    // ... in the form, a dialog over it or not, as a call that names the form is made: `{}` is no form under a dialog
    private static native JavaScriptObject pageChange(JavaScriptObject tools, GFormController form) /*-{
        var current = @lsfusion.gwt.client.view.MainFrame::currentForm, modal = @lsfusion.gwt.client.view.MainFrame::modalPopup;
        var container = form.@GFormController::formContainer;
        container.@lsfusion.gwt.client.form.view.FormContainer::form = form;
        try {
            @lsfusion.gwt.client.view.MainFrame::currentForm = container;
            @lsfusion.gwt.client.view.MainFrame::modalPopup = false;
            return tools.lsfusion_client.execute({form: {}, method: 'changeProperty', args: {property: 'note'}});
        } finally {
            @lsfusion.gwt.client.view.MainFrame::currentForm = current;
            @lsfusion.gwt.client.view.MainFrame::modalPopup = modal;
        }
    }-*/;
    private static native JavaScriptObject pageValue(JavaScriptObject tools, JavaScriptObject operation, String value) /*-{
        return tools.lsfusion_operation.execute({operation: operation, value: value});
    }-*/;

    // A call made before another one's input opened is told what is asked for, and that it is another call's to answer.
    public void testACallBehindAnInputPointsToTheCallThatAskedForIt() {
        ChangeServer changes = inputChanges();
        JavaScriptObject tools = pageTools();
        JavaScriptObject asking = pageChange(tools, changes.controller);
        JavaScriptObject held = pastBudget(() -> pageChange(tools, changes.controller), () -> changes.answer(0, true, excelInput()));
        changes.answer(1, false);
        delayTestFinish(5000);
        then(asking, (JavaScriptObject waiting) -> then(held, (JavaScriptObject answer) -> later(() -> {
            assertEquals(jsonStringify(answer), "running", GwtClientUtils.getOwnString(answer, "status"));
            String operation = GwtClientUtils.getOwnString(waiting, "operation"), note = GwtClientUtils.getOwnString(answer, "note");
            assertTrue(note, note.contains("waits behind an action that waits for the user to do " + jsonStringify(field(waiting, "waiting")) + ", which operation `" + operation + "` waits for"));
            pageAnswer(tools, operation, "cancel");
            changes.answer(2, false);
            finishTest();
        }), error -> later(() -> fail(error))), error -> later(() -> fail(error)));
    }
    private static void pageAnswer(JavaScriptObject tools, String operation, String answer) {
        call(field(tools, "lsfusion_operation"), "execute", parse("{\"operation\":\"" + operation + "\",\"answer\":\"" + answer + "\"}"));
    }

    // A call made while another one's input was open waited in the queue and ran whatever was entered. It is not made, and
    // says which operation the input is answered through - a message shown before the input is that operation's too, its
    // wait told first -; once it is answered, the same call is made
    public void testACallIsNotMadeWhereAnotherCallsInputIsOpen() {
        ChangeServer changes = inputChanges();
        JavaScriptObject tools = pageTools();
        JavaScriptObject asking = pageChange(tools, changes.controller);
        changes.answer(0, true, new GMessageAction("Choose a file", "Choose a file", "lsFusion", new ArrayList<>(), new ArrayList<>(), GMessageType.WARN, false), excelInput());
        JavaScriptObject refused = pageChange(tools, changes.controller);
        assertEquals(1, changes.actions.size());
        delayTestFinish(5000);
        then(asking, (JavaScriptObject waiting) -> then(refused, (JavaScriptObject answer) -> later(() -> {
            String operation = GwtClientUtils.getOwnString(waiting, "operation"), text = jsonStringify(answer);
            assertTrue(text, text.contains("the call is not made while the form waits for the user to do") && text.contains("which operation `" + operation + "` waits for"));
            pageAnswer(tools, operation, "close");
            pageAnswer(tools, operation, "cancel");
            changes.answer(1, false);
            pageChange(tools, changes.controller);
            assertEquals(3, changes.actions.size());
            changes.answer(2, false);
            finishTest();
        }), error -> later(() -> fail(error))), error -> later(() -> fail(error)));
    }

    // What is refused leaves the input open, so the agent can correct the whole answer when one of its values is wrong.
    public void testAnInputRefusingAValueStaysOpen() {
        ChangeServer changes = inputChanges();
        JavaScriptObject operation = agentChange(changes.controller);
        changes.answer(0, true, new GRequestUserInputAction(new GStringType(GExtInt.UNLIMITED, false, false), null, false, true, null, null, null));
        JavaScriptObject wait = field(operation, "wait");
        assertEquals("{\"type\":\"string\",\"multiple\":true}", jsonStringify(field(field(wait, "waiting"), "input")));
        assertEquals("0 is not a string", refusalOf(() -> call(wait, "give", parse("[\"first\",0]"))));
        assertSame(wait, field(operation, "wait"));
        assertTrue(MainFrame.isModalPopup());
        assertEquals(1, changes.actions.size());
        call(wait, "give", parse("[\"\",null]"));
        GUserInputResult strings = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
        assertEquals(Arrays.asList("", null), Arrays.asList(strings.getValues()));

        // For a JSON input the array itself is a value.
        changes.answer(1, true, new GRequestUserInputAction(GJSONType.instance, null, false, false, null, null, null));
        call(field(operation, "wait"), "give", parse("[{}]"));
        GUserInputResult json = (GUserInputResult) ((ContinueInvocation) changes.actions.get(2)).actionResult;
        assertEquals("[{}]", json.getValues()[0]);
        changes.answer(2, false);
    }

    // The user enters the value the agent is asked for too: the call goes on with it, its wait over.
    public void testTheUserEntersTheValueAnAgentIsAskedFor() {
        ChangeServer changes = inputChanges();
        JavaScriptObject operation = agentChange(changes.controller);
        changes.answer(0, true, new GRequestUserInputAction(GIntegerType.instance, null, false, false, null, null, null));
        assertNotNull(field(operation, "wait"));
        assertTrue(enterInInputDialog("42", ClientMessages.Instance.get().ok()));
        assertNull(field(operation, "wait"));
        GUserInputResult result = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
        assertEquals(42, result.getValues()[0]);
        changes.answer(1, false);
    }

    // An editor that gives its value as it starts asks nobody: the agent was to be told a wait already over.
    public void testAnInputGivenAsItsEditorStartsIsNoWait() {
        ChangeServer changes = inputChanges();
        JavaScriptObject operation = agentChange(changes.controller);
        withCustomEditor("lsfTestCommitAtOnce", "now", () ->
                changes.answer(0, true, new GRequestUserInputAction(new GStringType(GExtInt.UNLIMITED, false, false), null, false, false, "lsfTestCommitAtOnce", null, null)));
        GUserInputResult result = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
        assertEquals("now", result.getValues()[0]);
        changes.answer(1, false);
        assertFalse("The agent was told an input its editor had answered", own(operation, "told"));
    }
    private static native void withCustomEditor(String name, String value, Runnable run) /*-{
        $wnd[name] = function () {
            return { render: function (element, controller) { controller.commit(value); } };
        };
        try {
            run.@java.lang.Runnable::run()();
        } finally {
            delete $wnd[name];
        }
    }-*/;

    // The browser's file chooser, opened while the user's click is fresh, left the agent's page behind it.
    public void testAnAgentsFileInputOpensNoChooser() {
        Element clicked = JsniTestSupport.captureFileInputClick(() -> JsniTestSupport.withUserActivation(Boolean.TRUE, () -> {
            JavaScriptObject wait = askForFiles();
            assertTrue(hasFileInputDialog());
            call(wait, "choose", 0);
        }));
        server.answer(1, false);
        assertNull(clicked);
    }

    // A file goes in the request as the JSON of its description, for the server to read: it used to be the user's alone
    // to choose. Of a file the old value is an address, not what the agent gives, so it is not told
    public void testAnInputTakesAFileAsItIsGiven() {
        ChangeServer changes = inputChanges();
        JavaScriptObject operation = agentChange(changes.controller);
        changes.answer(0, true, excelInput());
        JavaScriptObject wait = field(operation, "wait");
        assertEquals("{\"type\":\"file\",\"extensions\":[\"xls\",\"xlsx\",\"xlsm\"],\"multiple\":true}", jsonStringify(field(field(wait, "waiting"), "input")));
        call(wait, "give", parse("[{\"fileName\":\"a.xls\",\"base64\":\"YQ==\"},\"plain\",null]"));
        assertFalse(MainFrame.isModalPopup());
        GUserInputResult result = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
        assertEquals(Arrays.asList("{\"fileName\":\"a.xls\",\"base64\":\"YQ==\"}", "{\"text\":\"plain\"}", null), Arrays.asList(result.getValues()));
        changes.answer(1, false);
    }
    private ChangeServer inputChanges() {
        ChangeServer changes = changes();
        changes.note.hasChangeAction = true;
        changes.note.asyncExecMap = Collections.emptyMap();
        return changes;
    }
    private JavaScriptObject askForFiles() {
        ChangeServer changes = inputChanges();
        JavaScriptObject operation = agentChange(changes.controller);
        changes.answer(0, true, excelInput());
        return field(operation, "wait");
    }
    private static GRequestUserInputAction excelInput() {
        GExcelType type = new GExcelType();
        type.validExtensions = Arrays.asList("xls", "xlsx", "xlsm");
        return new GRequestUserInputAction(type, null, true, true, null, null, null);
    }
    private static native JavaScriptObject pastBudget(Supplier<JavaScriptObject> run, Runnable before) /*-{
        var timeout = $wnd.setTimeout, answer, expire;
        try {
            $wnd.setTimeout = function (run, delay) {
                if (delay === 10000) expire = run;
                else return timeout.call($wnd, run, delay);
            };
            answer = run.@java.util.function.Supplier::get()();
        } finally {
            $wnd.setTimeout = timeout;
        }
        before.@java.lang.Runnable::run()();
        expire();
        return answer;
    }-*/;
    // ... even where the form predicts the input, the call has no cell to edit, so the server asks for the value.
    // One the type refuses leaves the same input to answer, and a zero is a value
    public void testAnAgentsChangeWaitsForTheValueItDidNotGive() {
        ChangeServer changes = changes();
        changes.note.hasChangeAction = true;
        changes.note.cellType = changes.note.externalChangeType = GIntegerType.instance;
        changes.note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE,
                new GAsyncInput(GIntegerType.instance, false, null, null, null));
        JavaScriptObject operation = agentChange(changes.controller);
        assertNull(((ExecuteEventAction) changes.actions.get(0)).pushAsyncResults[0]);
        changes.answer(0, true, new GRequestUserInputAction(GIntegerType.instance, 7, true, false, null, null, null));
        assertFalse(changes.controller.isEditing());
        JavaScriptObject wait = field(operation, "wait");
        assertNotNull("Expected an input wait, got " + (changes.actions.size() == 1 ? "no continuation" :
                ((ContinueInvocation) changes.actions.get(1)).actionResult), wait);
        assertEquals("{\"input\":{\"type\":\"number\",\"value\":7},\"answers\":[\"cancel\"]}", jsonStringify(field(wait, "waiting")));
        assertTrue(refusalOf(() -> call(wait, "give", "many")).contains("is not a number"));
        assertSame(wait, field(operation, "wait"));
        assertEquals(1, changes.actions.size());
        call(wait, "give", 0.0);
        assertNull(field(operation, "wait"));
        GUserInputResult result = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
        assertFalse(result.isCanceled());
        assertEquals(0, result.getValues()[0]);
        changes.answer(1, false);
    }
    private static native JavaScriptObject agentChange(GFormController form) /*-{
        var dispatcher = form.@lsfusion.gwt.client.form.controller.GFormController::actionDispatcher;
        var operation = {
            tell: function (wait) { this.wait = this.told = wait; },
            end: function (wait) { if (this.wait === wait) this.wait = null; }
        };
        dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::runOperation(*)(operation, function () {
            return form.@lsfusion.gwt.client.form.controller.GFormController::controller.changeProperty('note', undefined);
        });
        return operation;
    }-*/;

    // an input asks for its value in the cell the change asking for it was made in; one asked for by no such change - a
    // view's call, a key of what a React view draws, a form's event - has no cell, so the user is asked in a modal
    // dialog hosting the editor of the input's type
    public void testAnInputWithNoCellToEnterItInOpensDialog() {
        ChangeServer changes = changes();
        call(changes.controller.controller, "exec", "act");
        assertEquals(1, changes.actions.size());
        changes.answer(0, true, new GRequestUserInputAction(GIntegerType.instance, null, false, false, null, null, null));

        assertTrue(enterInInputDialog("42", ClientMessages.Instance.get().ok()));
        assertEquals(2, changes.actions.size());
        ContinueInvocation continuation = (ContinueInvocation) changes.actions.get(1);
        GUserInputResult result = (GUserInputResult) continuation.actionResult;
        assertFalse(result.isCanceled());
        assertEquals(Integer.valueOf(42), PValue.getIntegerValue(result.getPValue()));
        changes.answer(1, false);
    }

    // a React member's exec() and a key binding on a property whose change asks for a value known ahead (GAsyncInput)
    // are no longer refused or skipped: GFormController.asyncInput with no edit context falls back to the server,
    // which sends GRequestUserInputAction and opens InputDialog
    public void testAReactExecAndBindingWithAsyncInputOpenDialog() {
        ChangeServer changes = changes(form -> {
            GPropertyDraw note = form.propertyDraws.get(0);
            note.hasChangeAction = true;
            note.hasUserChangeAction = true;
            note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE,
                    new GAsyncInput(GIntegerType.instance, false, null, null, null));
        });
        GFormController controller = changes.controller;
        GPropertyDraw note = changes.note;
        controller.applyRemoteChanges(read(note, 1, new GFormChanges()), -1);

        Object view = controller.getFormLayout().getContainerView(note.container);
        call(field(reactController(view), "note"), "exec");
        assertEquals(1, changes.actions.size());
        ExecuteEventAction execAction = (ExecuteEventAction) changes.actions.get(0);
        assertEquals(1, execAction.pushAsyncResults.length);
        assertNull(execAction.pushAsyncResults[0]);
        changes.answer(0, true, new GRequestUserInputAction(GIntegerType.instance, null, false, false, null, null, null));
        assertTrue(enterInInputDialog("42", ClientMessages.Instance.get().ok()));
        assertEquals(2, changes.actions.size());
        GUserInputResult result = (GUserInputResult) ((ContinueInvocation) changes.actions.get(1)).actionResult;
        assertFalse(result.isCanceled());
        assertEquals(Integer.valueOf(42), PValue.getIntegerValue(result.getPValue()));
        changes.answer(1, false);

        GPropertyController propController = controller.getPropertyController(note);
        assertNotNull(propController.getBindingWidget(note));
        propController.onBinding(note, Event.as(Document.get().createKeyDownEvent(false, false, false, false, 115)));
        assertEquals(3, changes.actions.size());
        ExecuteEventAction keyAction = (ExecuteEventAction) changes.actions.get(2);
        assertEquals(1, keyAction.pushAsyncResults.length);
        assertNull(keyAction.pushAsyncResults[0]);
        changes.answer(2, true, new GRequestUserInputAction(GIntegerType.instance, null, false, false, null, null, null));
        assertTrue(enterInInputDialog("99", ClientMessages.Instance.get().ok()));
        assertEquals(4, changes.actions.size());
        GUserInputResult keyResult = (GUserInputResult) ((ContinueInvocation) changes.actions.get(3)).actionResult;
        assertFalse(keyResult.isCanceled());
        assertEquals(Integer.valueOf(99), PValue.getIntegerValue(keyResult.getPValue()));
        changes.answer(3, false);
    }

    // an object property whose change is a picker dialog (disableInputList + INPUT_DIALOG context action) must run
    // that dialog input action when triggered with no edit context (React member exec() or key binding), rather than
    // falling to the server with no pushAsyncResult and asking for a raw object id in InputDialog
    public void testAReactExecAndBindingWithDialogInputActionRunPickerNotServerInput() {
        int dialogActionIndex = 3;
        GInputListAction dialogAction = new GInputListAction(null, AppStaticImage.INPUT_DIALOG, new GAsyncNoWaitExec(), null, null, null, dialogActionIndex);
        ChangeServer changes = changes(form -> {
            GPropertyDraw note = form.propertyDraws.get(0);
            note.hasChangeAction = true;
            note.hasUserChangeAction = true;
            note.disableInputList = true;
            note.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE,
                    new GAsyncInput(GLongType.instance, false, null, new GInputListAction[] { dialogAction }, null));
        });
        GFormController controller = changes.controller;
        GPropertyDraw note = changes.note;
        controller.applyRemoteChanges(read(note, 1, new GFormChanges()), -1);

        Object view = controller.getFormLayout().getContainerView(note.container);
        call(field(reactController(view), "note"), "exec");
        assertEquals(1, changes.actions.size());
        ExecuteEventAction execAction = (ExecuteEventAction) changes.actions.get(0);
        assertEquals(1, execAction.pushAsyncResults.length);
        assertTrue("exec() must push the dialog input action, got " + execAction.pushAsyncResults[0],
                execAction.pushAsyncResults[0] instanceof GPushAsyncInput);
        assertEquals(Integer.valueOf(dialogActionIndex),
                ((GPushAsyncInput) execAction.pushAsyncResults[0]).result.getContextAction());
        changes.answer(0, false);

        GPropertyController propController = controller.getPropertyController(note);
        assertNotNull(propController.getBindingWidget(note));
        propController.onBinding(note, Event.as(Document.get().createKeyDownEvent(false, false, false, false, 115)));
        assertEquals(2, changes.actions.size());
        ExecuteEventAction keyAction = (ExecuteEventAction) changes.actions.get(1);
        assertEquals(1, keyAction.pushAsyncResults.length);
        assertTrue("key binding must push the dialog input action, got " + keyAction.pushAsyncResults[0],
                keyAction.pushAsyncResults[0] instanceof GPushAsyncInput);
        assertEquals(Integer.valueOf(dialogActionIndex),
                ((GPushAsyncInput) keyAction.pushAsyncResults[0]).result.getContextAction());
        changes.answer(1, false);
    }

    // a LIST input asked on a form with no cell asks the form's async values with no property (propertyID -1, empty
    // key, ServerResponse.INPUT), sequenced through the form's lookups, and commits the chosen value
    public void testAnInputListWithNoCellAsksFormAsyncValuesWithNoProperty() {
        GForm form = form("inputList");
        form.sessionID = "inputList" + (++changesForms);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = new GFormController(formsController(), null, formContainer(), form, false, "inputList", 0, null);
        Server inputServer = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return (action instanceof ControllerExecAction || action instanceof ContinueInvocation || action instanceof GetPriorityAsyncValues)
                        && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = inputServer;

        call(controller.controller, "exec", "act");
        assertEquals(1, inputServer.actions.size());
        inputServer.answer(0, true, new GRequestUserInputAction(
                new GStringType(new GExtInt(50), false, false), null, false, false, null,
                new GInputList(GCompletionType.NON_STRICT, null), null));

        assertEquals(2, inputServer.actions.size());
        GetPriorityAsyncValues lookup = (GetPriorityAsyncValues) inputServer.actions.get(1);
        assertEquals(-1, lookup.propertyID);
        assertEquals(GGroupObjectValue.EMPTY, lookup.columnKey);
        assertEquals(ServerResponse.INPUT, lookup.actionSID);
        assertEquals("", lookup.value);

        inputServer.callbacks.get(1).onSuccess(new ListResult(new ArrayList<>(Arrays.asList(
                new GAsync("Alpha", "Alpha", null), new GAsync("Beta", "Beta", null)))));
        assertTrue(clickSuggestion("Alpha"));

        delayTestFinish(5000);
        JsniTestSupport.later(this::reportUncaughtException, () -> {
            assertEquals(3, inputServer.actions.size());
            ContinueInvocation continuation = (ContinueInvocation) inputServer.actions.get(2);
            GUserInputResult result = (GUserInputResult) continuation.actionResult;
            assertFalse(result.isCanceled());
            assertEquals("Alpha", PValue.getStringValue(result.getPValue()));
            inputServer.answer(2, false);
            finishTest();
        });
    }

    // a lookup whose optimistic answer fails (ListResult(null)) is sent again as the queued GetAsyncValues; an
    // INPUT ... LIST lookup (ServerResponse.INPUT) serves a paused invocation holding the form's lock (and the server
    // asserts optimistic for it), so both a cell's and the dialog's INPUT ... LIST must still send
    // GetPriorityAsyncValues, never the queued one
    public void testAnInputListAlwaysUsesPriorityAsyncValuesEvenAfterPessimisticFallback() {
        GStringType stringType = new GStringType(new GExtInt(50), false, false);
        RowsForm rows = new RowsForm();
        rows.form.sessionID = "inputPessimistic" + (++changesForms);
        rows.qty.hasChangeAction = true;
        rows.qty.asyncExecMap = Collections.emptyMap();
        rows.qty.inputType = stringType.getValueInputType();
        GFormController controller = new GFormController(formsController(), null, formContainer(), rows.form, false, "inputPessimistic", 0, null);
        Server inputServer = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return (action instanceof ExecuteEventAction || action instanceof ControllerExecAction
                        || action instanceof ContinueInvocation || action instanceof GetPriorityAsyncValues
                        || action instanceof GetAsyncValues)
                        && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = inputServer;
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            // 1. An optimistic lookup returning null falls back to GetAsyncValues
            AsyncCallback<GFormController.GAsyncResult> noop = new AsyncCallback<GFormController.GAsyncResult>() {
                @Override public void onFailure(Throwable caught) {}
                @Override public void onSuccess(GFormController.GAsyncResult result) {}
            };
            controller.getAsyncValues("a", rows.qty, rows.one, GEditBindingMap.CHANGE, noop, 0);
            assertEquals(1, inputServer.actions.size());
            assertTrue(inputServer.actions.get(0) instanceof GetPriorityAsyncValues);
            inputServer.callbacks.get(0).onSuccess(new ListResult(null));
            assertEquals(2, inputServer.actions.size());
            assertTrue(inputServer.actions.get(1) instanceof GetAsyncValues);
            inputServer.callbacks.get(1).onSuccess(new ListResult(new ArrayList<>()));

            // 2. The input dialog's INPUT ... LIST lookup after it must use GetPriorityAsyncValues
            call(controller.controller, "exec", "act");
            assertEquals(3, inputServer.actions.size());
            inputServer.answer(2, true, new GRequestUserInputAction(stringType, null, false, false, null,
                    new GInputList(GCompletionType.NON_STRICT, null), null));

            assertEquals(4, inputServer.actions.size());
            assertTrue("dialog INPUT ... LIST must send GetPriorityAsyncValues, got " + inputServer.actions.get(3),
                    inputServer.actions.get(3) instanceof GetPriorityAsyncValues);
            GetPriorityAsyncValues dialogLookup = (GetPriorityAsyncValues) inputServer.actions.get(3);
            assertEquals(-1, dialogLookup.propertyID);
            assertEquals(ServerResponse.INPUT, dialogLookup.actionSID);
            inputServer.callbacks.get(3).onSuccess(new ListResult(new ArrayList<>()));

            hideModals();
            assertEquals(5, inputServer.actions.size());
            inputServer.answer(4, false);

            // 3. ... and so must a cell's
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            ActionOrPropertyPanelValue cell = rowValue(rowRenderer(panel, rows.qty, rows.one));
            EventHandler handler = new EventHandler(Event.as(Document.get().createClickEvent(0, 0, 0, 0, 0, false, false, false, false)));
            controller.syncExecutePropertyEventAction(cell, handler, rows.qty, rows.one, null, GEditBindingMap.CHANGE, GEventSource.EDIT, index -> {});
            assertEquals(6, inputServer.actions.size());
            inputServer.answer(5, true, new GRequestUserInputAction(stringType, null, false, false, null,
                    new GInputList(GCompletionType.NON_STRICT, null), null));

            assertEquals(7, inputServer.actions.size());
            assertTrue("cell INPUT ... LIST must send GetPriorityAsyncValues, got " + inputServer.actions.get(6),
                    inputServer.actions.get(6) instanceof GetPriorityAsyncValues);
            GetPriorityAsyncValues cellLookup = (GetPriorityAsyncValues) inputServer.actions.get(6);
            assertEquals(ServerResponse.INPUT, cellLookup.actionSID);

            // ... and the lookup that cancels it, sent as the editing ends before the answer
            controller.cancelEditing(CancelReason.FORCED);
            assertEquals(9, inputServer.actions.size());
            assertNull(((GetPriorityAsyncValues) inputServer.actions.get(7)).value);
            inputServer.answer(8, false);
        } finally {
            if (controller.isEditing())
                controller.cancelEditing(CancelReason.FORCED);
            hideModals();
            RootPanel.get().remove(host);
        }
    }

    // a cell's file input whose answer arrives without transient user activation (~5 s after the user's click) asks in
    // InputDialog instead of starting FileCellEditor in the cell (where click() on a detached <input type="file"> would
    // be silently ignored and wedge the form in editing); the file chosen in the dialog continues the invocation
    public void testACellFileInputWithoutActivationAsksInDialog() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        RowsForm rows = new RowsForm();
        rows.form.sessionID = "cellFileNoAct" + (++changesForms);
        rows.qty.hasChangeAction = true;
        rows.qty.asyncExecMap = Collections.emptyMap();
        ChangeServer edits = new ChangeServer(new GFormController(formsController(), null, formContainer(), rows.form, false, "cellFileNoAct", 0, null), rows.qty);
        server = edits;
        GFormController controller = edits.controller;
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            ActionOrPropertyPanelValue cell = rowValue(rowRenderer(panel, rows.qty, rows.one));
            EventHandler handler = new EventHandler(Event.as(Document.get().createClickEvent(0, 0, 0, 0, 0, false, false, false, false)));
            controller.syncExecutePropertyEventAction(cell, handler, rows.qty, rows.one, null, GEditBindingMap.CHANGE, GEventSource.EDIT, index -> {});
            assertEquals(1, edits.actions.size());

            Element[] clickedOnAnswer = new Element[1];
            JsniTestSupport.withUserActivation(Boolean.FALSE, () ->
                    clickedOnAnswer[0] = JsniTestSupport.captureFileInputClick(() ->
                            edits.answer(0, true, new GRequestUserInputAction(fileType, null, false, false, null, null, null))));
            assertNull(clickedOnAnswer[0]);
            assertFalse(controller.isEditing());
            assertTrue(hasFileInputDialog());

            Element chosenInput = JsniTestSupport.captureFileInputClick(() ->
                    assertTrue(clickModalButton(ClientMessages.Instance.get().chooseFile())));
            assertNotNull(chosenInput);
            assertEquals("file", chosenInput.getAttribute("type"));

            selectFileWithStubbedUpload(chosenInput, "report.txt");
            assertFalse(hasFileInputDialog());
            assertFalse(controller.isEditing());
            assertEquals(2, edits.actions.size());
            ContinueInvocation continuation = (ContinueInvocation) edits.actions.get(1);
            GUserInputResult result = (GUserInputResult) continuation.actionResult;
            assertFalse(result.isCanceled());
            assertEquals("report.txt", ((GFilesDTO) PValue.getValue(result.getPValue())).fileName);
            edits.answer(1, false);
        } finally {
            if (controller.isEditing())
                controller.cancelEditing(CancelReason.FORCED);
            hideModals();
            RootPanel.get().remove(host);
        }
    }

    // ... while with transient user activation still active, a cell's file input runs FileCellEditor in the cell as before
    public void testACellFileInputWithActivationUsesCellEditor() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        RowsForm rows = new RowsForm();
        rows.form.sessionID = "cellFileAct" + (++changesForms);
        rows.qty.hasChangeAction = true;
        rows.qty.asyncExecMap = Collections.emptyMap();
        ChangeServer edits = new ChangeServer(new GFormController(formsController(), null, formContainer(), rows.form, false, "cellFileAct", 0, null), rows.qty);
        server = edits;
        GFormController controller = edits.controller;
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            ActionOrPropertyPanelValue cell = rowValue(rowRenderer(panel, rows.qty, rows.one));
            EventHandler handler = new EventHandler(Event.as(Document.get().createClickEvent(0, 0, 0, 0, 0, false, false, false, false)));
            controller.syncExecutePropertyEventAction(cell, handler, rows.qty, rows.one, null, GEditBindingMap.CHANGE, GEventSource.EDIT, index -> {});
            assertEquals(1, edits.actions.size());

            Element[] clickedOnAnswer = new Element[1];
            JsniTestSupport.withUserActivation(Boolean.TRUE, () ->
                    clickedOnAnswer[0] = JsniTestSupport.captureFileInputClick(() ->
                            edits.answer(0, true, new GRequestUserInputAction(fileType, null, false, false, null, null, null))));
            assertNotNull(clickedOnAnswer[0]);
            assertEquals("file", clickedOnAnswer[0].getAttribute("type"));
            assertTrue(controller.isEditing());
            assertFalse(hasFileInputDialog());

            selectFileWithStubbedUpload(clickedOnAnswer[0], "direct.txt");
            assertFalse(controller.isEditing());
            assertEquals(2, edits.actions.size());
            ContinueInvocation continuation = (ContinueInvocation) edits.actions.get(1);
            GUserInputResult result = (GUserInputResult) continuation.actionResult;
            assertFalse(result.isCanceled());
            assertEquals("direct.txt", ((GFilesDTO) PValue.getValue(result.getPValue())).fileName);
            edits.answer(1, false);
        } finally {
            if (controller.isEditing())
                controller.cancelEditing(CancelReason.FORCED);
            hideModals();
            RootPanel.get().remove(host);
        }
    }

    // an editor that edits what its type's renderer has drawn - a logical's checkbox - has none in a cell of another type
    // (an integer's here, as in an action's button): the input is asked in InputDialog and not answered unasked, whether
    // the server asks for it as the change runs or the client knows of it ahead
    public void testACellOfAnotherTypeAsksALogicalInDialog() {
        for (boolean known : new boolean[] {false, true})
            changeCell(rows -> known(rows, known ? GLogicalType.instance : null), (edits, cell) -> {
                assertTrue(edits.actions.get(0) instanceof ExecuteEventAction);
                assertNull(((ExecuteEventAction) edits.actions.get(0)).pushAsyncResults[0]);

                edits.answer(0, true, new GRequestUserInputAction(GLogicalType.instance, null, false, false, null, null, null));
                assertEquals(1, edits.actions.size()); // asked, not answered
                assertFalse(edits.controller.isEditing());
                toggleInputDialog();
                assertTrue(clickModalButton(ClientMessages.Instance.get().ok()));
                assertEquals(2, edits.actions.size());
                GUserInputResult result = (GUserInputResult) ((ContinueInvocation) edits.actions.get(1)).actionResult;
                assertFalse(result.isCanceled());
                assertTrue(PValue.getBooleanValue(result.getPValue()));
                edits.answer(1, false);
            });
    }

    // ... and a rich text's, which edits the Quill its renderer has drawn: started in a cell with none - a text's too, whose
    // input is of the same type - it failed, the form left editing
    public void testACellOfAnotherTypeDoesNotEditARichTextInIt() {
        for (GType cellType : new GType[] {GIntegerType.instance, new GTextType()})
            changeCell(rows -> {
                known(rows, new GRichTextType());
                drawn(rows, cellType, null, null);
            }, (edits, cell) -> {
                assertFalse(edits.controller.isEditing());
                assertEquals(1, edits.actions.size());
                assertNull(((ExecuteEventAction) edits.actions.get(0)).pushAsyncResults[0]);
                edits.answer(0, false); // a request left running keeps the page blocked, for the next tests' clicks too
            });
    }

    // ... while a logical a custom renderer draws is flipped where it is, as a checkbox is: no dialog, its drawing kept
    public void testALogicalACustomRendererDrawsIsFlippedInItsCell() {
        JavaScriptObject drawn = installCustomRenderer("customLogicalRenderer");
        try {
            changeCell(rows -> {
                known(rows, GLogicalType.instance);
                rows.qty.valueType = rows.qty.cellType = GLogicalType.instance;
                rows.qty.customRenderFunction = "customLogicalRenderer";
                rows.deliver(new Serializable[] {null, null}, rows.qty);
            }, (edits, cell) -> {
                assertFalse(edits.controller.isEditing());
                assertFalse(cleared(drawn)); // its drawing kept
                assertEquals(0, RootPanel.get().getElement().getElementsByTagName("input").getLength());
                GPushAsyncInput pushed = (GPushAsyncInput) ((ExecuteEventAction) edits.actions.get(0)).pushAsyncResults[0];
                assertTrue(PValue.getBooleanValue(pushed.result.getPValue()));
                edits.answer(0, false);
            });
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "customLogicalRenderer");
        }
    }

    // a custom renderer's change with no value starts with no event, and its cell takes the value the change asks for as
    // after a click: a text typed in the cell, a logical flipped - the editors failed with no event, the form left editing
    public void testACustomRenderersChangeWithNoValueAsksInItsCell() {
        customChange(new GStringType(), edits -> {
            assertTrue(edits.controller.isEditing());
            assertEquals("text", edits.controller.getEditElement().getFirstChildElement().getAttribute("type"));
            assertEquals(1, edits.actions.size()); // ... with no error sent to the server
        });
        customChange(GLogicalType.instance, edits -> {
            assertFalse(edits.controller.isEditing());
            GUserInputResult result = (GUserInputResult) ((ContinueInvocation) edits.actions.get(1)).actionResult;
            assertTrue(PValue.getBooleanValue(result.getPValue()));
            edits.answer(1, false);
        });
    }
    private void customChange(GDataType type, Consumer<ChangeServer> check) {
        JavaScriptObject drawn = installCustomRenderer("changingRenderer");
        try {
            changeCell(rows -> {
                known(rows, null);
                rows.qty.customRenderFunction = "changingRenderer";
                drawn(rows, type, null, null);
            }, (edits, cell) -> change(drawn), (edits, cell) -> {
                edits.answer(0, true, new GRequestUserInputAction(type, null, false, false, null, null, null));
                check.accept(edits);
            });
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "changingRenderer");
        }
    }
    private static native void change(JavaScriptObject drawn) /*-{ drawn.controller.change(); }-*/;

    // the platform draws a logical's value in a filter as a checkbox where a React component draws its cell, which has no
    // tag then: with none the filter's value failed as it was drawn
    public void testAFilterOfALogicalAReactComponentDrawsIsACheckbox() {
        JavaScriptObject restore = installReactView("ReactFlag");
        try {
            RowsForm rows = new RowsForm();
            drawn(rows, GLogicalType.instance, null, null);
            GFormController controller = rows.controller();
            rows.qty.customRenderFunction = "ReactFlag"; // the form's own cell of it is not what is checked
            GDataFilterPropertyValue value = new GDataFilterPropertyValue(new GPropertyFilter(new GFilter(rows.qty), rows.group, GGroupObjectValue.EMPTY, null, GCompare.EQUALS),
                    controller, changed -> {}, reason -> {});
            value.updateValue(PValue.getPValue(true));
            InputElement checkbox = InputBasedCellRenderer.getInputElement(value.getElement());
            assertEquals("checkbox", checkbox.getType());
            assertTrue(checkbox.isChecked());
            value.destroy();
        } finally {
            GwtClientUtils.call(restore);
        }
    }

    // a value typed as a text is not typed in the checkbox the cell has drawn, where editing started with nothing to type
    // in: it is asked in InputDialog
    public void testACheckboxAsksATextInDialog() {
        for (boolean known : new boolean[] {false, true})
            changeCell(rows -> {
                known(rows, known ? new GStringType() : null);
                drawn(rows, GLogicalType.instance, "input", null);
            }, (edits, cell) -> {
                edits.answer(0, true, new GRequestUserInputAction(new GStringType(), null, false, false, null, null, null));
                assertFalse(edits.controller.isEditing());
                assertTrue(enterInInputDialog("reason", ClientMessages.Instance.get().ok()));
                GUserInputResult result = (GUserInputResult) ((ContinueInvocation) edits.actions.get(1)).actionResult;
                assertEquals("reason", PValue.getStringValue(result.getPValue()));
                edits.answer(1, false);
            });
    }

    // ... nor is any value entered in an input it can not be: a text in a palette, a color or a text of several lines in one
    // line, whether the cell has drawn it or is to
    public void testACellWithAnInputOfAnotherKindAsksInDialog() {
        checkAskedInDialog(GColorType.instance, new GStringType());
        checkAskedInDialog(new GStringType(), GColorType.instance);
        checkAskedInDialog(GIntegerType.instance, GColorType.instance);
        checkAskedInDialog(new GStringType(), new GTextType());
        checkAskedInDialog(GActionType.instance, GColorType.instance);
        checkAskedInDialog(GActionType.instance, new GTextType());
        checkAskedInDialog(GLogicalType.instance, new GCustomStaticFormatFileType()); // chosen in the system's dialog, over this one
    }
    private void checkAskedInDialog(GType cellType, GDataType asked) {
        for (String tag : new String[] {null, "input"})
            if (tag == null || cellType != GActionType.instance)
                changeCell(rows -> {
                    known(rows, asked);
                    drawn(rows, cellType, tag, null);
                }, (edits, cell) -> {
                    assertFalse(edits.controller.isEditing());
                    edits.answer(0, true, new GRequestUserInputAction(asked, null, false, false, null, null, null));
                    assertFalse(edits.controller.isEditing());
                    assertTrue(clickModalButton(ClientMessages.Instance.get().cancel()));
                    edits.answer(1, false);
                });
    }

    // ... while a line of text is typed in the cell where its input is typed in, DESIGN's and echo symbols' too, and a custom
    // editor extends it whatever is asked
    public void testACellWithAnInputTypedInAsksInIt() {
        assertEquals("text", inputDrawnFor(GActionType.instance, null, new GStringType()));
        assertEquals("text", inputDrawnFor(GActionType.instance, null, GIntegerType.instance)); // failed, a button having no input type
        assertEquals("textarea", inputDrawnFor(new GTextType(), null, new GStringType()));

        assertEquals("email", inputDrawnFor(new GStringType(), "email", new GStringType()));
        assertEquals("color", inputDrawnFor(new GStringType(), "color", new GStringType()));
        assertEquals("text", inputDrawnFor(GJSONType.instance, "text", GJSONType.instance));
        assertEquals("password", inputDrawnFor(GIntegerType.instance, "password", new GStringType()));
        assertEquals("password", inputDrawnFor(GActionType.instance, "password", new GStringType()));
        assertEquals("range", inputDrawnFor(GActionType.instance, "range", GIntegerType.instance));

        defineTextEditor();
        assertEquals("text", inputDrawnFor(GActionType.instance, null, GColorType.instance, "testTextEditor"));
    }

    // ... whether the client knows of the input ahead or the server asks for it as the change runs
    public void testACustomEditorAskedAsTheChangeRunsEditsInTheCell() {
        defineTextEditor();
        changeCell(rows -> {
            known(rows, null);
            drawn(rows, new GStringType(), null, null);
            rows.deliver(new Serializable[] {"old", null}, rows.qty);
        }, (edits, cell) -> assertEquals("custom old", askedInCell(edits, cell, new GStringType(), "testTextEditor").getTitle()));
    }

    // a button's value - TRUE, as the server sends it - is no old value of what its action asks for
    public void testAButtonsInputStartsWithNoValue() {
        defineTextEditor();
        for (boolean custom : new boolean[] {false, true})
            changeCell(rows -> {
                known(rows, null);
                drawn(rows, GActionType.instance, null, null);
                rows.deliver(new Serializable[] {true, true}, rows.qty);
            }, (edits, cell) -> {
                InputElement input = askedInCell(edits, cell, custom ? GIntegerType.instance : new GStringType(), custom ? "testTextEditor" : null);
                assertEquals("", input.getValue());
                assertEquals(custom ? "custom null" : "", input.getTitle());
            });
    }

    // the input the cell edits in, once the server asked for a value of the type, in the custom editor if given
    private static InputElement askedInCell(ChangeServer edits, ActionOrPropertyPanelValue cell, GDataType asked, String customEditor) {
        edits.answer(0, true, new GRequestUserInputAction(asked, null, false, false, customEditor, null, null));
        assertTrue(edits.controller.isEditing());
        return cell.getElement().getFirstChildElement().cast();
    }

    // the input drawn in a cell of the type, whose own input is inputType - its type's for null -, as its change asks for a
    // value of asked
    private String inputDrawnFor(GType cellType, String inputType, GDataType asked) {
        return inputDrawnFor(cellType, inputType, asked, null);
    }
    private String inputDrawnFor(GType cellType, String inputType, GDataType asked, String customEditFunction) {
        String[] drawn = new String[1];
        changeCell(rows -> {
            rows.qty.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncInput(asked, false, null, null, customEditFunction));
            drawn(rows, cellType, null, inputType);
        }, (edits, cell) -> {
            assertTrue(edits.controller.isEditing());
            Element input = cell.getElement().getFirstChildElement();
            drawn[0] = input.getTagName().equalsIgnoreCase("textarea") ? "textarea" : input.getAttribute("type");
        });
        return drawn[0];
    }
    private static native void defineTextEditor() /*-{
        $wnd.testTextEditor = function () {
            return { renderInput: function (element, controller, value) { element.title = 'custom ' + value; } };
        };
    }-*/;

    // the cell of qty is of the type, empty and drawn as the tag, its input of inputType - of the type's own for null
    private static void drawn(RowsForm rows, GType type, String tag, String inputType) {
        rows.qty.valueType = rows.qty.cellType = type;
        rows.qty.tag = tag;
        rows.qty.inputType = inputType != null ? new GInputType(inputType) : type == GActionType.instance ? null : type.getValueInputType();
        rows.deliver(new Serializable[] {null, null}, rows.qty);
    }

    // the change of qty asks for a value of the type, known to the client ahead; for null, as it runs
    private static void known(RowsForm rows, GDataType type) {
        rows.qty.asyncExecMap = type == null ? Collections.emptyMap() :
                Collections.singletonMap(GEditBindingMap.CHANGE, new GAsyncInput(type, false, null, null, null));
    }

    // the first row's cell of qty, drawn by the platform, changed as a click on it changes it
    private void changeCell(Consumer<RowsForm> set, BiConsumer<ChangeServer, ActionOrPropertyPanelValue> check) {
        changeCell(set, (edits, cell) -> {
            EventHandler handler = new EventHandler(Event.as(Document.get().createClickEvent(0, 0, 0, 0, 0, false, false, false, false)));
            edits.controller.executePropertyEventAction(handler, cell, cell, GEditBindingMap.CHANGE, GEventSource.EDIT, index -> {});
        }, check);
    }
    // ... or as change changes it
    private void changeCell(Consumer<RowsForm> set, BiConsumer<ChangeServer, ActionOrPropertyPanelValue> change, BiConsumer<ChangeServer, ActionOrPropertyPanelValue> check) {
        RowsForm rows = new RowsForm();
        rows.form.sessionID = "cellChanges" + (++changesForms);
        rows.qty.hasChangeAction = true;
        set.accept(rows);
        ChangeServer edits = new ChangeServer(new GFormController(formsController(), null, formContainer(), rows.form, false, "cellChanges", 0, null), rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            GPlatformRowsPanelController panel = edits.controller.getRowsPanelController(rows.qty);
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            ActionOrPropertyPanelValue cell = rowValue(rowRenderer(panel, rows.qty, rows.one));
            change.accept(edits, cell);
            check.accept(edits, cell);
        } finally {
            if (edits.controller.isEditing())
                edits.controller.cancelEditing(CancelReason.FORCED);
            dispatcher(edits.controller).getBusyDialogDisplayer().stop(true); // the cancelled input's request, no answer coming
            hideModals();
            RootPanel.get().remove(host);
            replaceService(edits.pageService); // here, not as the test ends: it may change more than one cell
        }
    }

    // a click on the input dialog's checkbox, as the browser reports it
    private static native void toggleInputDialog() /*-{
        var checkbox = $doc.querySelector('.modal-content input[type=checkbox]');
        checkbox.dispatchEvent(new $wnd.Event('change', { bubbles: true }));
    }-*/;

    private static native boolean hasFileInputDialog() /*-{
        return !!$doc.querySelector('.modal-content .dialog-input-file-drop');
    }-*/;

    private static native boolean clickModalButton(String text) /*-{
        var dialogs = $doc.querySelectorAll('.modal-content');
        for (var i = dialogs.length - 1; i >= 0; i--) {
            var buttons = dialogs[i].querySelectorAll('button');
            for (var j = 0; j < buttons.length; j++)
                if (buttons[j].textContent === text) {
                    buttons[j].click();
                    return true;
                }
        }
        return false;
    }-*/;

    private static native void selectFileWithStubbedUpload(Element input, String fileName) /*-{
        var origXHR = window.XMLHttpRequest, origFormData = window.FormData;
        window.FormData = function () { this.append = function () {}; };
        window.XMLHttpRequest = function () {
            var loadHandler;
            this.upload = { addEventListener: function () {} };
            this.addEventListener = function (type, fn) { if (type === 'load') loadHandler = fn; };
            this.open = function () {};
            this.status = 200;
            this.responseText = '';
            this.send = function () { if (loadHandler) loadHandler(); };
        };
        try {
            input.onchange.call({ files: [{ name: fileName, size: 4 }] });
        } finally {
            window.XMLHttpRequest = origXHR;
            window.FormData = origFormData;
        }
    }-*/;

    private static void hideModals() {
        RootPanel root = RootPanel.get();
        for (int i = root.getWidgetCount() - 1; i >= 0; i--)
            if (root.getWidget(i) instanceof lsfusion.gwt.client.base.view.DialogModalWindow)
                ((lsfusion.gwt.client.base.view.DialogModalWindow) root.getWidget(i)).hide();
    }

    private static native boolean enterInInputDialog(String text, String buttonText) /*-{
        var dialogs = $doc.querySelectorAll('.modal-content');
        for (var i = dialogs.length - 1; i >= 0; i--) {
            var input = dialogs[i].querySelector('input, textarea');
            if (!input)
                continue;
            input.value = text;
            var buttons = dialogs[i].querySelectorAll('button');
            for (var j = 0; j < buttons.length; j++)
                if (buttons[j].textContent === buttonText) {
                    buttons[j].click();
                    return true;
                }
        }
        return false;
    }-*/;

    public static native boolean clickSuggestion(String text) /*-{
        var items = $doc.querySelectorAll('.dropdown-item');
        for (var i = 0; i < items.length; i++)
            if (items[i].textContent === text) {
                items[i].dispatchEvent(new $wnd.MouseEvent('mousedown', { bubbles: true, cancelable: true }));
                return true;
            }
        return false;
    }-*/;

    // what the client writes on the console as an error while run runs (GwtClientUtils.consoleError)
    private static native String consoleErrorsOf(Runnable run) /*-{
        var said = [], error = console.error;
        console.error = function (message) { said.push(message); };
        try { run.@java.lang.Runnable::run()(); } finally { console.error = error; }
        return said.join('\n');
    }-*/;

    // the selected column of a grid the platform draws gone - hidden by its SHOWIF - leaves the selection on the nearest
    // column that takes the focus, those on its left first: a, b being FOCUSABLE FALSE. It was moved only to the column
    // just on the left, and stayed where it was where that one takes no focus - past the grid's end, the gone column the
    // last one: what asked for the current property next - a filter, the sum, a pivot, a key in the grid - read the
    // selected cell out of bounds (IndexOutOfBoundsException)
    public void testASelectedColumnGoneLeavesTheSelectionOnTheNearestColumnThatTakesTheFocus() {
        ColumnsForm columns = new ColumnsForm("a", "-b", "c");
        columns.choose("c");
        columns.hide("c");
        assertEquals("a", columns.selected());
    }
    // ... and so do two columns gone in one answer, the selected one the last - whichever of them goes first
    public void testTwoColumnsGoneAtOnceLeaveTheSelectionOnTheNearestColumnThatTakesTheFocus() {
        ColumnsForm columns = new ColumnsForm("a", "-b", "c", "d");
        columns.choose("d");
        columns.hide("c", "d");
        assertEquals("a", columns.selected());
    }
    // ... and with no column left that takes the focus, the selection stays in the grid: on the last column
    public void testASelectedColumnGoneLeavesTheSelectionInTheGridWhereNoColumnTakesTheFocus() {
        ColumnsForm columns = new ColumnsForm("-a", "-b", "c");
        columns.choose("c");
        columns.hide("c");
        assertEquals("b", columns.selected());
        assertEquals("b..b", columns.range());
    }
    // a column gone on the left of the selected one leaves the selection on it. The grid moves the columns that stay to
    // their new places before it removes the gone ones, and a move shifted the selection as if the moved column were
    // removed only: here it ended on d, which typing then edited
    public void testAColumnGoneOnTheLeftLeavesTheSelectionOnItsColumn() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "d", "e");
        columns.choose("e");
        columns.hide("b");
        assertEquals("e", columns.selected());
    }
    // the selected column gone with columns on its right leaves the selection on its neighbour as the columns stood -
    // not on the column that took its place (c, here FOCUSABLE FALSE, where the selection ended), nor on the last
    // column that stays (where the removal would give it: the moves leave the gone columns at the grid's end) -, and
    // the form is told
    public void testASelectedColumnGoneLeavesTheSelectionOnItsNeighbourAsTheColumnsStood() {
        ColumnsForm columns = new ColumnsForm("a", "b", "-c", "d");
        columns.choose("b");
        columns.hide("b");
        assertEquals("a", columns.selected());
        assertEquals("a", columns.active());
    }
    // ... on its right where none on its left takes the focus. The only column of the range went, so the new
    // one alone is selected. The move used to clear the row selected too
    public void testASelectedColumnGoneLeavesTheSelectionOnItsRightNeighbourWhereNoneOnItsLeftTakesTheFocus() {
        ColumnsForm columns = new ColumnsForm("-a", "b", "c", "d");
        try {
            columns.chooseUpTo("c");
            call(columns.controller.controller, "changeColumn", "r", "b");
            assertEquals("b..b", columns.range());
            assertEquals("1", rowsSelected(columns.grid(), columns.form));
            columns.hide("b");
            assertEquals("c", columns.selected());
            assertEquals("c", columns.active());
            assertEquals("c..c", columns.range());
            assertEquals("1", rowsSelected(columns.grid(), columns.form));
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(columns.group);
        }
    }
    // a column gone on the left of a selected range of columns leaves the range on its columns - what a copy and a
    // paste take. A move shifted an end on the moved column as if that column were removed: here b..d ended as d..d
    public void testAColumnGoneOnTheLeftLeavesASelectedRangeOnItsColumns() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "d");
        columns.choose("b");
        columns.chooseUpTo("d");
        columns.hide("a");
        assertEquals("b..d", columns.range());
    }
    // the columns of a selected range the server has as selected (SELECT PROPERTY), told what a change of the columns
    // changes of them: a column that comes between the ends taken in, one that goes left out, an end gone leaving
    // the range on what stays of it - the removal moved it to the last column, taking e in with it
    public void testTheServerIsToldTheColumnsSelectedAsTheColumnsOfThePlatformsTableChange() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "d", "e");
        for (GPropertyDraw property : columns.form.propertyDraws)
            property.hasSelectProperty = true;
        Server requests = columns.requests();
        server = requests;
        columns.hide("c");
        JavaScriptObject form = columns.controller.controller;
        call(form, "changeColumn", "r", "b");
        call(form, "changeColumn", "r", "d", parse("{\"selection\": \"extend\"}"));
        assertEquals("b..d", columns.range());
        assertEquals("b,d", columns.selectedOnServer(requests));
        columns.show("c");
        assertEquals("b..d", columns.range());
        assertEquals("b,c,d", columns.selectedOnServer(requests));
        columns.hide("c");
        assertEquals("b,d", columns.selectedOnServer(requests));
        columns.hideSelected("b", requests);
        assertEquals("d..d", columns.range());
        assertEquals("d", columns.selectedOnServer(requests));
    }
    // ... both ends gone, the one column left of the range takes no focus. The current column goes past it to a,
    // now the only column selected. The move to a used to leave no row selected
    public void testAMoveOutsideWhatStaysOfTheRangeSelectsThatColumnAloneAndKeepsTheRowsSelected() {
        ColumnsForm columns = new ColumnsForm("a", "b", "-c", "d", "e");
        columns.property("d").hasActiveProperty = true;
        server = columns.requests();
        try {
            columns.choose("b");
            columns.chooseUpTo("d");
            assertEquals("1", rowsSelected(columns.grid(), columns.form));
            int from = server.actions.size();
            columns.hide("b", "d");
            assertEquals("a..a", columns.range());
            assertEquals("1", rowsSelected(columns.grid(), columns.form));
            assertEquals("a", columns.selected());
            assertEquals(from + 1, server.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) server.actions.get(from);
            assertEquals(columns.property("a").ID, change.propertyId);
            assertTrue(change.focused);
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(columns.group);
        }
    }
    // a panel field the form was told of last, with its column key and its focus, stays the active property when
    // a column of the range goes - the current one too. The table took it back with each change of the selection
    public void testAChangeOfTheColumnsSelectedLeavesThePanelPropertyActive() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "d");
        columns.property("c").hasSelectProperty = columns.property("d").hasSelectProperty = true;
        server = columns.requests();
        JavaScriptObject form = columns.controller.controller;
        call(form, "changeColumn", "r", "b");
        call(form, "changeColumn", "r", "d", parse("{\"selection\": \"extend\"}"));
        GPropertyDraw panel = new GPropertyDraw();
        panel.ID = 20;
        panel.hasActiveProperty = true;
        GGroupObjectValue key = new GGroupObjectValue(10, 7);
        columns.controller.updatePropertyActive(panel, key, true, null);
        ChangePropertyActive change = columns.hideSelected("c", server);
        assertEquals(panel.ID, change.propertyId);
        assertEquals(key, change.columnKey);
        assertTrue(change.focused);

        columns.controller.updatePropertyActive(panel, key, false, null);
        change = columns.hideSelected("d", server);
        assertEquals("b", columns.selected());
        assertEquals(panel.ID, change.propertyId);
        assertEquals(key, change.columnKey);
        assertFalse(change.focused);
    }
    // ... and where the form reads no selection, the table used to take the active property as a column went.
    // It takes it only when it gets its first column again, as on opening the form
    public void testTheTableLeavesThePanelFieldActiveUntilItGetsItsFirstColumnAgain() {
        ColumnsForm columns = new ColumnsForm("a", "b");
        server = columns.requests();
        columns.choose("b");
        GPropertyDraw panel = new GPropertyDraw();
        panel.hasActiveProperty = true;
        columns.controller.updatePropertyActive(panel, GGroupObjectValue.EMPTY, true, null);
        int from = server.actions.size();
        columns.hide("b");
        columns.hide("a");
        assertSame(panel, activeProperty(columns.controller));
        assertEquals(from, server.actions.size());
        columns.show("a");
        assertEquals("a", columns.selected());
        assertEquals("a..a", columns.range());
        assertEquals("a", columns.active());
        assertEquals(from + 1, server.actions.size());
        assertEquals(columns.property("a").ID, ((ChangePropertyActive) server.actions.get(from)).propertyId);
    }
    // the selected column gone with no column left that takes the focus: the form is told the column the table keeps
    // the selection on - none, where no column is left. Both ends gone used to leave only the last column selected
    public void testTheFormIsToldTheColumnTheTableKeepsTheSelectionOnWhereNoneTakesTheFocus() {
        ColumnsForm columns = new ColumnsForm("-a", "-b", "-c", "d");
        columns.property("d").hasActiveProperty = columns.property("c").hasActiveProperty = true;
        columns.property("b").hasSelectProperty = true;
        server = columns.requests();
        columns.grid().updateColumnSelection(0, 3); // all the columns, as on Select All
        int from = server.actions.size();
        columns.hide("a", "d");
        assertEquals("c", columns.selected());
        assertEquals("b..c", columns.range());
        assertEquals(from + 1, server.actions.size());
        assertEquals(columns.property("c").ID, ((ChangePropertyActive) server.actions.get(from)).propertyId);
        columns.hide("b", "c");
        assertEquals(-1, columns.grid().getStartSelectColumn());
        assertEquals(-1, columns.grid().getEndSelectColumn());
        assertEquals(from + 2, server.actions.size());
        ChangePropertyActive gone = (ChangePropertyActive) server.actions.get(from + 1);
        assertEquals(-1, gone.propertyId);
        assertTrue(Arrays.equals(new int[] {columns.property("b").ID}, gone.changeSelectionProps));
        assertFalse(gone.changeSelectionValues[0]);

        // Select All can start a range with no current column. The first column to take the focus starts its own
        columns.show("b", "c");
        assertEquals(1, columns.grid().updateColumnSelection(0, 1).size());
        columns.show("d");
        assertEquals("d", columns.selected());
        assertEquals("d..d", columns.range());
    }
    // ... wherever among the columns it comes: before FOCUSABLE FALSE ones too
    public void testTheFirstColumnToTakeTheFocusIsMadeCurrentBeforeOnesThatTakeNone() {
        ColumnsForm columns = new ColumnsForm("a", "-b");
        columns.property("a").hasActiveProperty = true;
        columns.property("a").hasSelectProperty = columns.property("b").hasSelectProperty = true;
        Server requests = columns.requests();
        server = requests;
        columns.hide("a", "b");
        columns.show("b");
        assertEquals(-1, columns.grid().getSelectedColumn());

        columns.show("a");
        assertEquals(0, columns.grid().getSelectedColumn());
        assertEquals("a..a", columns.range());
        assertEquals("a", columns.active());
        ChangePropertyActive change = (ChangePropertyActive) requests.actions.get(requests.actions.size() - 1);
        assertEquals(columns.property("a").ID, change.propertyId);
        assertTrue(change.focused);
        assertEquals("a", columns.selectedOnServer(requests));

        // ... taking the place of the one column a Select All has left selected: that one is not selected any more
        columns.hide("a", "b");
        columns.show("b");
        call(columns.controller.controller, "selectAll", "r");
        assertEquals("b", columns.selectedOnServer(requests));
        columns.show("a");
        assertEquals("a..a", columns.range());
        assertEquals("a", columns.active());
        assertEquals("a", columns.selectedOnServer(requests));
    }
    // a table with no current column - only FOCUSABLE FALSE columns - still updates the range and tells the server
    // as columns come between its ends or an end goes after Select All
    public void testASelectedRangeWithNoCurrentColumnUpdatesTheServerAsUnfocusableColumnsChange() {
        ColumnsForm columns = new ColumnsForm("-a", "-b", "-c");
        for (GPropertyDraw property : columns.form.propertyDraws)
            property.hasSelectProperty = true;
        Server requests = columns.requests();
        server = requests;
        columns.hide("b");
        assertEquals(-1, columns.grid().getSelectedColumn());

        call(columns.controller.controller, "selectAll", "r");
        assertEquals(-1, columns.grid().getSelectedColumn());
        assertEquals("a..c", columns.range());
        assertEquals("a,c", columns.selectedOnServer(requests));

        columns.show("b");
        assertEquals(-1, columns.grid().getSelectedColumn());
        assertEquals("a..c", columns.range());
        assertEquals("a,b,c", columns.selectedOnServer(requests));

        columns.hide("c");
        assertEquals(-1, columns.grid().getSelectedColumn());
        assertEquals("a..b", columns.range());
        assertEquals("a,b", columns.selectedOnServer(requests));
    }
    // several columns disappearing at once from one end of a range shrink it across all of them to the first column
    // that stays, and losing the current column with no focusable left neighbour skips unfocusable or gone columns on
    // its right to reach the nearest focusable one
    public void testMultipleGoneColumnsAtAnEndShrinkTheRangeAndSkipUnfocusableRightNeighbours() {
        ColumnsForm left = new ColumnsForm("a", "b", "c", "d");
        try {
            left.choose("a");
            left.chooseUpTo("d");
            left.hide("a", "b");
            assertEquals("c..d", left.range());
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(left.group);
        }

        ColumnsForm right = new ColumnsForm("a", "b", "c", "d");
        try {
            right.choose("a");
            right.chooseUpTo("d");
            right.hide("c", "d");
            assertEquals("a..b", right.range());
            assertEquals("b", right.selected());
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(right.group);
        }

        ColumnsForm skipUnfocusable = new ColumnsForm("-a", "b", "-c", "d");
        skipUnfocusable.choose("b");
        skipUnfocusable.hide("b");
        assertEquals("d", skipUnfocusable.selected());
        assertEquals("d..d", skipUnfocusable.range());
        assertEquals("d", skipUnfocusable.active());

        ColumnsForm skipGone = new ColumnsForm("-a", "b", "c", "d");
        skipGone.choose("b");
        skipGone.hide("b", "c");
        assertEquals("d", skipGone.selected());
        assertEquals("d..d", skipGone.range());
        assertEquals("d", skipGone.active());
    }
    // hiding or showing a column rebuilds the table's cells in the DOM, and selectColumnsChanged() restores the
    // column-select class on the cells of selected rows within the range
    public void testThePlatformsTableKeepsTheColumnSelectClassInTheDOMAsColumnsChange() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "d");
        JavaScriptObject form = columns.controller.controller;
        call(form, "changeColumn", "r", "a");
        call(form, "changeColumn", "r", "c", parse("{\"selection\": \"extend\"}"));
        GFormChanges selectedRows = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> rowSelect = new NativeHashMap<>();
        rowSelect.put(new GGroupObjectValue(columns.group.ID, 1), PValue.getPValue(true));
        rowSelect.put(new GGroupObjectValue(columns.group.ID, 2), PValue.getPValue(true));
        selectedRows.properties.put(columns.group.rowSelectReader, rowSelect);
        columns.controller.applyRemoteChanges(selectedRows, 2);
        DataGrid.flushUpdateDOM();
        assertEquals("0,1,2|0,1,2", columnSelectCells(columns.grid()));

        columns.hide("b");
        DataGrid.flushUpdateDOM();
        assertEquals("a..c", columns.range());
        assertEquals("0,1|0,1", columnSelectCells(columns.grid()));

        columns.show("b");
        DataGrid.flushUpdateDOM();
        assertEquals("a..c", columns.range());
        assertEquals("0,1,2|0,1,2", columnSelectCells(columns.grid()));
    }
    // the indices of cells carrying `column-select` in each rendered data row of the table, rows separated by '|'
    private static native String columnSelectCells(GGridTable grid) /*-{
        var rows = grid.@lsfusion.gwt.client.base.view.grid.DataGrid::tableWidget.@lsfusion.gwt.client.base.view.grid.DataGrid.TableWidget::getDataRows()();
        var out = [];
        for (var i = 0; i < rows.length; i++) {
            var cells = rows[i].cells, selected = [];
            for (var j = 0; j < cells.length; j++)
                if (cells[j].classList && cells[j].classList.contains('column-select')
                        || (' ' + cells[j].className + ' ').indexOf(' column-select ') >= 0)
                    selected.push(j);
            out.push(selected.join(','));
        }
        return out.join('|');
    }-*/;
    // a group's React CUSTOM view (GReactCustom) updates its selection as its columns change, telling the form the
    // new current column and what left the range - and skips the update for a delta answering a request made before
    // the view was set
    public void testAReactCustomViewTellsTheFormTheSelectionAsItsColumnsChange() {
        GForm form = form("reactCustomSelection");
        form.sessionID = "reactCustomSelection" + (++asksForms);
        GGroupObject group = platformGrid(form, 90, "items");
        group.listViewType = GListViewType.CUSTOM;
        group.customRenderFunction = "reactSelectionView";
        GPropertyDraw a = column(form, 95, "a", group), b = column(form, 96, "b", group), c = column(form, 97, "c", group);
        a.hasSelectProperty = b.hasSelectProperty = c.hasSelectProperty = true;
        c.hasActiveProperty = true;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        JavaScriptObject restore = installReactView("reactSelectionView");
        try {
            GFormController controller = controllerApart(form);
            Server requests = new Server(controller) {
                @Override
                boolean takes(Action<?> action) {
                    return action instanceof FormRequestCountingAction
                            && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
                }
            };
            server = requests;

            GGroupObjectValue row = new GGroupObjectValue(group.ID, 1);
            GFormChanges shown = new GFormChanges();
            shown.gridObjects.put(group, new ArrayList<>(Collections.singletonList(row)));
            shown.objects.put(group, row);
            for (GPropertyDraw property : Arrays.asList(a, b, c)) {
                NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
                values.put(row, PValue.getPValue(property.ID));
                shown.properties.put(property, values);
            }
            controller.applyRemoteChanges(shown, 1);

            GReactFormData.GroupViewState state = reactCustomState(controller, group);
            JavaScriptObject properties = field(state.controller, "properties");
            call(properties, "change", "a");
            call(properties, "change", "c", parse("{\"selection\": \"extend\"}"));
            for (int k = 0; k < requests.actions.size(); k++)
                requests.answerChanges(k);

            int from = requests.actions.size();
            GFormChanges dropped = new GFormChanges();
            dropped.dropProperties.add(c);
            controller.applyRemoteChanges(dropped, 2);

            assertEquals(from + 1, requests.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) requests.actions.get(from);
            assertEquals(b.ID, change.propertyId);
            assertTrue(Arrays.equals(new int[] {c.ID}, change.changeSelectionProps));
            assertFalse(change.changeSelectionValues[0]);
            JavaScriptObject data = reactCustomData(controller, group);
            assertEquals("true true", jsonStringify(field(field(data, "b"), "current")) + " " + jsonStringify(field(field(data, "b"), "selected")));
            assertNull(field(field(data, "c"), "current"));
            assertNull(field(field(data, "c"), "selected"));

            // a delta with requestIndex < setRequestIndex skips GReactCustom.update; a move drops its snapshot
            requests.answerChanges(from);
            reactCustomView(controller, group).setSetRequestIndex(10);
            from = requests.actions.size();
            GFormChanges stale = new GFormChanges();
            stale.dropProperties.add(b);
            controller.applyRemoteChanges(stale, 3);
            assertEquals(from, requests.actions.size());
            call(properties, "change", "a");
            for (int k = from; k < requests.actions.size(); k++)
                requests.answerChanges(k);
            int afterMove = requests.actions.size();
            controller.applyRemoteChanges(new GFormChanges(), 10);
            assertEquals(afterMove, requests.actions.size());
            data = reactCustomData(controller, group);
            assertEquals("true true", jsonStringify(field(field(data, "a"), "current")) + " " + jsonStringify(field(field(data, "a"), "selected")));
        } finally {
            GwtClientUtils.call(restore);
        }
    }
    private static native JavaScriptObject installReactView(String name) /*-{
        var prev = $wnd.lsfusion;
        $wnd.lsfusion = { custom: { isReactView: function (view) { return view === name; } } };
        return function () { $wnd.lsfusion = prev; };
    }-*/;
    private static native GReactCustom reactCustomView(GFormController controller, GGroupObject group) /*-{
        var rows = @lsfusion.gwt.client.form.controller.GFormControllerTest::tableController(*)(controller, group.@lsfusion.gwt.client.form.object.GGroupObject::grid);
        return rows.@lsfusion.gwt.client.form.object.table.controller.GPlatformTableController::view;
    }-*/;
    private static native GReactFormData.GroupViewState reactCustomState(GFormController controller, GGroupObject group) /*-{
        var view = @lsfusion.gwt.client.form.controller.GFormControllerTest::reactCustomView(*)(controller, group);
        return view.@lsfusion.gwt.client.form.object.table.grid.view.GReactCustom::state;
    }-*/;
    private static native JavaScriptObject reactCustomData(GFormController controller, GGroupObject group) /*-{
        var view = @lsfusion.gwt.client.form.controller.GFormControllerTest::reactCustomView(*)(controller, group);
        return view.@lsfusion.gwt.client.form.object.table.grid.view.GReactCustom::root.@lsfusion.gwt.client.base.view.ReactRoot::lastData;
    }-*/;
    // A grid's SELECTION where the platform's table draws its rows is the table's own, stated by the same calls of the
    // form's controller as where a view draws them (GGridSelectionController), each the table's own request: a column
    // made current - the form's active property -, a range of columns started from it, run on to another or kept, the
    // rows selected left as they are; a row with what becomes of the rows selected, which the table shows at once, the
    // columns' range left as it is - a user's move in the table changes both; every row and every column. A column the
    // table does not make current is refused: one that does not take the focus, one it does not show now, no column
    public void testACallStatesTheSelectionOfThePlatformsTable() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "-d");
        columns.form.sessionID = "tableSelection" + (++asksForms);
        columns.property("b").hasSelectProperty = true;
        GFormController controller = columns.controller;
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof FormRequestCountingAction && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject form = controller.controller;
        GGroupObjectValue one = new GGroupObjectValue(columns.group.ID, 1), two = new GGroupObjectValue(columns.group.ID, 2);
        try {
            call(form, "changeColumn", "r", "b");
            assertEquals("b", columns.selected());
            assertEquals("b..b", columns.range());
            ChangePropertyActive column = (ChangePropertyActive) requests.actions.get(0);
            assertEquals(columns.property("b").ID, column.propertyId);
            assertTrue(Arrays.equals(new int[] {columns.property("b").ID}, column.changeSelectionProps) && column.changeSelectionValues[0]);
            call(form, "changeColumn", "r", "c", parse("{\"selection\": \"extend\"}"));
            assertEquals("c", columns.selected());
            assertEquals("b..c", columns.range());
            call(form, "changeColumn", "r", "a", parse("{\"selection\": \"keep\"}"));
            assertEquals("a", columns.selected());
            assertEquals("b..c", columns.range());
            assertEquals("", rowsSelected(columns.grid(), columns.controller.form)); // a column's move selects no row

            // a row's move draws nothing when it is made - here while the table is being drawn, by a renderer of its
            // own -: the rows it selects are the table's at once, and shown with the row it moves to
            resolving(columns.grid(), true);
            try {
                call(form, "changeObject", "r", objects(two), parse("{\"selection\": \"extend\"}"));
            } finally {
                resolving(columns.grid(), false);
            }
            ChangeGroupObject row = (ChangeGroupObject) requests.actions.get(requests.actions.size() - 1);
            assertEquals(two, row.keyValues);
            assertEquals(GChangeSelection.MOVEEND, row.changeSelection);
            assertEquals("1,2", rowsSelected(columns.grid(), columns.controller.form)); // at once
            assertEquals("b..c", columns.range()); // ... and a row's move leaves the columns
            call(form, "changeObject", "r", objects(one)); // a range anew: no row selected
            assertEquals(GChangeSelection.MOVE, ((ChangeGroupObject) requests.actions.get(requests.actions.size() - 1)).changeSelection);
            assertEquals("", rowsSelected(columns.grid(), columns.controller.form));
            call(form, "changeObject", "r", objects(two), parse("{\"selection\": \"keep\"}"));
            assertNull(((ChangeGroupObject) requests.actions.get(requests.actions.size() - 1)).changeSelection);
            call(form, "changeObject", "r", field(form, "HOME"));
            ScrollToEnd home = (ScrollToEnd) requests.actions.get(requests.actions.size() - 1);
            assertTrue(!home.toEnd && home.changeSelection == GChangeSelection.MOVE);
            requests.answer(requests.actions.size() - 1, false); // a request the form waits for: the next one goes after it

            call(form, "selectAll", "r");
            SelectAll all = (SelectAll) requests.actions.get(requests.actions.size() - 1);
            assertEquals(0, all.changeSelectionProps.length); // b is selected already: not said again
            requests.answer(requests.actions.size() - 1, false);
            assertEquals("a..d", columns.range());
            assertEquals("a", columns.selected());

            // ... a column the grid's keys skip, which the form's state says, as a React view's entry does
            JavaScriptObject columnsState = field(field(field((JavaScriptObject) call(form, "state"), "groups"), "r"), "properties");
            assertEquals("false", jsonStringify(field(field(columnsState, "d"), "focusable")));
            assertNull(jsonStringify(field(field(columnsState, "a"), "focusable")));
            String refusal = "' is no column of 'r' to make current: a property or action drawn in its rows now that the user can move to"
                    + " - one grouped in columns named by {property, column}, with a column drawn now";
            assertEquals("controller.form.changeColumn('r'): 'd" + refusal, refusalOf(() -> call(form, "changeColumn", "r", "d")));
            assertEquals("controller.form.changeColumn('r'): 'x" + refusal, refusalOf(() -> call(form, "changeColumn", "r", "x")));
            columns.hide("c");
            assertEquals("controller.form.changeColumn('r'): 'c" + refusal, refusalOf(() -> call(form, "changeColumn", "r", "c")));
            assertEquals("controller.form.changeColumn('r'): 'selection' must be 'start', 'extend' or 'keep'",
                    refusalOf(() -> call(form, "changeColumn", "r", "b", parse("{\"selection\": \"all\"}"))));
            assertEquals("a", columns.selected());
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(columns.group);
        }
    }
    // ... and its CLIPBOARD, by the same calls. With no row selected it is the current row's, in the columns selected:
    // copy is the Promise of the text the table has, with no request and nothing put on the system clipboard, and a
    // value is pasted into those cells of it. With rows selected copy asks
    // the server for the cells selected (CopyExternalTable); a value is pasted into every one of them by a group
    // change, and a table of values into the cells from the current one on (PasteExternalTable), in one request and
    // with no question asked. An action's column has no value: it is none of the cells, and no table is pasted from it
    public void testACallCopiesAndPastesTheSelectionOfThePlatformsTable() {
        ColumnsForm columns = new ColumnsForm("a", "b", "c", "run");
        columns.form.sessionID = "tableClipboard" + (++asksForms);
        columns.property("run").valueType = GActionType.instance;
        GFormController controller = columns.controller;
        GGroupObjectValue one = new GGroupObjectValue(columns.group.ID, 1), two = new GGroupObjectValue(columns.group.ID, 2);
        GFormChanges values = new GFormChanges();
        for (String name : new String[] {"a", "b", "c"}) {
            NativeHashMap<GGroupObjectValue, PValue> cells = new NativeHashMap<>();
            cells.put(one, PValue.getPValue(name.charAt(0) - 'a' + 1));
            cells.put(two, PValue.getPValue(name.charAt(0) - 'a' + 11));
            values.properties.put(columns.property(name), cells);
        }
        controller.applyRemoteChanges(values, 2);
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return (action instanceof CopyExternalTable || action instanceof PasteExternalTable || action instanceof ChangeGroupObject) && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject form = controller.controller;
        ArrayList<String> settled = new ArrayList<>();
        try {
            call(form, "changeColumn", "r", "b"); // a range anew: the column alone
            then((JavaScriptObject) call(form, "copy", "r"), text -> settled.add("copied '" + text + "'"), error -> fail(error));
            call(form, "changeColumn", "r", "a");
            call(form, "changeColumn", "r", "run", parse("{\"selection\": \"extend\"}")); // a..run: the action's is none of the cells
            then((JavaScriptObject) call(form, "copy", "r"), text -> settled.add("copied '" + text + "'"), error -> fail(error));
            assertTrue(requests.actions.isEmpty()); // the current row: the table has it
            call(form, "paste", "r", "7");
            PasteExternalTable cells = (PasteExternalTable) requests.actions.get(0);
            assertEquals(Arrays.asList(columns.property("a").ID, columns.property("b").ID, columns.property("c").ID), cells.propertyIdList);
            assertEquals(Collections.singletonList(Arrays.asList(7, 7, 7)), cells.values);
            assertFalse(cells.forceGroupChange);
            requests.answer(0, false);

            call(form, "changeObject", "r", objects(two), parse("{\"selection\": \"extend\"}")); // both rows
            then((JavaScriptObject) call(form, "copy", "r"), text -> settled.add("copied '" + text + "'"), error -> fail(error));
            CopyExternalTable copy = (CopyExternalTable) requests.actions.get(2);
            assertEquals(Arrays.asList(columns.property("a").ID, columns.property("b").ID, columns.property("c").ID), copy.propertyIdList);
            call(form, "paste", "r", "8");
            PasteExternalTable every = (PasteExternalTable) requests.actions.get(3);
            assertEquals(Collections.singletonList(Arrays.asList(8, 8, 8)), every.values);
            assertTrue(every.forceGroupChange);
            requests.answer(3, false);
            call(form, "changeColumn", "r", "b", parse("{\"selection\": \"keep\"}"));
            call(form, "paste", "r", "1\t2\t3\n4");
            PasteExternalTable table = (PasteExternalTable) requests.actions.get(4);
            assertEquals(Arrays.asList(columns.property("b").ID, columns.property("c").ID), table.propertyIdList); // from the current column on
            assertEquals(Arrays.asList(Arrays.asList(1, 2), Arrays.asList(4, null)), table.values);
            assertFalse(table.forceGroupChange);
            requests.answer(4, false);
            then((JavaScriptObject) call(form, "paste", "r", ""), answer -> settled.add("pasted nothing"), error -> fail(error));
            // ... from the current CELL on: none where its column is none of the cells - an action's now -, not from b
            columns.property("a").valueType = GActionType.instance;
            call(form, "changeColumn", "r", "a", parse("{\"selection\": \"keep\"}"));
            then((JavaScriptObject) call(form, "paste", "r", "1\t2"), answer -> settled.add("pasted no table"), error -> fail(error));
            assertEquals(5, requests.actions.size());
            assertEquals("controller.form.paste('r'): takes the text to paste, as a string", refusalOf(() -> call(form, "paste", "r", 7.0)));
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(columns.group);
        }
        delayTestFinish(5000);
        inTurn(() -> {
            assertEquals(Arrays.asList("copied '2'", "copied '1\t2\t3'", "pasted nothing", "pasted no table"), settled);
            finishTest();
        });
    }
    // the rows a platform grid has as selected, by their keys
    private static String rowsSelected(GGridTable grid, GFormObjects form) {
        ArrayList<String> selected = new ArrayList<>();
        rowSelectValues(grid).foreachEntry((key, value) -> {
            if (GridDataRecord.isRowSelect(value))
                selected.add(key.toKeyString(form));
        });
        Collections.sort(selected);
        return String.join(",", selected);
    }
    private static native NativeHashMap<GGroupObjectValue, PValue> rowSelectValues(GGridTable grid) /*-{
        return grid.@lsfusion.gwt.client.form.object.table.grid.view.GGridTable::rowSelectValues;
    }-*/;
    // ... and a grid as it is while its DOM is being updated, when nothing of what it draws may change
    private static native void resolving(GGridTable grid, boolean resolving) /*-{
        grid.@lsfusion.gwt.client.base.view.grid.DataGrid::isResolvingState = resolving;
    }-*/;
    // a form of one grid the platform draws, of two rows, the first current, with a column of each property named -
    // FOCUSABLE FALSE where the name starts with "-" -, each one with a SHOWIF of its own; the grid not on the page, the
    // form's requests sent through a dispatch of its own
    private static final class ColumnsForm {
        final GForm form = form("columnsGone");
        final GGroupObject group = platformGrid(form, 90, "r");
        final GFormController controller;

        ColumnsForm(String... names) {
            this(grid -> { }, names);
        }
        ColumnsForm(Consumer<GGrid> design, String... names) {
            design.accept(group.grid);
            int id = 95;
            for (String name : names) {
                GPropertyDraw property = column(form, id++, name.replace("-", ""), group);
                property.cellType = property.valueType; // as the server gives both: its cells are drawn
                if (name.startsWith("-"))
                    property.focusable = false;
                property.showIfReader = new GShowIfReader(property.ID, group.ID);
            }
            form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
            controller = controllerApart(form);
            GFormChanges shown = new GFormChanges();
            GGroupObjectValue first = new GGroupObjectValue(group.ID, 1);
            shown.gridObjects.put(group, new ArrayList<>(Arrays.asList(first, new GGroupObjectValue(group.ID, 2))));
            shown.objects.put(group, first);
            for (GPropertyDraw property : form.propertyDraws)
                shown.properties.put(property, new NativeHashMap<>());
            controller.applyRemoteChanges(shown, 1);
        }
        GPropertyDraw property(String name) {
            for (GPropertyDraw property : form.propertyDraws)
                if (property.sID.equals(name))
                    return property;
            throw new IllegalArgumentException(name);
        }
        GGridTable grid() {
            return platformGridView(controller, group);
        }
        // a column chosen, as a click on its cell chooses it
        void choose(String name) {
            chooseColumn(grid(), grid().getGridColumnIndex(property(name), GGroupObjectValue.EMPTY), FocusUtils.Reason.MOUSENAVIGATE, null);
        }
        // ... with the shift key held: the columns from the one chosen before to it, a range, selected
        void chooseUpTo(String name) {
            chooseColumn(grid(), grid().getGridColumnIndex(property(name), GGroupObjectValue.EMPTY), FocusUtils.Reason.MOUSENAVIGATE,
                    Document.get().createClickEvent(0, 0, 0, 0, 0, false, false, true, false));
        }
        // columns hidden by their SHOWIFs, in one answer of the server's - to none of the form's own requests, those of
        // the moves before it still to be answered
        void hide(String... names) {
            showIf(null, names);
        }
        // ... one selected column hidden: the form told once, of that column alone left out
        ChangePropertyActive hideSelected(String name, Server requests) {
            int from = requests.actions.size();
            hide(name);
            assertEquals(from + 1, requests.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) requests.actions.get(from);
            assertTrue(Arrays.equals(new int[] {property(name).ID}, change.changeSelectionProps));
            assertFalse(change.changeSelectionValues[0]);
            return change;
        }
        // ... and shown again
        void show(String... names) {
            showIf(true, names);
        }
        private void showIf(Boolean shown, String... names) {
            GFormChanges changes = new GFormChanges();
            for (String name : names) {
                NativeHashMap<GGroupObjectValue, PValue> showIf = new NativeHashMap<>();
                showIf.put(GGroupObjectValue.EMPTY, PValue.getPValue(shown));
                changes.properties.put(property(name).showIfReader, showIf);
            }
            controller.applyRemoteChanges(changes, -1);
        }
        // its requests, taken by a server of its own - those answered (selectedOnServer)
        int answered;
        Server requests() {
            form.sessionID = "columnsForm" + (++asksForms);
            return new Server(controller) {
                @Override
                boolean takes(Action<?> action) {
                    return action instanceof FormRequestCountingAction &&
                            controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
                }
            };
        }
        // the columns the server has as selected (SELECT PROPERTY), as the requests it took told it, in the form's
        // order - each answered, as the server answers it: the page sends a few requests at a time, the next ones wait
        String selectedOnServer(Server requests) {
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);
            List<GPropertyDraw> selected = new ArrayList<>();
            for (Action<?> action : requests.actions) {
                int[] props;
                boolean[] values;
                if (action instanceof ChangePropertyActive) {
                    ChangePropertyActive change = (ChangePropertyActive) action;
                    props = change.changeSelectionProps;
                    values = change.changeSelectionValues;
                } else if (action instanceof SelectAll) {
                    SelectAll all = (SelectAll) action;
                    props = all.changeSelectionProps;
                    values = all.changeSelectionValues;
                } else
                    continue;
                for (int i = 0; props != null && i < props.length; i++) {
                    GPropertyDraw property = form.getProperty(props[i]);
                    selected.remove(property);
                    if (values[i])
                        selected.add(property);
                }
            }
            List<String> names = new ArrayList<>();
            for (GPropertyDraw property : form.propertyDraws)
                if (selected.contains(property))
                    names.add(property.sID);
            return String.join(",", names);
        }
        // the property of the selected column - what a filter, the sum, a key in the grid read it by
        String selected() {
            return grid().getSelectedProperty().sID;
        }
        // ... and the one the form was told last as the server's active property
        String active() {
            return activeProperty(controller).sID;
        }
        // the selected range of columns, from the column it was started at to the one it ends at
        String range() {
            GGridTable grid = grid();
            return grid.getProperty(grid.getStartSelectColumn()).sID + ".."
                    + grid.getProperty(grid.getEndSelectColumn()).sID;
        }
    }
    private static native GPropertyDraw activeProperty(GFormController controller) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::prevPropertyActive;
    }-*/;

    // the key of a grid property the platform draws once per row of a grid its own React view draws (<Platform
    // name="items.qty" row/>) is the property's, not each row's: pressed, it goes to the editor of the CURRENT row - as
    // a grid column's goes to its selected row - while that editor is shown: placed by the view, not waiting in the
    // park. Its edit is what the platform's key of a cell starts, the renderer's binding (onBinding): here the property
    // has no change to run, and only the renderer's mark of a pressed key shows
    public void testAKeyOfAPropertyDrawnPerRowGoesToTheCurrentRow() {
        RowsForm rows = new RowsForm(new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(113)), ANY)); // F2
        GFormController controller = rows.controller();
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel(); // the hosts the view renders in its rows
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            assertFalse(press(controller, hostOne.getElement(), 113)); // the editors wait in the park: none is shown
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, hostOne.getElement());
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.two, rows.qty, hostTwo.getElement());

            assertTrue(press(controller, hostTwo.getElement(), 113));
            assertTrue(pressed(hostOne.getElement())); // the current row's, wherever the key is pressed
            assertFalse(pressed(hostTwo.getElement()));

            controller.getGroupController(rows.group).changeCurrentKey(rows.two);
            unmark(hostOne.getElement());
            assertTrue(press(controller, hostOne.getElement(), 113));
            assertTrue(pressed(hostTwo.getElement()));
            assertFalse(pressed(hostOne.getElement()));
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }
    // ... and so does its mouse binding, which the form binds once as it binds the key - taken in a cell anywhere, as
    // the modes say (bindCell) -, where the renderers drawn in every row bound none
    public void testAMouseBindingOfAPropertyDrawnPerRowGoesToTheCurrentRow() {
        RowsForm rows = new RowsForm(new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY));
        GFormController controller = rows.controller();
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, hostOne.getElement());
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.two, rows.qty, hostTwo.getElement());

            assertTrue(doubleClick(controller, hostTwo.getElement()));
            assertTrue(pressed(hostOne.getElement())); // the current row's, wherever the cell double clicked is
            assertFalse(pressed(hostTwo.getElement()));
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }

    // a key the form sends for a property later - a design's changeKey given by a property - takes the slot the form
    // bound for it, the empty one where the design gives the property no key of its own: the form takes it from its
    // reader, whoever draws the property (GExtraPropReader.update)
    public void testAKeyTheFormSendsTakesTheEmptySlotOfAProperty() {
        RowsForm rows = new RowsForm(new GInputBindingEvent(null, ANY)); // a changeKey only, no key of its own
        rows.qty.changeKeyReader = new GExtraPropReader(rows.qty.ID, -1, GFormChanges.GPropertyReadType.CHANGEKEY);
        GFormController controller = rows.controller();
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, host.getElement());
            assertFalse(press(controller, host.getElement(), 117)); // F6, none yet
            GFormChanges changes = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> keys = new NativeHashMap<>();
            keys.put(GGroupObjectValue.EMPTY, new PValue.SerializableValue(new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(117)), ANY)));
            changes.properties.put(rows.qty.changeKeyReader, keys);
            controller.applyRemoteChanges(changes, 1);
            assertTrue(press(controller, host.getElement(), 117));
            assertTrue(pressed(host.getElement()));
        } finally {
            RootPanel.get().remove(host);
        }
    }
    // ... and a mouse binding a property gives itself, a design's changeMouse given by a property, the same way: taken
    // off by a NULL, it comes back with the next one - its slot stays a mouse one's
    public void testAMouseBindingAPropertyGivesItselfComesBackAfterANull() {
        RowsForm rows = new RowsForm(new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY));
        rows.qty.changeMouseReader = new GExtraPropReader(rows.qty.ID, -1, GFormChanges.GPropertyReadType.CHANGEMOUSE);
        GFormController controller = rows.controller();
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, host.getElement());
            assertTrue(doubleClick(controller, host.getElement())); // the design's own
            changeMouse(controller, rows.qty, null);
            assertFalse(doubleClick(controller, host.getElement()));
            changeMouse(controller, rows.qty, new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY));
            assertTrue(doubleClick(controller, host.getElement()));
        } finally {
            RootPanel.get().remove(host);
        }
    }
    // ... and one where the design gives the property none of its own - a changeMouse given by a property only: the
    // server sends its placeholder with no event, of no kind, which the form binds as a key's - gets a slot of its own
    public void testAMouseBindingOnlyAPropertyGivesItselfIsBound() {
        RowsForm rows = new RowsForm(new GInputBindingEvent(null, ANY)); // the placeholder (PropertyDrawViewProxy.setChangeMouse)
        rows.qty.changeMouseReader = new GExtraPropReader(rows.qty.ID, -1, GFormChanges.GPropertyReadType.CHANGEMOUSE);
        GFormController controller = rows.controller();
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, host.getElement());
            assertFalse(doubleClick(controller, host.getElement())); // none yet
            changeMouse(controller, rows.qty, new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY));
            assertTrue(doubleClick(controller, host.getElement()));
            assertTrue(pressed(host.getElement()));
            changeMouse(controller, rows.qty, null);
            assertFalse(doubleClick(controller, host.getElement())); // its slot, taken off by a NULL as any
        } finally {
            RootPanel.get().remove(host);
        }
    }
    // ... and of two such - one double click, no priority given -, the later in the form takes it, whichever the server
    // sends its changeMouse first: the placeholders take their slots as the form is made
    public void testOfTwoMouseBindingsPropertiesGiveThemselvesTheLaterInTheFormTakesIt() {
        GInputBindingEvent dblclk = new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY);
        for (boolean laterSentFirst : new boolean[] {false, true}) {
            RowsForm rows = new RowsForm(new GInputBindingEvent(null, ANY));
            GPropertyDraw later = rows.perRow(column(rows.form, 23, "later", rows.group), new GInputBindingEvent(null, ANY));
            rows.qty.changeMouseReader = new GExtraPropReader(rows.qty.ID, -1, GFormChanges.GPropertyReadType.CHANGEMOUSE);
            later.changeMouseReader = new GExtraPropReader(later.ID, -1, GFormChanges.GPropertyReadType.CHANGEMOUSE);
            rows.deliver(rows.qty, later);
            GFormController controller = rows.controller();
            FlowPanel earlierHost = new FlowPanel(), laterHost = new FlowPanel();
            RootPanel.get().add(earlierHost); RootPanel.get().add(laterHost);
            try {
                controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, earlierHost.getElement());
                controller.getRowsPanelController(later).place("i." + later.integrationSID, rows.one, later, laterHost.getElement());
                changeMouse(controller, laterSentFirst ? later : rows.qty, dblclk);
                changeMouse(controller, laterSentFirst ? rows.qty : later, dblclk);
                assertTrue(doubleClick(controller, earlierHost.getElement()));
                assertTrue(pressed(laterHost.getElement()));
                assertFalse(pressed(earlierHost.getElement()));
            } finally {
                RootPanel.get().remove(earlierHost); RootPanel.get().remove(laterHost);
            }
        }
    }
    // ... and a property giving itself both, a changeKey and a changeMouse, with no static one: two placeholders, and
    // each key takes the slot of its kind - neither takes the other's, in either order, and a NULL takes off its own
    public void testAKeyAndAMouseBindingAPropertyGivesItselfTakeTheirOwnSlots() {
        RowsForm rows = new RowsForm(new GInputBindingEvent(null, ANY)); // changeKey's placeholder
        rows.qty.bindingEvents.add(new GInputBindingEvent(null, ANY)); // ... and changeMouse's
        rows.qty.changeKeyReader = new GExtraPropReader(rows.qty.ID, -1, GFormChanges.GPropertyReadType.CHANGEKEY);
        rows.qty.changeMouseReader = new GExtraPropReader(rows.qty.ID, -1, GFormChanges.GPropertyReadType.CHANGEMOUSE);
        GFormController controller = rows.controller();
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, host.getElement());
            changeMouse(controller, rows.qty, new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY));
            changeKey(controller, rows.qty, new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(117)), ANY)); // F6
            assertTrue(doubleClick(controller, host.getElement()));
            assertTrue(press(controller, host.getElement(), 117));
            changeKey(controller, rows.qty, null);
            assertFalse(press(controller, host.getElement(), 117));
            assertTrue(doubleClick(controller, host.getElement())); // the mouse one stays
            changeMouse(controller, rows.qty, null);
            assertFalse(doubleClick(controller, host.getElement()));
            changeKey(controller, rows.qty, new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(117)), ANY)); // the other order
            changeMouse(controller, rows.qty, new GInputBindingEvent(new GMouseInputEvent(GMouseInputEvent.DBLCLK), ANY));
            assertTrue(press(controller, host.getElement(), 117));
            assertTrue(doubleClick(controller, host.getElement()));
        } finally {
            RootPanel.get().remove(host);
        }
    }
    // the changeKey the server sends for a property, as its reader's value
    private static void changeKey(GFormController controller, GPropertyDraw property, GInputBindingEvent binding) {
        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, binding != null ? new PValue.SerializableValue(binding) : null);
        changes.properties.put(property.changeKeyReader, values);
        controller.applyRemoteChanges(changes, 1);
    }
    // the changeMouse the server sends for a property, as its reader's value
    private static void changeMouse(GFormController controller, GPropertyDraw property, GInputBindingEvent binding) {
        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.EMPTY, binding != null ? new PValue.SerializableValue(binding) : null);
        changes.properties.put(property.changeMouseReader, values);
        controller.applyRemoteChanges(changes, 1);
    }
    // of two keys of one priority - none given -, the later in the form takes it, whatever order the server sends the
    // properties in: a key's priority is its slot's, and the form binds every property's in the form's order
    // (initializeBindings), not as their renderers come
    public void testOfTwoKeysOfOnePriorityTheLaterInTheFormTakesIt() {
        GInputBindingEvent f2 = new GInputBindingEvent(new GKeyInputEvent(new GKeyStroke(113)), ANY);
        for (boolean laterSentFirst : new boolean[] {false, true}) {
            RowsForm rows = new RowsForm(f2);
            GPropertyDraw later = rows.perRow(column(rows.form, 23, "later", rows.group), f2);
            if (laterSentFirst)
                rows.deliver(later, rows.qty);
            else
                rows.deliver(rows.qty, later);
            GFormController controller = rows.controller();
            FlowPanel earlierHost = new FlowPanel(), laterHost = new FlowPanel();
            RootPanel.get().add(earlierHost); RootPanel.get().add(laterHost);
            try {
                controller.getRowsPanelController(rows.qty).place("i.qty", rows.one, rows.qty, earlierHost.getElement());
                controller.getRowsPanelController(later).place("i." + later.integrationSID, rows.one, later, laterHost.getElement());
                assertTrue(press(controller, earlierHost.getElement(), 113));
                assertTrue(pressed(laterHost.getElement()));
                assertFalse(pressed(earlierHost.getElement()));
            } finally {
                RootPanel.get().remove(earlierHost); RootPanel.get().remove(laterHost);
            }
        }
    }
    // a row host can change size without the form resizing: only the renderer in that host must measure again
    public void testResizingARowHostResizesOnlyItsRenderer() {
        JsniTestSupport.installResizeObserver();
        RowsForm rows = new RowsForm();
        NativeHashMap<GGroupObjectValue, RowResizePanel> counters = new NativeHashMap<>();
        GPropertyDraw property = rows.perRow(column(rows.form, 23, "resized", rows.group, new GPropertyDraw() {
            @Override
            public PanelRenderer createPanelRenderer(GFormController form, ActionOrPropertyValueController controller,
                                                     GGroupObjectValue columnKey, GGroupObjectValue rowKey,
                                                     lsfusion.gwt.client.base.Result<CaptionWidget> captionContainer) {
                return new PropertyPanelRenderer(form, controller, this, columnKey, rowKey, captionContainer) {
                    private final RowResizePanel panel = new RowResizePanel();
                    private final ComponentViewWidget view = new SizedWidget(panel).view;
                    {
                        panel.add(super.getComponentViewWidget().getSingleWidget().widget);
                        counters.put(rowKey, panel);
                    }
                    @Override
                    public ComponentViewWidget getComponentViewWidget() {
                        return view;
                    }
                };
            }
        }), new GInputBindingEvent(null, ANY));
        rows.deliver(property);
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(property);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        panel.place("i." + property.integrationSID, rows.one, property, hostOne.getElement());
        panel.place("i." + property.integrationSID, rows.two, property, hostTwo.getElement());
        assertTrue(hostOne.getElement().isOrHasChild(counters.get(rows.one).getElement()));
        assertTrue(hostTwo.getElement().isOrHasChild(counters.get(rows.two).getElement()));

        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> {
            int beforeOne = counters.get(rows.one).resizes, beforeTwo = counters.get(rows.two).resizes;
            JsniTestSupport.resize(hostOne.getElement());
            Scheduler.get().scheduleDeferred(() -> {
                try {
                    assertTrue("resizing the first row's host reaches its renderer", counters.get(rows.one).resizes > beforeOne);
                    assertEquals("resizing one row leaves the other renderer alone", beforeTwo, counters.get(rows.two).resizes);
                    finishTest();
                } finally {
                    panel.unplace(rows.one, property, hostOne.getElement());
                    panel.unplace(rows.two, property, hostTwo.getElement());
                    RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
                }
            });
        });
    }
    private static final class RowResizePanel extends FlowPanel implements RequiresResize {
        int resizes;
        @Override
        public void onResize() {
            resizes++;
        }
    }

    // a row gone makes a host invalid even while its first host waits; the invalid one must never take over
    public void testASecondHostOfARowGoneIsNotQueued() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel first = new FlowPanel(), second = new FlowPanel();
        RootPanel.get().add(first); RootPanel.get().add(second);
        try {
            assertTrue(panel.place("i.qty", rows.one, rows.qty, first.getElement()));
            rows.keys(controller, rows.two);
            assertFalse(panel.place("i.qty", rows.one, rows.qty, second.getElement()));
            assertEquals("lsFusion: the row given to 'qty' is not in the group any more", second.getElement().getInnerText());

            rows.keys(controller, rows.one, rows.two);
            rows.values(controller, rows.one, rows.two);
            Element element = assertRowRenderer(controller, rows, rows.one, first, 1);
            panel.unplace(rows.one, rows.qty, first.getElement());
            assertFalse(second.getElement().isOrHasChild(element));
            assertTrue(controller.getFormLayout().attachContainer.getElement().isOrHasChild(element));
            panel.unplace(rows.one, rows.qty, second.getElement());
            assertEquals("", second.getElement().getInnerText());
        } finally {
            RootPanel.get().remove(first); RootPanel.get().remove(second);
        }
    }

    // a property grouped in COLUMNS the platform draws in the rows a React view draws has a renderer per row AND
    // column, keyed by the cell: each placed in the host given for its row and column, reading and showing that cell's
    // value; a column gone takes its renderers, and a host given for it then says so
    public void testAPlatformPropertyInColumnsHasARendererPerRowAndColumn() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST); // its rows the columns
        rows.deliver(); // the rows arrive as the form opens, the property after them
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        GGroupObjectValue seven = new GGroupObjectValue(90, 7), eight = new GGroupObjectValue(90, 8);
        GGroupObjectValue oneEight = GGroupObjectValue.getFullKey(rows.one, eight), twoSeven = GGroupObjectValue.getFullKey(rows.two, seven);
        FlowPanel hostOneEight = new FlowPanel(), hostTwoSeven = new FlowPanel(), late = new FlowPanel();
        RootPanel.get().add(hostOneEight); RootPanel.get().add(hostTwoSeven); RootPanel.get().add(late);
        try {
            controller.applyRemoteChanges(cells(rows, kinds, seven, eight), 1);
            assertTrue(panel.place("i.qty", oneEight, rows.qty, hostOneEight.getElement()));
            assertTrue(panel.place("i.qty", twoSeven, rows.qty, hostTwoSeven.getElement()));
            assertRowRenderer(controller, rows, oneEight, hostOneEight, 18);
            assertRowRenderer(controller, rows, twoSeven, hostTwoSeven, 27);
            assertNotNull(rowRenderer(panel, rows.qty, GGroupObjectValue.getFullKey(rows.one, seven)));
            // a change of a cell waits for its answer under the cell's own key, its column's with its row's
            assertEquals(twoSeven, panel.setLoadingValueAt(rows.qty, twoSeven, PValue.getPValue(5)).first);
            assertRowRenderer(controller, rows, twoSeven, hostTwoSeven, 5);

            controller.applyRemoteChanges(cells(rows, kinds, seven), 1); // the column of 8 is gone
            assertNull(rowRenderer(panel, rows.qty, oneEight));
            assertRowRenderer(controller, rows, twoSeven, hostTwoSeven, 27);
            assertFalse(panel.place("i.qty", oneEight, rows.qty, late.getElement()));
            assertEquals("lsFusion: the column given to 'qty' is not a column of it any more", late.getElement().getInnerText());
        } finally {
            panel.unplace(oneEight, rows.qty, hostOneEight.getElement());
            panel.unplace(twoSeven, rows.qty, hostTwoSeven.getElement());
            panel.unplace(oneEight, rows.qty, late.getElement());
            RootPanel.get().remove(hostOneEight); RootPanel.get().remove(hostTwoSeven); RootPanel.get().remove(late);
        }
    }
    // ... and its bindings, and focus, go to the current row's renderer in its first column the form shows: where a
    // SHOWIF hides its first column, which has no renderer then, to the next one, not to nobody
    public void testAPlatformPropertyInColumnsIsBoundInItsFirstShownColumn() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST);
        rows.deliver();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        GGroupObjectValue seven = new GGroupObjectValue(90, 7), eight = new GGroupObjectValue(90, 8);
        controller.applyRemoteChanges(cells(rows, kinds, seven, eight), 1);
        GFormChanges hidden = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> showIfs = new NativeHashMap<>();
        showIfs.put(eight, PValue.getPValue(true)); // the column of 7 hidden
        hidden.properties.put(rows.qty.showIfReader, showIfs);
        controller.applyRemoteChanges(hidden, 1);
        assertNull(rowRenderer(panel, rows.qty, GGroupObjectValue.getFullKey(rows.one, seven)));
        PanelRenderer oneEight = rowRenderer(panel, rows.qty, GGroupObjectValue.getFullKey(rows.one, eight));
        assertSame(oneEight.getComponentViewWidget().getShowingWidget(), panel.getBindingWidget(rows.qty));
    }
    // the form given with a React container that draws the group's rows, its <Platform>s placing their cells
    private static GContainer deliverOnBoard(RowsForm rows) {
        GGrid grid = rows.group.grid;
        GContainer board = container(30, "board", rows.form.mainContainer);
        board.custom = "Board"; board.react = true;
        grid.custom = null; grid.react = false; // the board draws its rows
        rows.form.mainContainer.children.remove(grid);
        grid.container = board; board.children.add(grid);
        rows.deliver();
        return board;
    }
    // React gives up the old <Platform> after the form has removed its column, and a new host takes the renderer
    // when the column comes back
    public void testAPlatformHostTakesTheRendererOfAReturningColumn() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST);
        GContainer board = deliverOnBoard(rows);
        GFormController controller = rows.controller();
        JavaScriptObject placement = placement(controller.getFormLayout().getContainerView(board));
        GGroupObjectValue seven = new GGroupObjectValue(90, 7), eight = new GGroupObjectValue(90, 8);
        GGroupObjectValue key = GGroupObjectValue.getFullKey(rows.one, eight);
        JavaScriptObject row = objects(rows.one), column = objects(eight);
        FlowPanel first = new FlowPanel(), next = new FlowPanel();
        RootPanel.get().add(first);
        try {
            controller.applyRemoteChanges(cells(rows, kinds, seven, eight), 1);
            JavaScriptObject unmountFirst = place(placement, "items.qty", first.getElement(), row, column);
            assertRowRenderer(controller, rows, key, first, 18);

            controller.applyRemoteChanges(cells(rows, kinds, seven), 1);
            assertNull(rowRenderer(controller.getRowsPanelController(rows.qty), rows.qty, key));
            GwtClientUtils.call(unmountFirst);
            RootPanel.get().remove(first);

            controller.applyRemoteChanges(cells(rows, kinds, seven, eight), 1);
            RootPanel.get().add(next);
            // ... and another cell given the same element - their refs merged - each takes its own view down
            JavaScriptObject unmountSeven = place(placement, "items.qty", next.getElement(), row, objects(seven));
            JavaScriptObject unmountNext = place(placement, "items.qty", next.getElement(), row, column);
            assertEquals(2, next.getElement().getChildCount());
            GwtClientUtils.call(unmountSeven);
            assertEquals(1, next.getElement().getChildCount());
            assertRowRenderer(controller, rows, key, next, 18);
            GwtClientUtils.call(unmountNext);
            assertEquals(0, next.getElement().getChildCount());
        } finally {
            RootPanel.get().remove(next); RootPanel.get().remove(first);
        }
    }
    // ... and the column a <Platform> names is read by the platform (view.columnOf) into one handle per column: an
    // equal key's, however the form rebuilds its keys, and another for another column however alike their text - two
    // LONGs past 2^53, one number in JS -; none for a column the property has not
    public void testAPlatformColumnIsOneHandlePerColumn() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST);
        kinds.objects.get(0).type = GLongType.instance;
        GContainer board = deliverOnBoard(rows);
        GFormController controller = rows.controller();
        JavaScriptObject placement = placement(controller.getFormLayout().getContainerView(board));
        long big = 9007199254740992L;
        controller.applyRemoteChanges(kindRows(kinds, big, big + 1), 1);
        JavaScriptObject handle = columnOf(placement, "items.qty", objects(new GGroupObjectValue(90, big)));
        assertNotNull(handle);
        assertSame(handle, columnOf(placement, "items.qty", objects(new GGroupObjectValue(90, big))));
        assertNotSame(handle, columnOf(placement, "items.qty", objects(new GGroupObjectValue(90, big + 1))));
        controller.applyRemoteChanges(kindRows(kinds, big, big + 1), 1); // the form's keys, rebuilt
        assertSame(handle, columnOf(placement, "items.qty", objects(new GGroupObjectValue(90, big))));
        assertNull(columnOf(placement, "items.qty", objects(new GGroupObjectValue(90, 7L))));
    }
    // ... and so are two columns whose keys are times that differ in their milliseconds alone - .123 and .124 of a TIME,
    // a DATETIME, a ZDATETIME -: two handles, each the one of its column however a view names it - by its `objects`
    // handle, by its key, by its objects' values as the view is given them
    public void testAPlatformColumnOfATimeIsToldByItsMilliseconds() {
        JsniTestSupport.installDates(); // a time's key and its value as a view has it are written through the page's dates
        assertTwoPlatformColumns(GTimeType.instance, new GTimeDTO(10, 0, 0, 123), new GTimeDTO(10, 0, 0, 124));
        assertTwoPlatformColumns(GDateTimeType.instance, new GDateTimeDTO(2026, 12, 18, 10, 0, 0, 123),
                new GDateTimeDTO(2026, 12, 18, 10, 0, 0, 124));
        assertTwoPlatformColumns(GZDateTimeType.instance, new GZDateTimeDTO(1797588000123L), new GZDateTimeDTO(1797588000124L));
    }
    private static void assertTwoPlatformColumns(GType type, Serializable value, Serializable other) {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST);
        kinds.objects.get(0).type = type;
        GContainer board = deliverOnBoard(rows);
        GFormController controller = rows.controller();
        JavaScriptObject placement = placement(controller.getFormLayout().getContainerView(board));
        controller.applyRemoteChanges(kindRows(kinds, value, other), 1);
        assertNotSame(String.valueOf(type), handleOf(placement, rows.form, value), handleOf(placement, rows.form, other));
    }
    // ... of the column of this value, the same whatever of the column's entry names it
    private static Object handleOf(JavaScriptObject placement, GForm form, Serializable value) {
        JavaScriptObject column = JavaScriptObject.createObject();
        GGroupObjectValue.registerRow(column, new GGroupObjectValue(90, value), form);
        Object handle = columnOf(placement, "items.qty", field(column, "objects")); // the platform's key itself, no JS object
        assertNotNull(handle);
        for (String name : new String[] {"key", "objectValues"})
            assertSame(name, handle, columnOf(placement, "items.qty", field(column, name)));
        return handle;
    }
    // the rows of the column group alone, of keys of these values
    private static GFormChanges kindRows(GGroupObject columnGroup, Serializable... values) {
        GFormChanges changes = new GFormChanges();
        ArrayList<GGroupObjectValue> keys = new ArrayList<>();
        for (Serializable value : values)
            keys.add(new GGroupObjectValue(columnGroup.ID, value));
        changes.gridObjects.put(columnGroup, keys);
        return changes;
    }
    private static native JavaScriptObject columnOf(JavaScriptObject placement, String name,
                                                    JavaScriptObject column) /*-{
        return placement.columnOf(name, column);
    }-*/;
    // a column group in a PANEL has no rows, so its object is in no column's key, as on the server
    // (PropertyDrawInstance.getColumnGroupObjectsInGrid): a cell's full key, which holds the current object of every
    // group, gives the key of the column the form has, and that key gives itself
    public void testAColumnGroupInAPanelIsInNoColumnsKey() {
        RowsForm rows = new RowsForm();
        columnGroup(rows, 90, "kind", GClassViewType.LIST);
        columnGroup(rows, 95, "mode", GClassViewType.PANEL);
        GGroupObjectValue seven = new GGroupObjectValue(90, 7);
        GGroupObjectValue cell = GGroupObjectValue.getFullKey(GGroupObjectValue.getFullKey(rows.one, seven), new GGroupObjectValue(95, 3));
        assertEquals(seven, rows.qty.filterColumnKeys(cell));
        assertEquals(seven, rows.qty.filterColumnKeys(seven));
    }
    // ... and the columns of a property of two column groups are the product of their rows, as the server joins them:
    // none where one of them has no rows, or none the form has got yet, not the other's rows alone
    public void testTheColumnsOfTwoColumnGroupsAreTheProductOfTheirRows() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST), modes = columnGroup(rows, 95, "mode", GClassViewType.LIST);
        NativeSIDMap<GGroupObject, ArrayList<GGroupObjectValue>> gridObjects = new NativeSIDMap<>();
        gridObjects.put(modes, new ArrayList<>(Arrays.asList(new GGroupObjectValue(95, 3), new GGroupObjectValue(95, 4))));
        assertEquals(new ArrayList<GGroupObjectValue>(), GPropertyDraw.getColumnKeys(rows.qty, gridObjects));
        gridObjects.put(kinds, new ArrayList<>());
        assertEquals(new ArrayList<GGroupObjectValue>(), GPropertyDraw.getColumnKeys(rows.qty, gridObjects));

        GGroupObjectValue seven = new GGroupObjectValue(90, 7);
        gridObjects.put(kinds, new ArrayList<>(Collections.singletonList(seven)));
        assertEquals(Arrays.asList(GGroupObjectValue.getFullKey(seven, new GGroupObjectValue(95, 3)), GGroupObjectValue.getFullKey(seven, new GGroupObjectValue(95, 4))),
                GPropertyDraw.getColumnKeys(rows.qty, gridObjects));
    }
    // ... and a view is given the columns of its column group's rows, though the list of them the form has is changed in
    // place - its table, the platform's, adds a row before the server answers (an asynchronous NEW): the answer, those
    // same rows, gives the entry that row's column
    public void testAViewIsGivenTheColumnOfARowItsColumnGroupAddedBeforeTheServer() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST);
        rows.deliver();
        GFormController controller = rows.controller();
        GGroupObjectValue seven = new GGroupObjectValue(90, 7), eight = new GGroupObjectValue(90, 8);
        controller.applyRemoteChanges(cells(rows, kinds, seven), 1);
        assertEquals("7", rowsColumns(controller, rows.group, "qty"));

        controller.getGroupController(kinds).modifyGroupObject(eight, true, -1);
        controller.applyRemoteChanges(cells(rows, kinds, seven, eight), 1);
        assertEquals("7,8", rowsColumns(controller, rows.group, "qty"));
    }
    // ... and so is the platform's table: the keys of a property's columns it keeps, which the answer's are compared with,
    // are no list its column group's table changes in place
    public void testThePlatformsTableIsGivenTheColumnOfARowItsColumnGroupAddedBeforeTheServer() {
        GForm form = form("columnsAdded");
        form.sessionID = "columnsAdded" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        GFormController controller = platformColumns(form, d, i, qty);
        GGridTable items = platformGridView(controller, i);
        GGroupObjectValue d1 = new GGroupObjectValue(60, 1), d2 = new GGroupObjectValue(60, 2), d3 = new GGroupObjectValue(60, 3);
        assertTrue(items.getGridColumnIndex(qty, d2) >= 0);

        controller.getGroupController(d).modifyGroupObject(d3, true, -1);
        GFormChanges answer = new GFormChanges();
        answer.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2, d3)));
        answer.properties.put(qty, new NativeHashMap<>());
        controller.applyRemoteChanges(answer, 1);
        assertTrue(items.getGridColumnIndex(qty, d3) >= 0);
    }
    // the keys of the columns of a property's entry, as the view of its group's grid is given them now
    private static native String rowsColumns(GFormController controller, GGroupObject group, String property) /*-{
        var projection = controller.@lsfusion.gwt.client.form.controller.GFormController::reactData;
        var state = projection.@lsfusion.gwt.client.form.design.view.GReactFormData::views.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group.@lsfusion.gwt.client.form.object.GGroupObject::grid);
        return state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items[property].columns.map(function (column) {
            return column.key;
        }).join(',');
    }-*/;
    // ... and one with no columns, its column group with no rows, is no column of the view of its rows: the platform's
    // table takes no binding of it, which it has nowhere to press, so another one takes the key; and a classic CUSTOM's
    // current column - the one a sum and a FILTER start on - is the first column it has, of the property after it
    public void testAPropertyInColumnsWithNoColumnIsNoColumnOfAView() {
        GForm form = form("noColumns");
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i"), j = platformGrid(form, 70, "j");
        j.listViewType = GListViewType.CUSTOM; j.customRenderFunction = "noColumnsView"; // CUSTOM 'noColumnsView'
        GPropertyDraw iQty = column(form, 85, "iQty", i), jQty = column(form, 75, "jQty", j), jName = column(form, 76, "jName", j);
        iQty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        jQty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        installCustomView("noColumnsView");
        try {
            GFormController controller = controllerApart(form);
            GGroupObjectValue i1 = new GGroupObjectValue(80, 1), j1 = new GGroupObjectValue(70, 1);
            GFormChanges shown = new GFormChanges();
            shown.gridObjects.put(d, new ArrayList<>());
            shown.gridObjects.put(i, new ArrayList<>(Collections.singletonList(i1))); shown.objects.put(i, i1);
            shown.gridObjects.put(j, new ArrayList<>(Collections.singletonList(j1))); shown.objects.put(j, j1);
            for (GPropertyDraw property : Arrays.asList(iQty, jQty, jName))
                shown.properties.put(property, new NativeHashMap<>());
            controller.applyRemoteChanges(shown, 1);
            assertNull(platformGridView(controller, i).getBindingWidget(iQty));
            GStateTableView custom = stateView(controller, j.grid);
            assertSame(jName, custom.getCurrentProperty());
            assertEquals(GGroupObjectValue.EMPTY, custom.getCurrentColumnKey());
        } finally {
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "noColumnsView");
        }
    }
    // one more column group of qty, of one object - a LIST one with its grid, which the platform draws
    private static GGroupObject columnGroup(RowsForm rows, int id, String name, GClassViewType viewType) {
        GGroupObject columnGroup = new GGroupObject();
        columnGroup.ID = id; columnGroup.nativeSID = "g" + id; columnGroup.sID = name + "s"; columnGroup.viewType = viewType;
        columnGroup.objects.add(new GObject(columnGroup, name, id, name, GIntegerType.instance));
        rows.form.groupObjects.add(columnGroup);
        if (viewType.isList()) {
            GGrid grid = new GGrid();
            grid.ID = id + 1; grid.nativeSID = "c" + grid.ID; grid.sID = "GRID(" + columnGroup.sID + ")"; grid.groupObject = columnGroup;
            grid.width = -2; grid.height = -2; grid.lineWidth = -1; grid.lineHeight = -1;
            grid.container = rows.form.mainContainer; rows.form.mainContainer.children.add(grid);
            layout(grid);
            grid.toolbar = new GToolbar();
            grid.toolbar.ID = id + 2; grid.toolbar.sID = "TOOLBARSYSTEM(" + columnGroup.sID + ")"; grid.toolbar.visible = false;
            grid.filterControls = new GFilterControls();
            grid.filterControls.ID = id + 3; grid.filterControls.sID = "FILTERCONTROLS(" + columnGroup.sID + ")";
            grid.filtersContainer = new GContainer();
            grid.filtersContainer.ID = id + 4; grid.filtersContainer.sID = "FILTERS(" + columnGroup.sID + ")";
            grid.orders = new GOrders();
            grid.orders.ID = id + 5; grid.orders.sID = "ORDERS(" + columnGroup.sID + ")";
            columnGroup.grid = grid;
            columnGroup.listViewType = GListViewType.GRID;
        }
        if (rows.qty.columnGroupObjects == null)
            rows.qty.columnGroupObjects = new ArrayList<>();
        rows.qty.columnGroupObjects.add(columnGroup);
        return columnGroup;
    }
    // the rows of the column group, and qty in each cell of the two rows - ten times the row and the kind
    private static GFormChanges cells(RowsForm rows, GGroupObject kinds, GGroupObjectValue... kindKeys) {
        GFormChanges changes = new GFormChanges();
        changes.gridObjects.put(kinds, new ArrayList<>(Arrays.asList(kindKeys)));
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        for (GGroupObjectValue row : Arrays.asList(rows.one, rows.two))
            for (GGroupObjectValue kind : kindKeys)
                values.put(GGroupObjectValue.getFullKey(row, kind), PValue.getPValue(10 * (Integer) row.getValue(0) + (Integer) kind.getValue(0)));
        changes.properties.put(rows.qty, values);
        return changes;
    }

    // a host registered before the property arrives waits for its row's renderer, and receives that row's value
    public void testARowHostPlacedBeforeItsRendererReceivesItsOwnValue() {
        RowsForm rows = new RowsForm();
        rows.deliver(); // the rows arrive as the form opens, but the property has not arrived yet
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            assertTrue(panel.place("i.qty", rows.one, rows.qty, hostOne.getElement()));
            assertTrue(panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement()));
            assertEquals(0, hostOne.getElement().getChildCount());
            assertEquals(0, hostTwo.getElement().getChildCount());
            assertNull(rowRenderer(panel, rows.qty, rows.one));
            assertNull(rowRenderer(panel, rows.qty, rows.two));

            rows.values(controller, rows.one, rows.two);
            Element one = assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            Element two = assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
            assertNotSame(one, two);
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }
    // a renderer made before React renders its host waits in the form's park, then moves with its value intact
    public void testARowRendererPlacedIntoALaterHostKeepsItsOwnValue() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        PanelRenderer one = rowRenderer(panel, rows.qty, rows.one), two = rowRenderer(panel, rows.qty, rows.two);
        Element oneElement = rowValue(one).getElement(), twoElement = rowValue(two).getElement();
        Element park = controller.getFormLayout().attachContainer.getElement();
        assertTrue(park.isOrHasChild(oneElement));
        assertTrue(park.isOrHasChild(twoElement));
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            assertTrue(panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement()));
            assertTrue(panel.place("i.qty", rows.one, rows.qty, hostOne.getElement()));
            assertSame(oneElement, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
            assertSame(twoElement, assertRowRenderer(controller, rows, rows.two, hostTwo, 2));
            assertFalse(park.isOrHasChild(oneElement));
            assertFalse(park.isOrHasChild(twoElement));
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }
    // a second host of a row's renderer is refused while the first holds it, and once the first is taken away the
    // eldest host still waiting takes the renderer, the mistake it showed gone - not one the view took away meanwhile,
    // nor one no longer in the page (removed with the first, in one render) -, and the next one in line once that one
    // goes
    public void testAHostRefusedARowsRendererTakesItOnceTheFirstGoes() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel first = new FlowPanel(), withdrawn = new FlowPanel(), removed = new FlowPanel(), next = new FlowPanel(),
                last = new FlowPanel();
        FlowPanel[] hosts = {first, withdrawn, removed, next, last};
        for (FlowPanel host : hosts)
            RootPanel.get().add(host);
        try {
            assertTrue(panel.place("i.qty", rows.one, rows.qty, first.getElement()));
            for (FlowPanel host : new FlowPanel[] {withdrawn, removed, next, last}) {
                assertFalse(panel.place("i.uiCustomViewQuantity", rows.one, rows.qty, host.getElement()));
                assertEquals("lsFusion: 'i.uiCustomViewQuantity' is already placed by another <Platform>", host.getElement().getInnerText());
            }
            Element one = assertRowRenderer(controller, rows, rows.one, first, 1);

            panel.unplace(rows.one, rows.qty, withdrawn.getElement());
            assertEquals("", withdrawn.getElement().getInnerText());
            RootPanel.get().remove(removed);
            panel.unplace(rows.one, rows.qty, first.getElement());
            assertSame(one, assertRowRenderer(controller, rows, rows.one, next, 1));
            assertFalse(next.getElement().getInnerText(), next.getElement().getInnerText().contains("already placed"));
            assertFalse(withdrawn.getElement().isOrHasChild(one));
            assertFalse(removed.getElement().isOrHasChild(one));
            assertFalse(last.getElement().isOrHasChild(one));

            panel.unplace(rows.one, rows.qty, next.getElement());
            assertSame(one, assertRowRenderer(controller, rows, rows.one, last, 1));
        } finally {
            for (FlowPanel host : hosts)
                RootPanel.get().remove(host);
        }
    }
    // changing the second row through its renderer sends that row's key even while the first row is current;
    // both the optimistic value and the server's answer leave the first row alone
    public void testAChangeThroughARowRendererChangesOnlyThatRow() {
        RowsForm rows = new RowsForm();
        rows.form.sessionID = "rowChanges" + (++changesForms);
        rows.qty.hasChangeAction = true;
        rows.qty.asyncExecMap = Collections.emptyMap();
        rows.qty.externalChangeType = GIntegerType.instance;
        ChangeServer edits = new ChangeServer(new GFormController(formsController(), null, formContainer(), rows.form, false, "rowChanges", 0, null), rows.qty);
        server = edits;
        GFormController controller = edits.controller;
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            panel.place("i.qty", rows.one, rows.qty, hostOne.getElement());
            panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement());
            Element one = assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            Element two = assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
            rowValue(rowRenderer(panel, rows.qty, rows.two)).changeProperty(PValue.getPValue(7), null);

            assertEquals(1, edits.actions.size());
            ExecuteEventAction request = (ExecuteEventAction) edits.actions.get(0);
            assertCellChange(request, rows.qty, rows.two, 7);
            assertSame(one, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
            assertSame(two, assertRowRenderer(controller, rows, rows.two, hostTwo, 7));

            GFormChangesDTO answer = GFormChangesTest.noChanges();
            answer.properties = new GPropertyReaderDTO[] {new GPropertyReaderDTO(rows.qty.ID, DRAW, -1)};
            answer.requestIndex = (int) request.requestIndex;
            answer.propertiesValueKeys = new GGroupObjectValue[][] {{rows.one, rows.two}};
            answer.propertiesValueValues = new Serializable[][] {{1, 9}};
            edits.callbacks.get(0).onSuccess(new ServerResponseResult(new GAction[] {new GProcessFormChangesAction(answer)}, request.requestIndex, false));
            assertSame(one, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
            assertSame(two, assertRowRenderer(controller, rows, rows.two, hostTwo, 9));
            assertEquals(rows.one, controller.getGroupController(rows.group).getSelectedKey());
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }
    // Suggestions for the second row's editor must keep both its row and its column while the first row is current.
    public void testARowRendererLooksUpItsOwnCell() {
        RowsForm rows = new RowsForm();
        GGroupObject kinds = columnGroup(rows, 90, "kind", GClassViewType.LIST);
        rows.deliver();
        GFormController controller = rows.controller();
        GGroupObjectValue seven = new GGroupObjectValue(90, 7), eight = new GGroupObjectValue(90, 8);
        controller.applyRemoteChanges(cells(rows, kinds, seven, eight), 1);
        GGroupObjectValue cell = GGroupObjectValue.getFullKey(rows.two, eight);
        ActionOrPropertyPanelValue editor = rowValue(rowRenderer(controller.getRowsPanelController(rows.qty), rows.qty, cell));
        server = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof GetPriorityAsyncValues || action instanceof GetAsyncValues;
            }
        };
        editor.getAsyncValues("2", GEditBindingMap.CHANGE, controller.getJSCallback(null, null), 0);
        server.callbacks.get(0).onSuccess(new ListResult(null)); // retry the same lookup on the form's queue
        server.callbacks.get(1).onSuccess(new ListResult(new ArrayList<>(Collections.singletonList(GAsync.CANCELED))));
        assertEquals(cell, ((GetPriorityAsyncValues) server.actions.get(0)).columnKey);
        assertEquals(cell, ((GetAsyncValues) server.actions.get(1)).columnKey);
        assertEquals(rows.one, controller.getGroupController(rows.group).getSelectedKey());
    }

    // Cancelling an async input reports no request, so the platform must leave no loading mark behind.
    public void testACancelledAsyncInputReportsNoRequestWithoutLoading() {
        RowsForm rows = new RowsForm();
        rows.qty.inputType = new GInputType("number");
        rows.qty.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE,
                new GAsyncInput(GIntegerType.instance, false, null, null, null));
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            ActionOrPropertyPanelValue value = rowValue(rowRenderer(panel, rows.qty, rows.one));
            ArrayList<Long> requests = new ArrayList<>();
            int[] cancelled = {0};
            EventHandler handler = new EventHandler(Event.as(Document.get().createDblClickEvent(0, 0, 0, 0, 0, false, false, false, false)));
            controller.executePropertyEventAction(handler, value, value, GEditBindingMap.CHANGE, GEventSource.EDIT, new ExecCallback() {
                @Override
                public void onSuccess(long index) {
                    requests.add(index);
                    controller.setLoading(value, index);
                }

                @Override
                public void onCancel() {
                    cancelled[0]++;
                }
            });
            assertTrue(controller.isEditing());
            controller.cancelEditing(CancelReason.ESCAPE_PRESSED);
            assertFalse(controller.isEditing());
            assertTrue(requests.isEmpty());
            assertEquals(1, cancelled[0]);
            assertNoPendingPropertyRequests(controller);
            assertValue(1, value.getValue());
        } finally {
            RootPanel.get().remove(host);
        }
    }
    // A value a custom editor gives that the type it edits refuses - a date's text of another format - is an invalid edit,
    // as a typo in a platform editor is: the editor's own commit cancels the editing, with no request, and the form is
    // editing no more (CustomCellEditor.getCommitValue)
    public void testACustomEditorsValueItsTypeRefusesIsAnInvalidEdit() {
        JsniTestSupport.installDates();
        RowsForm rows = new RowsForm();
        rows.qty.asyncExecMap = Collections.singletonMap(GEditBindingMap.CHANGE,
                new GAsyncInput(GDateType.instance, false, null, null, "refusedValueEditor"));
        JavaScriptObject editor = installCustomEditor("refusedValueEditor", "december");
        GFormController controller = rows.controller();
        GFormChanges none = new GFormChanges(); // no value in the rows: what the editor of a date is given to start from
        none.properties.put(rows.qty, new NativeHashMap<>());
        controller.applyRemoteChanges(none, 1);
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            ActionOrPropertyPanelValue value = rowValue(rowRenderer(panel, rows.qty, rows.one));
            ArrayList<Long> requests = new ArrayList<>();
            int[] cancelled = {0};
            EventHandler handler = new EventHandler(Event.as(Document.get().createDblClickEvent(0, 0, 0, 0, 0, false, false, false, false)));
            controller.executePropertyEventAction(handler, value, value, GEditBindingMap.CHANGE, GEventSource.EDIT, new ExecCallback() {
                @Override
                public void onSuccess(long index) {
                    requests.add(index);
                }

                @Override
                public void onCancel() {
                    cancelled[0]++;
                }
            });
            assertTrue(controller.isEditing());
            call(field(editor, "controller"), "commit");
            assertFalse(controller.isEditing());
            assertTrue(requests.isEmpty());
            assertEquals(1, cancelled[0]);
            assertNoPendingPropertyRequests(controller);
        } finally {
            RootPanel.get().remove(host);
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "refusedValueEditor");
        }
    }
    // a custom editor of this name in the page's window, which gives this value for the one it edits; what it is given
    // to draw in - its controller - is kept in what is returned
    private static native JavaScriptObject installCustomEditor(String name, String value) /*-{
        var drawn = {};
        $wnd[name] = function () {
            return {
                render: function (element, controller) { drawn.controller = controller; },
                getValue: function () { return value; }
            };
        };
        return drawn;
    }-*/;
    // A custom renderer's change to a value its change type refuses - a date's text of another format, for a property
    // shown as a number and changed by a date - changes nothing: the mark an earlier change left, by which the answer
    // to it draws the renderer again though the value is the same, stays (CustomCellRenderer.changeValue)
    public void testACustomRenderersValueItsTypeRefusesKeepsTheEarlierChangesRedraw() {
        JsniTestSupport.installDates();
        RowsForm rows = new RowsForm();
        rows.form.sessionID = "rowChanges" + (++changesForms);
        rows.qty.hasChangeAction = true;
        rows.qty.asyncExecMap = Collections.emptyMap();
        rows.qty.externalChangeType = GDateType.instance; // ... its change action asking for a date
        rows.qty.customRenderFunction = "refusedValueRenderer"; // ... and drawn by CUSTOM 'refusedValueRenderer'
        JavaScriptObject drawn = installCustomRenderer("refusedValueRenderer");
        ChangeServer edits = new ChangeServer(new GFormController(formsController(), null, formContainer(), rows.form, false, "rowChanges", 0, null), rows.qty);
        server = edits;
        GPlatformRowsPanelController panel = edits.controller.getRowsPanelController(rows.qty);
        FlowPanel host = new FlowPanel();
        RootPanel.get().add(host);
        try {
            panel.place("i.qty", rows.one, rows.qty, host.getElement());
            assertNull(changeRefused(drawn, "2026-12-13"));
            assertEquals(1, edits.actions.size());
            assertEquals(NO_DATE, changeRefused(drawn, "december"));
            assertEquals(1, edits.actions.size());

            int before = updates(drawn);
            ExecuteEventAction request = (ExecuteEventAction) edits.actions.get(0);
            GFormChangesDTO answer = GFormChangesTest.noChanges(); // the server answers the change with the value the row had
            answer.properties = new GPropertyReaderDTO[] {new GPropertyReaderDTO(rows.qty.ID, DRAW, -1)};
            answer.requestIndex = (int) request.requestIndex;
            answer.propertiesValueKeys = new GGroupObjectValue[][] {{rows.one, rows.two}};
            answer.propertiesValueValues = new Serializable[][] {{1, 2}};
            edits.callbacks.get(0).onSuccess(new ServerResponseResult(new GAction[] {new GProcessFormChangesAction(answer)}, request.requestIndex, false));
            assertEquals(before + 1, updates(drawn));
        } finally {
            RootPanel.get().remove(host);
            GwtClientUtils.deleteField(JsniTestSupport.pageWindow(), "refusedValueRenderer");
        }
    }
    // a custom renderer of this name in the page's window, which counts its updates; the controller it was last updated
    // with is kept in what is returned
    private static native JavaScriptObject installCustomRenderer(String name) /*-{
        var drawn = {updates: 0};
        $wnd[name] = function () {
            return {
                render: function () { },
                update: function (element, controller) { drawn.updates++; drawn.controller = controller; },
                clear: function () { drawn.cleared = true; }
            };
        };
        return drawn;
    }-*/;
    // ... whether its drawing was cleared
    private static native boolean cleared(JavaScriptObject drawn) /*-{ return !!drawn.cleared; }-*/;
    // ... how many times it was updated
    private static native int updates(JavaScriptObject drawn) /*-{ return drawn.updates; }-*/;
    // ... and its change to a value, as the renderer makes it - the refusal's message, null if the change is not refused
    private static native String changeRefused(JavaScriptObject drawn, String value) /*-{
        try {
            drawn.controller.change(value);
            return null;
        } catch (e) {
            return e.message;
        }
    }-*/;

    // server rows gain and lose only their own renderers; a new host can wait before reconciliation or arrive after it,
    // and the renderers of the rows that stay keep their identity, including when their positions change
    public void testAServerRowAddedOrDeletedMovesOnlyItsRenderers() {
        for (boolean hostFirst : new boolean[] {true, false}) {
            RowsForm rows = new RowsForm();
            GFormController controller = rows.controller();
            GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
            FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel(), hostThree = new FlowPanel();
            RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo); RootPanel.get().add(hostThree);
            try {
                panel.place("i.qty", rows.one, rows.qty, hostOne.getElement());
                panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement());
                Element one = assertRowRenderer(controller, rows, rows.one, hostOne, 1);
                Element two = assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
                if (hostFirst) {
                    // keep the projection's publication pending, as while React is placing the newly drawn row
                    reactData(controller).change(() -> {
                        rows.keys(controller, rows.one, rows.two, rows.three);
                        assertNull(rowRenderer(panel, rows.qty, rows.three));
                        assertTrue(panel.place("i.qty", rows.three, rows.qty, hostThree.getElement()));
                    });
                } else {
                    rows.keys(controller, rows.one, rows.two, rows.three);
                    assertTrue(controller.getFormLayout().attachContainer.getElement().isOrHasChild(rowValue(rowRenderer(panel, rows.qty, rows.three)).getElement()));
                    panel.place("i.qty", rows.three, rows.qty, hostThree.getElement());
                }
                rows.values(controller, rows.one, rows.two, rows.three);
                Element three = assertRowRenderer(controller, rows, rows.three, hostThree, 3);
                assertSame(one, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
                assertSame(two, assertRowRenderer(controller, rows, rows.two, hostTwo, 2));

                rows.keys(controller, rows.three, rows.one); // two is deleted; both staying rows move
                assertEquals(0, hostTwo.getElement().getChildCount());
                assertNull(two.getParentElement());
                assertNull(rowRenderer(panel, rows.qty, rows.two));
                assertSame(one, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
                assertSame(three, assertRowRenderer(controller, rows, rows.three, hostThree, 3));
                assertFalse(panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement()));
                assertTrue(hostTwo.getElement().getInnerText().contains("is not in the group any more"));
                assertFalse(hostTwo.getElement().isOrHasChild(two));
            } finally {
                RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo); RootPanel.get().remove(hostThree);
            }
        }
    }
    // the next page replaces every old row: old hosts empty, new hosts get new renderers and the new rows' values
    public void testANextPageReplacesTheRowRenderers() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel(), hostThree = new FlowPanel(), hostFour = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo); RootPanel.get().add(hostThree); RootPanel.get().add(hostFour);
        try {
            panel.place("i.qty", rows.one, rows.qty, hostOne.getElement());
            panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement());
            Element one = assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            Element two = assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
            rows.keys(controller, rows.three, rows.four);
            rows.values(controller, rows.three, rows.four);
            assertEquals(0, hostOne.getElement().getChildCount());
            assertEquals(0, hostTwo.getElement().getChildCount());
            assertNull(one.getParentElement());
            assertNull(two.getParentElement());
            assertNull(rowRenderer(panel, rows.qty, rows.one));
            assertNull(rowRenderer(panel, rows.qty, rows.two));
            panel.place("i.qty", rows.three, rows.qty, hostThree.getElement());
            panel.place("i.qty", rows.four, rows.qty, hostFour.getElement());
            Element three = assertRowRenderer(controller, rows, rows.three, hostThree, 3);
            Element four = assertRowRenderer(controller, rows, rows.four, hostFour, 4);
            assertNotSame(one, three); assertNotSame(two, three);
            assertNotSame(one, four); assertNotSame(two, four);
            assertNotSame(three, four);
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo); RootPanel.get().remove(hostThree); RootPanel.get().remove(hostFour);
        }
    }
    // unmounting a host parks its renderer; mounting the row elsewhere moves the same element with its value intact
    public void testARowUnplacedAndPlacedAgainKeepsItsRenderer() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel first = new FlowPanel(), next = new FlowPanel();
        RootPanel.get().add(first); RootPanel.get().add(next);
        try {
            panel.place("i.qty", rows.one, rows.qty, first.getElement());
            Element element = assertRowRenderer(controller, rows, rows.one, first, 1);
            PanelRenderer renderer = rowRenderer(panel, rows.qty, rows.one);
            panel.unplace(rows.one, rows.qty, first.getElement());
            assertEquals(0, first.getElement().getChildCount());
            assertTrue(controller.getFormLayout().attachContainer.getElement().isOrHasChild(element));
            assertSame(renderer, rowRenderer(panel, rows.qty, rows.one));
            panel.place("i.qty", rows.one, rows.qty, next.getElement());
            assertSame(element, assertRowRenderer(controller, rows, rows.one, next, 1));
            assertSame(renderer, rowRenderer(panel, rows.qty, rows.one));
        } finally {
            RootPanel.get().remove(first); RootPanel.get().remove(next);
        }
    }
    // a second host for the same row and property is refused, then takes over without another place call
    public void testASecondRowHostTakesOverWhenTheFirstIsUnplaced() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel first = new FlowPanel(), second = new FlowPanel();
        RootPanel.get().add(first); RootPanel.get().add(second);
        try {
            panel.place("i.qty", rows.one, rows.qty, first.getElement());
            Element element = assertRowRenderer(controller, rows, rows.one, first, 1);
            assertFalse(panel.place("i.qty", rows.one, rows.qty, second.getElement()));
            assertSame(element, assertRowRenderer(controller, rows, rows.one, first, 1));
            assertEquals("lsFusion: 'i.qty' is already placed by another <Platform>", second.getElement().getInnerText());
            assertTrue(Document.get().getBody().isOrHasChild(second.getElement()));
            panel.unplace(rows.one, rows.qty, first.getElement());
            assertEquals(0, first.getElement().getChildCount());
            assertSame(element, assertRowRenderer(controller, rows, rows.one, second, 1));
        } finally {
            RootPanel.get().remove(first); RootPanel.get().remove(second);
        }
    }
    // SHOWIF removes the property's renderers from every host; showing it restores each row without placing again
    public void testAShowIfHiddenRowPropertyReturnsToItsHosts() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            panel.place("i.qty", rows.one, rows.qty, hostOne.getElement());
            panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement());
            assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
            rows.showIf(controller, false);
            assertEquals(0, hostOne.getElement().getChildCount());
            assertEquals(0, hostTwo.getElement().getChildCount());
            assertNull(rowRenderer(panel, rows.qty, rows.one));
            assertNull(rowRenderer(panel, rows.qty, rows.two));
            rows.showIf(controller, true);
            assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }
    // a property dropped outright also takes out its renderers, but keeps the hosts for its next whole delivery
    public void testADroppedRowPropertyReturnsToItsHosts() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo);
        try {
            panel.place("i.qty", rows.one, rows.qty, hostOne.getElement());
            panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement());
            Element one = assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            Element two = assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
            GFormChanges dropped = new GFormChanges();
            dropped.dropProperties.add(rows.qty);
            controller.applyRemoteChanges(dropped, 1);
            assertEquals(0, hostOne.getElement().getChildCount());
            assertEquals(0, hostTwo.getElement().getChildCount());
            assertNull(one.getParentElement());
            assertNull(two.getParentElement());
            assertNull(rowRenderer(panel, rows.qty, rows.one));
            assertNull(rowRenderer(panel, rows.qty, rows.two));
            rows.values(controller, rows.one, rows.two);
            assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo);
        }
    }
    // each property's row renderers are the children of a panel of their own, which goes as the last of them does:
    // removing a row's renderer walks only its property's renderers, not every renderer of every row and property
    public void testARowPropertysRenderersHaveAPanelOfTheirOwn() {
        RowsForm rows = new RowsForm();
        GPropertyDraw price = rows.perRow(column(rows.form, 23, "price", rows.group), new GInputBindingEvent(null, ANY));
        rows.deliver(rows.qty, price);
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        Widget qtyPanel = rowWidget(panel, rows.qty, rows.one).getParent();
        Widget pricePanel = rowWidget(panel, price, rows.one).getParent();
        assertNotSame(qtyPanel, pricePanel);
        assertSame(controller.getFormLayout().attachContainer, qtyPanel.getParent());
        assertSame(controller.getFormLayout().attachContainer, pricePanel.getParent());
        assertSame(qtyPanel, rowWidget(panel, rows.qty, rows.two).getParent());
        assertSame(pricePanel, rowWidget(panel, price, rows.two).getParent());
        assertEquals(2, ((ComplexPanel) qtyPanel).getWidgetCount());

        GFormChanges dropped = new GFormChanges();
        dropped.dropProperties.add(rows.qty);
        controller.applyRemoteChanges(dropped, 1);
        assertNull("the panel goes with its property", qtyPanel.getParent());
        assertSame("... and only its", controller.getFormLayout().attachContainer, pricePanel.getParent());
        assertSame(pricePanel, rowWidget(panel, price, rows.one).getParent());

        rows.keys(controller, rows.two);
        assertSame("a row going leaves the panel to the others", controller.getFormLayout().attachContainer, pricePanel.getParent());
        assertSame(pricePanel, rowWidget(panel, price, rows.two).getParent());
        rows.keys(controller);
        assertNull("the panel goes as its last row does", pricePanel.getParent());
        rows.keys(controller, rows.one);
        Widget nextPanel = rowWidget(panel, price, rows.one).getParent();
        assertNotSame("a row coming then gets a panel of its own again", pricePanel, nextPanel);
        assertSame(controller.getFormLayout().attachContainer, nextPanel.getParent());
    }
    private static Widget rowWidget(GPlatformRowsPanelController panel, GPropertyDraw property, GGroupObjectValue key) {
        return rowRenderer(panel, property, key).getComponentViewWidget().getShowingWidget();
    }
    // focus - and the property's bindings with it - follows the group's current row, whether the server or the React
    // side chooses it: that row's renderer takes them
    public void testARowPanelFocusFollowsTheCurrentRow() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        assertEquals(rows.one, panel.getFocusRow());
        assertSame(rowWidget(panel, rows.qty, rows.one), panel.getBindingWidget(rows.qty));
        GFormChanges current = new GFormChanges();
        current.objects.put(rows.group, rows.two);
        controller.applyRemoteChanges(current, 1);
        assertEquals(rows.two, panel.getFocusRow());
        assertSame(rowWidget(panel, rows.qty, rows.two), panel.getBindingWidget(rows.qty));
        controller.getGroupController(rows.group).changeCurrentKey(rows.one);
        assertEquals(rows.one, panel.getFocusRow());
        assertSame(rowWidget(panel, rows.qty, rows.one), panel.getBindingWidget(rows.qty));
    }
    // optimistic rows live in GReactFormData before any server answer; publishing their add and delete also reconciles
    // the platform's renderers, without replacing those of the rows that stay
    public void testAReactOptimisticRowAddAndDeleteMovesTheRenderers() {
        RowsForm rows = new RowsForm();
        GFormController controller = rows.controller();
        GPlatformRowsPanelController panel = controller.getRowsPanelController(rows.qty);
        FlowPanel hostOne = new FlowPanel(), hostTwo = new FlowPanel(), hostThree = new FlowPanel();
        RootPanel.get().add(hostOne); RootPanel.get().add(hostTwo); RootPanel.get().add(hostThree);
        try {
            panel.place("i.qty", rows.one, rows.qty, hostOne.getElement());
            panel.place("i.qty", rows.two, rows.qty, hostTwo.getElement());
            Element one = assertRowRenderer(controller, rows, rows.one, hostOne, 1);
            Element two = assertRowRenderer(controller, rows, rows.two, hostTwo, 2);
            reactData(controller).change(() -> controller.getGroupController(rows.group).modifyGroupObject(rows.three, true, 0));
            PanelRenderer added = rowRenderer(panel, rows.qty, rows.three);
            assertNotNull(added);
            assertTrue(controller.getFormLayout().attachContainer.getElement().isOrHasChild(rowValue(added).getElement()));
            panel.place("i.qty", rows.three, rows.qty, hostThree.getElement());
            assertTrue(hostThree.getElement().isOrHasChild(rowValue(added).getElement()));
            assertNull(rowValue(added).getValue()); // the server has sent no value for the optimistic row
            assertEquals(rows.three, panel.getFocusRow());
            assertSame(one, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
            assertSame(two, assertRowRenderer(controller, rows, rows.two, hostTwo, 2));

            reactData(controller).change(() -> controller.getGroupController(rows.group).modifyGroupObject(rows.three, false, -1));
            assertEquals(0, hostThree.getElement().getChildCount());
            assertNull(rowValue(added).getElement().getParentElement());
            assertNull(rowRenderer(panel, rows.qty, rows.three));
            assertSame(one, assertRowRenderer(controller, rows, rows.one, hostOne, 1));
            assertSame(two, assertRowRenderer(controller, rows, rows.two, hostTwo, 2));
        } finally {
            RootPanel.get().remove(hostOne); RootPanel.get().remove(hostTwo); RootPanel.get().remove(hostThree);
        }
    }
    // the renderer filed under this row, read from the property's controller, the only record of it
    private static native PanelRenderer rowRenderer(GPlatformRowsPanelController panel, GPropertyDraw property, GGroupObjectValue key) /*-{
        var controller = panel.@lsfusion.gwt.client.form.object.panel.controller.GPlatformPanelController::propertyControllers.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(property);
        return controller ? controller.@lsfusion.gwt.client.form.object.panel.controller.GPropertyPanelController::getRenderer(*)(key) : null;
    }-*/;
    private static native ActionOrPropertyPanelValue rowValue(PanelRenderer renderer) /*-{
        return renderer.@lsfusion.gwt.client.form.property.panel.view.PanelRenderer::value;
    }-*/;
    private static Element assertRowRenderer(GFormController controller, RowsForm rows, GGroupObjectValue key, FlowPanel host, int expected) {
        PanelRenderer renderer = rowRenderer(controller.getRowsPanelController(rows.qty), rows.qty, key);
        assertNotNull("the row has a renderer", renderer);
        ActionOrPropertyPanelValue value = rowValue(renderer);
        assertTrue("the row's renderer is in its host", host.getElement().isOrHasChild(value.getElement()));
        assertEquals(key, value.getFullKey());
        assertValue(expected, value.getValue());
        return value.getElement();
    }
    private static native GReactFormData reactData(GFormController controller) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::reactData;
    }-*/;

    // the modes the server gives a binding with none of its own
    private static final GBindingEnv ANY = new GBindingEnv(null, null, null, null, null, null, null, null, null);
    // a form of a grid its own React view draws, the platform's editor of qty in each of its two rows (<Platform
    // name="items.qty" row/>), qty with the binding given, the rows and their values as the server sends them
    private static final class RowsForm {
        final GForm form = leafGridForm();
        final GGroupObject group = form.groupObjects.get(0);
        final GPropertyDraw qty = column(form, 22, "qty", group);
        final GGroupObjectValue one = new GGroupObjectValue(10, 1), two = new GGroupObjectValue(10, 2);
        final GGroupObjectValue three = new GGroupObjectValue(10, 3), four = new GGroupObjectValue(10, 4);

        RowsForm() {
            this(new GInputBindingEvent(null, ANY));
            qty.showIfReader = new GShowIfReader(qty.ID, group.ID);
        }
        RowsForm(GInputBindingEvent binding) {
            perRow(qty, binding);
            deliver(qty);
        }
        // a property the platform draws in every row, with the binding given
        static GPropertyDraw perRow(GPropertyDraw property, GInputBindingEvent binding) {
            property.platformDrawn = true; // PROPERTY(qty(i)) { custom = NULL; }: the platform draws it in every row
            property.cellType = GIntegerType.instance; // ... its editor of its base type, as the server gives it
            layout(property); // ... and lays it out as the server says (ClientComponentToGwtConverter.convertPropertyDraw)
            property.valueAlignmentHorz = GFlexAlignment.END; property.valueAlignmentVert = GFlexAlignment.CENTER;
            property.panelCommentAlignment = GFlexAlignment.CENTER;
            property.valueOverflowHorz = "clip"; property.valueOverflowVert = "clip";
            property.bindingEvents.add(binding);
            return property;
        }
        // the rows, and the values of these properties in this order, as the server sends them as the form opens
        void deliver(GPropertyDraw... properties) {
            deliver(new Serializable[] {1, 2}, properties);
        }
        // ... the two rows' values given
        void deliver(Serializable[] values, GPropertyDraw... properties) {
            GFormChangesDTO changes = GFormChangesTest.noChanges();
            changes.objectsGroupIds = new int[] {group.ID}; changes.objects = new GGroupObjectValue[] {one};
            changes.gridObjectsGroupIds = new int[] {group.ID}; changes.gridObjects = new ArrayList[] {new ArrayList<>(Arrays.asList(one, two))};
            changes.properties = new GPropertyReaderDTO[properties.length];
            changes.propertiesValueKeys = new GGroupObjectValue[properties.length][];
            changes.propertiesValueValues = new Serializable[properties.length][];
            for (int i = 0; i < properties.length; i++) {
                changes.properties[i] = new GPropertyReaderDTO(properties[i].ID, DRAW, -1);
                changes.propertiesValueKeys[i] = new GGroupObjectValue[] {one, two};
                changes.propertiesValueValues[i] = values;
            }
            form.firstActions = GFormChangesTest.firstActions(changes);
        }
        GFormController controller() {
            return new GFormController(null, null, formContainer(), form, false, "leafGrid", 0, null);
        }
        // another set of rows, as a server answer carries it, with no property delivery mixed in
        void keys(GFormController controller, GGroupObjectValue... keys) {
            GFormChanges changes = new GFormChanges();
            changes.gridObjects.put(group, new ArrayList<>(Arrays.asList(keys)));
            controller.applyRemoteChanges(changes, 1);
        }
        // the qty of each named row, its id here, as a whole delivery of the property
        void values(GFormController controller, GGroupObjectValue... keys) {
            GFormChanges changes = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
            for (GGroupObjectValue key : keys)
                values.put(key, PValue.getPValue((Integer) key.getValue(0)));
            changes.properties.put(qty, values);
            controller.applyRemoteChanges(changes, 1);
        }
        void showIf(GFormController controller, boolean shown) {
            GFormChanges changes = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
            values.put(GGroupObjectValue.EMPTY, shown ? PValue.getPValue(true) : null);
            changes.properties.put(qty.showIfReader, values);
            controller.applyRemoteChanges(changes, 1);
        }
    }

    // of two bindings of one key and one priority, the later one cannot be pressed now - a key whose controller gives no
    // widget to take it with, the property not drawn -: the key goes to the earlier one, as to any other one the later
    // one leaves it to, and not to nobody
    public void testAKeyALaterBindingOfItsPriorityCannotTakeGoesToTheEarlierOne() {
        GFormController controller = new GFormController(null, null, formContainer(), leafGridForm(), false, "leafGrid", 0, null);
        ArrayList<String> pressed = new ArrayList<>();
        GBindingEnv env = new GBindingEnv(5, null, null, null, null, null, null, null, null); // one priority for both
        controller.addBinding(new GBindingEvent(new GKeyStroke(118)::isEvent, env), binding(true, () -> pressed.add("earlier"))); // F7
        controller.addBinding(new GBindingEvent(new GKeyStroke(118)::isEvent, env), binding(false, () -> pressed.add("later")));
        FlowPanel target = new FlowPanel();
        RootPanel.get().add(target);
        try {
            assertTrue(press(controller, target.getElement(), 118));
            assertEquals(Arrays.asList("earlier"), pressed);
        } finally {
            RootPanel.get().remove(target);
        }
    }
    private static GFormController.Binding binding(boolean enabled, Runnable pressed) {
        return new GFormController.Binding(null) {
            @Override
            public boolean showing() {
                return true;
            }
            @Override
            public boolean enabled() {
                return enabled;
            }
            @Override
            public void exec(Event event) {
                pressed.run();
            }
        };
    }

    // a group's update mode, whoever changes it, is shown by what shows the group's toolbar, as the form tells it - the
    // platform's toggle too, a mode it did not set itself (GFormController.changeUpdateMode)
    public void testTheFormTellsTheToolbarItsUpdateMode() {
        GFormController controller = manualUpdateGrid();
        GGroupObject group = controller.getForm().groupObjects.get(0);
        assertFalse(forceUpdateButton(controller, group).isVisible());
        controller.changeUpdateMode(group, GUpdateMode.MANUAL);
        assertTrue(forceUpdateButton(controller, group).isVisible());
        controller.changeUpdateMode(group, GUpdateMode.AUTO);
        assertFalse(forceUpdateButton(controller, group).isVisible());
    }
    // a form of one grid the platform draws, GRID(items), its toolbar with the manual update toggle - its requests sent
    // through a dispatch of its own
    private static GFormController manualUpdateGrid() {
        GForm form = leafGridForm();
        GGroupObject group = form.groupObjects.get(0);
        group.grid.custom = null; group.grid.react = false; // GRID(items) the platform's, a grid
        group.listViewType = GListViewType.GRID;
        group.grid.toolbar.showManualUpdate = true;
        return controllerApart(form);
    }
    // ... the button of the platform's toolbar of a group that brings its rows up to date: shown while the update is
    // manual, enabled while the server holds changes back
    private static native GToolbarButton forceUpdateButton(GFormController controller, GGroupObject group) /*-{
        var toolbar = controller.@lsfusion.gwt.client.form.controller.GFormController::gridToolbarControllers.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group);
        return toolbar.@lsfusion.gwt.client.form.object.table.controller.GPlatformGridToolbarController::forceUpdateTableButton;
    }-*/;

    // the update mode a group has, set again - a toggle's, a view's call - changes nothing: the button that brings its rows
    // up to date stays enabled while the server holds changes back (GFormController.changeUpdateMode), which the form
    // keeps - its state says so -; another mode keeps it too, till the server says it holds nothing back: it reads a
    // group the user sees then, and one the user does not see stays behind
    public void testTheModeAGroupHasSetAgainKeepsWhatTheServerHoldsBack() {
        GFormController controller = manualUpdateGrid();
        GGroupObject group = controller.getForm().groupObjects.get(0);
        controller.changeUpdateMode(group, GUpdateMode.MANUAL);
        GFormChanges heldBack = new GFormChanges(); // ... the server holding changes back
        heldBack.updateStateObjects.put(group, true);
        controller.applyRemoteChanges(heldBack, 1);
        assertTrue(forceUpdateButton(controller, group).isEnabled());
        assertEquals("true", jsonStringify(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), group.getSID()), "updatePending")));
        long next = nextRequestIndex(controller);
        controller.changeUpdateMode(group, GUpdateMode.MANUAL); // ... the mode it has, again: no request
        assertTrue(forceUpdateButton(controller, group).isEnabled());
        assertTrue(controller.isUpdatePending(group));
        assertEquals(next, nextRequestIndex(controller));
        controller.changeUpdateMode(group, GUpdateMode.AUTO); // ... another: held back till the server says
        assertTrue(controller.isUpdatePending(group));
        GFormChanges read = new GFormChanges(); // ... the server reading the group
        read.updateStateObjects.put(group, false);
        controller.applyRemoteChanges(read, (int) next);
        assertFalse(controller.isUpdatePending(group));
        assertFalse(forceUpdateButton(controller, group).isEnabled());
    }
    // the view a group's rows are shown as, set again, is no switch - for the platform's button, which switches through
    // the grid's switch, as for a view's member -: no request, the view kept, not drawn anew
    public void testTheListViewShownSetAgainIsNoSwitch() {
        GFormController controller = manualUpdateGrid();
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GListViewController views = (GListViewController) tableController(controller, group.grid);
        DataGrid<?> shown = platformView(controller, group.grid);
        long next = nextRequestIndex(controller);
        ArrayList<String> told = new ArrayList<>();
        views.changeListView(GListViewType.GRID, new ExecCallback() {
            public void onSuccess(long requestIndex) { told.add("request"); }
            public void onCancel() { told.add("none"); }
        });
        assertEquals(Collections.singletonList("none"), told);
        assertEquals(next, nextRequestIndex(controller));
        assertSame(shown, platformView(controller, group.grid));
    }

    // the index the form's next request takes, read where its dispatcher keeps it
    @UnsafeNativeLong
    private static native long nextRequestIndex(GFormController controller) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::dispatcher.@lsfusion.gwt.client.RemoteDispatchAsync::nextRequestIndex;
    }-*/;
    // a form's requests sent through a dispatch of its own: in the suite they go to no server and are retried
    // for minutes, which holds the page's dispatch busy for the tests after
    private static native void dispatchApart(GFormController controller) /*-{
        var dispatcher = controller.@lsfusion.gwt.client.form.controller.GFormController::dispatcher;
        dispatcher.@lsfusion.gwt.client.RemoteDispatchAsync::gwtDispatch = @lsfusion.gwt.client.controller.dispatch.GWTDispatch::new()();
    }-*/;
    private static native void dispatchApart(LogicsDispatchAsync logics) /*-{
        logics.@lsfusion.gwt.client.controller.dispatch.LogicsDispatchAsync::gwtDispatch = @lsfusion.gwt.client.controller.dispatch.GWTDispatch::new()();
    }-*/;
    // ... and the controller of a form as it opens, its requests sent so
    public static GFormController controllerApart(GForm form) {
        GFormController controller = new GFormController(null, null, formContainer(), form, false, form.sID, 0, null);
        dispatchApart(controller);
        return controller;
    }

    // a current object the form chooses where the platform draws the rows is the form's at once - the grid names it,
    // so what the form asks next is of its row, before the server answers and the grid shows it (GTableView
    // .getCurrentKey)
    public void testACurrentObjectTheFormChoosesIsThePlatformGridsAtOnce() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GPropertyDraw name = controller.getForm().propertyDraws.get(0);
        GGroupObjectValue two = new GGroupObjectValue(90, 2);
        controller.changeCurrentObject(group, two, null, null);
        assertEquals(two, group.getRowKey(controller.getFullCurrentKey(name, GGroupObjectValue.EMPTY)));
    }
    // ... and over a tree the platform draws: a node the form chose is the node the tree's toolbar opens next, before
    // the server answers and the tree shows it - only a node with children opens, so the one the tree was on, with
    // none, would open nothing
    public void testATreeOpensTheNodeTheFormChoseBeforeItShowsIt() {
        GForm form = form("platformTree");
        GTreeGroup tree = platformTree(form); // TREE t (cat)
        GGroupObject cat = new GGroupObject(); // a recursive group: its nodes may have children of its own
        cat.ID = 10; cat.nativeSID = "g10"; cat.sID = "cat"; cat.viewType = GClassViewType.LIST; cat.isRecursive = true;
        cat.objects.add(new GObject(cat, "cat", 10, "cat", GIntegerType.instance));
        cat.parent = tree; tree.groups.add(cat); form.groupObjects.add(cat);
        column(form, 20, "name", cat);
        GGroupObjectValue c1 = new GGroupObjectValue(10, 1), c2 = new GGroupObjectValue(10, 2);
        GFormChangesDTO changes = GFormChangesTest.noChanges(); // two roots, the first current - only the second has children
        changes.objectsGroupIds = new int[] {cat.ID}; changes.objects = new GGroupObjectValue[] {c1};
        changes.gridObjectsGroupIds = new int[] {cat.ID}; changes.gridObjects = new ArrayList[] {new ArrayList<>(Arrays.asList(c1, c2))};
        changes.parentObjectsGroupIds = new int[] {cat.ID}; changes.parentObjects = new ArrayList[] {new ArrayList<>(Arrays.asList(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY))};
        changes.expandablesGroupIds = new int[] {cat.ID}; changes.expandableKeys = new GGroupObjectValue[][] {{c1, c2}}; changes.expandableValues = new Integer[][] {{0, 3}};
        form.firstActions = GFormChangesTest.firstActions(changes);
        GFormController controller = controllerApart(form);
        Widget page = controller.getFormLayout(); // on the page, the tree draws its rows - what opening a node redraws
        RootPanel.get().add(page);

        delayTestFinish(5000);
        Scheduler.get().scheduleDeferred(() -> { // ... once it has drawn them
            try {
                controller.changeCurrentObject(cat, c2, null, null);
                ((GTreeController) tableController(controller, tree)).expandCurrent(); // the tree's toolbar's button
                assertEquals(Boolean.TRUE, pendingExpanding(platformView(controller, tree), cat, c2));
                finishTest();
            } finally {
                RootPanel.get().remove(page);
            }
        });
    }
    // whether the platform's tree shows a node as being opened - or closed - till the answer, null for neither: read
    // where its table keeps its nodes
    private static native Boolean pendingExpanding(DataGrid<?> view, GGroupObject group, GGroupObjectValue key) /*-{
        var nodes = view.@lsfusion.gwt.client.form.object.table.tree.view.GTreeTable::tree.@lsfusion.gwt.client.form.object.table.tree.view.GTreeTableTree::getGroupNodes(*)(group);
        var node = nodes.@lsfusion.gwt.client.base.jsni.NativeHashMap::get(*)(key);
        return node.@lsfusion.gwt.client.form.object.table.tree.view.GTreeContainerTableNode::pendingExpanding;
    }-*/;

    // a column chosen of a property in COLUMNS of two groups, PROPERTIES(i, d, s) qty COLUMNS (d, s), all three groups
    // in grids the platform draws: each column group's current object is its object of the column - the column's key
    // carries both groups' objects -, so the grid of a group whose object the column does not change stays on its row
    // once the server answers with nothing of it
    public void testAColumnChosenKeepsTheGridOfAColumnGroupOnItsRow() {
        GForm form = form("columns");
        GGroupObject d = platformGrid(form, 60, "d"), s = platformGrid(form, 70, "s"), i = platformGrid(form, 80, "i");
        column(form, 65, "nameD", d);
        column(form, 75, "nameS", s);
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Arrays.asList(d, s));
        qty.cellType = qty.valueType; // as the server gives both: its cells are drawn, the grid not on the page too
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue d1 = new GGroupObjectValue(60, 1), d2 = new GGroupObjectValue(60, 2);
        GGroupObjectValue s1 = new GGroupObjectValue(70, 1), s2 = new GGroupObjectValue(70, 2);
        GGroupObjectValue i1 = new GGroupObjectValue(80, 1);
        GFormChanges shown = new GFormChanges(); // d1, s1 and i1 current, qty in a column of each d and s
        shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2))); shown.objects.put(d, d1);
        shown.gridObjects.put(s, new ArrayList<>(Arrays.asList(s1, s2))); shown.objects.put(s, s1);
        shown.gridObjects.put(i, new ArrayList<>(Arrays.asList(i1))); shown.objects.put(i, i1);
        shown.properties.put(qty, new NativeHashMap<>());
        controller.applyRemoteChanges(shown, 1);

        GGridTable items = platformGridView(controller, i); // the column (d1, s2) chosen
        int column = items.getGridColumnIndex(qty, GGroupObjectValue.getFullKey(d1, s2));
        assertTrue(column >= 0);
        chooseColumn(items, column, FocusUtils.Reason.ACTIVATE, null);
        DeferredRunner.get().commitDelayedGroupObjectChange(d); // ... sent
        DeferredRunner.get().commitDelayedGroupObjectChange(s);
        controller.applyRemoteChanges(new GFormChanges(), 2); // ... answered, nothing of d: d stays on d1, s goes to s2
        assertEquals(d1, controller.getGroupController(d).getSelectedKey());
        assertEquals(s2, controller.getGroupController(s).getSelectedKey());
    }
    // a change of a cell of a property in COLUMNS is kept under the cell's own key - its row's and its column's -,
    // which the grid draws the cell from: kept under the row's alone, it was lost once the grid drew the property anew
    // before the answer - here as another cell's loading goes -, the cell back at the value before the change
    public void testAChangeOfACellInColumnsIsKeptUnderItsKey() {
        GForm form = form("columnsChange");
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        column(form, 65, "nameD", d);
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Arrays.asList(d));
        qty.cellType = qty.valueType; // as the server gives both: its cells are drawn, the grid not on the page too
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue d1 = new GGroupObjectValue(60, 1), d2 = new GGroupObjectValue(60, 2), i1 = new GGroupObjectValue(80, 1);
        GFormChanges shown = new GFormChanges(); // qty in a column of each d, 1 and 2 in the row i1
        shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2))); shown.objects.put(d, d1);
        shown.gridObjects.put(i, new ArrayList<>(Arrays.asList(i1))); shown.objects.put(i, i1);
        NativeHashMap<GGroupObjectValue, PValue> values = new NativeHashMap<>();
        values.put(GGroupObjectValue.getFullKey(i1, d1), PValue.getPValue(1));
        values.put(GGroupObjectValue.getFullKey(i1, d2), PValue.getPValue(2));
        shown.properties.put(qty, values);
        controller.applyRemoteChanges(shown, 1);

        GGridTable items = platformGridView(controller, i);
        int changed = items.getGridColumnIndex(qty, d2);
        Cell cell = new Cell(0, changed, items.getGridColumn(changed), items.getRowValue(0)); // the cell (i1, d2) changed, as its editor changes it
        items.setLoadingAt(cell);
        items.setValueAt(cell, PValue.getPValue(9));
        GFormChanges loaded = new GFormChanges(); // ... and the property drawn anew before the answer
        NativeHashMap<GGroupObjectValue, PValue> loadings = new NativeHashMap<>();
        loadings.put(GGroupObjectValue.getFullKey(i1, d1), null);
        loaded.properties.put(qty.loadingReader, loadings);
        loaded.updateProperties.add(qty.loadingReader);
        controller.applyRemoteChanges(loaded, 1);

        assertEquals(9, (int) PValue.getIntValue(items.getValueAt(0, changed)));
        assertTrue(loading(items, 0, changed)); // ... and its loading with it, until its own answer
    }
    // whether a platform grid shows a cell as loading: read where its rows keep it
    private static native boolean loading(GGridTable grid, int row, int column) /*-{
        var record = grid.@lsfusion.gwt.client.base.view.grid.DataGrid::getRowValue(I)(row);
        var sid = grid.@lsfusion.gwt.client.form.object.table.grid.view.GGridTable::getGridColumn(I)(column).@lsfusion.gwt.client.form.object.table.grid.view.GGridTable.GridColumn::columnSID;
        return record.@lsfusion.gwt.client.form.object.table.view.GridDataRecord::isLoading(Ljava/lang/String;)(sid);
    }-*/;

    // a property in COLUMNS gives the table its first column, d1 made current with it. The end of the range
    // gone, d2 becomes current, the form told its key. The move used to leave d1 out of the range
    public void testAColumnOfAPropertyInColumnsMadeCurrentByARemovalKeepsItsKeyAndTheRange() {
        GForm form = form("columnsGone");
        form.sessionID = "columnsGone" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 84, "qty", i), total = column(form, 85, "total", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.hasSelectProperty = total.hasSelectProperty = true;
        GFormController controller = platformColumns(form, d, i, qty, total);
        GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), d2 = new GGroupObjectValue(d.ID, 2);
        try {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            assertEquals(1, server.actions.size());
            assertEquals(d1, ((ChangeGroupObject) server.actions.get(0)).keyValues);
            call(controller.controller, "changeColumn", "i", "total", parse("{\"selection\": \"extend\"}"));
            int from = server.actions.size();
            GFormChanges dropped = new GFormChanges();
            dropped.dropProperties.add(total);
            controller.applyRemoteChanges(dropped, 2);
            assertEquals(from + 1, server.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) server.actions.get(from);
            assertEquals(qty.ID, change.propertyId);
            assertEquals(d2, change.columnKey);
            assertTrue(Arrays.equals(new int[] {total.ID}, change.changeSelectionProps));
            assertFalse(change.changeSelectionValues[0]);
            assertEquals(d2, controller.getGroupController(d).getSelectedKey());
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
        }
    }
    // ... and when another property is active on the form, the grid's current column disappearing still makes the
    // new current column's column-group objects current - both when the selection changes and when nothing else does
    public void testAColumnGoneMakesTheNewCurrentColumnsGroupObjectsCurrentWhileAnotherPropertyIsActive() {
        GForm form = form("columnsGonePanel");
        form.sessionID = "columnsGonePanel" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 84, "qty", i), total = column(form, 85, "total", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.showIfReader = new GShowIfReader(qty.ID, i.ID);
        total.hasSelectProperty = true;
        GFormController controller = platformColumns(form, d, i, qty, total);
        GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), d2 = new GGroupObjectValue(d.ID, 2);
        GPropertyDraw panel = new GPropertyDraw();
        panel.ID = 20;
        panel.hasActiveProperty = true;
        GGroupObjectValue panelKey = new GGroupObjectValue(10, 7);
        try {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            call(controller.controller, "changeColumn", "i", "total");
            controller.updatePropertyActive(panel, panelKey, true, null);
            for (int k = 0; k < server.actions.size(); k++)
                server.answerChanges(k);

            int from = server.actions.size();
            GFormChanges dropped = new GFormChanges();
            dropped.dropProperties.add(total);
            controller.applyRemoteChanges(dropped, 2);
            assertEquals(from + 1, server.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) server.actions.get(from);
            assertEquals(panel.ID, change.propertyId);
            assertEquals(panelKey, change.columnKey);
            assertEquals(d2, controller.getGroupController(d).getSelectedKey());
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            assertEquals(from + 2, server.actions.size());
            assertEquals(d2, ((ChangeGroupObject) server.actions.get(from + 1)).keyValues);

            // with no SELECT PROPERTY change, the form sends no ChangePropertyActive, yet d still moves to d1
            from = server.actions.size();
            GFormChanges hidden = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> showIf = new NativeHashMap<>();
            showIf.put(d1, PValue.getPValue(true));
            showIf.put(d2, null);
            hidden.properties.put(qty.showIfReader, showIf);
            controller.applyRemoteChanges(hidden, 3);
            assertEquals(from, server.actions.size());
            assertSame(panel, activeProperty(controller));
            assertEquals(d1, controller.getGroupController(d).getSelectedKey());
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            assertEquals(from + 1, server.actions.size());
            assertEquals(d1, ((ChangeGroupObject) server.actions.get(from)).keyValues);
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
        }
    }
    // a column change that leaves the current column in place does not move its column groups, a column disappearing
    // from one grid leaves another grid's active column active, and an active column disappearing while unfocused is
    // reported focused
    public void testAChangeOfOneGridsColumnsLeavesAnotherGridAndUnchangedColumnGroupsAlone() {
        GForm form = form("twoGridsSelection");
        form.sessionID = "twoGridsSelection" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), g1 = platformGrid(form, 80, "g1"), g2 = platformGrid(form, 90, "g2");
        GPropertyDraw qty = column(form, 84, "qty", g1), extra = column(form, 85, "extra", g1),
                name = column(form, 95, "name", g2);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.showIfReader = new GShowIfReader(qty.ID, g1.ID);
        extra.showIfReader = new GShowIfReader(extra.ID, g1.ID);
        qty.hasSelectProperty = extra.hasSelectProperty = extra.hasActiveProperty = name.hasActiveProperty = true;
        for (GPropertyDraw property : Arrays.asList(qty, extra, name))
            property.cellType = property.valueType;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), d2 = new GGroupObjectValue(d.ID, 2),
                r1 = new GGroupObjectValue(g1.ID, 1), r2 = new GGroupObjectValue(g2.ID, 1);
        GFormChanges shown = new GFormChanges();
        shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2))); shown.objects.put(d, d1);
        shown.gridObjects.put(g1, new ArrayList<>(Collections.singletonList(r1))); shown.objects.put(g1, r1);
        shown.gridObjects.put(g2, new ArrayList<>(Collections.singletonList(r2))); shown.objects.put(g2, r2);
        shown.properties.put(qty, new NativeHashMap<>());
        shown.properties.put(extra, new NativeHashMap<>());
        shown.properties.put(name, new NativeHashMap<>());
        controller.applyRemoteChanges(shown, 1);
        Server requests = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof FormRequestCountingAction
                        && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        server = requests;
        JavaScriptObject js = controller.controller;
        int answered = 0;
        try {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);

            // gone == null with current column in COLUMNS: hiding extra leaves d on d2
            call(js, "changeColumn", "g1", "extra");
            call(js, "changeColumn", "g1", parse("{\"property\": \"qty\", \"column\": \"" + d1.toKeyString(form) + "\"}"),
                    parse("{\"selection\": \"extend\"}"));
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);
            controller.getGroupController(d).changeCurrentKey(d2);
            assertEquals(d2, controller.getGroupController(d).getSelectedKey());

            int from = requests.actions.size();
            GFormChanges hideExtra = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> extraOff = new NativeHashMap<>();
            extraOff.put(GGroupObjectValue.EMPTY, null);
            hideExtra.properties.put(extra.showIfReader, extraOff);
            controller.applyRemoteChanges(hideExtra, 2);
            assertEquals(d2, controller.getGroupController(d).getSelectedKey());
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            assertEquals(from + 1, requests.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) requests.actions.get(from);
            assertTrue(Arrays.equals(new int[] {extra.ID}, change.changeSelectionProps));
            assertFalse(change.changeSelectionValues[0]);
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);

            // another grid's column active stays active when g1's current column disappears (while d follows g1 to d2)
            controller.getGroupController(d).changeCurrentKey(d1);
            call(js, "changeColumn", "g2", "name");
            assertSame(name, activeProperty(controller));
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);

            from = requests.actions.size();
            GFormChanges hideD1 = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> qtyShowIf = new NativeHashMap<>();
            qtyShowIf.put(d1, null);
            qtyShowIf.put(d2, PValue.getPValue(true));
            hideD1.properties.put(qty.showIfReader, qtyShowIf);
            controller.applyRemoteChanges(hideD1, 3);
            assertEquals(from + 1, requests.actions.size());
            change = (ChangePropertyActive) requests.actions.get(from);
            assertEquals(name.ID, change.propertyId);
            assertEquals(GGroupObjectValue.EMPTY, change.columnKey);
            assertTrue(change.focused);
            assertTrue(Arrays.equals(new int[] {qty.ID}, change.changeSelectionProps));
            assertTrue(Arrays.equals(new GGroupObjectValue[] {d1}, change.changeSelectionColumnKeys));
            assertFalse(change.changeSelectionValues[0]);
            assertSame(name, activeProperty(controller));
            assertEquals(d2, controller.getGroupController(d).getSelectedKey());
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);

            // active column gone while prevPropertyActiveFocused == false is told focused
            GFormChanges showExtra = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> extraOn = new NativeHashMap<>();
            extraOn.put(GGroupObjectValue.EMPTY, PValue.getPValue(true));
            showExtra.properties.put(extra.showIfReader, extraOn);
            controller.applyRemoteChanges(showExtra, 4);
            call(js, "changeColumn", "g1", "extra");
            controller.updatePropertyActive(extra, GGroupObjectValue.EMPTY, false, null);
            for (; answered < requests.actions.size(); answered++)
                requests.answerChanges(answered);

            from = requests.actions.size();
            controller.applyRemoteChanges(hideExtra, 5);
            assertEquals(from + 1, requests.actions.size());
            change = (ChangePropertyActive) requests.actions.get(from);
            assertEquals(qty.ID, change.propertyId);
            assertEquals(d2, change.columnKey);
            assertTrue(change.focused);
            assertTrue(Arrays.equals(new int[] {extra.ID, qty.ID}, change.changeSelectionProps));
            assertTrue(Arrays.equals(new GGroupObjectValue[] {GGroupObjectValue.EMPTY, d2}, change.changeSelectionColumnKeys));
            assertTrue(Arrays.equals(new boolean[] {false, true}, change.changeSelectionValues));
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            DeferredRunner.get().commitDelayedGroupObjectChange(g1);
            DeferredRunner.get().commitDelayedGroupObjectChange(g2);
        }
    }
    // as the keys of a property in COLUMNS change in the platform's table - a key inserted between the ends, keys
    // reordered, and the active current key hidden or removed (gone == current) -, the range and server selection stay
    // in sync and the column group follows the new current column
    public void testTheServerIsToldTheColumnsSelectedAsAColumnsPropertysKeysChange() {
        GForm form = form("columnsKeysChange");
        form.sessionID = "columnsKeysChange" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 84, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.showIfReader = new GShowIfReader(qty.ID, i.ID);
        qty.hasSelectProperty = qty.hasActiveProperty = true;
        GFormController controller = platformColumns(form, d, i, qty);
        GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), d2 = new GGroupObjectValue(d.ID, 2), d3 = new GGroupObjectValue(d.ID, 3);
        JavaScriptObject js = controller.controller;
        GGridTable items = platformGridView(controller, i);
        int answered = 0;
        try {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": \"" + d1.toKeyString(form) + "\"}"));
            call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": \"" + d2.toKeyString(form) + "\"}"),
                    parse("{\"selection\": \"extend\"}"));
            for (; answered < server.actions.size(); answered++)
                server.answerChanges(answered);
            assertEquals(d2, controller.getGroupController(d).getSelectedKey());

            // a key inserted between the ends is taken into the range and reported selected
            int from = server.actions.size();
            GFormChanges inserted = new GFormChanges();
            inserted.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d3, d2)));
            inserted.properties.put(qty, new NativeHashMap<>());
            controller.applyRemoteChanges(inserted, 2);
            assertEquals(from + 1, server.actions.size());
            ChangePropertyActive change = (ChangePropertyActive) server.actions.get(from);
            assertEquals(qty.ID, change.propertyId);
            assertTrue(Arrays.equals(new int[] {qty.ID}, change.changeSelectionProps));
            assertTrue(Arrays.equals(new GGroupObjectValue[] {d3}, change.changeSelectionColumnKeys));
            assertTrue(change.changeSelectionValues[0]);
            for (; answered < server.actions.size(); answered++)
                server.answerChanges(answered);

            // reordering the keys keeps the same columns selected and sends nothing
            from = server.actions.size();
            GFormChanges reordered = new GFormChanges();
            reordered.gridObjects.put(d, new ArrayList<>(Arrays.asList(d2, d3, d1)));
            reordered.properties.put(qty, new NativeHashMap<>());
            controller.applyRemoteChanges(reordered, 3);
            assertEquals(from, server.actions.size());
            assertEquals(items.getGridColumnIndex(qty, d2), items.getSelectedColumn());
            assertEquals(items.getGridColumnIndex(qty, d1), items.getStartSelectColumn());
            assertEquals(items.getGridColumnIndex(qty, d2), items.getEndSelectColumn());

            // the active current key hidden by SHOWIF (gone == current == prevPropertyActive) moves to d3
            from = server.actions.size();
            GFormChanges hidden = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> showIf = new NativeHashMap<>();
            showIf.put(d2, null);
            showIf.put(d3, PValue.getPValue(true));
            showIf.put(d1, PValue.getPValue(true));
            hidden.properties.put(qty.showIfReader, showIf);
            controller.applyRemoteChanges(hidden, 4);
            assertEquals(from + 1, server.actions.size());
            change = (ChangePropertyActive) server.actions.get(from);
            assertEquals(qty.ID, change.propertyId);
            assertEquals(d3, change.columnKey);
            assertTrue(change.focused);
            assertTrue(Arrays.equals(new int[] {qty.ID}, change.changeSelectionProps));
            assertTrue(Arrays.equals(new GGroupObjectValue[] {d2}, change.changeSelectionColumnKeys));
            assertFalse(change.changeSelectionValues[0]);
            assertEquals(d3, controller.getGroupController(d).getSelectedKey());
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
            assertEquals(from + 2, server.actions.size());
            assertEquals(d3, ((ChangeGroupObject) server.actions.get(from + 1)).keyValues);
            for (; answered < server.actions.size(); answered++)
                server.answerChanges(answered);

            // removing the active current key d3 from d's gridObjects moves to d1 and unselects d3
            from = server.actions.size();
            GFormChanges removed = new GFormChanges();
            removed.gridObjects.put(d, new ArrayList<>(Collections.singletonList(d1)));
            removed.objects.put(d, d1);
            removed.properties.put(qty, new NativeHashMap<>());
            controller.applyRemoteChanges(removed, 5);
            assertEquals(from + 1, server.actions.size());
            change = (ChangePropertyActive) server.actions.get(from);
            assertEquals(qty.ID, change.propertyId);
            assertEquals(d1, change.columnKey);
            assertTrue(Arrays.equals(new int[] {qty.ID}, change.changeSelectionProps));
            assertTrue(Arrays.equals(new GGroupObjectValue[] {d3}, change.changeSelectionColumnKeys));
            assertFalse(change.changeSelectionValues[0]);
            assertEquals(d1, controller.getGroupController(d).getSelectedKey());
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(d);
        }
    }

    // ... and such a column named to the form's controller, {property, column} - the column's key, which the table's
    // cells and headers carry (lsfusion-column) -: the table's current column, its property made active, and the column
    // group's current object made its object of the column; its cells pasted into, each by its key. By its name alone,
    // or by a key the table shows no column of, it is refused
    public void testACallMakesAColumnOfAPropertyInColumnsCurrentInThePlatformsTable() {
        GForm form = form("columnsCall");
        form.sessionID = "columnsCall" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        column(form, 65, "nameD", d);
        GPropertyDraw name = column(form, 84, "nameI", i), qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.hasActiveProperty = true;
        GFormController controller = platformColumns(form, d, i, name, qty);
        GGroupObjectValue d1 = new GGroupObjectValue(60, 1), d2 = new GGroupObjectValue(60, 2);
        JavaScriptObject js = controller.controller;
        GGridTable items = platformGridView(controller, i);

        call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": \"" + d2.toKeyString(form) + "\"}"));
        assertEquals(items.getGridColumnIndex(qty, d2), items.getSelectedColumn());
        ChangePropertyActive active = null;
        ChangeGroupObject columnGroup = null;
        for (Action<?> action : server.actions)
            for (Action<?> made : action instanceof ExecuteBatch ? ((ExecuteBatch) action).requests : Collections.singletonList(action))
                if (made instanceof ChangePropertyActive)
                    active = (ChangePropertyActive) made;
                else if (made instanceof ChangeGroupObject)
                    columnGroup = (ChangeGroupObject) made;
        assertEquals(qty.ID, active.propertyId);
        assertEquals(GGroupObjectValue.EMPTY, active.columnKey);
        assertEquals(d2, columnGroup.keyValues);

        String refusal = "controller.form.changeColumn('i'): 'qty' is no column of 'i' to make current: a property or action drawn in its rows"
                + " now that the user can move to - one grouped in columns named by {property, column}, with a column drawn now";
        assertEquals(refusal, refusalOf(() -> call(js, "changeColumn", "i", "qty")));
        assertEquals(refusal, refusalOf(() -> call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": \"9\"}"))));

        call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": \"" + d1.toKeyString(form) + "\"}"), parse("{\"selection\": \"extend\"}"));
        call(js, "paste", "i", "7");
        PasteExternalTable cells = (PasteExternalTable) server.actions.get(server.actions.size() - 1);
        assertEquals(Arrays.asList(qty.ID, qty.ID), cells.propertyIdList);
        assertEquals(Arrays.asList(d1, d2), cells.columnKeys);
        server.answer(server.actions.size() - 1, false); // a request the form waits for
    }
    // ... and named by its objects' values, `{object: value}`, as the state's `columns` give them - each object of its
    // column groups by its name, in any order -: of a property grouped in COLUMNS of two groups, that column made the
    // table's current one; values with an object left out name none, and are refused
    public void testACallNamesAColumnOfTwoGroupsByItsObjectsValues() {
        GForm form = form("columnsValues");
        form.sessionID = "columnsValues" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), s = platformGrid(form, 70, "s"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Arrays.asList(d, s));
        qty.hasActiveProperty = true;
        qty.cellType = qty.valueType;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue d1 = new GGroupObjectValue(60, 1), d2 = new GGroupObjectValue(60, 2);
        GGroupObjectValue s1 = new GGroupObjectValue(70, 1), s2 = new GGroupObjectValue(70, 2);
        GFormChanges shown = new GFormChanges(); // qty in a column of each d and s
        shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, d2))); shown.objects.put(d, d1);
        shown.gridObjects.put(s, new ArrayList<>(Arrays.asList(s1, s2))); shown.objects.put(s, s1);
        shown.gridObjects.put(i, new ArrayList<>(Collections.singletonList(new GGroupObjectValue(80, 1)))); shown.objects.put(i, new GGroupObjectValue(80, 1));
        shown.properties.put(qty, new NativeHashMap<>());
        controller.applyRemoteChanges(shown, 1);
        server = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof FormRequestCountingAction && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        JavaScriptObject js = controller.controller;
        GGridTable items = platformGridView(controller, i);

        call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": {\"d\": 2, \"s\": 1}}"));
        assertEquals(items.getGridColumnIndex(qty, GGroupObjectValue.getFullKey(d2, s1)), items.getSelectedColumn());
        call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": {\"s\": 2, \"d\": 1}}"));
        assertEquals(items.getGridColumnIndex(qty, GGroupObjectValue.getFullKey(d1, s2)), items.getSelectedColumn());
        assertTrue(refusalOf(() -> call(js, "changeColumn", "i", parse("{\"property\": \"qty\", \"column\": {\"d\": 2}}")))
                .contains("'qty' is no column of 'i' to make current"));
        assertEquals(items.getGridColumnIndex(qty, GGroupObjectValue.getFullKey(d1, s2)), items.getSelectedColumn());
    }
    // a name the group carries on several properties names, given alone, the first column of the platform's table of one of
    // them the user can move to - whatever has the name in the panel or in COLUMNS, before it or after it -, and none
    // where only properties in COLUMNS have it; given with a column it does not say which of them is meant, and is
    // refused. The current column stays where a name is refused
    public void testANameTheGroupCarriesOnSeveralPropertiesNamesTheFirstColumn() {
        GForm form = form("columnsNamed");
        form.sessionID = "columnsNamed" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        column(form, 65, "nameD", d);
        GPropertyDraw pricePanel = column(form, 82, "pricePanel", i), price = column(form, 83, "priceColumn", i),
                qtyInColumns = column(form, 84, "qtyInColumns", i), qty = column(form, 85, "qtyAlone", i),
                sum = column(form, 86, "sumAlone", i), sumInColumns = column(form, 87, "sumInColumns", i),
                bothInColumns = column(form, 88, "bothInColumns", i), bothAgain = column(form, 89, "bothAgain", i),
                skipped = column(form, 90, "skipped", i), twice = column(form, 91, "twice", i), twiceAgain = column(form, 92, "twiceAgain", i);
        pricePanel.isList = false;
        pricePanel.container = form.mainContainer; form.mainContainer.children.add(pricePanel);
        layout(pricePanel);
        skipped.focusable = false;
        for (GPropertyDraw property : Arrays.asList(qtyInColumns, sumInColumns, bothInColumns, bothAgain))
            property.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        pricePanel.integrationSID = price.integrationSID = "price";
        qtyInColumns.integrationSID = qty.integrationSID = "qty";
        sum.integrationSID = sumInColumns.integrationSID = "sum";
        bothInColumns.integrationSID = bothAgain.integrationSID = "both";
        skipped.integrationSID = twice.integrationSID = twiceAgain.integrationSID = "twice";
        GFormController controller = platformColumns(form, d, i, pricePanel, price, qtyInColumns, qty, sum, sumInColumns, bothInColumns, bothAgain, skipped, twice, twiceAgain);
        JavaScriptObject js = controller.controller;
        GGridTable items = platformGridView(controller, i);
        String inD2 = new GGroupObjectValue(60, 2).toKeyString(form);

        for (GPropertyDraw named : Arrays.asList(price, qty, sum, twice)) {
            call(js, "changeColumn", "i", named.integrationSID);
            assertEquals(named.sID, items.getGridColumnIndex(named, GGroupObjectValue.EMPTY), items.getSelectedColumn());
        }
        call(js, "changeColumn", "i", parse("{\"property\": \"price\"}")); // ... with no column, as a name alone
        int current = items.getGridColumnIndex(price, GGroupObjectValue.EMPTY);
        assertEquals(current, items.getSelectedColumn());

        assertEquals("controller.form.changeColumn('i'): 'both' is no column of 'i' to make current: a property or action drawn in its rows"
                + " now that the user can move to - one grouped in columns named by {property, column}, with a column drawn now",
                refusalOf(() -> call(js, "changeColumn", "i", "both")));
        for (String name : Arrays.asList("price", "qty", "sum", "both", "twice"))
            assertEquals("controller.form.changeColumn('i'): '" + name + "' is drawn more than once on group 'i', so this name does not say"
                    + " which of them is meant; give them explicit EXTIDs",
                    refusalOf(() -> call(js, "changeColumn", "i", parse("{\"property\": \"" + name + "\", \"column\": \"" + inD2 + "\"}"))));
        assertEquals(current, items.getSelectedColumn());
    }
    // a form whose group i's rows the platform's table draws - i1 the current one -, beside d with two rows, d1 the
    // current one, and these properties of i, all with no values yet: each a column of the table, one grouped in
    // COLUMNS of d a column of each row of d. Its requests are taken by `server`
    private GFormController platformColumns(GForm form, GGroupObject d, GGroupObject i, GPropertyDraw... properties) {
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), i1 = new GGroupObjectValue(i.ID, 1);
        GFormChanges shown = new GFormChanges();
        shown.gridObjects.put(d, new ArrayList<>(Arrays.asList(d1, new GGroupObjectValue(d.ID, 2)))); shown.objects.put(d, d1);
        shown.gridObjects.put(i, new ArrayList<>(Collections.singletonList(i1))); shown.objects.put(i, i1);
        for (GPropertyDraw property : properties) {
            property.cellType = property.valueType;
            shown.properties.put(property, new NativeHashMap<>());
        }
        controller.applyRemoteChanges(shown, 1);
        server = new Server(controller) {
            @Override
            boolean takes(Action<?> action) {
                return action instanceof FormRequestCountingAction && controller.getForm().sessionID.equals(((FormAction<?>) action).formSessionID);
            }
        };
        return controller;
    }
    // a move from column to column asks nothing of the server where the form follows neither the active property nor the
    // columns selected, and a move to a column it reads as selected (SELECT PROPERTY) does
    public void testAMoveBetweenColumnsTheFormDoesNotFollowSendsNothing() {
        ColumnsForm columns = new ColumnsForm("qty", "total", "followed");
        columns.property("followed").hasSelectProperty = true;
        server = columns.requests();
        columns.choose("qty");
        columns.choose("total");
        assertEquals(0, server.actions.size());
        columns.choose("followed");
        assertEquals(1, server.actions.size());
        assertEquals(columns.property("followed").ID, ((ChangePropertyActive) server.actions.get(0)).propertyId);
    }
    // ... nor does a move over the columns of one property in COLUMNS, its ACTIVE PROPERTY staying as it is; the focus
    // lost and another property made active change it
    public void testAMoveOverTheColumnsOfTheActivePropertySendsItOnce() {
        GForm form = form("columnsActive");
        form.sessionID = "columnsActive" + (++asksForms);
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 85, "qty", i), total = column(form, 86, "total", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.hasActiveProperty = true;
        GFormController controller = platformColumns(form, d, i, qty, total);
        GGroupObjectValue d1 = new GGroupObjectValue(d.ID, 1), d2 = new GGroupObjectValue(d.ID, 2);
        controller.updatePropertyActive(total, GGroupObjectValue.EMPTY, true, new ArrayList<>());
        int from = server.actions.size();
        controller.updatePropertyActive(qty, d1, true, new ArrayList<>());
        assertEquals(from + 1, server.actions.size());
        controller.updatePropertyActive(qty, d2, true, new ArrayList<>());
        assertEquals(from + 1, server.actions.size());
        controller.updatePropertyActive(qty, d2, false, null);
        assertEquals(from + 2, server.actions.size());
        controller.updatePropertyActive(total, GGroupObjectValue.EMPTY, true, new ArrayList<>());
        assertEquals(from + 3, server.actions.size());
    }
    // a row named beside a property grouped in COLUMNS - as the page's tool names one for getValues and changeProperty,
    // beside the column its options or the property's name name - is read as beside any property
    public void testARowBesideAPropertyInColumnsIsRead() {
        GForm form = form("columnsRow");
        GGroupObject d = platformGrid(form, 60, "d"), i = platformGrid(form, 80, "i");
        GPropertyDraw qty = column(form, 85, "qty", i);
        qty.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        qty.cellType = qty.valueType;
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GGroupObjectValue d1 = new GGroupObjectValue(60, 1), i1 = new GGroupObjectValue(80, 1);
        GFormChanges shown = new GFormChanges();
        shown.gridObjects.put(d, new ArrayList<>(Collections.singletonList(d1))); shown.objects.put(d, d1);
        shown.gridObjects.put(i, new ArrayList<>(Collections.singletonList(i1))); shown.objects.put(i, i1);
        shown.properties.put(qty, new NativeHashMap<>());
        controller.applyRemoteChanges(shown, 1);
        assertEquals(i1, controller.readPropertyRow("i.qty", parse("\"" + i1.toKeyString(form) + "\"")));
    }
    // ... a column of a grid chosen, as a click on its cell, a key or activating its property ends: the grid's column
    // changed, its handler told (DataGrid.changeSelectedColumn) - the grid not on the page, nothing focused
    private static native void chooseColumn(GGridTable grid, int column, FocusUtils.Reason reason, NativeEvent event) /*-{
        grid.@lsfusion.gwt.client.base.view.grid.DataGrid::changeSelectedColumn(*)(column, reason, event);
    }-*/;

    // a move in a platform grid in another selection mode within the 50 ms its previous move waits to be sent - a
    // shift held, a drag from where the mouse was pressed - sends that one first; the grid stays on the row it moved to
    // once the answer to it comes, before the move's own request is sent
    public void testAMoveSentEarlierLeavesTheGridOnTheRowItMovedTo() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GGridTable rows = platformGridView(controller, group);
        try {
            moveTo(rows, 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // down
            moveTo(rows, 2, FocusUtils.Reason.KEYMOVENAVIGATE, Document.get().createKeyDownEvent(false, false, true, false, 40)); // shift+down
            controller.applyRemoteChanges(new GFormChanges(), 2); // the answer to the first move
            assertEquals(new GGroupObjectValue(90, 3), rows.getSelectedKey());
        } finally { // the move still waiting sent now, not in a test after
            DeferredRunner.get().commitDelayedGroupObjectChange(group);
        }
    }
    // ... and a row the user chooses in it after one the form chose, before the answer to the form's: the user's
    public void testARowTheUserChoosesAfterTheFormsChoiceStays() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GGridTable rows = platformGridView(controller, group);
        try {
            controller.changeCurrentObject(group, new GGroupObjectValue(90, 3), null, null);
            moveTo(rows, 1, FocusUtils.Reason.MOUSENAVIGATE, null); // a click on the second row
            controller.applyRemoteChanges(new GFormChanges(), 2); // the answer to the form's
            assertEquals(new GGroupObjectValue(90, 2), rows.getSelectedKey());
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(group);
        }
    }
    // a form of platform grids, one of each group ID given with its one column of that ID + 5, of as many rows each as
    // given, on the first, the first grid's column selected - not on the page, its requests sent through a dispatch of
    // its own
    private static GFormController platformGrids(int rows, int... ids) {
        return platformGrids(form -> { }, rows, ids);
    }
    // ... with the rest of its design
    private static GFormController platformGrids(Consumer<GForm> design, int rows, int... ids) {
        GForm form = form("platformGrids");
        for (int id : ids) {
            GPropertyDraw name = column(form, id + 5, "name" + id, platformGrid(form, id, "g" + id));
            name.cellType = name.valueType; // its cells are drawn
        }
        design.accept(form);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = controllerApart(form);
        GFormChanges shown = new GFormChanges(); // the rows of each, the first current
        for (int i = 0; i < ids.length; i++) {
            GGroupObject group = form.groupObjects.get(i);
            ArrayList<GGroupObjectValue> keys = new ArrayList<>();
            for (int row = 1; row <= rows; row++)
                keys.add(new GGroupObjectValue(ids[i], row));
            shown.gridObjects.put(group, keys);
            shown.objects.put(group, keys.get(0));
            shown.properties.put(form.propertyDraws.get(i), new NativeHashMap<>());
        }
        controller.applyRemoteChanges(shown, 1);
        platformGridView(controller, form.groupObjects.get(0)).setSelectedColumn(0);
        return controller;
    }
    // ... the grid moved to a row as the user moves it - a click, a key -, its handler told (DataGrid.changeSelectedRow)
    private static native void moveTo(DataGrid<?> grid, int row, FocusUtils.Reason reason, NativeEvent event) /*-{
        grid.@lsfusion.gwt.client.base.view.grid.DataGrid::changeSelectedRow(*)(row, reason, event);
    }-*/;
    // a list group whose rows the platform draws in a grid, GRID(<sID>), with nothing of its toolbar and filters to build
    private static GGroupObject platformGrid(GForm form, int id, String sID) {
        GGroupObject group = new GGroupObject();
        group.ID = id; group.nativeSID = "g" + id; group.sID = sID; group.viewType = GClassViewType.LIST;
        group.listViewType = GListViewType.GRID;
        group.objects.add(new GObject(group, sID, id, sID, GIntegerType.instance));
        group.rowSelectReader = new GRowSelectReader(id); // what a move's selection of rows is sent by
        form.groupObjects.add(group);
        GGrid grid = new GGrid();
        grid.ID = id + 1; grid.nativeSID = "c" + (id + 1); grid.sID = "GRID(" + sID + ")"; grid.groupObject = group;
        grid.width = -2; grid.height = -2; grid.lineWidth = -1; grid.lineHeight = -1;
        grid.container = form.mainContainer; form.mainContainer.children.add(grid);
        layout(grid);
        grid.toolbar = new GToolbar(); grid.toolbar.ID = id + 2; grid.toolbar.sID = "TOOLBARSYSTEM(" + sID + ")"; grid.toolbar.visible = false;
        grid.orders = new GOrders(); grid.orders.ID = grid.ID + 1000;
        grid.filterControls = new GFilterControls(); grid.filterControls.ID = id + 3; grid.filterControls.sID = "FILTERCONTROLS(" + sID + ")";
        grid.filtersContainer = container(id + 4, "FILTERS(" + sID + ")", null);
        group.grid = grid;
        return group;
    }
    // ... and that grid, where its table's rows are drawn
    private static GGridTable platformGridView(GFormController controller, GGroupObject group) {
        return (GGridTable) platformView(controller, group.grid);
    }
    // a tree the platform draws, TREE t, with nothing of its toolbar and filters to build - its groups for the caller
    // to add
    private static GTreeGroup platformTree(GForm form) {
        GTreeGroup tree = new GTreeGroup();
        tree.ID = 30; tree.nativeSID = "c30"; tree.sID = "TREE t"; tree.name = "t";
        tree.width = -2; tree.height = -2; tree.lineWidth = -1; tree.lineHeight = -1;
        layout(tree);
        tree.container = form.mainContainer; form.mainContainer.children.add(tree);
        tree.toolbar = new GToolbar(); tree.toolbar.ID = 31; tree.toolbar.sID = "TOOLBARSYSTEM(TREE t)"; tree.toolbar.visible = false;
        tree.orders = new GOrders(); tree.orders.ID = tree.ID + 1000;
        tree.filterControls = new GFilterControls(); tree.filterControls.ID = 32; tree.filterControls.sID = "FILTERCONTROLS(TREE t)";
        tree.filtersContainer = container(33, "FILTERS(TREE t)", null);
        return tree;
    }
    // what draws a table's rows, as the form keeps them - the platform's table here
    private static native GTableController tableController(GFormController controller, GGridProperty table) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::tableControllers.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(table);
    }-*/;
    // ... and the view the platform draws a table's rows in - a grid, a tree
    private static native DataGrid<?> platformView(GFormController controller, GGridProperty table) /*-{
        var rows = @lsfusion.gwt.client.form.controller.GFormControllerTest::tableController(*)(controller, table);
        return rows.@lsfusion.gwt.client.form.object.table.controller.GPlatformTableController::view;
    }-*/;
    // ... a classic CUSTOM, a pivot
    private static native GStateTableView stateView(GFormController controller, GGridProperty table) /*-{
        var rows = @lsfusion.gwt.client.form.controller.GFormControllerTest::tableController(*)(controller, table);
        return rows.@lsfusion.gwt.client.form.object.table.controller.GPlatformTableController::view;
    }-*/;

    // a row the form chose is the one a new filter condition starts on, before the grid shows it - its row and its cell's
    // value, as the table gives them to its filters (GTableController.getSelectedRow, getSelectedValue)
    public void testAFilterConditionStartsOnTheRowTheFormChose() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GPropertyDraw name = controller.getForm().propertyDraws.get(0);
        GFormChanges values = new GFormChanges(); // 10, 20, 30
        NativeHashMap<GGroupObjectValue, PValue> names = new NativeHashMap<>();
        for (int i = 1; i <= 3; i++)
            names.put(new GGroupObjectValue(90, i), PValue.getPValue(i * 10));
        values.properties.put(name, names);
        controller.applyRemoteChanges(values, 2);

        controller.changeCurrentObject(group, new GGroupObjectValue(90, 2), null, null);
        GTableController rows = tableController(controller, group.grid);
        assertEquals(1, rows.getSelectedRow());
        assertValue(20, rows.getSelectedValue(name, GGroupObjectValue.EMPTY));
    }
    // ... and over a tree the platform draws, TREE t (c = Category, i = Item): a node of another group - an item under
    // the second category, the tree on the first - is the one whose property and value a condition starts on
    public void testATreesFilterConditionStartsOnTheNodeTheFormChose() {
        GFormController controller = catalogTree();
        GGroupObject item = controller.getForm().groupObjects.get(1);
        GPropertyDraw itemName = controller.getForm().propertyDraws.get(1);
        GGroupObjectValue i1 = GGroupObjectValue.getFullKey(new GGroupObjectValue(10, 2), new GGroupObjectValue(40, 1));
        GTreeGroup tree = item.parent;
        controller.changeCurrentObject(item, i1, null, null);
        GTableController rows = tableController(controller, tree);
        assertSame(itemName, rows.getSelectedFilterProperty());
        assertValue(7, rows.getSelectedValue(itemName, GGroupObjectValue.EMPTY));
    }
    // ... and the platform's rows of the FILTERs of a tree, FILTER(catName) and FILTER(itemName), show their properties'
    // captions whatever node the tree is on - a row reads its caption again with every change of the tree: on the first
    // category as the form opens, then on the item, once the server has answered the move. The columns a tree gives its
    // filters are of every group of it (GTableController.getFilterColumns), a condition being of the group of its
    // property
    public void testATreesFiltersShowTheirCaptionsWhateverNodeItIsOn() {
        GFilter[] filters = new GFilter[2];
        GFormController controller = catalogTree(form -> {
            GPropertyDraw catName = form.propertyDraws.get(0), itemName = form.propertyDraws.get(1);
            catName.caption = "Category"; itemName.caption = "Item";
            GTreeGroup tree = catName.groupObject.parent;
            tree.toolbar.showFilters = true; // the platform's filters: its rows of the FILTERs
            filters[0] = filterIn(34, catName, form.mainContainer, tree);
            filters[1] = filterIn(35, itemName, form.mainContainer, tree);
        });
        GGroupObject item = controller.getForm().groupObjects.get(1);
        GTableController rows = tableController(controller, item.parent);
        GFilterInputController input = ((GPlatformTableController<?, ?, ?>) rows).getFilter();
        assertSame(controller.getForm().propertyDraws.get(0), rows.getSelectedFilterProperty()); // on a category
        List<String> captions = captions(input, filters);

        GGroupObjectValue i1 = GGroupObjectValue.getFullKey(new GGroupObjectValue(10, 2), new GGroupObjectValue(40, 1));
        controller.applyRemoteChanges(new GFormChanges(), (int) controller.changeGroupObject(item, i1, null, null));
        assertSame(controller.getForm().propertyDraws.get(1), rows.getSelectedFilterProperty()); // on the item
        captions.addAll(captions(input, filters));
        assertEquals(Arrays.asList("Category", "Item", "Category", "Item"), captions);
    }
    // ... and the list the form's state gives of a tree's conditions, given back as it is, changes none (a bug fixed): the
    // categories' condition it leaves out, on a property of no integration name, stays before their other one, though
    // the items' stands before them both
    public void testATreesFiltersGivenBackKeepTheOrderOfEachGroup() {
        GFormController controller = catalogTree(form -> {
            GPropertyDraw catCode = column(form, 21, "catCode", form.groupObjects.get(0));
            catCode.cellType = catCode.valueType;
            catCode.integrationSID = null;
        });
        GForm form = controller.getForm();
        GPropertyDraw catName = form.propertyDraws.get(0), itemName = form.propertyDraws.get(1), catCode = form.getProperty(21);
        GGroupObject cat = catName.groupObject;
        for (GPropertyDraw property : new GPropertyDraw[] {itemName, catCode, catName})
            controller.getUserFiltersController(cat).putCondition(new GPropertyFilter(new GFilter(property), property.groupObject,
                    GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.EQUALS));
        ArrayList<GPropertyFilterDTO> catFilters = controller.getFilterDTOs(cat);

        JavaScriptObject listed = field(treeState(controller.controller), "filters");
        assertEquals(2, GwtClientUtils.jsArrayLength(listed)); // of the three
        call(controller.controller, "changeFilters", "t", listed);
        assertEquals(catFilters, controller.getFilterDTOs(cat));
    }
    // ... the captions the platform's rows of FILTERs show, in the order the FILTERs are given
    private static List<String> captions(GFilterInputController input, GFilter... filters) {
        List<String> captions = new ArrayList<>();
        for (GFilter filter : filters)
            captions.add(propertyLabel(panelRow(input, filter)).getText());
        return captions;
    }
    // a form of a tree the platform draws, TREE t (c = Category, i = Item): two categories, the first current, and an item
    // under the second - its rows c1, c2, i1 -, the name of each group a column; not on the page, its requests sent
    // through a dispatch of its own
    private static GFormController catalogTree() {
        return catalogTree(form -> { });
    }
    // ... its design given what a test adds to it first - the form's properties are the categories' name, then the
    // items'
    private static GFormController catalogTree(Consumer<GForm> design) {
        GForm form = form("catalog");
        GTreeGroup tree = platformTree(form);
        GGroupObject cat = new GGroupObject(), item = new GGroupObject();
        cat.ID = 10; cat.nativeSID = "g10"; cat.sID = "c"; cat.viewType = GClassViewType.LIST;
        cat.objects.add(new GObject(cat, "c", 10, "c", GIntegerType.instance));
        item.ID = 40; item.nativeSID = "g40"; item.sID = "i"; item.viewType = GClassViewType.LIST;
        item.objects.add(new GObject(item, "i", 40, "i", GIntegerType.instance));
        cat.parent = tree; item.parent = tree; tree.groups.add(cat); tree.groups.add(item);
        item.upTreeGroups.add(cat); // as the server gives the groups above
        form.groupObjects.add(cat); form.groupObjects.add(item);
        GPropertyDraw catName = column(form, 20, "catName", cat), itemName = column(form, 45, "itemName", item);
        catName.cellType = catName.valueType; itemName.cellType = itemName.valueType; // its cells are drawn
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        design.accept(form);
        GFormController controller = controllerApart(form);
        GGroupObjectValue c1 = new GGroupObjectValue(10, 1), c2 = new GGroupObjectValue(10, 2);
        GGroupObjectValue i1 = GGroupObjectValue.getFullKey(c2, new GGroupObjectValue(40, 1)); // its path
        GFormChanges shown = new GFormChanges(); // two categories, the item under the second, the first current
        shown.gridObjects.put(cat, new ArrayList<>(Arrays.asList(c1, c2)));
        shown.parentObjects.put(cat, new ArrayList<>(Arrays.asList(GGroupObjectValue.EMPTY, GGroupObjectValue.EMPTY)));
        NativeHashMap<GGroupObjectValue, Integer> expandables = new NativeHashMap<>();
        expandables.put(c1, 0); expandables.put(c2, 1);
        shown.expandables.put(cat, expandables);
        shown.gridObjects.put(item, new ArrayList<>(Arrays.asList(i1)));
        shown.parentObjects.put(item, new ArrayList<>(Arrays.asList(GGroupObjectValue.EMPTY)));
        NativeHashMap<GGroupObjectValue, Integer> itemExpandables = new NativeHashMap<>();
        itemExpandables.put(i1, 0);
        shown.expandables.put(item, itemExpandables);
        shown.objects.put(cat, c1);
        NativeHashMap<GGroupObjectValue, PValue> catNames = new NativeHashMap<>(), itemNames = new NativeHashMap<>();
        catNames.put(c1, PValue.getPValue(1)); catNames.put(c2, PValue.getPValue(2)); itemNames.put(i1, PValue.getPValue(7));
        shown.properties.put(catName, catNames); shown.properties.put(itemName, itemNames);
        controller.applyRemoteChanges(shown, 1);
        return controller;
    }

    // a row deleted that is not the one the grid is on - a view's delete runs on any row - and kept by the server, the
    // delete's answer bringing nothing of the rows: it goes back where it was, not where the current row is
    // (GGroupController.getRow)
    public void testARowTheServerKeepsGoesBackWhereItWas() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GPropertyDraw name = controller.getForm().propertyDraws.get(0);
        GGroupObjectValue one = new GGroupObjectValue(90, 1), two = new GGroupObjectValue(90, 2), three = new GGroupObjectValue(90, 3);
        controller.asyncAddRemove(null, new ExecContext() { // the second row's delete, the grid on the first
            public GPropertyDraw getProperty() { return name; }
            public GGroupObjectValue getFullKey() { return two; }
        }, null, GEditBindingMap.CHANGE, new GAsyncAddRemove(90, false), null, GEventSource.CUSTOM, requestIndex -> { });
        assertEquals(Arrays.asList(one, three), rowKeys(platformGridView(controller, group)));
        controller.applyRemoteChanges(new GFormChanges(), 100); // ... answered with nothing of the rows: kept
        assertEquals(Arrays.asList(one, two, three), rowKeys(platformGridView(controller, group)));
    }
    // ... the keys of a platform grid's rows, in their order
    private static native ArrayList<GGroupObjectValue> rowKeys(GGridTable grid) /*-{
        return grid.@lsfusion.gwt.client.form.object.table.grid.view.GGridTable::rowKeys;
    }-*/;

    // a current object set and not shown yet - none, as the server may say - and then the row the grid is on set again,
    // before the grid shows either: the grid stays on that row (GGridPropertyTable.setCurrentKey)
    public void testTheRowTheGridIsOnSetAgainAfterNoneStays() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GGroupController rows = controller.getGroupController(group);
        rows.updateCurrentKey(null);
        rows.updateCurrentKey(new GGroupObjectValue(90, 1));
        controller.applyRemoteChanges(new GFormChanges(), 2);
        assertEquals(new GGroupObjectValue(90, 1), platformGridView(controller, group).getSelectedKey());
    }

    // a move waiting in a form while another open form - its groups of the same IDs - makes one: each form's move waits
    // and is sent as its own (DeferredRunner.groupCommandID)
    public void testAMoveWaitingInAFormIsNotAnotherFormsOneOfTheSameGroupID() {
        GFormController one = platformGrids(3, 90), other = platformGrids(3, 90);
        GGroupObject group = one.getForm().groupObjects.get(0), otherGroup = other.getForm().groupObjects.get(0);
        try {
            moveTo(platformGridView(one, group), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // down in the one
            moveTo(platformGridView(other, otherGroup), 2, FocusUtils.Reason.KEYMOVENAVIGATE, null); // ... in the other
            DeferredRunner.get().commitDelayedGroupObjectChange(group); // the one's sent
            assertTrue(sentAt(one, group) < Long.MAX_VALUE);
            assertEquals(Long.MAX_VALUE, (long) sentAt(other, otherGroup)); // ... the other's still waiting
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(group);
            DeferredRunner.get().commitDelayedGroupObjectChange(otherGroup);
        }
    }
    // ... and a page size asked in a form while another open form - its groups of the same IDs - asks one: each form's is
    // sent (DeferredRunner.groupCommandID)
    public void testAPageSizeAskedInAFormIsNotAnotherFormsOneOfTheSameGroupID() {
        GFormController one = platformGrids(3, 90), other = platformGrids(3, 90);
        long oneNext = nextRequestIndex(one), otherNext = nextRequestIndex(other);
        one.changePageSizeAfterUnlock(one.getForm().groupObjects.get(0), 10); // sent once nothing blocks the form, then
        other.changePageSizeAfterUnlock(other.getForm().groupObjects.get(0), 20); // 100 ms later
        delayTestFinish(15000);
        new Timer() {
            int checks;
            @Override
            public void run() {
                if (!(nextRequestIndex(one) > oneNext && nextRequestIndex(other) > otherNext) && ++checks < 50)
                    return; // ... both, or as long as they may take
                cancel();
                assertTrue(nextRequestIndex(one) > oneNext); // the one's sent
                assertTrue(nextRequestIndex(other) > otherNext); // ... and the other's
                finishTest();
            }
        }.scheduleRepeating(200);
    }
    // the index of the request that sent a group's current object - Long.MAX_VALUE while its move waits -, read where the
    // form keeps it (pendingChangeCurrentObjectsRequests)
    private static native Long sentAt(GFormController controller, GGroupObject group) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::pendingChangeCurrentObjectsRequests.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group);
    }-*/;

    // a current object chosen and sent at once for a group whose move still waits - in the same selection mode - takes
    // that move's place: the move is not sent after it, to take the choice's place on the server
    // (GFormController.changeGroupObject)
    public void testAChoiceSentAtOnceTakesTheWaitingMovesPlace() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        try {
            moveTo(platformGridView(controller, group), 1, FocusUtils.Reason.SCROLLNAVIGATE, null); // to the second row, by a scroll: no selection mode, as the choice's
            long sent = controller.changeGroupObject(group, new GGroupObjectValue(90, 3), null, null); // the third, at once
            DeferredRunner.get().commitDelayedGroupObjectChange(group); // ... and what still waits sent
            assertEquals(sent, (long) sentAt(controller, group));
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(group);
        }
    }
    // ... and a move still waiting in another group goes before the choice, the last one made
    // (GFormController.changeGroupObject)
    public void testAChoiceSentAtOnceSendsTheMovesWaitingFirst() {
        GFormController controller = platformGrids(2, 60, 70);
        GGroupObject a = controller.getForm().groupObjects.get(0), b = controller.getForm().groupObjects.get(1);
        try {
            moveTo(platformGridView(controller, a), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // down in a
            long sent = controller.changeGroupObject(b, new GGroupObjectValue(70, 2), null, null); // b's second, at once
            assertTrue(sentAt(controller, a) < sent);
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(a);
        }
    }

    // a tree's moves within the wait - to the second category, to the item under it, back to the category: one waits
    // per group - sent first in the order they were made, the tree's last one last, where the form sends all that waits
    // (GFormController.batch): the item's, then the category's
    public void testATreesMovesWaitingAreSentInTheOrderMade() {
        GFormController controller = catalogTree();
        GGroupObject cat = controller.getForm().groupObjects.get(0), item = controller.getForm().groupObjects.get(1);
        DataGrid<?> rows = platformView(controller, cat.parent);
        try {
            moveTo(rows, 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // to the second category
            moveTo(rows, 2, FocusUtils.Reason.KEYMOVENAVIGATE, null); // ... to the item under it
            moveTo(rows, 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // ... back to the category
            controller.batch(() -> { });
            assertTrue(sentAt(controller, item) < sentAt(controller, cat));
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(cat);
            DeferredRunner.get().commitDelayedGroupObjectChange(item);
        }
    }

    // an action of a property of one grid while a move in another grid still waits: the move goes first - the action's
    // key takes that grid's current object, and so does what the server does on it (GFormController.asyncDispatch)
    public void testAnActionSendsTheMovesOfOtherGroupsFirst() {
        GFormController controller = platformGrids(2, 60, 70);
        GGroupObject a = controller.getForm().groupObjects.get(0);
        GPropertyDraw nameB = controller.getForm().propertyDraws.get(1);
        try {
            moveTo(platformGridView(controller, a), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // down in a
            long action = controller.asyncExecutePropertyEventAction(GEditBindingMap.CHANGE, null, null, nameB, GEventSource.CUSTOM, GGroupObjectValue.EMPTY, null); // ... b's action
            assertTrue(sentAt(controller, a) < action);
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(a);
        }
    }

    // a scroll to the last row (Ctrl+End) while a move still waits: the move goes first, so the scroll goes from its row
    // (GFormController.syncDispatch)
    public void testAScrollToTheEndSendsTheMoveWaitingFirst() {
        GFormController controller = platformGrids(3, 90);
        GGroupObject group = controller.getForm().groupObjects.get(0);
        try {
            moveTo(platformGridView(controller, group), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // down
            long next = nextRequestIndex(controller);
            controller.scrollToEnd(group, true, null); // ... Ctrl+End
            assertEquals(next, (long) sentAt(controller, group));
        } finally {
            dispatcher(controller).getBusyDialogDisplayer().stop(true); // the scroll's blocking panel, no answer coming
            DeferredRunner.get().commitDelayedGroupObjectChange(group);
        }
    }

    // a request of any kind sends every group's move still waiting first, of the group it is about and of another
    // (GFormController.asyncDispatch), in the order they were made: the copy of the cells selected, a count, the focus
    // of the active column lost, a node opened, a paste over the cells. What the client sends by itself - the changes the
    // server has asked for, a page size, a pivot's groups - leaves them waiting
    public void testEveryRequestSendsTheMovesWaitingFirst() {
        GFormController controller = platformGrids(7, 60, 70);
        GGroupObject a = controller.getForm().groupObjects.get(0), b = controller.getForm().groupObjects.get(1);
        GPropertyDraw nameB = controller.getForm().propertyDraws.get(1);
        nameB.hasActiveProperty = true;
        ArrayList<GPropertyDraw> columns = new ArrayList<>(Arrays.asList(nameB));
        ArrayList<GGroupObjectValue> keys = new ArrayList<>(Arrays.asList(GGroupObjectValue.EMPTY));
        Runnable[] requests = {
                () -> controller.copyExternalTable(columns, keys, table -> { }, error -> { }),
                () -> controller.getStatistics("test", b, GStatisticsType.COUNT, null, null, null),
                () -> controller.updatePropertyActive(nameB, GGroupObjectValue.EMPTY, false, null),
                () -> controller.expandGroupObject(b, new GGroupObjectValue(70, 1), true),
                () -> controller.pasteExternalTable(columns, keys, Arrays.asList(Arrays.asList("1")), Arrays.asList(Arrays.asList((String) null)), false)
        };
        try {
            for (int i = 0; i < requests.length; i++) {
                moveTo(platformGridView(controller, b), i + 1, FocusUtils.Reason.KEYMOVENAVIGATE, null); // down in both
                moveTo(platformGridView(controller, a), i + 1, FocusUtils.Reason.KEYMOVENAVIGATE, null);
                long next = nextRequestIndex(controller);
                requests[i].run();
                assertEquals("request " + i, next, (long) sentAt(controller, b));
                assertEquals("request " + i, next + 1, (long) sentAt(controller, a));
                assertEquals("request " + i, next + 3, nextRequestIndex(controller)); // ... and itself, the last
            }
            moveTo(platformGridView(controller, a), requests.length + 1, FocusUtils.Reason.KEYMOVENAVIGATE, null);
            long next = nextRequestIndex(controller);
            controller.getRemoteChanges(false);
            controller.getRemoteChanges(true);
            changePageSize(controller, b, 10);
            ((GPlatformGridController) tableController(controller, b.grid)).changeGroups(new ArrayList<>(), new ArrayList<>(), 0, false, null);
            assertEquals(next + 4, nextRequestIndex(controller)); // all sent, and nothing with them
            assertEquals(Long.MAX_VALUE, (long) sentAt(controller, a));
        } finally {
            dispatcher(controller).getBusyDialogDisplayer().stop(true); // the paste's blocking panel, no answer coming
            DeferredRunner.get().commitDelayedGroupObjectChange(a);
            DeferredRunner.get().commitDelayedGroupObjectChange(b);
        }
    }

    private static native void changePageSize(GFormController controller, GGroupObject group, int pageSize) /*-{
        controller.@GFormController::changePageSize(*)(group, pageSize);
    }-*/;
    // ... as does what it tells of the active tab and the active column an answer hides, the tab and the column active in
    // their place: a move waiting is answered after it, and the tab that answer activates (ACTIVATE TAB) stays
    public void testATabTheNextMoveActivatesStaysWhereTheAnswerBeforeHidTheActiveOne() {
        GFormController controller = platformGrids(f -> {
            GContainer tabbed = container(10, "tabs", f.mainContainer);
            tabbed.tabbed = true;
            for (int i = 1; i <= 3; i++) // a grid in each tab
                container(10 + i, "tab" + i, tabbed).add(f.groupObjects.get(i).grid);
            f.propertyDraws.get(0).hasActiveProperty = true;
        }, 3, 60, 70, 80, 90);
        GForm form = controller.getForm();
        GGroupObject rows = form.groupObjects.get(0);
        List<GComponent> tabs = ((GContainer) form.mainContainer.children.get(1)).children;
        controller.updatePropertyActive(form.propertyDraws.get(0), GGroupObjectValue.EMPTY, true, null);
        GFormChanges hidden = new GFormChanges(); // the active column, and the only one in the first tab
        hidden.dropProperties.addAll(form.propertyDraws.subList(0, 2));
        GFormChanges activated = new GFormChanges();
        activated.activateTabs.add(tabs.get(2));
        try {
            moveTo(platformGridView(controller, rows), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null);
            long next = nextRequestIndex(controller);
            controller.applyRemoteChanges(hidden, -1);
            assertEquals(next + 2, nextRequestIndex(controller)); // the column and the tab, and nothing with them
            assertEquals(tabs.get(1), controller.getTabbedView(tabs.get(1)).getSelectedTab());
            assertEquals(Long.MAX_VALUE, (long) sentAt(controller, rows));
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(rows);
        }
        controller.applyRemoteChanges(activated, (int) (long) sentAt(controller, rows)); // the answer to the move
        assertEquals(tabs.get(2), controller.getTabbedView(tabs.get(2)).getSelectedTab());
    }
    // a click on a cell of another row and another column tells the server the row, then the active property
    public void testAClickOnACellSendsItsRowBeforeItsColumn() {
        ColumnsForm columns = new ColumnsForm("qty", "total");
        columns.property("total").hasActiveProperty = true;
        columns.choose("qty");
        server = columns.requests();
        columns.grid().changeSelectedCell(1, columns.grid().getGridColumnIndex(columns.property("total"), GGroupObjectValue.EMPTY), FocusUtils.Reason.MOUSENAVIGATE, null);
        assertEquals(2, server.actions.size());
        assertTrue(server.actions.get(0) instanceof ChangeGroupObject);
        assertTrue(server.actions.get(1) instanceof ChangePropertyActive);
    }
    // a move in another selection mode sends the move before it with those waiting of other groups, in their order
    public void testAMoveInAnotherSelectionModeSendsTheMovesWaitingInTheirOrder() {
        GFormController controller = platformGrids(3, 60, 70);
        GGroupObject a = controller.getForm().groupObjects.get(0), b = controller.getForm().groupObjects.get(1);
        try {
            moveTo(platformGridView(controller, a), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null);
            moveTo(platformGridView(controller, b), 1, FocusUtils.Reason.KEYMOVENAVIGATE, null);
            long next = nextRequestIndex(controller);
            moveTo(platformGridView(controller, b), 2, FocusUtils.Reason.KEYMOVENAVIGATE, Document.get().createKeyDownEvent(false, false, true, false, 40)); // shift+down
            assertEquals(next, (long) sentAt(controller, a));
            assertEquals(next + 2, nextRequestIndex(controller));
            assertEquals(Long.MAX_VALUE, (long) sentAt(controller, b)); // ... itself waiting
        } finally {
            DeferredRunner.get().commitDelayedGroupObjectChange(a);
            DeferredRunner.get().commitDelayedGroupObjectChange(b);
        }
    }

    // a form of one list group whose rows the React view of its grid draws, GRID(items) { custom = 'LeafGrid'; }, with
    // two columns, as the server gives it - with nothing of its toolbar and filters to build
    private static GForm leafGridForm() {
        GForm form = form("leafGrid");
        GGroupObject group = new GGroupObject();
        group.ID = 10; group.nativeSID = "g10"; group.sID = "items"; group.viewType = GClassViewType.LIST;
        group.objects.add(new GObject(group, "item", 10, "item", GIntegerType.instance));
        form.groupObjects.add(group);
        GGrid grid = new GGrid();
        grid.ID = 11; grid.nativeSID = "c11"; grid.sID = "GRID(items)"; grid.groupObject = group;
        grid.custom = "LeafGrid"; grid.react = true; // GRID(items) { custom = 'LeafGrid'; }
        grid.width = -2; grid.height = -2; // its default size, as the server says, of its lines' default number
        grid.lineWidth = -1; grid.lineHeight = -1;
        grid.container = form.mainContainer; form.mainContainer.children.add(grid);
        layout(grid);
        grid.toolbar = new GToolbar(); // the design hides it, and the filters with it: nothing of them to build
        grid.toolbar.ID = 12; grid.toolbar.sID = "TOOLBARSYSTEM(items)"; grid.toolbar.visible = false;
        grid.orders = new GOrders(); grid.orders.ID = grid.ID + 1000;
        grid.filterControls = new GFilterControls();
        grid.filterControls.ID = 13; grid.filterControls.sID = "FILTERCONTROLS(items)";
        grid.filtersContainer = new GContainer();
        grid.filtersContainer.ID = 14; grid.filtersContainer.sID = "FILTERS(items)";
        group.grid = grid;
        column(form, 20, "price", group);
        column(form, 21, "quantity", group);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges()); // it arrives with no changes
        return form;
    }

    // a form with nothing in its main container yet, which lays its children out in one line from the start
    static GForm form(String sID) {
        GForm form = new GForm();
        form.sID = sID;
        form.mainContainer = new GContainer();
        form.mainContainer.ID = 1; form.mainContainer.nativeSID = "c1"; form.mainContainer.sID = "main";
        form.mainContainer.main = true;
        layout(form.mainContainer);
        form.mainContainer.lines = 1; form.mainContainer.childrenAlignment = GFlexAlignment.START;
        return form;
    }

    // a double click in a cell, as the cell hands it to the form (GFormController.checkMouseKeyEvent): its bindings
    // asked in the preview, then in the plain pass - whether one of them took it
    private static boolean doubleClick(GFormController controller, Element cell) {
        NativeEvent click = Document.get().createDblClickEvent(0, 0, 0, 0, 0, false, false, false, false);
        cell.dispatchEvent(click);
        EventHandler handler = new EventHandler(Event.as(click));
        controller.checkMouseEvent(handler, true, true, false, false);
        if (!handler.consumed)
            controller.checkMouseEvent(handler, false, true, false, false);
        return handler.consumed;
    }
    // a key pressed in an element of the page, as the form's listener takes it (GFormController.checkGlobalKeyEvent):
    // its bindings asked in the preview, then in the plain pass - whether one of them took it
    private static boolean press(GFormController controller, Element target, int keyCode) {
        return press(controller, target, keyCode, false);
    }
    // ... with Alt held
    private static boolean press(GFormController controller, Element target, int keyCode, boolean alt) {
        NativeEvent key = Document.get().createKeyDownEvent(false, alt, false, false, keyCode);
        target.dispatchEvent(key);
        EventHandler handler = new EventHandler(Event.as(key));
        controller.checkKeyEvent(handler, true, false, false);
        if (!handler.consumed)
            controller.checkKeyEvent(handler, false, false, false);
        return handler.consumed;
    }
    // ... and whether the editor in a host shows the mark of a pressed key (ActionOrPropertyPanelValue.onBinding), and
    // the mark taken off
    private static native boolean pressed(Element host) /*-{
        return host.querySelector('.panel-renderer-value-binding') != null;
    }-*/;
    private static native void unmark(Element host) /*-{
        var marked = host.querySelector('.panel-renderer-value-binding');
        if (marked)
            marked.classList.remove('panel-renderer-value-binding');
    }-*/;

    // the platform's filter panel - FILTERS(items) the platform's, its toolbar showing the filters - makes a fixed row
    // of each FILTER the design declares: of two FILTERs moved into a react container, the one given custom = NULL in a
    // view of its own, which the container places, and the one React draws placed nowhere - React draws it, stating it
    // through the panel (GReactFormData.FilterPart), the one writer of the group's list: applied at once, and no
    // row of the panel's own shows it again
    public void testAFilterReactDrawsOverThePlatformsPanelIsItsRow() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();

        assertNull(controller.getFormLayout().getBaseComponentViews().get(filters.drawn));
        assertNotNull(controller.getFormLayout().getBaseComponentViews().get(filters.placed));
        filters.change(controller, "price", 5.0);
        assertTrue(filters.filters(controller, filters.price));
        assertNull(filters.panelCondition(controller));
    }

    // ... a value it states that is NULL - a two-state LOGICAL's false, which the view's value converts to - is a
    // condition comparing with NULL, as the panel takes one from a list the server reports, not dropped as a cleared
    // row's value is
    public void testAFilterReactDrawsOverThePlatformsPanelStatesANullValue() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        filters.model(controller).changeFilter(filters.drawn, filters.condition(null));
        assertTrue(filters.filters(controller, filters.price));
    }

    // ... and the panel's reset takes off the NULL a fixed row has - one React states, and one of the platform's row a list
    // the server reports has -, as a row's own clearing does: no apply after it has them again
    public void testThePlatformsPanelsResetTakesOffTheNullsOfItsFixedRows() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        filters.report(controller, new GPropertyFilter(new GFilter(filters.quantity), filters.group, GGroupObjectValue.EMPTY, null, false, GCompare.EQUALS, true));
        filters.model(controller).changeFilter(filters.drawn, filters.condition(null));
        assertTrue(filters.filters(controller, filters.quantity));
        panel.resetConditions();
        panel.applyConditions();
        assertFalse(filters.filters(controller, filters.price));
        assertFalse(filters.filters(controller, filters.quantity));
    }

    // ... and from a list the server reports each fixed row - a FILTER's, the one React draws too - takes the first
    // condition on its column, as a FILTER shows its condition where a view draws the conditions
    // (GUserFiltersController.getSlotEntry): a second on the column is a row of the panel's own, the rows of the rest
    // in their order
    public void testAFixedRowTakesTheFirstConditionOnItsColumn() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        filters.report(controller, new GPropertyFilter(new GFilter(filters.price), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(1), GCompare.GREATER),
                new GPropertyFilter(new GFilter(filters.price), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.LESS),
                new GPropertyFilter(new GFilter(filters.quantity), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS));
        assertEquals(GCompare.GREATER, filters.slot(controller, filters.drawn).compare);
        assertEquals(GCompare.EQUALS, filters.slot(controller, filters.placed).compare);
        assertNotNull(filters.panelCondition(controller)); // price < 5, a row of its own
        filters.report(controller, new GPropertyFilter(new GFilter(filters.price), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.LESS));
        assertEquals(GCompare.LESS, filters.slot(controller, filters.drawn).compare);
        assertNull(filters.slot(controller, filters.placed));
        assertNull(filters.panelCondition(controller));
    }

    // ... its FILTERS box removed from the design too, where the panel shows none of the conditions
    public void testAFilterReactDrawsOverAPanelWithNoFiltersBoxIsItsRow() {
        FiltersForm filters = new FiltersForm(false);
        GFormController controller = filters.controller();

        filters.change(controller, "price", 5.0);
        assertTrue(filters.filters(controller, filters.price));
    }

    // ... where its fixed rows take their conditions from a list the server reports all the same - the one React draws,
    // a view showing it, and the platform's placed one -, while the panel takes none of the rest, having nowhere to
    // show them: each the first on its property, or none
    public void testAPanelWithNoFiltersBoxsFixedRowsTakeTheServersList() {
        FiltersForm filters = new FiltersForm(false);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        filters.report(controller, new GPropertyFilter(new GFilter(filters.price), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.GREATER),
                new GPropertyFilter(new GFilter(filters.quantity), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.EQUALS));
        assertEquals(GCompare.GREATER, filters.slot(controller, filters.drawn).compare);
        assertEquals(GCompare.EQUALS, filters.slot(controller, filters.placed).compare);
        filters.report(controller);
        assertNull(filters.slot(controller, filters.drawn));
        assertNull(filters.slot(controller, filters.placed));
    }

    // ... and a condition of the list all the same: a row of the platform's before it, a condition following, is not
    // the last one, the junction between them a real one (the design declaring the platform's filter first); with no
    // condition after it, it is: a junction joins a condition to the next active one of its group
    public void testAPlatformRowBeforeAFilterReactDrawsIsNotTheLast() {
        FiltersForm filters = new FiltersForm(true);
        Collections.reverse(filters.group.grid.filters);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        assertTrue(isLast(panelRow(panel, filters.placed)));
        filters.change(controller, "price", 5.0);
        assertFalse(isLast(panelRow(panel, filters.placed)));
        assertTrue(filters.model(controller).isLast(filters.model(controller).getSlotEntry(filters.drawn)));
    }

    // a FILTER's condition taken off - its row emptied -, the next condition on its column takes its row at once: a row
    // of the box's no more, its condition and its place in the list kept, the list sent
    public void testTheNextConditionOnAFiltersColumnTakesItsRowOnceItsOwnIsOff() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.report(controller, filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS),
                filters.condition(filters.quantity, PValue.getPValue(1), GCompare.GREATER));
        assertEquals(1, freeRows(panel).size()); // the second on quantity, a row of the box's

        changeRowValue(panelRow(panel, filters.placed), null);
        assertTrue(freeRows(panel).isEmpty());
        GPropertyFilter shown = rowCondition(panelRow(panel, filters.placed));
        assertEquals(GCompare.GREATER, shown.compare);
        assertValue(1, shown.value.value);
        assertEquals(Collections.singletonList(filters.quantity), sentProperties(controller, filters));
        assertEquals(GCompare.GREATER, filters.first(controller, filters.quantity).compare);
    }

    // the list is sent in its own order - a FILTER's condition where it stands -, not the FILTERs' first: a condition
    // joined by OR to the one after it stays joined to it
    public void testTheListIsSentInItsOwnOrder() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        GPropertyFilter amount = new GPropertyFilter(new GFilter(filters.amount), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(50), false, GCompare.EQUALS, false);
        filters.report(controller, amount, filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS));

        changeRowValue(panelRow(panel, filters.placed), PValue.getPValue(4));
        assertEquals(Arrays.asList(filters.amount, filters.quantity), sentProperties(controller, filters));
        assertFalse(filters.first(controller, filters.amount).junction);
    }

    // with no FILTERS box the conditions no FILTER shows stay in the list all the same: a FILTER's value is sent with
    // them, none lost
    public void testAPanelWithNoFiltersBoxKeepsTheConditionsItDoesNotShow() {
        FiltersForm filters = new FiltersForm(false);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.report(controller, filters.condition(filters.amount, PValue.getPValue(50), GCompare.EQUALS),
                filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS));

        changeRowValue(panelRow(panel, filters.placed), PValue.getPValue(4));
        assertEquals(Arrays.asList(filters.amount, filters.quantity), sentProperties(controller, filters));
    }

    // ... and in the panel's manual apply mode - its controls shown - a change waits for the panel's apply, as its own
    // rows' do: the row holds it, the form's list stays as it was, the apply sends it
    public void testAFilterReactDrawsWaitsForThePanelsApplyInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);

            filters.change(controller, "price", 5.0);
            assertFalse(filters.slot(controller, filters.drawn).nullValue());
            assertFalse(filters.filters(controller, filters.price));
            panel.applyConditions();
            assertTrue(filters.filters(controller, filters.price));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and its junction (`or`), which its part states as its comparison and negation, is the junction of the panel's
    // row
    public void testAFilterReactDrawsOverThePlatformsPanelStatesItsJunction() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();

        filters.change(controller, "price", 5.0, "{\"or\": true}");
        assertFalse(filters.first(controller, filters.price).junction);
        filters.change(controller, "price", 6.0, "{}");
        assertFalse(filters.first(controller, filters.price).junction); // kept
    }

    // F3 over the platform's panel on a column whose first row is of a FILTER React draws: that row takes the cell's
    // value, as the first row of a column does - a FILTER being a user filter given in advance -, its comparison
    // kept, applied as the panel applies a row - at once -, with no row of the panel's own added; React draws it, so
    // there is no editor to start. Where the panel applies by hand - F3 showing its controls, hidden before -, it waits
    // for the apply, the FILTER's part shown it
    public void testF3OverThePanelPutsTheCellsValueIntoTheRowOfAFilterReactDraws() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        try {
            for (boolean byHand : new boolean[]{false, true}) {
                MainFrame.userFiltersManualApplyMode = byHand;
                FiltersForm filters = new FiltersForm(true);
                filters.deliver(true);
                GFormController controller = filters.controller();
                GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
                filters.change(controller, "price", 3.0, "{\"compare\": \">\"}"); // the controls hidden: applied at once
                assertValue(3, filters.first(controller, filters.price).value.value);

                panel.setControlsVisible(true);        // the controls shown first, as the table's F3 does,
                panel.addCondition(null, false, true); // ... then F3, on the current row - its price, the first column
                assertNull(filters.panelCondition(controller));
                assertEquals(5.0, filterValue(filters.view(controller), "price"), 0);
                assertEquals(GCompare.GREATER, filters.slot(controller, filters.drawn).compare);
                assertValue(byHand ? 3 : 5, filters.first(controller, filters.price).value.value);
                panel.applyConditions();
                assertValue(5, filters.first(controller, filters.price).value.value);
                assertEquals(GCompare.GREATER, filters.first(controller, filters.price).compare);
            }
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and a new row on the column of a FILTER React draws showing no condition would be its - drawn by React, with
    // no editor here -: Alt+F3 and the controls' add put the cell's value into it, written as F3 writes it, and a key
    // typed in the column starts nothing
    public void testANewRowOnTheColumnOfAnEmptyFilterReactDrawsIsItsValue() {
        FiltersForm filters = new FiltersForm(true);
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        panel.quickEditFilter(null, filters.price, GGroupObjectValue.EMPTY); // typing
        assertNull(filters.slot(controller, filters.drawn));
        assertTrue(freeRows(panel).isEmpty());
        panel.addCondition(null, true, false); // Alt+F3: the reset, then the current row's price
        assertValue(5, filters.first(controller, filters.price).value.value);
        panel.resetConditions();
        panel.addCondition(); // the controls' add
        assertValue(5, filters.first(controller, filters.price).value.value);
        assertTrue(freeRows(panel).isEmpty());
    }

    // ... and F3 on an empty cell into a FILTER React draws: no value, so its condition is taken off - as the
    // platform's row of a FILTER, which allows no NULL, takes none -, not one comparing with NULL stated; what it
    // remembers stays
    public void testF3OnAnEmptyCellTakesTheConditionOfAFilterReactDrawsOff() {
        FiltersForm filters = new FiltersForm(true);
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.change(controller, "price", 3.0, "{\"compare\": \">\"}");
        assertTrue(filters.filters(controller, filters.price));
        GFormChanges empty = new GFormChanges(); // the current row's price NULL
        NativeHashMap<GGroupObjectValue, PValue> prices = new NativeHashMap<>();
        prices.put(new GGroupObjectValue(filters.group.ID, 1), null);
        empty.properties.put(filters.price, prices);
        controller.applyRemoteChanges(empty, 2);

        panel.addCondition(null, false, true); // F3
        assertFalse(filters.filters(controller, filters.price));
        assertEquals(GCompare.GREATER, filters.model(controller).getSlotEntry(filters.drawn).condition.compare);
    }

    // ... and where no row is current - an empty grid -, F3 has no value to put into it, and no editor to type one in:
    // the FILTER's condition stays
    public void testF3OverThePanelOnNoRowLeavesTheRowOfAFilterReactDraws() {
        FiltersForm filters = new FiltersForm(true);
        filters.deliver(false);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.change(controller, "price", 3.0, "{\"compare\": \">\"}");

        panel.addCondition(null, false, true); // F3
        assertValue(3, filters.first(controller, filters.price).value.value);
        assertEquals(GCompare.GREATER, filters.first(controller, filters.price).compare);
    }

    // A REACT VIEW'S CONTROLLER NAMES THE FORM'S as `form` - the object the classic surfaces are handed: the server
    // calls, the editing a view declares, the batch - and carries none of the form's verbs itself; the form's batch is
    // the form's, as a view's is
    public void testAViewsControllerNamesTheFormsController() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        JavaScriptObject board = reactController(controller.getFormLayout().getContainerView(filters.board));

        assertTrue(field(board, "form") == controller.controller);
        for (String verb : new String[]{"exec", "eval", "evalAction", "change", "startEditing", "stopEditing", "isEditing"}) {
            assertTrue(verb, own(controller.controller, verb));
            assertFalse(verb, own(board, verb));
        }
        boolean[] batching = {false};
        batch(controller.controller, () -> batching[0] = controller.isBatching());
        assertTrue(batching[0]);
    }

    // CONTROLLER.FORM over the rows the platform draws: the current object it chooses is the form's current one at
    // once - the grid names it, so what the form asks next is of its row, before the server answers and the grid shows
    // it -, and the sortings and the update mode it changes are the form's, which the platform's grid and toolbar are
    // told of
    public void testTheFormsControllerChoosesARowThePlatformDraws() {
        GFormController controller = manualUpdateGrid();
        GGroupObject group = controller.getForm().groupObjects.get(0);
        GPropertyDraw price = controller.getForm().propertyDraws.get(0);
        GGroupObjectValue two = new GGroupObjectValue(10, 2);

        call(controller.controller, "changeObject", "items", objects(two)); // what a view has of a row it does not draw
        assertEquals(two, group.getRowKey(controller.getFullCurrentKey(price, GGroupObjectValue.EMPTY)));
        call(controller.controller, "changeOrders", "items", parse("[{\"property\": \"price\", \"desc\": true}]"));
        assertEquals(Boolean.FALSE, controller.getUserOrdersController(group).getDirection(new Column(price, GGroupObjectValue.EMPTY)));
        call(controller.controller, "changeManual", "items", true);
        assertTrue(controller.isManualUpdate(group));
    }

    // ... and over a table's user filters the platform draws - its panel and its input, a view drawing a FILTER over
    // them -: the controls shown as the toolbar's button shows them, the apply with them - the manual apply mode -; the
    // conditions stated by the table's name and a FILTER's by its property's, each waiting for the apply, which sends
    // them; the reset an empty list, sent at once; the add a new row of the panel's own with the value of the cell the
    // rows are on, prepared, not sent; the controls hidden again
    public void testTheFormsControllerWorksTheUserFiltersThePlatformDraws() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            filters.plainFirst();
            filters.deliver(true);
            GFormController controller = filters.controller();
            JavaScriptObject form = controller.controller;
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            call(form, "changeFilterControlsVisible", "items", true);
            assertTrue(panel.isControlsVisible());

            call(form, "changeFilters", "items", parse("{\"property\": \"price\", \"compare\": \">\", \"value\": 6}"));
            call(form, "changeFilter", "items.quantity", 4.0);
            assertValue(4, filters.slot(controller, filters.placed).value.value);
            assertFalse(filters.filters(controller, filters.price)); // waiting for the apply
            call(form, "applyFilters", "items");
            assertEquals(GCompare.GREATER, filters.first(controller, filters.price).compare);
            assertValue(4, filters.first(controller, filters.quantity).value.value);

            call(form, "resetFilters", "items");
            assertTrue(filters.sent(controller).isEmpty());
            call(form, "addFilter", "items");
            List<GFilterConditionView> rows = freeRows(panel);
            assertEquals(1, rows.size());
            assertSame(filters.amount, rowCondition(rows.get(0)).column.property);
            assertValue(50, rowCondition(rows.get(0)).value.value);
            assertTrue(filters.sent(controller).isEmpty());
            call(form, "changeFilterControlsVisible", "items", false);
            assertFalse(panel.isControlsVisible());
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // the FILTER of a property of a group in PANEL view - which has no table and shows no user filters -: the group's
    // user filters are none (GUserFiltersController.NONE), a list the server reports for the group taken all the same,
    // as one the form sends
    public void testAPanelGroupsFilterIsToldOfItsUserFilters() {
        GForm form = form("panelFilter");
        GGroupObject group = new GGroupObject();
        group.ID = 10; group.nativeSID = "g10"; group.sID = "item"; group.viewType = GClassViewType.PANEL;
        group.objects.add(new GObject(group, "item", 10, "item", GIntegerType.instance));
        form.groupObjects.add(group);
        GGrid grid = new GGrid(); // its grid is in the design all the same, its FILTERS box and its FILTERs in it
        grid.ID = 11; grid.nativeSID = "c11"; grid.sID = "GRID(item)"; grid.groupObject = group;
        grid.filtersContainer = container(14, "FILTERS(item)", null);
        group.grid = grid;
        GPropertyDraw name = column(form, 20, "name", group);
        name.isList = false;
        filterIn(21, name, grid.filtersContainer, grid);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        GFormController controller = new GFormController(null, null, formContainer(), form, false, "panelFilter", 0, null);

        GFormChanges changes = new GFormChanges();
        ArrayList<GPropertyFilterDTO> filters = new ArrayList<>();
        filters.add(new GPropertyFilter(new GFilter(name), group, GGroupObjectValue.EMPTY, PValue.getPValue(5), GCompare.EQUALS).getFilterDTO());
        changes.userFilters.put(group, filters);
        changes.needConfirm = true; // what the form takes after the user filters: the rest of the delta
        controller.applyRemoteChanges(changes, 1);
        assertTrue(controller.needConfirm());
        controller.changeFilters(Collections.singletonList(group), new ArrayList<>()); // ... and a list the form sends
    }

    // a fixed row of the platform's panel takes a condition from a list the server reports with its comparison shown:
    // in the label it shows with its controls hidden, and as the comparison its value is edited by, as when the user
    // chooses it in the row - the label and the editor kept the comparison the row had before
    public void testAFixedRowShowsTheComparisonOfAConditionItTakes() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        filters.report(controller, new GPropertyFilter(new GFilter(filters.quantity), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), GCompare.GREATER));
        GFilterConditionView row = panelRow(panel, filters.placed);
        assertEquals(">", compareLabel(row).getText());
        assertEquals(GCompare.GREATER, editorCompare(row));
    }

    // a fixed row of the panel takes a negated condition from a list the server reports with its negation shown in the
    // comparison's selector, which its controls show, too - the selector kept the negation it had
    public void testAFixedRowShowsTheNegationOfAConditionItTakes() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        filters.report(controller, new GPropertyFilter(new GFilter(filters.quantity), filters.group, GGroupObjectValue.EMPTY, PValue.getPValue(2), true, GCompare.GREATER, true));
        panel.setControlsVisible(true);
        assertEquals("!>", compareSelector(panelRow(panel, filters.placed)).getElement().getInnerText());
    }

    // a fixed row of the panel - a FILTER's -, its controls shown, keeps its property, the design's: its caption shown
    // in place of the choice of another, which it offered
    public void testAFixedRowKeepsItsPropertyWithItsControlsShown() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        panel.setControlsVisible(true);
        GFilterConditionView row = panelRow(panel, filters.placed);
        assertTrue(compareSelector(row).isVisible());
        assertFalse(propertySelector(row).isVisible());
    }

    // a row of the platform's panel takes Enter in its value cell alone, its view binding it: in another panel cell of
    // its group - a panel property's - the key is that cell's, which the panel took, applying its conditions
    public void testAPanelRowTakesEnterInItsValueCellAlone() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        assertEnterInItsValueCellAlone(filters, controller, panelRow(panel, filters.placed));
    }
    // a value prepared in quantity's row, Enter pressed in another panel cell of its group, then in the row's value
    // cell: the row's condition stated by the second alone
    private static void assertEnterInItsValueCellAlone(FiltersForm filters, GFormController controller, GFilterConditionView view) {
        Label cell = new Label(); // another panel cell of the group
        GFormController.setBindingGroupObject(cell, filters.group);
        RootPanel.get().add(view); // on the page: a binding holds while its widget is shown
        RootPanel.get().add(cell);
        try {
            filters.prepare(controller, filters.placed, PValue.getPValue(3));
            assertFalse(enter(controller, cell.getElement()));
            assertFalse(filters.filters(controller, filters.quantity));
            assertTrue(enter(controller, valueCell(view).getElement()));
            assertTrue(filters.filters(controller, filters.quantity));
        } finally {
            RootPanel.get().remove(cell);
            RootPanel.get().remove(view);
        }
    }

    // ... and in the value cell a property changed in the row builds anew: the cell it replaced took its Enter away,
    // and the new one was given none
    public void testAPanelRowTakesEnterInItsRebuiltValueCell() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        GFilterConditionView view = panelRow(panel, filters.placed);
        rebuildValueCell(view);
        assertEnterInItsValueCellAlone(filters, controller, view);
    }

    // a fixed row of the panel in a container that aligns captions - its FILTER standing outside the FILTERS box -
    // is hidden with its caption, a widget apart from it (GFilterConditionView.initView): its SHOWIF hid the row alone
    public void testAFixedRowsAlignedCaptionIsHiddenWithIt() {
        FiltersForm filters = new FiltersForm(true);
        filters.filterAligned();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        GFilterConditionView view = panelRow(panel, filters.outside);
        Widget caption = rowCaption(view);
        assertFalse(view.getElement().isOrHasChild(caption.getElement()));

        GFormChanges changes = new GFormChanges();
        NativeHashMap<GGroupObjectValue, PValue> hidden = new NativeHashMap<>();
        hidden.put(GGroupObjectValue.EMPTY, PValue.getPValue(true));
        changes.properties.put(filters.outside.showIfReader, hidden);
        controller.applyRemoteChanges(changes, 1);
        assertFalse(view.isVisible());
        assertFalse(caption.isVisible());
    }

    // ===== THE PLATFORM'S FILTER PANEL AS IT IS: what its rows and its input do, pinned before the panel becomes a
    // view of the table's user filters (the one-owner model: agg handoff/react-common/filters-one-owner)

    // F3 on a column no row is on: a new row of the panel's own takes the cell's value - prepared, not sent -, its
    // apply button lit: a commit of the value, or the next apply of any row, sends it
    public void testF3PreparesTheCellsValueInANewRow() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        panel.addCondition(GKeyStroke.createAddUserFilterKeyEvent(), false, true); // F3
        List<GFilterConditionView> rows = freeRows(panel);
        assertEquals(1, rows.size());
        assertSame(filters.amount, rowCondition(rows.get(0)).column.property);
        assertValue(50, rowCondition(rows.get(0)).value.value);
        assertTrue(filters.sent(controller).isEmpty());
        assertFalse(applied(rows.get(0)));
        panel.applyConditions();
        assertValue(50, filters.first(controller, filters.amount).value.value);
    }

    // ... on a column a row of the panel's own is on: that row - the first on the column - takes it, none added
    public void testF3PutsTheCellsValueIntoTheFirstRowOnItsColumn() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(1), GCompare.GREATER));
        panel.applyConditions();

        panel.addCondition(GKeyStroke.createAddUserFilterKeyEvent(), false, true); // F3
        List<GFilterConditionView> rows = freeRows(panel);
        assertEquals(1, rows.size());
        assertValue(50, rowCondition(rows.get(0)).value.value);
        assertEquals(GCompare.GREATER, rowCondition(rows.get(0)).compare); // its comparison kept
        assertValue(1, filters.first(controller, filters.amount).value.value); // not sent
    }

    // ... on the column of a FILTER the platform draws: its fixed row takes it, prepared as a row of the panel's own is
    public void testF3PutsTheCellsValueIntoAFixedRow() {
        FiltersForm filters = new FiltersForm(true);
        filters.quantityFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        panel.addCondition(GKeyStroke.createAddUserFilterKeyEvent(), false, true); // F3
        assertValue(2, rowCondition(panelRow(panel, filters.placed)).value.value);
        assertTrue(freeRows(panel).isEmpty());
        assertTrue(filters.sent(controller).isEmpty());
    }

    // Alt+F3: every condition off, sent at once, and a new row prepared with the cell's value - the only one
    public void testAltF3SendsTheResetAndPreparesANewRow() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.quantity, PValue.getPValue(1), GCompare.EQUALS));
        panel.applyConditions();
        assertTrue(filters.filters(controller, filters.quantity));

        panel.addCondition(GKeyStroke.createAddUserFilterKeyEvent(), true, false); // Alt+F3
        assertTrue(filters.sent(controller).isEmpty());
        List<GFilterConditionView> rows = freeRows(panel);
        assertEquals(1, rows.size());
        assertValue(50, rowCondition(rows.get(0)).value.value);
    }

    // typing in a column: its first row, or a new one, takes the cell's value as F3's does - the key starting the
    // editor -, prepared
    public void testTypingInAColumnPreparesARow() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        panel.quickEditFilter(GKeyStroke.createAddUserFilterKeyEvent(), filters.amount, GGroupObjectValue.EMPTY);
        List<GFilterConditionView> rows = freeRows(panel);
        assertEquals(1, rows.size());
        assertValue(50, rowCondition(rows.get(0)).value.value);
        assertTrue(filters.sent(controller).isEmpty());
        panel.quickEditFilter(GKeyStroke.createAddUserFilterKeyEvent(), filters.amount, GGroupObjectValue.EMPTY);
        assertEquals(1, freeRows(panel).size());
    }

    // the controls' add: a new row on the current column every time, with the cell's value, prepared
    public void testTheControlsAddPreparesANewRowEveryTime() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        panel.addCondition();
        panel.addCondition();
        List<GFilterConditionView> rows = freeRows(panel);
        assertEquals(2, rows.size());
        assertValue(50, rowCondition(rows.get(1)).value.value);
        assertTrue(filters.sent(controller).isEmpty());
    }

    // a value committed in a row - its cell's editor reporting it - is sent at once, in the list of every row applied
    // (a value, or NULL allowed), in the list's order: the FILTERs' places first, as the design declares them, then the
    // rows added
    public void testARowsValueIsSentAtOnceWithTheOtherRows() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.amount, null, GCompare.EQUALS));
        changeRowValue(panelRow(panel, filters.placed), PValue.getPValue(3));
        assertEquals(Arrays.asList(filters.quantity, filters.amount), sentProperties(controller, filters)); // the amount row allows NULL

        changeRowValue(freeRows(panel).get(0), PValue.getPValue(7));
        assertValue(7, filters.first(controller, filters.amount).value.value);
        assertValue(3, filters.first(controller, filters.quantity).value.value);
    }

    // ... a comparison chosen in it, its negation, its junction, NULL allowed - each sent at once
    public void testARowsSelectorsSendAtOnce() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(5), GCompare.EQUALS));
        GFilterConditionView row = freeRows(panel).get(0);

        ((GFilterCompareSelector) compareSelector(row)).valueChanged(GCompare.GREATER);
        assertEquals(GCompare.GREATER, filters.first(controller, filters.amount).compare);
        ((GFilterCompareSelector) compareSelector(row)).negationChanged(true);
        assertTrue(filters.first(controller, filters.amount).negation);
        junctionButton(row).getClickHandler().onClick(null);
        assertFalse(filters.first(controller, filters.amount).junction);
        changeRowValue(row, null); // emptied: NULL allowed, a free row's own default - "is empty"
        assertTrue(filters.first(controller, filters.amount).nullValue());
        ((GFilterCompareSelector) compareSelector(row)).allowNullChanged(false);
        assertFalse(filters.filters(controller, filters.amount)); // ... not allowed: sent no more, the row stays
        assertEquals(1, freeRows(panel).size());
    }

    // another property chosen in a row the panel adds by hand only lights its apply button, in either mode: the row's
    // value is to be entered anew, and the form's list keeps the condition it sent before
    public void testAnotherPropertyChosenInARowIsNotSent() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        try {
            for (boolean byHand : new boolean[]{false, true}) {
                MainFrame.userFiltersManualApplyMode = byHand;
                FiltersForm filters = new FiltersForm(true);
                filters.noFilters(); // no FILTER on either property: a slot would show the condition on its own
                filters.deliver(false);
                GFormController controller = filters.controller();
                GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
                filters.model(controller).add(filters.condition(filters.quantity, PValue.getPValue(5), GCompare.EQUALS));
                panel.setControlsVisible(true);
                panel.applyConditions();
                GFilterConditionView row = freeRows(panel).get(0);
                GToolbarButton apply = applyButton(filterControls(controller, filters));
                assertFalse(apply.getElement().hasClassName("active"));

                ((GFilterOptionSelector<Column>) propertySelector(row)).valueChanged(new Column(filters.price, GGroupObjectValue.EMPTY));
                assertSame(filters.price, rowCondition(row).column.property);
                assertValue(5, filters.first(controller, filters.quantity).value.value);
                assertFalse(filters.filters(controller, filters.price));
                assertTrue(apply.isEnabled());
                assertTrue(apply.getElement().hasClassName("active"));
            }
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // the server's list in another order: the box's rows follow it, laid out in its order
    public void testTheBoxsRowsFollowTheOrderOfTheList() {
        FiltersForm filters = new FiltersForm(true);
        filters.noFilters();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        GPropertyFilter price = filters.condition(filters.price, PValue.getPValue(5), GCompare.EQUALS);
        GPropertyFilter quantity = filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS);
        filters.report(controller, price, quantity);
        filters.report(controller, quantity, price);
        List<GPropertyDraw> rows = new ArrayList<>(), laidOut = new ArrayList<>();
        for (GFilterConditionView row : freeRows(panel))
            rows.add(rowCondition(row).column.property);
        for (GComponent child : laidOut(controller.getFormLayout().getContainerView(filters.group.grid.filtersContainer)))
            laidOut.add(((GFilter) child).property);
        assertEquals(Arrays.asList(filters.quantity, filters.price), rows);
        assertEquals(rows, laidOut);
    }

    // F3 on an empty cell into a FILTER's row showing a condition: no value, so no condition - the row empties, a
    // FILTER's row still, not one of the box's; prepared, nothing sent
    public void testAnEmptyCellsValuePreparedInAFiltersRowEmptiesIt() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.report(controller, filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS));
        filters.prepare(controller, filters.placed, null);
        assertTrue(freeRows(panel).isEmpty());
        assertTrue(rowCondition(panelRow(panel, filters.placed)).nullValue());
        assertTrue(filters.filters(controller, filters.quantity));
    }

    // CASE 7: a FILTER the platform draws over the conditions a React view draws - placed by the view (custom = NULL),
    // or standing outside React - is a row of the table's user filters as any FILTER's, drawn by the platform's rows of
    // the FILTERs beside the view's input: a value committed in it sent at once, a condition the view states shown in
    // it, the view's taking them off emptying it
    public void testAFilterThePlatformDrawsOverAViewsConditionsIsItsRow() {
        FiltersForm filters = new FiltersForm(true);
        filters.boxInBoard();
        filters.filterAligned();
        GFormController controller = filters.controller();
        GFilterInputController input = (GFilterInputController) userFiltersController(controller, filters.group);
        GFilterConditionView placed = panelRow(input, filters.placed), outside = panelRow(input, filters.outside);
        assertNotNull(placed);
        assertNotNull(outside);
        assertNotNull(controller.getFormLayout().getBaseComponentViews().get(filters.outside));

        changeRowValue(placed, PValue.getPValue(3));
        assertValue(3, filters.first(controller, filters.quantity).value.value);
        changeFilters(reactController(filters.view(controller)), "{\"property\": \"quantity\", \"value\": 4}");
        assertValue(4, rowCondition(placed).value.value);
        changeFilters(reactController(filters.view(controller)), "[]");
        assertTrue(rowCondition(placed).nullValue());
        assertTrue(filters.sent(controller).isEmpty());
    }

    // ... on its property's own column: a property grouped in COLUMNS first - the column a new condition starts on,
    // one of its - gives the FILTER of a property not grouped in columns none of its keys, so a condition the view
    // states on that property is shown in the FILTER's row
    public void testAFilterThePlatformDrawsIsOnItsOwnPropertysColumn() {
        FiltersForm filters = new FiltersForm(true);
        filters.boxInBoard();
        filters.inColumnsFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GFilterInputController input = (GFilterInputController) userFiltersController(controller, filters.group);
        GFilterConditionView placed = panelRow(input, filters.placed);
        changeFilters(reactController(filters.view(controller)), "{\"property\": \"quantity\", \"value\": 4}");
        assertValue(4, rowCondition(placed).value.value);
    }

    // the form's state says the live HEADER caption of a property's FILTER, whoever draws the property, falling back
    // to its design caption where none is set
    public void testTheStateSaysTheHeaderCaptionOfAFilter() {
        for (boolean react : new boolean[] {true, false}) {
            FiltersForm filters = new FiltersForm(true);
            filters.form.sessionID = "stateFilterHeader" + react;
            filters.price.caption = "Price";
            filters.price.hasDynamicCaption = true;
            attributeReaders(filters.price, filters.group.ID);
            if (!react)
                filters.platformRows();
            filters.deliver(true);
            GFormController controller = filters.controller();
            JavaScriptObject before = field(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "filter"), "price");
            assertEquals("\"Price\"", jsonStringify(field(before, "caption")));

            GFormChanges header = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> captions = new NativeHashMap<>();
            captions.put(GGroupObjectValue.EMPTY, PValue.getPValue("  Live price  "));
            header.properties.put(filters.price.captionReader, captions);
            controller.applyRemoteChanges(header, 2);

            JavaScriptObject after = field(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "filter"), "price");
            assertEquals("\"Live price\"", jsonStringify(field(after, "caption")));
        }
    }

    // ... and of a property grouped in COLUMNS, its slot's column's caption - the HEADER of that column, the property's
    // name on the form where that is empty -, and the design's where the slot is on the EMPTY key, the current objects of
    // its column groups, no column of the table
    public void testTheStateSaysTheColumnsCaptionOfAFilterOfAPropertyInColumns() {
        for (boolean react : new boolean[] {true, false}) {
            FiltersForm filters = new FiltersForm(true);
            filters.form.sessionID = "stateFilterColumnCaption" + react;
            filters.inColumnsFirst();
            filters.perKind.caption = "Per kind";
            filters.perKind.cellType = filters.perKind.valueType;
            filters.perKind.hasDynamicCaption = true;
            attributeReaders(filters.perKind, filters.group.ID);
            filterIn(31, filters.perKind, filters.form.mainContainer, filters.group.grid);
            if (!react)
                filters.platformRows();
            filters.deliver(true);
            GFormController controller = filters.controller();

            GGroupObjectValue kind1 = new GGroupObjectValue(filters.kinds.ID, 1), kind2 = new GGroupObjectValue(filters.kinds.ID, 2);
            GFormChanges header = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> captions = new NativeHashMap<>();
            captions.put(kind1, PValue.getPValue("  Kind 1  "));
            captions.put(kind2, PValue.getPValue("  Kind 2  "));
            header.properties.put(filters.perKind.captionReader, captions);
            controller.applyRemoteChanges(header, 2);

            JavaScriptObject perKind = field(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "filter"), "perKind");
            assertEquals("\"Kind 1\"", jsonStringify(field(perKind, "caption")));

            // an empty HEADER of the slot's column, its neighbour's value notwithstanding
            GFormChanges cleared = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> partly = new NativeHashMap<>();
            partly.put(kind1, null);
            partly.put(kind2, PValue.getPValue("  Kind 2  "));
            cleared.properties.put(filters.perKind.captionReader, partly);
            controller.applyRemoteChanges(cleared, 3);
            perKind = field(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "filter"), "perKind");
            assertEquals("\"perKind\"", jsonStringify(field(perKind, "caption")));
        }

        // when the slot is on the EMPTY column key, its caption falls back to the design caption
        FiltersForm empty = new FiltersForm(true);
        empty.form.sessionID = "stateFilterEmptyColumnCaption";
        empty.inColumns(false);
        empty.perKind.caption = "Per kind";
        filterIn(31, empty.perKind, empty.form.mainContainer, empty.group.grid);
        empty.deliver(true);
        GFormController controller = empty.controller();
        empty.deliverColumns(controller);
        JavaScriptObject perKind = field(field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "filter"), "perKind");
        assertEquals("\"Per kind\"", jsonStringify(field(perKind, "caption")));
    }

    // a property's FILTER drawn by React over a platform-drawn grid follows its property's HEADER across the three
    // filter-input shapes: FILTERS box drawn by React, FILTERS box drawn by the platform, and no filter input (box
    // absent and showFilters off); an echoed caption and an empty delta keep `filter` identical, a condition change
    // keeps the live caption, and an empty HEADER gives the property's name on the form
    public void testAReactFilterOverAPlatformGridTracksHeaderAcrossBoxVariants() {
        // {reactBox, filtersBoxInDesign, showFilters}
        boolean[][] variants = {
                {true, false, true},   // FILTERS box drawn by React (ReactFilterInputController)
                {false, true, true},   // FILTERS box drawn by the platform (GPlatformFilterInputController)
                {false, false, false}, // no filter input: box absent and showFilters off
        };
        for (int v = 0; v < variants.length; v++) {
            boolean reactBox = variants[v][0], filtersBox = variants[v][1], showFilters = variants[v][2];
            String label = "variant " + v + " (reactBox=" + reactBox + ", filtersBox=" + filtersBox + ", showFilters=" + showFilters + ")";
            FiltersForm filters = new FiltersForm(filtersBox);
            filters.form.sessionID = "reactFilterPlatformGrid" + v;
            filters.platformRows();
            if (reactBox)
                filters.boxInBoard();
            filters.group.grid.toolbar.showFilters = showFilters;
            filters.price.caption = "Price";
            filters.price.hasDynamicCaption = true;
            attributeReaders(filters.price, filters.group.ID);
            filters.deliver(true);
            GFormController controller = filters.controller();
            dispatchApart(controller);

            GFilterInputController input = ((GPlatformTableController<?, ?, ?>) tableController(controller, filters.group.grid)).getFilter();
            if (reactBox)
                assertTrue(label, input != null && !(input instanceof GPlatformFilterInputController));
            else if (showFilters) {
                assertTrue(label, input instanceof GPlatformFilterInputController);
                assertEquals(label, filtersBox, input.hasFiltersContainer());
            } else
                assertNull(label, input);

            JavaScriptObject initial = field(field(published(filters.view(controller)), "items"), "filter");
            assertEquals(label, "\"Price\"", jsonStringify(field(field(initial, "price"), "caption")));

            GFormChanges first = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> captions = new NativeHashMap<>();
            captions.put(GGroupObjectValue.EMPTY, PValue.getPValue("  Live price  "));
            first.properties.put(filters.price.captionReader, captions);
            controller.applyRemoteChanges(first, 2);

            JavaScriptObject updated = field(field(published(filters.view(controller)), "items"), "filter");
            assertNotSame(label, initial, updated);
            assertEquals(label, "\"Price\"", jsonStringify(field(field(initial, "price"), "caption")));
            assertEquals(label, "\"Live price\"", jsonStringify(field(field(updated, "price"), "caption")));

            // echoing the same resolved caption and an empty delta keep `filter` identical
            GFormChanges echo = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> same = new NativeHashMap<>();
            same.put(GGroupObjectValue.EMPTY, PValue.getPValue("Live price"));
            echo.properties.put(filters.price.captionReader, same);
            controller.applyRemoteChanges(echo, 3);
            controller.applyRemoteChanges(new GFormChanges(), 4);
            assertSame(label, updated, field(field(published(filters.view(controller)), "items"), "filter"));

            // a new HEADER rewrites `filter`; changing the condition keeps it; an empty HEADER gives the property's name
            GFormChanges second = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> revised = new NativeHashMap<>();
            revised.put(GGroupObjectValue.EMPTY, PValue.getPValue("Updated price"));
            second.properties.put(filters.price.captionReader, revised);
            controller.applyRemoteChanges(second, 5);
            assertEquals(label, "\"Updated price\"", jsonStringify(field(field(field(field(published(filters.view(controller)), "items"), "filter"), "price"), "caption")));

            filters.change(controller, "price", 42.0);
            assertEquals(label, 42.0, filterValue(filters.view(controller), "price"), 0);
            assertEquals(label, "\"Updated price\"", jsonStringify(field(field(field(field(published(filters.view(controller)), "items"), "filter"), "price"), "caption")));

            GFormChanges cleared = new GFormChanges();
            NativeHashMap<GGroupObjectValue, PValue> none = new NativeHashMap<>();
            none.put(GGroupObjectValue.EMPTY, null);
            cleared.properties.put(filters.price.captionReader, none);
            controller.applyRemoteChanges(cleared, 6);
            assertEquals(label, "\"price\"", jsonStringify(field(field(field(field(published(filters.view(controller)), "items"), "filter"), "price"), "caption")));
        }
    }

    // ... and the state says the column of the FILTER of a property grouped in COLUMNS - its slot's, the one the
    // platform's row of it took, beside the column a new condition starts on: that column where it is the property's
    // own, else '', the current objects of its column groups -, named as a condition's `column` names one, after the
    // FILTER's other fields; the FILTER of any other property says none
    public void testTheStateSaysTheColumnOfAFilterOfAPropertyInColumns() {
        for (boolean first : new boolean[] {true, false}) {
            FiltersForm filters = new FiltersForm(true);
            filters.form.sessionID = "stateFilterColumn" + first;
            if (first) // perKind first in the form: a new condition starts on its first column, of kind 1
                filters.inColumnsFirst();
            else // ... or on price, a column of no COLUMNS
                filters.inColumns(false);
            filterIn(31, filters.perKind, filters.form.mainContainer, filters.group.grid);
            filters.deliver(true);
            GFormController controller = filters.controller();
            JavaScriptObject filter = field(field(field((JavaScriptObject) call(controller.controller, "state"), "groups"), "items"), "filter");
            String perKind = jsonStringify(field(filter, "perKind"));
            assertTrue(perKind, perKind.endsWith(",\"value\":null,\"column\":" + (first ? "1" : "\"\"") + "}"));
            String price = jsonStringify(field(filter, "price"));
            assertTrue(price, price.endsWith(",\"value\":null}"));
        }
    }

    // ... beside a column of another property - a FILTER's beside the column a new condition starts on, a quick filter's
    // beside the current cell's - a property is on that column's key only where both are grouped in the same COLUMNS,
    // else on the column of the current objects of its column groups
    public void testAColumnBesideAnotherPropertysIsItsOnlyInTheSameColumns() {
        GForm form = form("beside");
        GGroupObject d = platformGrid(form, 60, "d"), e = platformGrid(form, 70, "e"), i = platformGrid(form, 80, "i");
        GPropertyDraw byD = column(form, 84, "byD", i), alsoByD = column(form, 85, "alsoByD", i), byE = column(form, 86, "byE", i),
                plain = column(form, 87, "plain", i);
        byD.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        alsoByD.columnGroupObjects = new ArrayList<>(Collections.singletonList(d));
        byE.columnGroupObjects = new ArrayList<>(Collections.singletonList(e));
        GGroupObjectValue d2 = new GGroupObjectValue(60, 2);
        assertEquals(d2, alsoByD.getColumnKeyBeside(byD, d2));
        assertEquals(GGroupObjectValue.EMPTY, byE.getColumnKeyBeside(byD, d2));
        assertEquals(GGroupObjectValue.EMPTY, plain.getColumnKeyBeside(byD, d2));
        assertEquals(GGroupObjectValue.EMPTY, byD.getColumnKeyBeside(plain, GGroupObjectValue.EMPTY));
        assertEquals(GGroupObjectValue.EMPTY, byD.getColumnKeyBeside(null, null));
    }

    // ... hidden by its SHOWIF from the start - the value with the form's first changes, which come before its row is
    // built with them -, its row standing outside React is hidden, over the platform's panel too (one a view places,
    // the view hides by its entry)
    public void testAFiltersRowHiddenFromTheStartIsHidden() {
        for (boolean overAView : new boolean[]{true, false}) {
            FiltersForm filters = new FiltersForm(true);
            if (overAView)
                filters.boxInBoard();
            filters.filterAligned();
            filters.deliver(true);
            filters.hiddenFromTheStart(filters.outside);
            GFormController controller = filters.controller();
            assertFalse(controller.getFormLayout().getBaseComponentViews().get(filters.outside).isVisible());
        }
    }

    // ... in the manual apply mode, the platform's controls shown by the toolbar's button - which shows the row's
    // selectors too -, a value committed in it waits for the apply, as any row's
    public void testAFilterThePlatformDrawsOverAViewWaitsForTheApplyInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            filters.boxInBoard();
            GFormController controller = filters.controller();
            GFilterInputController input = (GFilterInputController) userFiltersController(controller, filters.group);
            GFilterConditionView placed = panelRow(input, filters.placed);
            assertFalse(compareSelector(placed).isVisible());
            input.setControlsVisible(true); // the toolbar's button
            assertTrue(compareSelector(placed).isVisible());
            changeRowValue(placed, PValue.getPValue(3));
            assertFalse(filters.filters(controller, filters.quantity));
            input.applyConditions();
            assertValue(3, filters.first(controller, filters.quantity).value.value);
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and the view's input takes the table's keys: F3 on the FILTER's column puts the cell's value into its row,
    // written at once - a FILTER's value -; Escape in the row's selectors takes every condition off
    public void testF3OverAViewsConditionsPutsTheCellsValueIntoTheRowOfAFilterThePlatformDraws() {
        FiltersForm filters = new FiltersForm(true);
        filters.boxInBoard();
        filters.quantityFirst(); // the current column: quantity, the placed FILTER's
        filters.deliver(true);
        GFormController controller = filters.controller();
        GFilterInputController input = (GFilterInputController) userFiltersController(controller, filters.group);
        GFilterConditionView placed = panelRow(input, filters.placed);
        input.addCondition(null, false, true); // F3
        assertValue(2, filters.first(controller, filters.quantity).value.value);
        assertValue(2, rowCondition(placed).value.value);
        filterRows(input, filters.placed).resetConditions(); // Escape in the row's selectors (GFilterConditionView.UIHandler)
        assertTrue(filters.sent(controller).isEmpty());
        assertTrue(rowCondition(placed).nullValue());
    }

    // F3 and Alt+F3 PRESSED in a grid the platform draws over the conditions a view draws, in the manual apply mode:
    // the condition each key writes waits for the apply, as a view's own change does - F3's in the list, Alt+F3's
    // alone -, the view shown it, the form's list as the server reported it, no request sent; the apply sends it. The
    // controls the platform's - their apply button, which the mode comes with, hidden with them till each key shows
    // them, before it writes (the toolbar's button hides them between the two) - or a view's, their apply always there
    public void testF3AndAltF3OverAViewsConditionsWaitForTheApplyInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            for (boolean viewControls : new boolean[]{false, true}) {
                FiltersForm filters = new FiltersForm(true);
                filters.noFilters();
                filters.platformRows();
                filters.boxInBoard();
                if (viewControls)
                    filters.controlsInBoard();
                filters.deliver(true); // the grid on the first row, its first column price: 5
                GFormController controller = filters.controller();
                GFilterInputController input = ((GPlatformTableController<?, ?, ?>) tableController(controller, filters.group.grid)).getFilter();
                filters.report(controller, filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS));
                assertEquals(viewControls, filters.model(controller).isManual()); // the platform's apply hidden with its controls

                // the element the grid takes its keys in, put on the page - a binding holds while its widget is
                // shown -, its widget not attached: a key pressed there reaches the form's bindings alone
                Element keys = platformGridView(controller, filters.group).getTableDataFocusElement();
                Element parent = keys.getParentElement();
                Node next = keys.getNextSibling();
                RootPanel.getBodyElement().appendChild(keys);
                long requests = nextRequestIndex(controller);
                try {
                    assertTrue(press(controller, keys, 114)); // F3
                    assertTrue(filters.model(controller).isManual());
                    assertEquals("quantity=2 price=5", viewConditions(filters.view(controller)));
                    input.setControlsVisible(false); // the toolbar's button: what waits stays
                    assertTrue(press(controller, keys, 114, true)); // Alt+F3
                    assertTrue(filters.model(controller).isManual());
                    assertEquals("price=5", viewConditions(filters.view(controller)));
                } finally {
                    parent.insertBefore(keys, next);
                }
                assertEquals(requests, nextRequestIndex(controller)); // nothing sent
                assertEquals(Collections.singletonList(filters.quantity), sentProperties(controller, filters));
                assertTrue(filters.model(controller).isPending());

                input.applyConditions(); // the controls' apply
                assertEquals(requests + 1, nextRequestIndex(controller));
                assertEquals(Collections.singletonList(filters.price), sentProperties(controller, filters));
                assertValue(5, filters.first(controller, filters.price).value.value);
                assertFalse(filters.model(controller).isPending());
            }
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // a FILTER's row bound to another entry - its own taken off, the next on its column shown - shows no loading of the
    // one it showed
    public void testAFiltersRowBoundToAnotherEntryIsNotLoading() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.report(controller, filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS),
                filters.condition(filters.quantity, PValue.getPValue(1), GCompare.GREATER));
        GFilterConditionView row = panelRow(panel, filters.placed);
        changeRowValue(row, PValue.getPValue(4)); // sent: loading till the answer
        assertTrue(isLoading(controller, row));
        filters.model(controller).clearFilter(filters.placed);
        assertEquals(GCompare.GREATER, rowCondition(row).compare);
        assertFalse(isLoading(controller, row));
    }

    // a row deleted: the rest sent at once
    public void testARowDeletedSendsTheRest() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.noFilters(); // no FILTER on quantity: its slot would show its condition
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(5), GCompare.EQUALS));
        filters.model(controller).add(filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS));
        panel.applyConditions();

        deleteButton(freeRows(panel).get(0)).getClickHandler().onClick(null);
        assertEquals(Collections.singletonList(filters.quantity), sentProperties(controller, filters));
        assertEquals(1, freeRows(panel).size());
    }

    // Escape in the editor of a row no value was committed in takes the row away - the rest sent -; a row a value was
    // committed in stays
    public void testEscapeTakesAwayARowNoValueWasCommittedIn() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        panel.addCondition(); // a new row, its value prepared, not committed
        GFilterConditionView row = freeRows(panel).get(0);

        cancelRowEditing(row, CancelReason.ESCAPE_PRESSED);
        assertTrue(freeRows(panel).isEmpty());
        panel.addCondition();
        row = freeRows(panel).get(0);
        changeRowValue(row, PValue.getPValue(9));
        cancelRowEditing(row, CancelReason.ESCAPE_PRESSED);
        assertEquals(1, freeRows(panel).size());
        assertValue(9, filters.first(controller, filters.amount).value.value);
    }

    // ... and a row of a condition the server has, or one sent, is the user's already: Escape in its editor cancels the
    // edit, the row stays
    public void testEscapeKeepsARowOfAConditionTheServerHasOrOneSent() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.report(controller, filters.condition(filters.amount, PValue.getPValue(50), GCompare.EQUALS));
        cancelRowEditing(freeRows(panel).get(0), CancelReason.ESCAPE_PRESSED);
        assertEquals(1, freeRows(panel).size());
        assertTrue(filters.filters(controller, filters.amount));

        panel.addCondition(); // a new row, its value prepared - not the user's yet -, sent by the apply: the user's then
        panel.applyConditions();
        cancelRowEditing(freeRows(panel).get(1), CancelReason.ESCAPE_PRESSED);
        assertEquals(2, freeRows(panel).size());
    }

    // a FILTER is never removed: its row has no delete button, the controls shown or not, its deletion asked all the
    // same takes nothing off; the reset empties it, and it stays
    public void testAFiltersRowIsNeverRemoved() {
        FiltersForm filters = new FiltersForm(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        panel.setControlsVisible(true);
        GFilterConditionView row = panelRow(panel, filters.placed);
        assertFalse(deleteButton(row).isVisible());
        changeRowValue(row, PValue.getPValue(3));
        filterRows(panel, filters.placed).removeCondition(row);
        assertSame(row, panelRow(panel, filters.placed));
        assertTrue(filters.filters(controller, filters.quantity));
        panel.resetConditions();
        assertSame(row, panelRow(panel, filters.placed));
        assertNotNull(controller.getFormLayout().getBaseComponentViews().get(filters.placed));
    }

    // the reset - the controls' button, Shift+F3 -: every condition off, sent at once, the panel's own rows taken away,
    // its fixed rows emptied, kept
    public void testTheResetSendsAnEmptyListAndKeepsTheFixedRows() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(5), GCompare.EQUALS));
        changeRowValue(panelRow(panel, filters.placed), PValue.getPValue(3));
        assertFalse(filters.sent(controller).isEmpty());

        panel.resetConditions();
        assertTrue(filters.sent(controller).isEmpty());
        assertTrue(freeRows(panel).isEmpty());
        assertNotNull(panelRow(panel, filters.placed));
        assertTrue(rowCondition(panelRow(panel, filters.placed)).nullValue());
    }

    // what a reset has to take off - Escape in the grid asks it: a row of the box's, a condition, or a change waiting
    public void testThePanelSaysWhetherItHasAnythingToReset() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        assertFalse(panel.hasConditionsToReset());
        changeRowValue(panelRow(panel, filters.placed), PValue.getPValue(3));
        assertTrue(panel.hasConditionsToReset());
        panel.resetConditions();
        assertFalse(panel.hasConditionsToReset());
        filters.model(controller).add(filters.condition(filters.amount, null, GCompare.EQUALS));
        assertTrue(panel.hasConditionsToReset());
    }

    // a row made while the table is hidden - one of the box's the model gets, the table hidden - is hidden with it, as
    // the rows there are, and shown with it again
    public void testARowMadeWhileTheTableIsHiddenIsHidden() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        panel.setVisible(false); // the table hidden
        filters.model(controller).add(filters.condition(filters.amount, null, GCompare.EQUALS));
        assertEquals(1, freeRows(panel).size());
        assertFalse(freeRows(panel).get(0).isVisible());
        panel.setVisible(true);
        assertTrue(freeRows(panel).get(0).isVisible());
    }

    // in the manual apply mode - its controls shown - a value committed in a row waits: the row holds it, the form's
    // list stays as it was, the apply button lit; pressed, it sends the rows and is no longer lit
    public void testARowsValueWaitsForTheApplyInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            GFilterConditionView row = panelRow(panel, filters.placed);
            GToolbarButton apply = applyButton(filterControls(controller, filters));

            changeRowValue(row, PValue.getPValue(3));
            assertValue(3, rowCondition(row).value.value);
            assertTrue(filters.sent(controller).isEmpty());
            assertTrue(apply.isEnabled());
            assertTrue(apply.getElement().hasClassName("active"));
            apply.getClickHandler().onClick(null);
            assertValue(3, filters.first(controller, filters.quantity).value.value);
            assertFalse(apply.isEnabled());
            assertFalse(apply.getElement().hasClassName("active"));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... a comparison chosen waits too: nothing sent, so nothing marked loading
    public void testARowsComparisonWaitsInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            GFilterConditionView row = panelRow(panel, filters.placed);
            filters.prepare(controller, filters.placed, PValue.getPValue(3)); // a value in the row, not sent

            ((GFilterCompareSelector) compareSelector(row)).valueChanged(GCompare.GREATER);
            assertEquals(GCompare.GREATER, rowCondition(row).compare);
            assertTrue(filters.sent(controller).isEmpty());
            assertFalse(isLoading(controller, row));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and a FILTER's condition emptied waits, the server still filtering by it: there is that to reset - Escape in
    // the grid asks -, the reset sending the empty list at once
    public void testAnEmptiedFilterWaitingInManualModeIsThereToReset() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            GFilterConditionView row = panelRow(panel, filters.placed);
            changeRowValue(row, PValue.getPValue(3));
            panel.applyConditions();
            assertTrue(filters.filters(controller, filters.quantity));
            changeRowValue(row, null);
            assertTrue(filters.filters(controller, filters.quantity));
            assertTrue(panel.hasConditionsToReset());
            panel.resetConditions();
            assertFalse(filters.filters(controller, filters.quantity));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... and one given back the value it was emptied of: nothing waits, and the server still filters by it - there is
    // that to reset all the same
    public void testAFilterGivenBackItsValueInManualModeIsThereToReset() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            GFilterConditionView row = panelRow(panel, filters.placed);
            changeRowValue(row, PValue.getPValue(3));
            panel.applyConditions();
            changeRowValue(row, null);
            changeRowValue(row, PValue.getPValue(3));
            assertFalse(filters.model(controller).isPending());
            assertTrue(filters.filters(controller, filters.quantity));
            assertTrue(panel.hasConditionsToReset());
            panel.resetConditions();
            assertFalse(filters.filters(controller, filters.quantity));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... while a row deleted, the reset - Escape in a row's selector, with no popup shown -, and the drill-down are
    // sent at once, what waits sent with them
    public void testWhatIsSentAtOnceInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            filters.plainFirst();
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(5), GCompare.GREATER));
            filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(9), GCompare.LESS)); // a range
            changeRowValue(panelRow(panel, filters.placed), PValue.getPValue(3)); // waits
            assertTrue(filters.sent(controller).isEmpty());

            deleteButton(freeRows(panel).get(1)).getClickHandler().onClick(null); // a row deleted
            assertEquals(Arrays.asList(filters.quantity, filters.amount), sentProperties(controller, filters));

            Widget box = controller.getFormLayout().getContainerView(filters.group.grid.filtersContainer).getView();
            RootPanel.get().add(box);
            try {
                compareSelector(freeRows(panel).get(0)).getElement().dispatchEvent(
                        Document.get().createKeyDownEvent(false, false, false, false, 27)); // Escape
                assertTrue(filters.sent(controller).isEmpty());
            } finally {
                RootPanel.get().remove(box);
            }

            filters.model(controller).replaceConditions(new ArrayList<>(Collections.singletonList(filters.condition(filters.amount, PValue.getPValue(4), GCompare.EQUALS)))); // a drill-down
            assertValue(4, filters.first(controller, filters.amount).value.value);
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... as Enter in a value cell with no editor open applies every row; and hiding the controls sends nothing - what
    // waits stays, the apply lit again once they are shown
    public void testEnterAppliesAndHidingTheControlsSendsNothingInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            GFilterConditionView row = panelRow(panel, filters.placed);
            GToolbarButton apply = applyButton(filterControls(controller, filters));
            changeRowValue(row, PValue.getPValue(3));

            panel.setControlsVisible(false);
            assertTrue(filters.sent(controller).isEmpty());
            panel.setControlsVisible(true);
            assertTrue(apply.getElement().hasClassName("active"));

            RootPanel.get().add(row); // on the page: a binding holds while its widget is shown
            try {
                assertTrue(enter(controller, valueCell(row).getElement()));
            } finally {
                RootPanel.get().remove(row);
            }
            assertValue(3, filters.first(controller, filters.quantity).value.value);
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // a value committed in a row marks it loading till the answer to the list it is sent in; Enter, an apply of
    // every row, marks none; the rows sent are applied, a row prepared is not
    public void testARowIsLoadingTillTheAnswerAndAppliedOnceSent() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        GFilterConditionView row = panelRow(panel, filters.placed);

        filters.prepare(controller, filters.placed, PValue.getPValue(3));
        assertFalse(applied(row));
        RootPanel.get().add(row);
        try {
            assertTrue(enter(controller, valueCell(row).getElement())); // Enter
        } finally {
            RootPanel.get().remove(row);
        }
        assertFalse(isLoading(controller, row));
        assertTrue(applied(row));
        changeRowValue(row, PValue.getPValue(4)); // a value committed
        assertTrue(isLoading(controller, row));
        controller.applyRemoteChanges(new GFormChanges(), Integer.MAX_VALUE); // the answer
        assertFalse(isLoading(controller, row));

        panel.addCondition(GKeyStroke.createAddUserFilterKeyEvent(), false, true); // F3: prepared
        assertFalse(applied(freeRows(panel).get(0)));
    }

    // a list the server reports: the panel's rows from it, in its order - a FILTER's showing the first condition on its
    // column (testAFixedRowTakesTheFirstConditionOnItsColumn) -, nothing sent, an entry kept where a condition of the
    // list is matched to it (an unchanged one, else one on its column), and its row with it; one equal to what the
    // panel sent last changes nothing
    public void testAServersListMakesThePanelsRowsAnewAndItsEchoChangesNothing() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
        filters.model(controller).add(filters.condition(filters.amount, PValue.getPValue(5), GCompare.EQUALS));
        panel.applyConditions();
        GFilterConditionView row = freeRows(panel).get(0);

        filters.report(controller, filters.condition(filters.amount, PValue.getPValue(5), GCompare.EQUALS)); // the echo
        assertSame(row, freeRows(panel).get(0));
        filters.report(controller, filters.condition(filters.price, PValue.getPValue(1), GCompare.GREATER),
                filters.condition(filters.amount, PValue.getPValue(6), GCompare.EQUALS));
        List<GFilterConditionView> rows = freeRows(panel);
        assertEquals(1, rows.size()); // price's goes to the FILTER React draws
        assertSame(row, rows.get(0)); // amount's matched by its column: its entry, its row kept
        assertValue(6, rowCondition(rows.get(0)).value.value);
    }

    // the toolbar's filter button showing the controls with no row of the panel's own adds one, on the current column
    // - prepared -; the controls hidden once the panel has no row at all
    public void testShowingTheControlsAddsARowAndNoRowHidesThem() {
        FiltersForm filters = new FiltersForm(true);
        filters.plainFirst();
        filters.noFilters();
        filters.deliver(true);
        GFormController controller = filters.controller();
        GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

        panel.toggleControlsVisible();
        assertTrue(panel.isControlsVisible());
        assertEquals(1, freeRows(panel).size());
        assertTrue(filters.sent(controller).isEmpty());
        deleteButton(freeRows(panel).get(0)).getClickHandler().onClick(null);
        assertFalse(panel.isControlsVisible());
    }

    // the toolbar's filter button is there for what of the platform's it shows and hides that is in the form
    // (GFilterControlsToggle): its FILTERCONTROLS - none where the design REMOVEs them, or a container that holds them -,
    // or the rows of its FILTERS box laid out, whose selectors it shows with no FILTERCONTROLS too
    public void testTheFilterButtonIsThereForWhatOfTheFiltersIsInTheForm() {
        GForm controls = platformGridFilters(); // FILTERCONTROLS(items) in the form
        GGroupObject group = controls.groupObjects.get(0);
        into(controls.mainContainer, group.grid.filterControls);
        GFormController shown = controllerApart(controls);
        GToolbarButton button = filterButton(shown, group);
        assertNotNull(button);
        assertTrue(toolbarView(shown, group).getElement().isOrHasChild(button.getElement()));

        GForm removed = platformGridFilters(); // REMOVE FILTERCONTROLS(items)
        assertNull(filterButton(controllerApart(removed), removed.groupObjects.get(0)));

        GForm boxRemoved = platformGridFilters(); // REMOVE FILTERBOX(items), which holds them
        GGrid grid = boxRemoved.groupObjects.get(0).grid;
        GContainer filterBox = container(96, "FILTERBOX(items)", null);
        into(filterBox, grid.filtersContainer);
        into(filterBox, grid.filterControls);
        assertNull(filterButton(controllerApart(boxRemoved), grid.groupObject));

        GForm rows = platformGridFilters(); // REMOVE FILTERCONTROLS(items), FILTERS(items) in the form
        into(rows.mainContainer, rows.groupObjects.get(0).grid.filtersContainer);
        assertNotNull(filterButton(controllerApart(rows), rows.groupObjects.get(0)));
    }

    // a FILTER removed with FILTERS, FILTERBOX or another container that holds it is no slot of the form's user
    // filters, nor a row of the platform's. With FILTERBOX removed there is nothing for the toolbar's filter button
    // to show, nor an apply to wait for; the surviving controls or FILTERS box still have their button and mode
    public void testAFilterInARemovedContainerHasNoSlotOrPlatformRow() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            for (String removed : new String[]{"FILTERS(items)", "FILTERBOX(items)", "holder"}) {
                FiltersForm filters = new FiltersForm(true);
                filters.noFilters();
                GGrid grid = filters.group.grid;
                filters.toolbarIn(filters.form.mainContainer);
                GFilter filter = filterIn(28, filters.price, grid.filtersContainer, grid);
                GContainer holder = grid.filtersContainer;
                if (removed.equals("FILTERBOX(items)")) {
                    holder = container(29, removed, filters.form.mainContainer);
                    holder.add(grid.filtersContainer);
                    holder.add(grid.filterControls);
                } else if (removed.equals("holder")) {
                    holder = container(29, removed, filters.form.mainContainer);
                    holder.add(filter);
                }
                holder.container.removeFromChildren(holder);
                assertNotNull(filter.container);
                assertFalse(filter.isInForm());
                GFormController controller = filters.controller();
                GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);

                assertNull(removed + ": no FILTER slot", filters.model(controller).getSlotEntry(filter));
                assertNull(removed + ": no platform row", panelRow(panel, filter));
                assertNull(removed + ": no component view", controller.getFormLayout().getBaseComponentViews().get(filter));
                panel.setControlsVisible(true);
                if (removed.equals("FILTERBOX(items)")) {
                    assertNull(filterButton(controller, filters.group));
                    assertFalse(filters.model(controller).isManual());
                } else {
                    GToolbarButton button = filterButton(controller, filters.group);
                    assertNotNull(button);
                    assertTrue(toolbarView(controller, filters.group).getElement().isOrHasChild(button.getElement()));
                    assertTrue(filters.model(controller).isManual());
                }
            }
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // with FILTERS still laid out, F3 on the column of a FILTER removed with its holder prepares a row of that box,
    // not the detached FILTER's row. What the form sent stays till Apply, a value committed in manual mode too
    public void testF3OnAFilterInARemovedContainerUsesTheVisibleFiltersBox() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            filters.noFilters();
            GContainer holder = container(28, "holder", filters.form.mainContainer);
            GFilter filter = filterIn(29, filters.price, holder, filters.group.grid);
            filters.form.mainContainer.removeFromChildren(holder);
            assertNotNull(filter.container);
            filters.deliver(true);
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            filters.report(controller, filters.condition(filters.quantity, PValue.getPValue(2), GCompare.EQUALS));

            panel.setControlsVisible(true); // as the table's F3 does, before giving the key to its input
            panel.addCondition(GKeyStroke.createAddUserFilterKeyEvent(), false, true);
            List<GFilterConditionView> rows = freeRows(panel);
            assertEquals("F3 prepares a row in the surviving FILTERS box", 2, rows.size());
            GFilterConditionView row = rows.get(1);
            GPropertyFilter condition = rowCondition(row);
            assertSame(filters.price, condition.column.property);
            assertSame(filters.group.grid.filtersContainer, condition.filter.container);
            assertTrue(controller.getFormLayout().getContainerView(filters.group.grid.filtersContainer).getView()
                    .getElement().isOrHasChild(row.getElement()));
            assertValue(5, condition.value.value);
            assertEquals(Collections.singletonList(filters.quantity), sentProperties(controller, filters));
            assertValue(2, filters.first(controller, filters.quantity).value.value);
            assertTrue(filters.model(controller).isManual());
            changeRowValue(row, PValue.getPValue(6));
            assertEquals(Collections.singletonList(filters.quantity), sentProperties(controller, filters));
            panel.applyConditions();
            assertEquals(Arrays.asList(filters.quantity, filters.price), sentProperties(controller, filters));
            assertValue(6, filters.first(controller, filters.price).value.value);
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // a form of one grid the platform draws, GRID(items), its toolbar shown with the platform's filters, no FILTER, its
    // FILTERCONTROLS and FILTERS(items) REMOVEd till a test puts them into a container (into)
    private static GForm platformGridFilters() {
        GForm form = form("platformGridFilters");
        GGroupObject group = platformGrid(form, 90, "items");
        column(form, 95, "name", group);
        GGrid grid = group.grid;
        grid.toolbar.visible = true; grid.toolbar.showFilters = true;
        grid.filterControls.nativeSID = "c" + grid.filterControls.ID;
        layout(grid.filterControls);
        form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        return form;
    }
    // ... a component put into a container
    private static void into(GContainer container, GComponent component) {
        component.container = container; container.children.add(component);
    }
    // ... and the platform's toolbar of the form's grid: its view, and the filter button on it - none where the toolbar
    // was given none (GPlatformToolbarController.addFilterToggle)
    private static native Widget toolbarView(GFormController controller, GGroupObject group) /*-{
        var toolbar = controller.@lsfusion.gwt.client.form.controller.GFormController::gridToolbarControllers.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group);
        return toolbar.@lsfusion.gwt.client.form.object.table.controller.GPlatformToolbarController::view;
    }-*/;
    private static native GToolbarButton filterButton(GFormController controller, GGroupObject group) /*-{
        var toolbar = controller.@lsfusion.gwt.client.form.controller.GFormController::gridToolbarControllers.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group);
        return toolbar.@lsfusion.gwt.client.form.object.table.controller.GPlatformToolbarController::filterButton;
    }-*/;

    // with FILTERCONTROLS REMOVEd the toolbar's button still shows the rows' selectors, and the manual apply mode comes
    // with them, Enter in a row's value cell its apply: a value committed in a row waits for it
    public void testARowsValueWaitsForEnterWithNoFilterControlsInManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(true);
            filters.noControls();
            GFormController controller = filters.controller();
            GPlatformFilterInputController panel = (GPlatformFilterInputController) userFiltersController(controller, filters.group);
            panel.setControlsVisible(true);
            GFilterConditionView row = panelRow(panel, filters.placed);
            changeRowValue(row, PValue.getPValue(3));
            assertTrue(filters.sent(controller).isEmpty());

            RootPanel.get().add(row); // on the page: a binding holds while its widget is shown
            try {
                assertTrue(enter(controller, valueCell(row).getElement()));
            } finally {
                RootPanel.get().remove(row);
            }
            assertValue(3, filters.first(controller, filters.quantity).value.value);
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // ... while with no row of the platform's either there is nothing for a button to show, nor a manual apply mode,
    // in which nothing would apply: what a view states for a FILTER it draws is sent at once, the controls asked to
    // show - as the button did - or not
    public void testNoFilterControlsAndNoRowOfThePlatformsBringNoManualMode() {
        boolean manual = MainFrame.userFiltersManualApplyMode;
        MainFrame.userFiltersManualApplyMode = true;
        try {
            FiltersForm filters = new FiltersForm(false); // FILTERS(items) REMOVEd
            filters.noControls();
            filters.board.children.remove(filters.placed); // no FILTER the platform draws: FILTER(price), React's, alone
            filters.group.grid.filters.remove(filters.placed);
            GFormController controller = filters.controller();
            GFilterInputController input = (GFilterInputController) userFiltersController(controller, filters.group);
            input.toggleControlsVisible();
            assertFalse(filters.model(controller).isManual());

            filters.change(controller, "price", 5.0);
            assertTrue(filters.filters(controller, filters.price));
        } finally {
            MainFrame.userFiltersManualApplyMode = manual;
        }
    }

    // a form of a group whose rows React draws, its filters the platform's, with the FILTERs of two of its properties
    // moved into a react container - one React draws, MOVE FILTER(price), and one the platform's panel does,
    // MOVE FILTER(quantity) { custom = NULL; } -, FILTERS(items) in the form or REMOVEd, FILTERCONTROLS(items) in the
    // form (or REMOVEd: noControls) - and one of a string property standing outside React (filterAligned)
    private static final class FiltersForm {
        final GForm form = new GForm();
        final GGroupObject group = new GGroupObject();
        final GPropertyDraw price, quantity;
        final GContainer board;
        final GFilter drawn, placed;
        GPropertyDraw name; // a string property, its FILTER standing outside React - only in filterAligned
        GFilter outside;
        GPropertyDraw amount; // a column with no FILTER, the first one - only in plainFirst
        GGroupObject kinds; // the group of the columns of perKind, the first property - only in inColumnsFirst
        GPropertyDraw perKind; // a property grouped in COLUMNS - in inColumnsFirst, or in inColumns beside limit
        GGroupObject columnKinds; GPropertyDraw limit; // the group of the columns of perKind and limit - only in inColumns
        boolean columnsShown; // whether their SHOWIFs show every column - deliverColumns

        FiltersForm(boolean filtersBox) {
            form.sID = "propertyFilters";
            form.mainContainer = new GContainer();
            form.mainContainer.ID = 1; form.mainContainer.nativeSID = "c1"; form.mainContainer.sID = "main";
            form.mainContainer.main = true;
            layout(form.mainContainer);
            form.mainContainer.lines = 1; form.mainContainer.childrenAlignment = GFlexAlignment.START;

            group.ID = 10; group.nativeSID = "g10"; group.sID = "items"; group.viewType = GClassViewType.LIST;
            group.objects.add(new GObject(group, "item", 10, "item", GIntegerType.instance));
            form.groupObjects.add(group);
            GGrid grid = new GGrid();
            grid.ID = 11; grid.nativeSID = "c11"; grid.sID = "GRID(items)"; grid.groupObject = group;
            grid.custom = "RowsGrid"; grid.react = true; // React draws the rows, the filters stay the platform's
            grid.width = -2; grid.height = -2;
            grid.lineWidth = -1; grid.lineHeight = -1;
            grid.container = form.mainContainer; form.mainContainer.children.add(grid);
            layout(grid);
            grid.toolbar = new GToolbar(); // hidden, its filters shown: the platform builds its filter panel
            grid.toolbar.ID = 12; grid.toolbar.sID = "TOOLBARSYSTEM(items)"; grid.toolbar.visible = false;
            grid.toolbar.showFilters = true;
            grid.orders = new GOrders(); grid.orders.ID = grid.ID + 1000;
            grid.filterControls = new GFilterControls();
            grid.filterControls.ID = 13; grid.filterControls.nativeSID = "c13"; grid.filterControls.sID = "FILTERCONTROLS(items)";
            layout(grid.filterControls);
            grid.filterControls.container = form.mainContainer; form.mainContainer.children.add(grid.filterControls);
            grid.filtersContainer = container(14, "FILTERS(items)", filtersBox ? form.mainContainer : null);
            group.grid = grid;
            price = column(form, 20, "price", group);
            quantity = column(form, 21, "quantity", group);

            board = container(15, "board", form.mainContainer);
            board.custom = "FiltersBoard"; board.react = true;
            drawn = filterIn(22, price, board, grid);
            placed = filterIn(23, quantity, board, grid);
            placed.platformDrawn = true;
            form.firstActions = GFormChangesTest.firstActions(GFormChangesTest.noChanges());
        }
        GFormController controller() {
            return new GFormController(formsController(), null, formContainer(), form, false, "propertyFilters", 0, null);
        }
        // as the view states a FILTER it draws: through its member, React drawing nothing here - with its options, as
        // JSON, too
        void change(GFormController controller, String property, Object value) {
            changeFilter(reactController(view(controller)), property, value);
        }
        void change(GFormController controller, String property, Object value, String options) {
            changeFilter(reactController(view(controller)), property, value, options);
        }
        // the board's view, which draws the FILTERs
        Object view(GFormController controller) {
            return controller.getFormLayout().getContainerView(board);
        }
        // the rows, the first current, and their prices, as the server sends them as the form opens - or none, the
        // price column there all the same
        void deliver(boolean rows) {
            GGroupObjectValue one = new GGroupObjectValue(group.ID, 1), two = new GGroupObjectValue(group.ID, 2);
            GFormChangesDTO changes = GFormChangesTest.noChanges();
            if (rows) {
                changes.objectsGroupIds = new int[] {group.ID}; changes.objects = new GGroupObjectValue[] {one};
            }
            changes.gridObjectsGroupIds = new int[] {group.ID};
            changes.gridObjects = new ArrayList[] {rows ? new ArrayList<>(Arrays.asList(one, two)) : new ArrayList<>()};
            GGroupObjectValue kind1 = kinds != null ? new GGroupObjectValue(kinds.ID, 1) : null, kind2 = kinds != null ? new GGroupObjectValue(kinds.ID, 2) : null;
            if (kinds != null) { // ... and two kinds, each a column of perKind
                changes.gridObjectsGroupIds = new int[] {group.ID, kinds.ID};
                changes.gridObjects = new ArrayList[] {changes.gridObjects[0], new ArrayList<>(Arrays.asList(kind1, kind2))};
            }
            // price 5 and 7, quantity 2 and 4, amount 50 and 52
            List<GPropertyDraw> columns = new ArrayList<>(Arrays.asList(price, quantity));
            if (amount != null)
                columns.add(amount);
            changes.properties = new GPropertyReaderDTO[columns.size()];
            changes.propertiesValueKeys = new GGroupObjectValue[columns.size()][];
            changes.propertiesValueValues = new Serializable[columns.size()][];
            for (int i = 0; i < columns.size(); i++) {
                GPropertyDraw column = columns.get(i);
                int first = column == price ? 5 : column == quantity ? 2 : 50;
                changes.properties[i] = new GPropertyReaderDTO(column.ID, DRAW, -1);
                changes.propertiesValueKeys[i] = rows ? new GGroupObjectValue[] {one, two} : new GGroupObjectValue[0];
                changes.propertiesValueValues[i] = rows ? new Serializable[] {first, first + 2} : new Serializable[0];
            }
            if (kinds != null) { // perKind 1 in every cell
                int count = changes.properties.length;
                changes.properties = Arrays.copyOf(changes.properties, count + 1);
                changes.propertiesValueKeys = Arrays.copyOf(changes.propertiesValueKeys, count + 1);
                changes.propertiesValueValues = Arrays.copyOf(changes.propertiesValueValues, count + 1);
                changes.properties[count] = new GPropertyReaderDTO(perKind.ID, DRAW, -1);
                changes.propertiesValueKeys[count] = rows ? new GGroupObjectValue[] {GGroupObjectValue.getFullKey(one, kind1), GGroupObjectValue.getFullKey(one, kind2),
                        GGroupObjectValue.getFullKey(two, kind1), GGroupObjectValue.getFullKey(two, kind2)} : new GGroupObjectValue[0];
                changes.propertiesValueValues[count] = rows ? new Serializable[] {1, 1, 1, 1} : new Serializable[0];
            }
            form.firstActions = GFormChangesTest.firstActions(changes);
        }
        // a group of kinds beside, its rows the platform's grid, and two properties of items grouped in COLUMNS (kinds),
        // each with its SHOWIF: perKind, a column, and limit, a panel one, in the board - or, where React does not draw it,
        // in the form, the platform's panel drawing it
        void inColumns(boolean react) {
            columnKinds = platformGrid(form, 60, "kinds");
            perKind = column(form, 28, "perKind", group);
            limit = column(form, 29, "limit", group);
            limit.isList = false;
            GContainer panel = react ? board : form.mainContainer;
            limit.container = panel; panel.children.add(limit);
            layout(limit);
            for (GPropertyDraw property : Arrays.asList(perKind, limit)) {
                property.columnGroupObjects = new ArrayList<>(Collections.singletonList(columnKinds));
                property.showIfReader = new GShowIfReader(property.ID, group.ID);
                attributeReaders(property, group.ID);
                property.hasDynamicCaption = true;
                property.cellType = property.valueType;
            }
        }
        // ... their columns, as the server sends them: two kinds, 7 the current one; perKind 107 and 108 in the row one,
        // 207 and 208 in two, the cell of the row two in 7 red; limit 7 and 8, its 7 green; the captions 'Kind 7', 'Kind
        // 8'; the SHOWIFs hiding the column of 8 - unless columnsShown -; both properties' values held back by the server
        // (GPendingReader), which it says once for all their columns
        void deliverColumns(GFormController controller) {
            deliverColumns(controller, 1);
        }
        void deliverColumns(GFormController controller, int requestIndex) {
            GGroupObjectValue seven = new GGroupObjectValue(columnKinds.ID, 7), eight = new GGroupObjectValue(columnKinds.ID, 8);
            GFormChanges changes = new GFormChanges();
            changes.gridObjects.put(columnKinds, new ArrayList<>(Arrays.asList(seven, eight))); changes.objects.put(columnKinds, seven);
            NativeHashMap<GGroupObjectValue, PValue> perKinds = new NativeHashMap<>(), limits = new NativeHashMap<>(), showIfs = new NativeHashMap<>(),
                    captions = new NativeHashMap<>(), red = new NativeHashMap<>(), green = new NativeHashMap<>(), pending = new NativeHashMap<>();
            for (GGroupObjectValue kind : Arrays.asList(seven, eight)) {
                int id = (Integer) kind.getValue(0);
                for (int row = 1; row <= 2; row++)
                    perKinds.put(GGroupObjectValue.getFullKey(new GGroupObjectValue(group.ID, row), kind), PValue.getPValue(row * 100 + id));
                limits.put(kind, PValue.getPValue(id));
                showIfs.put(kind, columnsShown || kind == seven ? PValue.getPValue(true) : null);
                captions.put(kind, PValue.getPValue("Kind " + id));
            }
            red.put(GGroupObjectValue.getFullKey(new GGroupObjectValue(group.ID, 2), seven), PValue.getPValue("#ff0000"));
            green.put(seven, PValue.getPValue("#00ff00"));
            pending.put(GGroupObjectValue.EMPTY, PValue.getPValue(true));
            changes.properties.put(perKind, perKinds);
            changes.properties.put(limit, limits);
            for (GPropertyDraw property : Arrays.asList(perKind, limit)) {
                changes.properties.put(property.showIfReader, showIfs);
                changes.properties.put(property.captionReader, captions);
                changes.properties.put(property.pendingReader, pending);
            }
            changes.properties.put(perKind.backgroundReader, red);
            changes.properties.put(limit.backgroundReader, green);
            controller.applyRemoteChanges(changes, requestIndex);
        }
        // a column with no FILTER, first in the form: the one a new condition starts on, a view having no current
        // column
        void plainFirst() {
            amount = column(form, 27, "amount", group);
            form.propertyDraws.remove(amount);
            form.propertyDraws.add(0, amount);
        }
        // ... or a property grouped in COLUMNS of kinds first, the platform's grid of kinds beside: the column a new
        // condition starts on is its first one, of kind 1 - before deliver
        void inColumnsFirst() {
            kinds = platformGrid(form, 30, "kinds");
            perKind = column(form, 28, "perKind", group);
            perKind.columnGroupObjects = new ArrayList<>(Collections.singletonList(kinds));
            form.propertyDraws.remove(perKind);
            form.propertyDraws.add(0, perKind);
        }
        // ... or quantity first: the column of the FILTER the platform draws
        void quantityFirst() {
            form.propertyDraws.remove(quantity);
            form.propertyDraws.add(0, quantity);
        }
        // ... and a component hidden by its SHOWIF from the start, with the form's first changes - after deliver
        void hiddenFromTheStart(GComponent component) {
            GFormChangesDTO changes = ((GProcessFormChangesAction) form.firstActions[0]).formChanges;
            int count = changes.properties.length;
            changes.properties = Arrays.copyOf(changes.properties, count + 1);
            changes.propertiesValueKeys = Arrays.copyOf(changes.propertiesValueKeys, count + 1);
            changes.propertiesValueValues = Arrays.copyOf(changes.propertiesValueValues, count + 1);
            changes.properties[count] = new GPropertyReaderDTO(component.ID, GFormChanges.GPropertyReadType.COMPONENT_SHOWIF, -1);
            changes.propertiesValueKeys[count] = new GGroupObjectValue[] {GGroupObjectValue.EMPTY};
            changes.propertiesValueValues[count] = new Serializable[] {true};
        }
        // ... or FILTERS(items) drawn by the board - the conditions a view draws -, the platform drawing the FILTER it
        // places over them (placed), and one standing outside React (filterAligned)
        void boxInBoard() {
            GContainer box = group.grid.filtersContainer;
            if (box.container != null)
                box.container.children.remove(box);
            box.container = board; board.children.add(box);
        }
        // ... and ORDERS(items) drawn by the board too
        void ordersInBoard() {
            GOrders orders = group.grid.orders;
            orders.nativeSID = "c" + orders.ID;
            orders.sID = "ORDERS(items)";
            layout(orders);
            board.add(orders);
        }
        // ... and FILTERCONTROLS(items) drawn by the board too: the controls a view draws, their apply always there
        void controlsInBoard() {
            GFilterControls controls = group.grid.filterControls;
            form.mainContainer.children.remove(controls);
            controls.container = board; board.children.add(controls);
        }
        // ... and TOOLBARSYSTEM(items), shown, in a container
        void toolbarIn(GContainer parent) {
            GToolbar toolbar = group.grid.toolbar;
            toolbar.visible = true;
            toolbar.nativeSID = "c" + toolbar.ID;
            layout(toolbar);
            parent.add(toolbar);
        }
        // ... and FILTERGROUP(stock), of one filter, drawn by the board too
        void filterGroupInBoard() {
            GRegularFilter inStock = new GRegularFilter();
            inStock.ID = 41; inStock.caption = "In stock"; inStock.script = "quantity(i) > 0";
            GRegularFilterGroup stock = new GRegularFilterGroup();
            stock.ID = 16; stock.nativeSID = "c16"; stock.sID = "FILTERGROUP(stock)"; stock.name = "stock";
            stock.groupObject = group;
            stock.filters.add(inStock);
            layout(stock);
            board.add(stock);
            form.regularFilterGroups.add(stock);
        }
        // ... and all four drawn by the board, the FILTER it places too: all of the group the rows' view does not draw
        void partsInBoard() {
            boxInBoard();
            controlsInBoard();
            toolbarIn(board);
            filterGroupInBoard();
            placed.platformDrawn = false;
        }
        // ... and the rows the platform's - GRID(items) with no view of its own, shown as a grid, its cells drawn -: a
        // grid that takes the table's keys
        void platformRows() {
            group.grid.custom = null; group.grid.react = false;
            group.listViewType = GListViewType.GRID;
            price.cellType = price.valueType; quantity.cellType = quantity.valueType;
        }
        // ... and no FILTER at all: the panel's rows its own alone
        void noFilters() {
            group.grid.filters.clear();
            board.children.clear();
        }
        // ... or no FILTERCONTROLS: REMOVE FILTERCONTROLS(items)
        void noControls() {
            GFilterControls controls = group.grid.filterControls;
            form.mainContainer.children.remove(controls);
            controls.container = null;
        }
        // the form's list, as it sent it last - or the server reported it -, and the first condition on a property in
        // it
        List<GPropertyFilter> sent(GFormController controller) {
            return GPropertyFilter.getConditions(form, group, controller.getFilterDTOs(group));
        }
        GPropertyFilter first(GFormController controller, GPropertyDraw property) {
            for (GPropertyFilter condition : sent(controller))
                if (condition.column.property == property)
                    return condition;
            return null;
        }
        // a FILTER of a string property standing outside React, in a container that aligns captions
        void filterAligned() {
            name = column(form, 24, "name", group);
            name.valueType = new GStringType(GExtInt.UNLIMITED, false, false);
            GContainer search = container(26, "search", form.mainContainer);
            search.alignCaptions = true;
            outside = filterIn(25, name, search, group.grid);
        }
        // a condition on price, compared the default way, as a FILTER's member states one
        GPropertyFilter condition(PValue value) {
            return condition(price, value, price.getDefaultCompare());
        }
        // ... and one on a property, compared so
        GPropertyFilter condition(GPropertyDraw property, PValue value, GCompare compare) {
            return new GPropertyFilter(new GFilter(property), group, GGroupObjectValue.EMPTY, value, false, compare, true);
        }
        // the server reporting the group's list
        void report(GFormController controller, GPropertyFilter... conditions) {
            GFormChanges changes = new GFormChanges();
            ArrayList<GPropertyFilterDTO> filters = new ArrayList<>();
            for (GPropertyFilter condition : conditions)
                filters.add(condition.getFilterDTO());
            changes.userFilters.put(group, filters);
            controller.applyRemoteChanges(changes, 1);
        }
        // the model of the group's user filters, and the condition a FILTER shows in it - none while it has none
        GUserFiltersController model(GFormController controller) {
            return controller.getUserFiltersController(group);
        }
        GPropertyFilter slot(GFormController controller, GFilter filter) {
            GUserFilter entry = model(controller).getSlotEntry(filter);
            return entry != null && entry.isActive() ? entry.condition : null;
        }
        // ... a value put into a FILTER's entry, prepared - as F3 puts the cell's -, not sent
        void prepare(GFormController controller, GFilter filter, PValue value) {
            model(controller).prepareValue(model(controller).getSlotEntry(filter), value);
        }
        // whether the form's list - as it sent it last - has a condition on the property
        boolean filters(GFormController controller, GPropertyDraw property) {
            return first(controller, property) != null;
        }
        // the condition on price the panel holds, in a view of its own - not the design's FILTER React draws -, if any
        GComponent panelCondition(GFormController controller) {
            for (GComponent component : controller.getFormLayout().getBaseComponentViews().keySet())
                if (component instanceof GFilter && component != drawn && ((GFilter) component).property == price)
                    return component;
            return null;
        }
    }

    // a value is the one stated, said as a number where it is not: a value's toString is not to be called
    private static void assertValue(int expected, PValue value) {
        assertTrue("the value is not " + expected, PValue.getPValue(expected).equals(value));
    }

    // the controller a React container's view is given, and what shows a group's user filters, read where the client
    // keeps them - neither is anything else's to ask for
    private static native JavaScriptObject reactController(Object view) /*-{
        return view.@lsfusion.gwt.client.form.design.view.ReactContainerView::state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::controller;
    }-*/;
    private static native Object userFiltersController(GFormController controller, GGroupObject group) /*-{
        var rows = controller.@lsfusion.gwt.client.form.controller.GFormController::tableControllers.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(group.@lsfusion.gwt.client.form.object.GGroupObject::grid);
        return rows.@lsfusion.gwt.client.form.design.view.GReactFormData.TablePart::filter;
    }-*/;
    private static native void changeFilter(JavaScriptObject controller, String property, Object value) /*-{
        controller.items.filter[property].change(value);
    }-*/;
    private static native void changeFilter(JavaScriptObject controller, String property, Object value, String options) /*-{
        controller.items.filter[property].change(value, JSON.parse(options));
    }-*/;
    // the value a FILTER React draws shows, as its view is given it now
    private static native double filterValue(Object view, String property) /*-{
        var state = view.@lsfusion.gwt.client.form.design.view.ReactContainerView::state;
        return state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items.filter[property].value;
    }-*/;
    // ... and the conditions of the group's list it draws, as its view is given them now: each one's property,
    // comparison and value
    private static native String viewConditions(Object view) /*-{
        var state = view.@lsfusion.gwt.client.form.design.view.ReactContainerView::state;
        return state.@lsfusion.gwt.client.form.design.view.GReactFormData.ViewState::current()().items.filters.map(function (condition) {
            return condition.property + condition.compare + condition.value;
        }).join(' ');
    }-*/;
    // the platform's rows of a FILTER of a table - what reports its row's events -, none where React draws it, read
    // where the platform keeps its rows of the table's user filters, which its input's toggle drives; and its row: its
    // caption - the widget, the label of its property in it -, its comparison label, its value cell and the comparison
    // its value is edited by, read where the client keeps them
    private static GPlatformFilterController filterRows(GFilterInputController input, GFilter filter) {
        return filterRowsOf(input).get(filter);
    }
    private static native NativeSIDMap<GFilter, GPlatformFilterController> filterRowsOf(GFilterInputController input) /*-{
        var toggle = input.@lsfusion.gwt.client.form.filter.user.controller.GFilterInputController::toggle;
        var rows = toggle.@lsfusion.gwt.client.form.filter.user.controller.GFilterControlsToggle::rows;
        return rows.@lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterRows::filters;
    }-*/;
    private static GFilterConditionView panelRow(GFilterInputController input, GFilter filter) {
        GPlatformFilterController rows = filterRows(input, filter);
        return rows != null ? rowOf(rows) : null;
    }
    private static native GFilterConditionView rowOf(GPlatformFilterController rows) /*-{
        return rows.@lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterController::row;
    }-*/;
    // a list a view states through the group's `filters` member, as JSON
    private static native void changeFilters(JavaScriptObject controller, String conditions) /*-{
        controller.items.filters.change(JSON.parse(conditions));
    }-*/;
    private static native Widget rowCaption(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::leftPanel;
    }-*/;
    private static native Label propertyLabel(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::propertyLabel;
    }-*/;
    private static native Label compareLabel(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::compareLabel;
    }-*/;
    private static native Widget valueCell(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::valueView.@lsfusion.gwt.client.form.filter.user.view.GDataFilterValueView::cell;
    }-*/;
    private static native GCompare editorCompare(GFilterConditionView row) /*-{
        var cell = @lsfusion.gwt.client.form.controller.GFormControllerTest::valueCell(*)(row);
        return cell.@lsfusion.gwt.client.form.filter.user.view.GDataFilterPropertyValue::inputList.@lsfusion.gwt.client.form.property.async.GInputList::compare;
    }-*/;
    // a filter row's choices - of its property, of its comparison -, which its controls show
    private static native Widget propertySelector(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::propertyView;
    }-*/;
    private static native Widget compareSelector(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::compareView;
    }-*/;
    // the row's value cell built anew, as a property chosen in the row builds it (GFilterConditionView.propertyChanged)
    private static native void rebuildValueCell(GFilterConditionView row) /*-{
        var condition = row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::condition;
        row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::valueView.@lsfusion.gwt.client.form.filter.user.view.GDataFilterValueView::changeProperty(*)(condition, false);
    }-*/;
    // whether a row is the last one of its group with a condition after it, its junction hidden
    private static native boolean isLast(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::isLast;
    }-*/;
    // the rows of the panel's own - the FILTERS box's, none of a FILTER's -, in its order, read where it keeps them
    private static native NativeHashMap<GUserFilter, GFilterConditionView> boxRows(GPlatformFilterInputController panel) /*-{
        var rows = panel.@lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterInputController::platformRows;
        var box = rows.@lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterRows::box;
        return box.@lsfusion.gwt.client.form.filter.user.controller.GPlatformFiltersController::boxRows;
    }-*/;
    private static List<GFilterConditionView> freeRows(GPlatformFilterInputController panel) {
        List<GFilterConditionView> rows = new ArrayList<>();
        boxRows(panel).foreachValue(rows::add);
        return rows;
    }
    // the components a container's view lays out, in its order - its own list, not the design's
    private static native List<GComponent> laidOut(Object view) /*-{
        return view.@lsfusion.gwt.client.form.design.view.GAbstractContainerView::children;
    }-*/;
    // ... a row's condition, as the row holds it
    private static native GPropertyFilter rowCondition(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::condition;
    }-*/;
    // ... a value committed in its cell, as its editor commits one - the cell shows it, then reports it -, and the
    // editor cancelled
    private static void changeRowValue(GFilterConditionView row, PValue value) {
        ((GDataFilterPropertyValue) valueCell(row)).changeProperty(value, null);
    }
    private static native void cancelRowEditing(GFilterConditionView row, CancelReason reason) /*-{
        var view = row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::valueView;
        view.@lsfusion.gwt.client.form.filter.user.view.GDataFilterValueView::editingCancelled(*)(reason);
    }-*/;
    // ... whether it shows its condition applied - in the list sent last, or the server's -, as its value cell marks it
    private static boolean applied(GFilterConditionView row) {
        return valueCell(row).getElement().hasClassName("filter-applied");
    }
    // ... its delete and junction buttons
    private static native GToolbarButton deleteButton(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::deleteButton;
    }-*/;
    private static native GToolbarButton junctionButton(GFilterConditionView row) /*-{
        return row.@lsfusion.gwt.client.form.filter.user.view.GFilterConditionView::junctionView;
    }-*/;
    // ... whether it is marked loading, waiting for the answer to the list it was sent in
    private static native boolean isLoading(GFormController controller, GFilterConditionView row) /*-{
        return controller.@lsfusion.gwt.client.form.controller.GFormController::pendingLoadingFilterRequests.@lsfusion.gwt.client.base.jsni.NativeSIDMap::get(*)(row) != null;
    }-*/;
    // the platform's filter controls of the group, and their apply button, read where they keep it
    private static Widget filterControls(GFormController controller, FiltersForm filters) {
        return controller.getFormLayout().getBaseComponentViews().get(filters.group.grid.filterControls).getShowingWidget();
    }
    private static native GToolbarButton applyButton(Widget controls) /*-{
        return controls.@lsfusion.gwt.client.form.filter.user.view.GFilterControlsView::applyButton;
    }-*/;
    // the properties of the conditions the form sent last, in their order
    private static List<GPropertyDraw> sentProperties(GFormController controller, FiltersForm filters) {
        List<GPropertyDraw> properties = new ArrayList<>();
        for (GPropertyFilter condition : filters.sent(controller))
            properties.add(condition.column.property);
        return properties;
    }
    // Enter pressed in an element, as a panel cell gives a key to the form's bindings before it handles the key itself
    // (GFormController.onPropertyBrowserEvent): whether a binding took it
    private static native boolean enter(GFormController controller, Element target) /*-{
        var event = {type: 'keydown', keyCode: 13, shiftKey: false, altKey: false, ctrlKey: false, metaKey: false,
            target: target, stopPropagation: function () { }, preventDefault: function () { }};
        var handler = @lsfusion.gwt.client.base.view.EventHandler::new(Lcom/google/gwt/user/client/Event;)(event);
        controller.@lsfusion.gwt.client.form.controller.GFormController::checkKeyEvent(*)(handler, true, true, true);
        return handler.@lsfusion.gwt.client.base.view.EventHandler::consumed;
    }-*/;

    // a container of a hand-built design, laid out as the server gives it, in its parent
    private static GContainer container(int id, String sID, GContainer parent) {
        GContainer container = new GContainer();
        container.ID = id; container.nativeSID = "c" + id; container.sID = sID;
        layout(container);
        container.lines = 1; container.childrenAlignment = GFlexAlignment.START;
        container.container = parent; // none: REMOVEd from the design
        if (parent != null)
            parent.children.add(container);
        return container;
    }
    // ... and a property's FILTER of a table - a grid, a tree -, FILTER(<property>), in it
    private static GFilter filterIn(int id, GPropertyDraw property, GContainer parent, GGridProperty table) {
        GFilter filter = new GFilter(property);
        filter.ID = id; filter.nativeSID = "c" + id; filter.sID = "FILTER(" + property.sID + ")";
        layout(filter);
        filter.container = parent; parent.children.add(filter);
        table.filters.add(filter);
        return filter;
    }

    // what the server gives every component of a design to be laid out by
    private static void layout(GComponent component) {
        component.span = 1;
        component.setAlignment(GFlexAlignment.STRETCH);
        component.captionAlignmentHorz = GFlexAlignment.START; component.captionAlignmentVert = GFlexAlignment.START;
    }

    private static GPropertyDraw column(GForm form, int id, String name, GGroupObject group) {
        return column(form, id, name, group, new GPropertyDraw());
    }
    private static GPropertyDraw column(GForm form, int id, String name, GGroupObject group, GPropertyDraw property) {
        property.ID = id; property.nativeSID = "p" + id; property.sID = name; property.integrationSID = name;
        property.propertyFormName = name; property.groupObject = group; property.isList = true;
        property.valueType = GIntegerType.instance; property.valueWidth = 80; property.valueHeight = 20;
        property.valueAlignmentHorz = GFlexAlignment.END; property.valueAlignmentVert = GFlexAlignment.CENTER;
        attributeReaders(property, group != null ? group.ID : -1);
        property.interfacesCaptions = new String[0]; property.interfacesTypes = new GClass[0]; // and its objects, none here
        form.propertyDraws.add(property);
        return property;
    }

    // ... and its readers, as the server gives every property all of them: whoever draws it asks its values by each
    // (GPropertyReaderValues)
    private static void attributeReaders(GPropertyDraw property, int groupID) {
        int id = property.ID;
        property.loadingReader = new GLoadingReader(id, groupID);
        property.pendingReader = new GPendingReader(id, groupID);
        property.showIfReader = new GShowIfReader(id, groupID);
        property.captionReader = new GCaptionReader(id, groupID);
        property.footerReader = new GFooterReader(id, groupID);
        property.readOnlyReader = new GReadOnlyReader(id, groupID);
        property.gridElementClassReader = new GGridElementClassReader(id, groupID);
        property.valueElementClassReader = new GValueElementClassReader(id, groupID);
        property.backgroundReader = new GBackgroundReader(id, groupID);
        property.foregroundReader = new GForegroundReader(id, groupID);
        property.imageReader = new GImageReader(id, groupID);
        property.commentReader = new GCommentReader(id, groupID);
        property.captionElementClassReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.CAPTIONELEMENTCLASS);
        property.footerElementClassReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.FOOTERELEMENTCLASS);
        property.fontReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.CELL_FONT);
        property.commentElementClassReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.COMMENTELEMENTCLASS);
        property.placeholderReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.PLACEHOLDER);
        property.patternReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.PATTERN);
        property.regexpReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.REGEXP);
        property.regexpMessageReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.REGEXPMESSAGE);
        property.tooltipReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.TOOLTIP);
        property.valueTooltipReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.VALUETOOLTIP);
        property.propertyCustomOptionsReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.PROPERTY_CUSTOM_OPTIONS);
        property.changeKeyReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.CHANGEKEY);
        property.changeMouseReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.CHANGEMOUSE);
        property.defaultValueReader = new GExtraPropReader(id, groupID, GFormChanges.GPropertyReadType.DEFAULTVALUE);
    }

    // ... and the count the server gives a list group for its pivot (FormEntity.initDefaultGroupElements): a column of
    // the group with no name, NOEXTID
    private static GPropertyDraw count(GForm form, int id, GGroupObject group) {
        GPropertyDraw count = column(form, id, "COUNT(" + group.sID + ")", group);
        count.integrationSID = null;
        return count;
    }

    private static FormContainer formContainer() {
        return new FormContainer(null, null, false, null) {
            protected void setContent(Widget widget) { }
            public GWindowFormType getWindowType() { return GModalityWindowFormType.FLOAT; }
            public void show(GAsyncFormController asyncFormController) { }
            public void hide(EndReason editFormCloseReason) { }
            public Element getContentElement() { return null; }
            public Widget getCaptionWidget() { return new Label(); }
        };
    }
}
