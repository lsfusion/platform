package lsfusion.gwt.client.form.controller;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.*;
import com.google.gwt.event.dom.client.*;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.*;
import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.action.GActionDispatcherLookAhead;
import lsfusion.gwt.client.action.GMessageAction;
import lsfusion.gwt.client.base.*;
import lsfusion.gwt.client.base.exception.GExceptionManager;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeLinkedSIDMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.base.result.ListResult;
import lsfusion.gwt.client.base.result.VoidResult;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.*;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.controller.SmartScheduler;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher.RequestPromise;
import lsfusion.gwt.client.controller.remote.DeferredRunner;
import lsfusion.gwt.client.controller.remote.action.*;
import lsfusion.gwt.client.controller.remote.action.form.*;
import lsfusion.gwt.client.controller.remote.action.form.SelectAll;
import lsfusion.gwt.client.controller.remote.action.logics.GenerateID;
import lsfusion.gwt.client.controller.remote.action.logics.GenerateIDResult;
import lsfusion.gwt.client.controller.remote.action.navigator.GainedFocus;
import lsfusion.gwt.client.controller.remote.action.navigator.VoidFormAction;
import lsfusion.gwt.client.form.ContainerForm;
import lsfusion.gwt.client.form.GUpdateMode;
import lsfusion.gwt.client.form.controller.dispatch.ExceptionResult;
import lsfusion.gwt.client.form.controller.dispatch.FormDispatchAsync;
import lsfusion.gwt.client.form.controller.dispatch.GFormActionDispatcher;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.design.view.*;
import lsfusion.gwt.client.form.event.*;
import lsfusion.gwt.client.form.filter.GRegularFilter;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.filter.GFilterGroupController;
import lsfusion.gwt.client.form.filter.GPlatformFilterGroupController;
import lsfusion.gwt.client.form.filter.user.*;
import lsfusion.gwt.client.form.filter.user.view.GFilterConditionView;
import lsfusion.gwt.client.form.filter.user.controller.GFilterInputController;
import lsfusion.gwt.client.form.filter.user.controller.GFilterControlsController;
import lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterRows;
import lsfusion.gwt.client.form.filter.user.controller.GPlatformFilterControlsController;
import lsfusion.gwt.client.form.filter.user.controller.GPlatformFiltersController;
import lsfusion.gwt.client.form.filter.user.controller.GFilterControlsToggle;
import lsfusion.gwt.client.form.object.*;
import lsfusion.gwt.client.form.object.panel.controller.GPlatformFormPanelController;
import lsfusion.gwt.client.form.object.table.controller.GComponentController;
import lsfusion.gwt.client.form.object.table.controller.GGroupController;
import lsfusion.gwt.client.form.object.table.controller.GGridToolbarController;
import lsfusion.gwt.client.form.object.table.controller.GListViewController;
import lsfusion.gwt.client.form.order.user.GUserOrdersController;
import lsfusion.gwt.client.form.order.user.controller.GPlatformOrdersController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;
import lsfusion.gwt.client.form.object.table.controller.GPlatformComponentController;
import lsfusion.gwt.client.form.object.table.controller.GPlatformPropertyController;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTableController;
import lsfusion.gwt.client.form.object.table.controller.GPlatformGridToolbarController;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTreeToolbarController;
import lsfusion.gwt.client.form.object.table.controller.GTableController;
import lsfusion.gwt.client.form.object.table.controller.GToolbarController;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.object.table.grid.controller.GGridController;
import lsfusion.gwt.client.form.object.table.grid.user.design.GColumnUserPreferences;
import lsfusion.gwt.client.form.object.table.grid.user.design.GFormUserPreferences;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGridUserPreferences;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGroupObjectUserPreferences;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GColumnStatistics;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GStatisticsType;
import lsfusion.gwt.client.form.object.table.grid.view.GGridSelection;
import lsfusion.gwt.client.form.object.table.grid.view.GGridTable;
import lsfusion.gwt.client.form.object.panel.controller.GPlatformRowsPanelController;
import lsfusion.gwt.client.form.object.table.grid.view.GListViewType;
import lsfusion.gwt.client.form.object.table.grid.GGrid;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.object.table.tree.controller.GPlatformTreeController;
import lsfusion.gwt.client.form.object.table.tree.controller.GTreeController;
import lsfusion.gwt.client.form.object.table.view.GridDataRecord;
import lsfusion.gwt.client.form.order.user.GPropertyOrderDTO;
import lsfusion.gwt.client.form.property.*;
import lsfusion.gwt.client.form.property.async.*;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.view.InputBasedCellRenderer;
import lsfusion.gwt.client.form.property.cell.classes.view.LogicalCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.*;
import lsfusion.gwt.client.form.property.cell.view.*;
import lsfusion.gwt.client.form.property.table.view.GPropertyContextMenuPopup;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.gwt.client.form.view.FormContainer;
import lsfusion.gwt.client.form.view.FormDockable;
import lsfusion.gwt.client.form.view.ModalForm;
import lsfusion.gwt.client.navigator.controller.GAsyncFormController;
import lsfusion.gwt.client.view.MainFrame;
import lsfusion.interop.action.ServerResponse;
import net.customware.gwt.dispatch.shared.Result;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.text.ParseException;
import java.util.*;
import java.util.function.*;
import java.util.stream.Collectors;

import static lsfusion.gwt.client.base.GwtClientUtils.*;
import static lsfusion.gwt.client.base.GwtSharedUtils.getFromDoubleMap;
import static lsfusion.gwt.client.base.GwtSharedUtils.putToDoubleNativeMap;
import static lsfusion.gwt.client.form.design.view.GReactFormData.controllerPrefix;
import static lsfusion.gwt.client.form.design.view.GReactFormData.noRowsOfFormLevel;
import static lsfusion.gwt.client.form.design.view.GReactFormData.readFormProperty;
import static lsfusion.gwt.client.base.GwtSharedUtils.removeFromDoubleMap;
import static lsfusion.gwt.client.form.property.cell.GEditBindingMap.isChangeEvent;

public class GFormController implements EditManager, GReactFormData.Verbs, GReactFormData.Bindings, GUserOrdersController.Transport, GUserFiltersController.Transport, GGridSelection.Transport {

    private static final ClientMessages messages = ClientMessages.Instance.get();

    private final FormDispatchAsync dispatcher;
    public RemoteDispatchAsync getDispatchAsync() {
        return dispatcher;
    }

    public int getDispatchPriority() {
        return dispatcher.dispatchPriority;
    }

    private final GFormActionDispatcher actionDispatcher;

    private final FormsController formsController;
    private final FormContainer formContainer;

    public final GForm form;
    public GFormLayout formLayout;

    private final GReactFormData reactData; // CUSTOM REACT: projected @lsfusion/core data

    private final boolean isDialog;

    private Event editEvent;

    private final NativeSIDMap<GGroupObject, ArrayList<GGroupObjectValue>> currentGridObjects = new NativeSIDMap<>();

    // the user filters of each group as the server has them, as far as the client knows: as it sent them last, or as
    // the server reported them
    private final NativeSIDMap<GGroupObject, ArrayList<GPropertyFilterDTO>> currentFilters = new NativeSIDMap<>();

    // THE FORM'S CONTROLLER OF EACH GROUP, PROPERTY AND COMPONENT - where all it sends for one goes: a group's rows and
    // current object, a property's values and drop, what every reader brings -, of whichever kind it is, React's or the
    // platform's. Settled once by initializeControllers: who draws what is design data, so one asked for per delta
    // re-derived what the controllers themselves were built from.
    private final NativeSIDMap<GGroupObject, GGroupController> groupControllers = new NativeSIDMap<>();
    // ... the models of each group's user orders and user filters - its table's, one of each for all a tree's
    // groups, which every writer and view goes through (GReactFormData.createOrdersController, createFiltersControllers).
    // Both NONE in PANEL view
    private final NativeSIDMap<GGroupObject, GUserOrdersController> userOrdersControllers = new NativeSIDMap<>();
    private final NativeSIDMap<GGroupObject, GUserFiltersController> userFiltersControllers = new NativeSIDMap<>();
    private final NativeSIDMap<GPropertyDraw, GPropertyController> propertyControllers = new NativeSIDMap<>();
    private final NativeSIDMap<GComponent, GComponentController> componentControllers = new NativeSIDMap<>();
    // ... the controller of each filter group with filters - one with none has no view -, of the kind of whoever draws
    // it (GReactFormData.createFilterGroupController): the platform's check box or list, or a view's part of the group
    private final NativeSIDMap<GRegularFilterGroup, GFilterGroupController> filterGroupControllers = new NativeSIDMap<>();
    // ... the toolbar controller of each list group not in a tree - the platform's, or a view's part (initializeGrid);
    // a tree's groups have none, the tree has one for all of them -, told once per delta of the changes the server
    // holds back for the group (update): only a list's manual update has them, a tree's toolbar none
    private final NativeSIDMap<GGroupObject, GGridToolbarController> gridToolbarControllers = new NativeSIDMap<>();
    // ... and the TABLES' rows, each by the table, of whichever kind - a table of the platform's, a grid's or a tree's,
    // or the rows React draws (initializeTable) -: told of each delta (update), asked the user preferences of their
    // views (getUserPreferences), and let go of when the form closes (destroyForm)
    private final NativeSIDMap<GGridProperty, GTableController> tableControllers = new NativeSIDMap<>();
    // ... the platform's among them, kept as they are made (platformTable): the platform's controller of a list
    // property, which draws its column (getPlatformPropertyController), and its header, which shows the sortings where
    // the design places no ORDERS - none where React draws the rows
    private final NativeSIDMap<GGridProperty, GPlatformTableController<?, ?, ?>> platformTableControllers = new NativeSIDMap<>();

    // THE PLATFORM'S OWN, which React's parts need nothing like: its panels, which the form redraws once per delta
    // (update) and lets go of when it closes (destroyForm) - the per-row panels of each group whose rows React draws
    // with platform-drawn properties in each row, and its panel of the form -, and its controller of the components it
    // draws, one for the form: the platform's kind of a component's controller (createComponentController), a component
    // reader naming its component
    private final NativeSIDMap<GGroupObject, GPlatformRowsPanelController> platformRowsPanelControllers = new NativeSIDMap<>();
    public GPlatformFormPanelController platformFormPanelController;
    private final GPlatformComponentController platformComponentController = new GPlatformComponentController(this);

    private final NativeSIDMap<GGroupObject, ArrayList<Widget>> filterViews = new NativeSIDMap<>();

    private final ArrayList<ModifyObject> pendingModifyObjectRequests = new ArrayList<>();
    private final NativeSIDMap<GGroupObject, Long> pendingChangeCurrentObjectsRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GGroupObject, Long> pendingExpandRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GGroupObject, Long> pendingChangeOrdersRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GGroupObject, Long> pendingChangeFiltersRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GRegularFilterGroup, Long> pendingChangeRegularFilterRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GContainer, Long> pendingChangeTabRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GContainer, Long> pendingChangeCollapsedRequests = new NativeSIDMap<>();
    private final NativeSIDMap<GPropertyReader, NativeHashMap<GGroupObjectValue, Change>> pendingChangePropertyRequests = new NativeSIDMap<>(); // assert that should contain columnKeys + list keys if property is in list
    private final NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, Long>> pendingLoadingPropertyRequests = new NativeSIDMap<>(); // assert that should contain columnKeys + list keys if property is in list
    private final NativeSIDMap<GFilterConditionView, Long> pendingLoadingFilterRequests = new NativeSIDMap<>();

    private boolean hasColumnGroupObjects;

    private boolean needConfirm;

    public FormsController getFormsController() {
        return formsController;
    }

    private final Set<ContainerForm> containerForms = new HashSet<>();

    public void addContainerForm(ContainerForm containerForm) {
        containerForms.add(containerForm);
    }

    public void removeContainerForm(ContainerForm containerForm) {
        containerForms.remove(containerForm);
    }

    private static int idCounter = 0;
    // we need the global id to make ids globally unique in some cases
    public String globalID;

    public String formId;

    public WindowHiddenHandler hiddenHandler;

    public GFormController(FormsController formsController, WindowHiddenHandler hiddenHandler, FormContainer formContainer, GForm gForm, boolean isDialog, String formId, int dispatchPriority, Event editEvent) {
        actionDispatcher = new GFormActionDispatcher(this);

        this.hiddenHandler = hiddenHandler;

        this.formsController = formsController;
        this.formContainer = formContainer;
        this.form = gForm;
        this.isDialog = isDialog;

        this.formId = formId;
        this.globalID = "" + (idCounter++);

        dispatcher = new FormDispatchAsync(this, dispatchPriority);

        // has to be done before the layout and the controllers, both of which add views (since adding component uses
        // getSize): the layout adds the React view of a component that is not a container, a grid's sized by its columns
        initializeParams();

        // the form's projection: empty on a form with no React view, since a React view makes its state in it
        // (addReactView). A call through a member is the form's own edit: the form is its Verbs
        reactData = new GReactFormData(form, GComponent::getReactPlace, this, this);
        formLayout = new GFormLayout(this, form.mainContainer);
        if (form.sID != null)
            formLayout.getElement().setAttribute("lsfusion-form", form.sID);
        // ... and the rest of what ACTIVATE FORM addresses the form by, each that the form has: the page is where an
        // agent of the browser reads the address of a form it runs a script in (WebMCP)
        if (formId != null)
            formLayout.getElement().setAttribute("lsfusion-form-label", formId);
        String dockedWindow = formContainer.getDockedWindow();
        if (dockedWindow != null)
            formLayout.getElement().setAttribute("lsfusion-form-window", dockedWindow);

        this.editEvent = editEvent;

        initializeControllers();

        if (form.firstActions != null) {
            try {
                for (GAction action : form.firstActions)
                    action.dispatch(actionDispatcher);
            } catch (Throwable t) {
                throw GExceptionManager.propagate(t);
            }
            form.firstActions = null;
        } else
            getRemoteChanges();

        initializeFormSchedulers();
    }

    public void checkGlobalMouseEvent(Event event) {
        checkFormEvent(new EventHandler(event), (handler, preview) -> checkMouseEvent(handler, preview, false, false, false));
    }

    public Event popEditEvent() {
        Event result = editEvent;
        editEvent = null;
        return result;
    }

    // the element of the CUSTOM, a property's or a group's, that the focus is in, found from the focus as it is needed, as
    // the group a key is pressed in is (getBindingGroupObject). What the platform draws in a place a React component gives
    // is not the component's, so the way out from it ends at the place
    private static Element getFocusedCustom() {
        return getCustom(FocusUtils.getFocusedElement());
    }
    private static Element getCustom(Element element) {
        while (element != null && !ReactRoot.MarkedHost.isHost(element)) {
            if (CellRenderer.isCustomElement(element))
                return element;
            element = element.getParentElement();
        }
        return null;
    }

    private interface CheckEvent {
        void accept(EventHandler handler, boolean preview);
    }
    private static void checkFormEvent(EventHandler handler, CheckEvent preview) {
        preview.accept(handler, true); // the problem is that now we check preview twice (however it's not that big overhead, so so far will leave it this way)
        if(handler.consumed)
            return;

        preview.accept(handler, false);
    }

    public void checkMouseEvent(EventHandler handler, boolean preview, boolean isCell, boolean panel, boolean stopPreventingDblclickEvent) {
        if(GMouseStroke.isDblDownEvent(handler.event) && !stopPreventingDblclickEvent && !isEditing())
            handler.event.preventDefault(); //need to prevent selection by double mousedown event
        else if(GMouseStroke.isChangeEvent(handler.event) || GMouseStroke.isDoubleChangeEvent(handler.event))
            processBinding(handler, preview, isCell, panel);
    }
    public void checkKeyEvent(EventHandler handler, boolean preview, boolean isCell, boolean panel) {
        if(GKeyStroke.isKeyEvent(handler.event))
            processBinding(handler, preview, isCell, panel);
    }
    private static void checkGlobalKeyEvent(DomEvent event, FormsController formsController, Supplier<GFormController> currentForm) {
        NativeEvent nativeEvent = event.getNativeEvent();
        if (nativeEvent instanceof Event) { // just in case
            EventHandler eventHandler = new EventHandler((Event) nativeEvent);
            GFormController form = currentForm.get();
            if (form != null)
                checkFormEvent(eventHandler, (handler, preview) -> form.checkKeyEvent(handler, preview, false, false));
            if (!eventHandler.consumed && !MainFrame.isModalPopup()) //ignore if modal window
                formsController.processBinding(eventHandler);
        }
    }
    public void checkMouseKeyEvent(EventHandler handler, boolean preview, boolean isCell, boolean panel, boolean customRenderer) {
        if(MainFrame.isModalPopup())
            return;

        checkMouseEvent(handler, preview, isCell, panel, customRenderer);
        if(handler.consumed)
            return;

        checkKeyEvent(handler, preview, isCell, panel);
    }

    public static void checkKeyEvents(DomEvent event, FormsController formsController) {
        NativeEvent nativeEvent = event.getNativeEvent();
        formsController.checkEditModeEvents(nativeEvent);

        if(GKeyStroke.isSwitchFullScreenModeEvent(nativeEvent) && !MainFrame.mobile) {
            formsController.switchFullScreenMode();
        }
    }

    // will handle key events in upper container which will be better from UX point of view
    public static void initKeyEventHandler(Widget widget, FormsController formsController, Supplier<GFormController> currentForm) {
        widget.addDomHandler(event -> {
            checkGlobalKeyEvent(event, formsController, currentForm);
            checkKeyEvents(event, formsController);
        }, KeyDownEvent.getType());
        widget.addDomHandler(event -> checkGlobalKeyEvent(event, formsController, currentForm), KeyPressEvent.getType());
        widget.addDomHandler(event -> checkKeyEvents(event, formsController), KeyUpEvent.getType());
    }

    public GFormLayout getFormLayout() {
        return formLayout;
    }

    public boolean hasCanonicalName() {
        return form.canonicalName != null;
    }

    // the platform's view of a filter group - its check box or list (GPlatformFilterGroupController) -, placed where
    // the design puts the filter group, and shown or hidden with its group (setFiltersVisible)
    public void addFilterView(GRegularFilterGroup filterGroup, Widget filterWidget) {
        formLayout.addBaseComponent(filterGroup, filterWidget, null);

        // need this to hide / show regular filters when group object is not visible
        if (filterGroup.groupObject != null)
            filterViews.computeIfAbsent(filterGroup.groupObject, k -> new ArrayList<>()).add(filterWidget);
    }

    // shared controller (exec/eval/change) machinery, dispatched in THIS form's session/pipeline
    private final GController gController = new GController() {
        @Override
        protected long dispatchExec(String action, ArrayList<Serializable> params, String options, GwtActionDispatcher.ServerResponseCallback callback) {
            return asyncDispatch(new ControllerExecAction(action, params, options), callback);
        }
        @Override
        protected long dispatchEval(String script, boolean evalAction, ArrayList<Serializable> params, String options, GwtActionDispatcher.ServerResponseCallback callback) {
            return asyncDispatch(new ControllerEvalAction(script, evalAction, params, options), callback);
        }
        @Override
        protected long dispatchChange(String property, ArrayList<Serializable> keyParams, Serializable value, GwtActionDispatcher.ServerResponseCallback callback) {
            return asyncDispatch(new ControllerChangeAction(property, keyParams, value), callback);
        }
        // from its hiding on - the server has closed the form, its close sent later (destroyForm, which the server always
        // sends after the hiding) -: a call made then would run on a form the user no longer has. Not before, while the
        // client only foresees the close (a docked form taken out of its window as its close is asked, an editor's form
        // as the editing ends): the server may refuse it - the action asked keeps the form -, so a call made then - a
        // view's input committed as the form goes - is sent in its turn, as the form's own requests are
        @Override
        protected boolean isClosed() {
            return formHidden;
        }
        // ... and, while a batch runs, a server call: refused as a rejected promise (refusesLookup), named as it is
        // reached - on the form's controller, controller.form
        @Override
        protected String getRefusal(String surface) {
            return getBatchOrClosedRefusal("form." + surface);
        }
        @Override
        protected GwtActionDispatcher getControllerDispatcher() {
            return actionDispatcher;
        }
    };

    // THE CONTROLLERS a custom view is given. A REACT VIEW's is built on MEMBERS and mirrors its props.data - what a
    // view READS as data.<group>.<property> it CHANGES as controller.<group>.<property>.change(...): one PER PROJECTION,
    // a view's carrying exactly its own container's data, and what it cannot see it does not name
    // (GReactFormData.ViewState.controller). The member IS the address, so a name typed wrong is a member that does not
    // exist rather than a string the platform has to validate.
    //   controller.<group>.<property>.change(...) / .getValues(...)   a property drawn on an object group
    //   controller.<property>.change(...) / .getValues(...)           a form-level (no-group) property
    //   controller.<group>.change(row)                                the group's current object
    //   controller.<group>.expand(row) / .collapse(row) / .toggle(row)   one node of a tree
    //   controller.<group>.expandAll() / .collapseAll()                  ... every node of its group and below it
    //   controller.<tree>.expandCurrent()                                ... its current node and every node under it
    //   controller.<group | tree>.orders.change(...)                  its sortings - a tree's, of all its groups
    //   controller.<group | tree>.filters.change(...)                 its user filters - a tree's, of all its groups
    //   controller.<group | tree>.<member>                            what a view's parts give - a toolbar, the filter
    //                                                                 controls, a filter group (GReactFormData.Part)
    //   controller.batch(() => { ... })                               the members' changes, sent together
    //   controller.form                                               the form's controller (below)
    // A row is named the way a view has it — a data row, its `objects` handle, or the key the projection gave it (the
    // group is known here, so the key can be looked up). Mutations go through the SAME classic interactive path as a
    // normal edit (optimistic reconciliation + async exec); state flows back as the projection, and a property's change
    // / exec, a group's edit and a batch return the Promise of their request (requestPromise).
    // The FORM's controller is built on STRINGS: it projects no data, so it has no member to name anything by, and what
    // it reaches it is given the name of, which the platform checks when it is called. It is what the classic surfaces
    // are handed - a custom object group, a custom cell editor, an INTERNAL CLIENT action - and what a React view's
    // controller names `form`: the server calls, which take lsf names and code (GController), the editing a view
    // declares, the form's batch and a property changed by its name, the classic changeProperty (addFormVerbs), and what
    // a view's members do, for any group, tree or filter group of the form, named by its name, whoever draws it
    // (GReactFormData.initialize: CONTROLLER.FORM)
    public final JavaScriptObject controller = gController.extendController(addFormVerbs(GwtClientUtils.newObject()));
    // ... a React view's state is made with the view - a react container's, or a component's that is not a container -,
    // and its controller with it, which is given the form's once the projection sets out what it has (initialize)
    public GReactFormData.ViewState addReactView(GComponent component, Consumer<JavaScriptObject> publish) {
        return reactData.addView(component, publish);
    }
    // ... and the state of a group's CUSTOM component, a view of the platform's grid (GReactFormData.GroupViewState)
    public GReactFormData.GroupViewState addReactGroupView(GGrid grid, Consumer<JavaScriptObject> publish, Function<GReactFormData.Rows, GReactFormData.PlatformProperty> platformRows) {
        return reactData.addGroupView(grid, controller, publish, platformRows);
    }
    // say that the user has started, and finished, editing in `element`. This is the CUSTOM branch of the form's
    // editing state (customEditElement): while it stands, the bindings that step aside for the form's own open editor
    // - ENTER to the next component, ESCAPE to close a modal - step aside for this element too. Declare on a wrapper
    // and everything inside it is covered.
    // It says the state, it does not open an edit, and it cannot: an edit is a property's, with a value to commit or
    // cancel and only one live at a time. To edit a property from a React view, place the property - <Platform name/> -
    // and the form brings its own editor, with nothing to declare.
    // The element is the caller's to name, from a ref: the form cannot tell which of a view's elements was meant, and
    // guessing would be wrong exactly where this is used.
    // ... the batch: the form's, whoever begins it - a React view through its own controller, any surface through the
    // form's (batch) -, and a property changed, or its change event run, by its name: the classic changeProperty, the
    // same function, by the same rule (classicChangeProperty).
    // ... and what the user does with the form and its chrome, which no view projects, so no member of a view has it:
    // the form made the current one and closed (activate, close), a tab selected, a container collapsed or expanded
    // (activateUserTab, changeUserCollapsed).
    // The page's WebMCP tool lists them by hand: a change here goes with its catalog (web-client/AGENTS.md)
    private native JavaScriptObject addFormVerbs(JavaScriptObject controller)/*-{
        var thisObj = this;
        controller.startEditing = function (element) {
            thisObj.@GFormController::startCustomEditing(Lcom/google/gwt/dom/client/Element;)(element);
        };
        controller.stopEditing = function (element) {
            thisObj.@GFormController::stopCustomEditing(Lcom/google/gwt/dom/client/Element;)(element);
        };
        controller.isEditing = function (element) {
            return thisObj.@GFormController::isCustomEditing(Lcom/google/gwt/dom/client/Element;)(element);
        };
        controller.batch = function (fn) {
            return @lsfusion.gwt.client.form.design.view.GReactFormData::batch(*)(thisObj, "form.batch()", fn);
        };
        // ... three arguments name the row by the second - undefined: the current one - whatever the third is - none: the
        // change event run there -, so a row's key there is never read as a value (the guess reads one argument alone)
        controller.changeProperty = function (property, object, value) {
            return (thisObj.@GFormController::classicChangeProperty)(property, "form.changeProperty", object,
                    arguments.length > 2 && value === undefined ? @lsfusion.gwt.client.base.GwtClientUtils::UNDEFINED : value);
        };
        controller.activate = function () {
            thisObj.@GFormController::activate(*)("form.activate()");
        };
        controller.close = function () {
            return thisObj.@GFormController::close(*)("form.close()");
        };
        controller.activateTab = function (tab) {
            return thisObj.@GFormController::activateUserTab(*)("form.activateTab('" + tab + "')", typeof tab === 'string' ? tab : null);
        };
        controller.collapseContainer = function (container) {
            return thisObj.@GFormController::changeUserCollapsed(*)("form.collapseContainer('" + container + "')", typeof container === 'string' ? container : null, true);
        };
        controller.expandContainer = function (container) {
            return thisObj.@GFormController::changeUserCollapsed(*)("form.expandContainer('" + container + "')", typeof container === 'string' ? container : null, false);
        };
        controller.state = function (filter) {
            return thisObj.@GFormController::getState(*)(filter);
        };
        return controller;
    }-*/;
    // the form's STATE, as a call asks for it (GFormState): read, it changes nothing and asks the server nothing, so it
    // is refused only on a closed form - a batch running too reads what its calls have shown
    private JavaScriptObject getState(JavaScriptObject filter) {
        String refusal = gController.getClosedRefusal();
        if (refusal != null)
            throw GwtClientUtils.refusal(GReactFormData.controllerPrefix("form.state()") + refusal);
        return GFormState.readFilter(this, isUndefinedOrNull(filter) ? newBareObject() : filter).write();
    }

    // the row and the value of a CLASSIC changeProperty:
    //   (property)                - exec the property/action on the current row
    //   (property, value)         - set the value on the current row
    //   (property, row)           - exec it on that row
    //   (property, row, value)    - set the value on that row - undefined: the current one
    // one argument is decided by it ALONE (isRow), so the same argument always means the same: a bare key, which nothing
    // tells from a value, is one
    public static native JavaScriptObject readClassicRowAndValue(JavaScriptObject object, JavaScriptObject value, JavaScriptObject isRow) /*-{
        if (value === undefined) {
            if (object === undefined || isRow(object))
                value = @lsfusion.gwt.client.base.GwtClientUtils::UNDEFINED;
            else {
                value = object;
                object = null;
            }
        }
        return { row: object === undefined ? null : object, value: value };
    }-*/;

    // the (object, value) guess and the dispatch behind the CLASSIC changeProperty - the classic grid view's, which
    // forwards a property that is none of its own columns to it (#1655), and the form's controller's (addFormVerbs),
    // each giving its method, the call quoted with it and the name of the property - of {property, column}, its
    // `property` (GReactFormData.readClassicProperty) -, which is read once, for the guess and the change. A react
    // view's members guess nothing: their arguments come in a fixed order (GReactFormData.ReactPropertyEntry)
    public final JavaScriptObject classicChangeProperty = initChangeProperty();
    private native JavaScriptObject initChangeProperty() /*-{
        var thisObj = this;
        return function (target, method, object, value) {
            var name = target !== null && typeof target === 'object' ? target.property : target;
            var surface = method + "(" + (typeof name === 'string' ? "'" + name + "'" : "") + ")"; // what is no name quoted as none
            var named = thisObj.@GFormController::readClassicProperty(*)(surface, target);
            var args = @GFormController::readClassicRowAndValue(*)(object, value, function (object) {
                return thisObj.@GFormController::isClassicChangeObject(*)(surface, named, object);
            });
            return thisObj.@GFormController::classicChangeProperty(*)(surface, named, args.row, args.value);
        };
    }-*/;

    // ===== THE PROMISE OF A VIEW'S CALL: a property's change or exec - a React member's, the classic changeProperty -
    // and a batch return the Promise of the request they make (executePropertyEventAction, batch), which the form's
    // dispatcher keeps by the request's index while it runs and settles (GwtActionDispatcher.requestPromises). The calls
    // of a batch make one request, so they share one Promise, the batch's. A failure is the platform's to show, as it
    // shows the failure of a user's edit (GwtActionDispatcher.dispatchServerFailed), so the Promise is handled already: a
    // call the view does not wait for is not reported again, as an unhandled rejection - made for the agent's call
    // running in the form, if any (GwtActionDispatcher.newRequestPromise)
    private RequestPromise newRequestPromise() {
        RequestPromise promise = actionDispatcher.newRequestPromise();
        handled(promise.promise);
        return promise;
    }
    // ... the batch's, while it runs (batch): what each call made in it returns
    private RequestPromise batchPromise;
    // ... the Promise kept under a request's index while it runs (GwtActionDispatcher.requestPromise), handled
    private RequestPromise requestPromise(long requestIndex) {
        RequestPromise promise = actionDispatcher.requestPromise(requestIndex);
        handled(promise.promise);
        return promise;
    }
    // ... and the Promise of a view's call - a React member's, a custom grid view's -: refused on a closed form before
    // the call runs - a call made through another one drops the inner Promise, so the refusal is handled -; else the
    // call tells what came of it (PromiseExecCallback)
    public JavaScriptObject requestPromise(Consumer<ExecCallback> call) {
        String refusal = gController.getClosedRefusal();
        if (refusal != null)
            return closedPromise(refusal);
        PromiseExecCallback callback = new PromiseExecCallback();
        call.accept(callback);
        return callback.get().promise;
    }
    // ... told at once - the request made: the Promise kept under its index, the one kept there already shared (a
    // request in flight another call waits for); none to make: resolved; failing to make it: rejected with the reason
    // -, or later, the Promise returned taking the request. In a batch it is the batch's, which the batch's request
    // settles
    private final class PromiseExecCallback implements ExecCallback {
        private RequestPromise promise;

        @Override
        public void onSuccess(long requestIndex) {
            if (promise == null)
                promise = dispatcher.isBatching() ? batchPromise : requestPromise(requestIndex);
            else
                actionDispatcher.putRequestPromise(requestIndex, promise);
        }

        @Override
        public void onCancel() {
            if (get() != batchPromise)
                promise.resolve();
        }

        @Override
        public void onFailure(String reason) {
            if (get() != batchPromise)
                promise.reject(reason);
        }

        RequestPromise get() {
            if (promise == null)
                promise = dispatcher.isBatching() ? batchPromise : newRequestPromise();
            return promise;
        }
    }
    private static JavaScriptObject closedPromise(String refusal) {
        return handled(GController.rejectedControllerPromise(refusal));
    }
    // ... and of a view's call that has no request to make and knows it before it asks the form - a custom grid view's
    // view filter on a property that is none of its columns -: the Promise of a call that tells there is none
    public JavaScriptObject noRequestPromise() {
        return requestPromise(ExecCallback::onCancel);
    }

    // ... and of a change the projection makes through what sends its request (change) - the user orders' or filters' model, a
    // tree's controller -: refused on a closed form before it runs, the Promise the one of these groups' request in
    // flight (requests); requests are answered in order, so the latest one covers every group named
    private JavaScriptObject getPromise(List<GGroupObject> groups, NativeSIDMap<GGroupObject, Long> requests, Runnable change) {
        return requestPromise(call -> {
            change.run();
            Long latest = null;
            for (GGroupObject group : groups) {
                Long requestIndex = requests.get(group);
                if (requestIndex != null && (latest == null || requestIndex > latest))
                    latest = requestIndex;
            }
            if (latest != null)
                call.onSuccess(latest);
            else
                call.onCancel();
        });
    }

    @Override
    public JavaScriptObject changeUserOrders(List<GGroupObject> groups, Runnable change) {
        return getPromise(groups, pendingChangeOrdersRequests, change);
    }

    @Override
    public JavaScriptObject changeUserFilters(List<GGroupObject> groups, Runnable change) {
        return getPromise(groups, pendingChangeFiltersRequests, change);
    }

    @Override
    public JavaScriptObject expandNodes(List<GGroupObject> groups, Runnable expand) {
        return getPromise(groups, pendingExpandRequests, expand);
    }

    // ===== A REACT VIEW'S BATCH (batch): not the form's usual course, but a side branch it takes in a few places while
    // a batch runs (dispatcher.isBatching()). An edit made in a batch is made at once and shown - only its request
    // waits: the dispatcher holds the counted requests the form makes meanwhile and sends them in ONE request
    // (ExecuteBatch) when it ends, under the index each was told at once (FormDispatchAsync.executeQueue). fn calls
    // members only (the docs' contract), whose edits are requests a batch carries; what a view asks the server is
    // refused (getBatchOrClosedRefusal, refusesLookup). The projection is published once, when the batch ends

    // a view's batch - a React view's (GReactFormData.Verbs.batch), a custom grid view's (GSimpleStateTableView.batch):
    // run, and the requests the form made while it ran sent when it ends - what was made before a throw too -, the
    // Promise of that one request returned, the one each call made in it returns (executePropertyEventAction), resolved
    // at once where nothing is sent; refused on a closed form, as a call made in it would be. A batch begun inside
    // another is a part of it, and returns its Promise
    @Override
    public JavaScriptObject batch(Runnable run) {
        String refusal = gController.getClosedRefusal();
        if (refusal != null)
            return closedPromise(refusal);
        if (dispatcher.isBatching()) {
            run.run();
            return batchPromise.promise;
        }
        // a selection the platform's grid still holds back goes first, in a request of its own, as every request sends it
        // first - a part of the batch that fails does not take it along
        commitDelayedGroupObjectChanges();
        long requestIndex = dispatcher.startBatch();
        RequestPromise promise = batchPromise = requestPromise(requestIndex);
        try {
            run.run();
        } finally {
            batchPromise = null;
            if (!dispatcher.sendBatch(getEventActionCallback(null, null)))
                actionDispatcher.finishRequest(requestIndex);
        }
        return promise.promise;
    }
    // what is asked of the server while a batch runs - a lookup, a server call on a controller - is refused: a batch
    // carries changes, and a call that makes none goes before the batch or after it. Refused as the call fails - a
    // lookup's failure callback called, the reason said on the console; a server call's promise rejected
    // (gController.getRefusal) -, not thrown: the code that makes it may run while fn does, re-entered - a custom grid
    // view's update, a CUSTOM cell renderer's, a custom cell editor, an INTERNAL CLIENT action -, and is not to be
    // broken off by it. So is a lookup for a property shown as echo symbols (getEchoSymbolsReason). Every lookup with
    // callbacks comes here (getAsyncValues): a custom grid view's, a renderer's, an editor's; a member's, which answers
    // with a Promise, is refused before it asks, as a toolbar's count is (getBatchOrClosedRefusal)
    private boolean refusesLookup(GPropertyDraw property, AsyncCallback<GAsyncResult> callback) {
        boolean batching = dispatcher.isBatching();
        if (!batching && !property.echoSymbols)
            return false;
        String surface = (property.groupObject != null ? property.groupObject.getSID() + "." : "") + property.integrationSID + ".getValues()";
        String refusal = batching ? getBatchRefusal(surface) : controllerPrefix(surface) + getEchoSymbolsReason(property);
        GwtClientUtils.consoleError(refusal);
        callback.onFailure(new RuntimeException(refusal));
        return true;
    }
    private static String getBatchRefusal(String surface) {
        return controllerPrefix(surface) + "a batch is running, which carries changes only: make this call before the batch or after it";
    }
    // ... and a member's lookup or a call of a view's toolbar that asks the server, as a server call on the form's
    // controller is - named as the view's member is -; on a closed form refused as every call is
    private String getBatchOrClosedRefusal(String surface) {
        return dispatcher.isBatching() ? getBatchRefusal(surface) : gController.getClosedRefusal();
    }
    // ... and whether a batch runs (GPlatformFiltersController.isBatching)
    public boolean isBatching() {
        return dispatcher.isBatching();
    }
    // ... and how many requests it holds so far (WebMCP)
    public int getBatchSize() {
        return dispatcher.getBatchSize();
    }

    // ===== custom-controller mutation helpers (CUSTOM REACT + any form-level custom component): a member holds the
    // state of what it changes and reads what a call names from it (GReactFormData), handing the edit over at once -
    // inside a batch too, which holds back only its request (batch) -, the form's controller reads it from the names
    // it is given (GReactFormData: CONTROLLER.FORM), and only the classic changeProperty still resolves
    // "integrationSID" / "groupSID.integrationSID" by itself; rows/handles resolve via GGroupObjectValue.resolveObject
    // (the row-carried `objects` handle + raw-GGV accept). Dispatch through the SAME classic path as a normal edit
    // (executePropertyEventAction / changeGroupObject + setLoadingValueAt) ===== a group member's change(row), once it
    // has read the row (GReactFormData.RowsPart.change), the form's controller's changeObject: the group's current
    // object - and, of a grid's group (GridRowsPart), what becomes of the rows selected, as the platform's grid sends
    // it with a move
    @Override
    public JavaScriptObject changeCurrentObject(GGroupObject group, GGroupObjectValue key, GChangeSelection selection, NativeHashMap<GGroupObjectValue, PValue> selectionRows) {
        return requestPromise(call -> call.onSuccess(changeGroupObject(group, key, selection, selectionRows)));
    }
    // ... the first or the last of a grid's rows, which the server finds: the platform's own request (Ctrl+Home /
    // Ctrl+End), the row coming with its answer
    @Override
    public JavaScriptObject scrollCurrentObject(GGroupObject group, boolean toEnd, GChangeSelection selection) {
        return requestPromise(call -> call.onSuccess(scrollToEnd(group, toEnd, selection)));
    }
    // ... every row of it selected (Ctrl+A), with what that changes of the columns the form reads as selected
    @Override
    public JavaScriptObject selectAllRows(GGroupObject group, NativeHashMap<GGroupObjectValue, PValue> selectionRows, ArrayList<GGridTable.ColumnSelection> selection) {
        return requestPromise(call -> call.onSuccess(selectAll(group, selectionRows, selection)));
    }
    // ... and a grid's current column, the form's active property, with what its change changes of the columns the
    // form reads as selected: the platform's own request, as its grid makes it - where the column is another one or
    // the columns selected change, and the form follows any of it (updatePropertyActive)
    @Override
    public JavaScriptObject changeActiveProperty(GGroupObject group, GPropertyDraw property, ArrayList<GGridTable.ColumnSelection> selection) {
        return requestPromise(call -> updatePropertyActive(property, GGroupObjectValue.EMPTY, true, selection, call, true));
    }
    // ... and a tree group member's expand / collapse / toggle, once it has read the node and decided
    // (TreeRowsPart): the platform's own request, which takes the state asked for - and the group's controller
    // told of it, to show it at once until the keys of the answer come with the request's index, as changeGroupObject
    // tells it of a current object
    @Override
    public JavaScriptObject expandNode(GGroupObject group, GGroupObjectValue key) {
        return requestPromise(call -> {
            long requestIndex = expandGroupObject(group, key, true);
            getGroupController(group).changeExpanded(key, true, requestIndex);
            call.onSuccess(requestIndex);
        });
    }
    @Override
    public JavaScriptObject collapseNode(GGroupObject group, GGroupObjectValue key) {
        return requestPromise(call -> {
            long requestIndex = expandGroupObject(group, key, false);
            getGroupController(group).changeExpanded(key, false, requestIndex);
            call.onSuccess(requestIndex);
        });
    }
    // ===== the clipboard of a grid as a call states it (GReactFormData.copyGridSelection). Its cells selected - the
    // rows the server has as selected, in these columns - each a property and its key - copied as the platform's grid
    // copies a range, the Promise of the text: the values as the form formats them, a row a line, tabs between its cells ...
    @Override
    public JavaScriptObject copySelection(String surface, ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys) {
        return copyPromise(surface, text -> copyExternalTable(properties, columnKeys,
                table -> text.resolve(JSValueConverter.fromString(GwtClientUtils.getClipboardTable(table))), error -> text.reject(error.getMessage())));
    }
    // ... a text the view has itself, its current row's, the Promise of it all the same ...
    @Override
    public JavaScriptObject copyText(String surface, String copied) {
        return copyPromise(surface, text -> text.resolve(JSValueConverter.fromString(copied)));
    }
    private JavaScriptObject copyPromise(String surface, Consumer<PendingPromise> copy) {
        String refusal = getBatchOrClosedRefusal(surface);
        if (refusal != null)
            return GController.rejectedControllerPromise(refusal);
        PendingPromise text = new PendingPromise();
        copy.accept(text);
        return text.promise;
    }
    // ... and a table of values pasted into them as the platform's grid pastes one, a group change making one value
    // the value of every cell selected: the platform's own request - none with no column
    @Override
    public JavaScriptObject pasteSelection(String surface, ArrayList<GPropertyDraw> properties, ArrayList<GGroupObjectValue> columnKeys, List<List<String>> table, List<List<String>> patterns, boolean groupChange) {
        String refusal = getBatchOrClosedRefusal(surface);
        if (refusal != null)
            return closedPromise(refusal);
        return requestPromise(call -> {
            if (properties.isEmpty())
                call.onCancel();
            else
                call.onSuccess(pasteExternalTable(properties, columnKeys, table, patterns, groupChange));
        });
    }
    // ... and its expandAll / collapseAll: the server starts at the group it is given - its nodes under the open nodes
    // of the group above, all of them for the top group - and goes down
    @Override
    public JavaScriptObject expandAll(GGroupObject group) {
        return requestPromise(call -> {
            long requestIndex = expandGroupObjectRecursive(group, false, true); // false: the whole group, not the current object
            getGroupController(group).changeExpandedAll(true, requestIndex);
            call.onSuccess(requestIndex);
        });
    }
    @Override
    public JavaScriptObject collapseAll(GGroupObject group) {
        return requestPromise(call -> {
            long requestIndex = expandGroupObjectRecursive(group, false, false);
            getGroupController(group).changeExpandedAll(false, requestIndex);
            call.onSuccess(requestIndex);
        });
    }
    // ... and the tree's own "expand current", where React draws its rows (GReactFormData.TreeTablePart): the server
    // opens the group's current node - the one the projection names - and every node under it
    @Override
    public JavaScriptObject expandCurrent(GGroupObject group, GGroupObjectValue key) {
        return requestPromise(call -> {
            long requestIndex = expandGroupObjectRecursive(group, true, true);
            getGroupController(group).changeExpandedUnder(key, requestIndex);
            call.onSuccess(requestIndex);
        });
    }

    // the row a classic call names, of the group it has to be of. A data row or a raw handle carries its objects, and
    // then has to be a row of that group - in a TREE a row of a group BELOW passes, its key being the path down to it, as
    // a member's row does (GReactFormData.ReactColumnPropertyEntry.getMemberKey). A KEY is read before it
    // (resolveClassicObject, GReactFormData.readKeyRow)
    private GGroupObjectValue resolveGroupObject(String surface, GGroupObject group, JavaScriptObject objectOrKey) {
        GGroupObjectValue objectKey = GGroupObjectValue.resolveObject(objectOrKey);
        if (objectKey == null)
            throw refusal(controllerPrefix(surface) + "expects a row of '" + group.getSID() + "', its objects handle, or its key");
        if (!objectKey.isEmpty() && group.filterRowKeys(objectKey) == null)
            throw refusal(controllerPrefix(surface) + "that row is not a row of '" + group.getSID() + "'");
        return objectKey;
    }
    // ... and the row a property a classic name names is given: one of its group (GReactFormData.readFormProperty) - a
    // property of the form level has no rows, so a row given with its name is a mistake
    private GGroupObjectValue resolveClassicObject(String surface, GPropertyDraw property, JavaScriptObject objectOrKey) {
        if (GwtClientUtils.isUndefinedOrNull(objectOrKey)) // no row given, the current one - nothing for the name to settle
            return GGroupObjectValue.EMPTY;
        GGroupObject group = property.groupObject;
        if (group == null)
            throw noRowsOfFormLevel(controllerPrefix(surface), property.integrationSID);
        // ... or by its key, as the form's state gives it, where the row is what the argument is: before a value, or of an
        // action - a key alone, before none, is the value of a property (isChangeObject)
        GGroupObjectValue row = GReactFormData.readKeyRow(this, controllerPrefix(surface), group, objectOrKey);
        return row != null ? row : resolveGroupObject(surface, group, objectOrKey);
    }

    // the 2-arg changeProperty(property, X) guess — WHICH form is the call, (property, value) or (property, object)?
    // Decided by X ALONE, so the same argument always means the same thing: X is the row when it is an unambiguous row
    // carrier (resolveObject — a data row or a raw objects handle, never a bare key/clone/primitive: ids collide with
    // values generically), and the value otherwise. The property's change type must NOT enter here: it is null for
    // everything whose change is not a plain async input (an FK picked in a dialog, a custom CHANGE action), and keying
    // on it read the documented changeProperty(property, value) of such a property as an object and rejected the value.
    // An action is the one draw with no value slot, so the row is the only reading left for it — a non-row X goes to the
    // object slot as is and the EXPLICIT dispatch path rejects it loudly, naming what was expected; null alone is not
    // rejected there, it names the current object, as it does wherever a row is passed.
    // THE single guess core, shared by both surfaces — they differ only in how the property is found (the classic
    // changeProperty: by its name; the grid custom view: by its view column), the policy is one
    public boolean isChangeObject(GPropertyDraw draw, JavaScriptObject object) {
        if (draw == null || draw.groupObject == null) // no object slot at all -> the value form is the only one
            return false;
        if (GGroupObjectValue.resolveObject(object) != null)
            return true;
        return draw.isAction();
    }
    // the property, and its column, a classic call names (GReactFormData.readClassicProperty) - refused: an unknown or
    // ambiguous name, a column that is none of the property's -, read once for the guess and the change
    public Column readClassicProperty(String surface, JavaScriptObject target) {
        return reactData.readClassicProperty(controllerPrefix(surface), target);
    }
    public boolean isClassicChangeObject(String surface, Column named, JavaScriptObject object) {
        GPropertyDraw property = named.property;
        // a row for a property of the form level, which has none: refused here, before the guess reads it as the value
        if (property.groupObject == null && GGroupObjectValue.resolveObject(object) != null)
            throw noRowsOfFormLevel(controllerPrefix(surface), property.integrationSID);
        return isChangeObject(property, object);
    }
    // the CLASSIC grid view's stringly-typed changeProperty, which forwards a property that is none of its own
    // columns (#1655). It has its OWN entry rather than a flag on the one above, because it is another surface with
    // another rule: it names the whole FORM, member or no member, as it always has - that API is older than this one
    // and is not a shortcut for its members. So it is the one call left that finds what it changes by a name - and,
    // of a property grouped in COLUMNS, the column with it, {property, column}: the row, given or the current one, in
    // that column. A value is set as a member sets it (GReactFormData.changeCell): of a selection, by the options it
    // picks among those of the cell, which the property's controller has while the form shows it - a table's keeps them
    // for its own cells alone, and a panel has those of its group's current object only
    public JavaScriptObject classicChangeProperty(String surface, Column named, JavaScriptObject objectOrKey, JavaScriptObject value) {
        String errorPrefix = controllerPrefix(surface);
        GPropertyDraw property = named.property;
        GGroupObjectValue row = resolveClassicObject(surface, property, objectOrKey); // empty: the current object
        GGroupObjectValue key = GGroupObjectValue.getFullKey(row, named.columnKey);
        return GReactFormData.changeCell(this, errorPrefix, property, key, getCellChangeSID(property, !isUndefined(value)), value, () -> {
            GPropertyController controller = getPropertyController(property);
            if (controller instanceof GTableController)
                throw refusal(errorPrefix + "'" + property.integrationSID + "' is a selection drawn in the rows of a table, whose"
                        + " options only the table's own cells have: a call cannot pick one");
            if (!controller.isColumnShown(property, named.columnKey))
                throw refusal(errorPrefix + "'" + property.integrationSID + "' is a selection the form does not show now, so its"
                        + " options are not on the page");
            if (key.hasUnreadObject()) // a row the client has not read (GUnreadObject): no view has its options
                throw refusal(errorPrefix + "'" + property.integrationSID + "' is a selection, whose options the page has in the"
                        + " rows the form has only");
            if (!property.isList && !row.isEmpty()) { // a row named, the group's own key of it - a tree's path down to it
                GGroupObject group = property.groupObject;
                GGroupObjectValue rowKey = group.getRowKey(row), current = getGroupController(group).getSelectedKey();
                if (rowKey == null || current == null || !rowKey.equals(group.getRowKey(current)))
                    throw refusal(errorPrefix + "'" + property.integrationSID + "' is a selection drawn in a panel, which has the"
                            + " options of the current object of '" + group.getSID() + "' only: make the row the current one first");
            }
            return controller.getValueAt(property, getFullCurrentKey(property, key));
        });
    }
    // the typed core: a resolved property, key and value -> the same classic edit dispatch as a normal user edit - a
    // member's, once it has read what it names (GReactFormData), and the classic changeProperty's. Its cell says it
    // waits for the answer, whatever draws it and whoever sent it: with the value it is given to show meanwhile, or with
    // its own (UNDEFINED) - an optimistic overlay (+ optimistic react through the property's controller,
    // ReactPropertyEntry.setLoadingValueAt), reconciled by requestIndex - and the Promise of its request returned
    @Override
    public JavaScriptObject changeProperty(GPropertyDraw property, GGroupObjectValue key, String actionSID, PValue value, PValue shownValue) {
        return executePropertyEventAction(property, key, actionSID, value, requestIndex -> setLoadingValueAt(property, key, shownValue, requestIndex));
    }
    // maps the public getPropertyValues `mode` to the server async actionSID (the strings coincide). null/'objects' => OBJECTS
    // (the only mode that returns object handles); 'values' => DISTINCT property values; 'change' => the property's edit-time
    // value autocomplete (respects custom INPUT/notNull/custom-change, requires editability). STRICTVALUES is intentionally NOT
    // exposed: it's only `values` + exact-match UX post-processing the platform derives from the filter operator, not an author
    // choice (add an `exactMatch` flag later if ever needed). Returns null for an unknown mode (caller rejects loudly).
    public static String getAsyncActionSID(String mode) {
        if (mode == null || mode.equals(ServerResponse.OBJECTS))
            return ServerResponse.OBJECTS;
        if (mode.equals(ServerResponse.VALUES) || mode.equals(ServerResponse.CHANGE))
            return mode;
        return null;
    }
    // ... and why the call is rejected then: said on the console by the classic grid view, thrown by a member
    public static String getUnknownModeReason(String mode) {
        return "unknown mode '" + mode + "'; expected 'objects' | 'values' | 'change'";
    }
    // ... and why none is looked up for a property shown as echo symbols (a password), as the platform's editors - of a
    // change, of a condition - take no list for it (edit)
    public static String getEchoSymbolsReason(GPropertyDraw property) {
        return "'" + property.integrationSID + "' shows its value as echo symbols: no values are looked up for it";
    }
    // async value lookup (autocomplete / suggestion list) for a form-level / CUSTOM REACT property — the form-level twin
    // of the grid custom view's getAsyncValues (GSimpleStateTableView). The property is a member's own, or one the
    // form's controller names, and the optional row is read as each names rows (GReactFormData.lookupValues); its key
    // is the columnKey, which getFullCurrentKey overlays over the current selection -> suggestions scoped to that row
    // (EMPTY => the property group's current object). The mode picks the server lookup (OBJECTS suggestions vs distinct
    // VALUES vs the edit-time CHANGE autocomplete; CHANGE here targets THIS property's own change action — no
    // property:value concat, that's the JSON-property cell-renderer's special case). Issues through the shared
    // getAsyncValues, answering with a Promise settled by the lookup's own answers - not through checkLast, which drops
    // an earlier lookup's answer once a later one's has come and would leave the Promise pending: the first answer, and,
    // where the server answered it before it was sure of the form's changes (RECHECK), the Promise of the queued one in
    // its `more`
    @Override
    public JavaScriptObject getPropertyValues(String surface, GPropertyDraw property, GGroupObjectValue key, String value, String actionSID, int increaseValuesNeededCount) {
        String refusal = getBatchOrClosedRefusal(surface);
        if (refusal != null)
            return GController.rejectedControllerPromise(refusal);
        AsyncLookup asyncLookup = dispatcher.asyncLookup;
        int editIndex = asyncLookup.next();
        PendingPromise values = new PendingPromise();
        getAsyncValues(value, property, key, actionSID, editIndex, new AsyncCallback<GAsyncResult>() {
            PendingPromise pending = values; // what the next answer settles: the lookup's Promise, then a `more`
            @Override
            public void onFailure(Throwable caught) {
                asyncLookup.receive(editIndex);
                pending.reject(caught.getMessage(), false);
            }
            @Override
            public void onSuccess(GAsyncResult result) {
                asyncLookup.receive(editIndex);
                if (result.asyncs != null && !result.needMoreSymbols) {
                    JavaScriptObject answer = convertToJSObject(result);
                    PendingPromise more = result.moreRequests ? new PendingPromise() : null;
                    if (more != null)
                        GwtClientUtils.setField(answer, "more", more.promise);
                    pending.resolve(answer);
                    pending = more;
                    return;
                }
                // no suggestions: rejected with why, as exec / eval are with the server's message - the query too short
                // for the server to search, said as the platform's editor says it, the lookup cancelled for a later one,
                // or no list in its mode
                boolean cancelled = result.asyncs == null && asyncLookup.hasLater(editIndex);
                String message;
                if (result.needMoreSymbols)
                    message = messages.needMoreSymbols();
                else
                    message = controllerPrefix(surface) + (cancelled ? "a later lookup of the form replaced it: the form looks values up one at a time"
                            : "'" + property.integrationSID + "' has no values to offer in mode '" + actionSID + "'");
                pending.reject(message, cancelled);
            }
        }, increaseValuesNeededCount);
        return values.promise;
    }

    @Override
    public JavaScriptObject getFormController() { // EditManager: the form's JS controller, exposed as the CUSTOM editor's `form` field
        return controller;
    }

    public void setFiltersVisible(GGroupObject groupObject, boolean visible) {
        List<Widget> groupFilters = filterViews.get(groupObject);
        if (groupFilters != null)
            for (Widget filterView : groupFilters)
                GwtClientUtils.setGridVisible(filterView, visible);
    }

    // THE FORM'S CONTROLLERS, made once: who draws what is design data, so they live as long as the form. What draws
    // each group's rows first, in the order of the groups: a TABLE whole - a list group's grid, or a tree, at its top
    // group -: its toolbar and what draws its rows, of the table's kind, each decided once - the platform's or React's
    // (initializeGrid, initializeTree) -, then what goes over them and its groups' own controllers (initializeTable);
    // or a group in PANEL view's own - or TOOLBAR, or POPUP -, with no table; then the form's panel; then the
    // controller of each property and component, from the questions the platform's controllers were made by: the
    // platform's controller of it, or what React has of it, which the projection makes from the platform's
    // (GReactFormData.createPropertyController / createComponentController) - a property's entry where React draws or
    // labels it, a component's descriptor -; then each filter group's; and the projection sets out what it has
    private void initializeControllers() {
        for (GGroupObject group : form.groupObjects)
            if (group.isInTree()) {
                if (group.getUpTreeGroup() == null) // a TREE, whole, at its top group
                    initializeTable(group.parent);
            } else if (group.viewType.isList()) // a GRID, whole
                initializeTable(group.grid);
            else // in PANEL view - or TOOLBAR, or POPUP -: no table
                initializeGroupControllers(group, reactData.createPanelGroupController(group), GUserOrdersController.NONE, GUserFiltersController.NONE);

        // kept even for React: getPlatformPropertyController/update rely on it; it stays empty when only react-owned
        // property readers are skipped, so no panel views are built
        platformFormPanelController = new GPlatformFormPanelController(this);

        // the properties, in the form's order, which is the order of the names a node carries - after the tables, whose
        // controllers draw them (getPlatformPropertyController). A property is ONE owner: all that is sent for it goes
        // to its controller, what labels it included; as a component only its class is sent, which is the platform's
        // to apply (createComponentController)
        for (GPropertyDraw property : form.propertyDraws)
            propertyControllers.put(property, reactData.createPropertyController(property, getPlatformPropertyController(property)));
        initializeComponentControllers(form.mainContainer); // ... the components
        // ... the filter groups with filters - one with none has no view -: one React draws is a part of its group
        for (GRegularFilterGroup filterGroup : form.regularFilterGroups) {
            GFilterGroupController controller = reactData.createFilterGroupController(filterGroup, () -> new GPlatformFilterGroupController(this, filterGroup));
            if (controller != null)
                filterGroupControllers.put(filterGroup, controller);
        }
        reactData.initialize(controller); // ... and the projection sets out what it has, the form's controller named on its views
        initializeBindings();
    }
    // THE BINDINGS of every filter of a filter group and of every property - keys and mouse ones -, bound here once
    // whoever draws them, each through the controller settled for it above: taken with the widget the controller gives,
    // while that is on the page - with none, the event is left to the other bindings -, and pressed through it; in the
    // form's order, the filter groups' first - an empty one too, which the key the form sends later takes
    // (addDynamicBinding). Where an event is taken the modes say - a mouse one in a cell (bindCell) -, not the widget
    private void initializeBindings() {
        for (GRegularFilterGroup filterGroup : form.regularFilterGroups) {
            GFilterGroupController controller = filterGroupControllers.get(filterGroup);
            if (controller != null)
                for (GRegularFilter filter : filterGroup.filters)
                    addBindings(filter.bindingEvents, null, filterGroup.groupObject, controller::getBindingWidget, event -> controller.onBinding(filter));
        }
        for (GPropertyDraw property : form.propertyDraws) {
            GPropertyController controller = propertyControllers.get(property);
            addBindings(property.bindingEvents, property, property.groupObject, () -> controller.getBindingWidget(property), event -> controller.onBinding(property, event));
        }
    }
    private void addBindings(ArrayList<GInputBindingEvent> bindingEvents, GPropertyDraw property, GGroupObject groupObject, Supplier<Widget> widget, BindingExec pressed) {
        for (GInputBindingEvent bindingEvent : bindingEvents) {
            Binding binding = new Binding(groupObject) {
                @Override
                public boolean showing() {
                    return isShowing(widget.get());
                }

                @Override
                public boolean enabled() {
                    return widget.get() != null;
                }

                @Override
                public void exec(Event event) {
                    pressed.exec(event);
                }
            };
            // the slot of its own kind, or of each for the placeholder of a key a property gives itself, which the
            // server sends with no event and so of no kind (PropertyDrawViewProxy.setChangeKey and setChangeMouse) -
            // the key it is sent later takes the slot of its kind (addDynamicBinding)
            GInputEvent inputEvent = bindingEvent.inputEvent;
            for (boolean mouse : inputEvent != null ? new boolean[] {inputEvent instanceof GMouseInputEvent} : new boolean[] {false, true})
                addBinding(createBindingEvent(inputEvent, bindingEvent.env, property, mouse), binding);
        }
    }
    // ... every component, down the design - a grid's record is inside its grid, and so is what it holds -, a property
    // too, as a component (createComponentController)
    private void initializeComponentControllers(GComponent component) {
        componentControllers.put(component, reactData.createComponentController(component, platformComponentController));
        for (GComponent child : component.getChildren())
            initializeComponentControllers(child);
    }

    public Pair<Widget, Boolean> getCaptionWidget() {
        boolean captionInitialized = formContainer.captionInitialized;
        formContainer.captionInitialized = true; // need this for the recreate form
        return new Pair<>(formContainer.getCaptionWidget(), captionInitialized);
    }
    private void initializeParams() {
        hasColumnGroupObjects = false;
        for (GPropertyDraw property : getPropertyDraws()) {
            if (property.hasColumnGroupObjects()) {
                hasColumnGroupObjects = true;
            }

            GGroupObject groupObject = property.groupObject;
            if (groupObject != null && property.isList && !property.hideOrRemove()) {
                groupObject.highlightDuplicateValue |= property.highlightDuplicateValue();

                if (groupObject.columnCount < 10) {
                    GFont font = groupObject.grid != null ? groupObject.grid.font : null;
                    // in theory property renderers padding should be included, but it's hard to do that (there will be problems with the memoization)
                    // plus usually there are no paddings for the property renderers in the table (td paddings are used, and they are included see the usages)
                    groupObject.setColumnSumWidth(groupObject.getColumnSumWidth().add(property.getValueWidth(font, true, true)));
                    groupObject.columnCount++;
                    groupObject.setRowMaxHeight(groupObject.getRowMaxHeight().max(property.getValueHeight(font, true, true)));
                }
            }
        }
    }

    // A TABLE, whole: its toolbar and what draws its rows, of the table's kind (initializeGrid, initializeTree), then
    // what goes over them and its groups' own controllers
    private void initializeTable(GGridProperty table) {
        Pair<GTableController, GToolbarController<?>> made = table.match(this::initializeGrid, this::initializeTree);
        GTableController rows = made.first;
        tableControllers.put(table, rows);
        // its FILTER CONTROLS - the platform's where its toolbar shows the filters (showFilters, a flag of the
        // platform's alone), else none, as the platform builds no filter input controller then to give their commands -
        // and what shows them and the toolbar's button (GFilterControlsToggle)
        GFilterControlsController filterControls = reactData.createFilterControlsController(table, () -> table.toolbar.showFilters ? new GPlatformFilterControlsController(formLayout, table.filterControls) : GFilterControlsController.NONE);
        GFilterControlsToggle toggle = new GFilterControlsToggle(() -> formLayout.update(-1), filterControls, made.second);
        // ... its USER FILTERS - their model, what draws each FILTER and the FILTERS box, and the input of whoever
        // draws what the box holds, given to what draws the rows (GTableController.bindFilter) -
        // (GReactFormData.createFiltersControllers): the platform's rows - of a FILTER, of the box - only where its
        // toolbar shows the filters, and no input then where it would draw the box
        GReactFormData.FiltersControllers filters = reactData.createFiltersControllers(table, rows, this, toggle,
                table.toolbar.showFilters ? new GPlatformFilterRows(this, rows, toggle) : GReactFormData.PlatformFilters.NONE);
        if (filters.input != null)
            rows.bindFilter(filters.input);
        // ... and its USER ORDERS - their model, and what shows and edits them (GReactFormData.createOrdersController):
        // the platform's table, its header, or the platform's ORDERS editor, bound to the rows as the filter input is
        GUserOrdersController userOrders = reactData.createOrdersController(table, rows, this, () -> platformTableControllers.get(table),
                model -> {
                    GPlatformOrdersController editor = new GPlatformOrdersController(formLayout, table.orders, rows, model);
                    rows.bindOrders(editor);
                    return editor;
                });
        for (GGroupObject group : table.getGroups())
            initializeGroupControllers(group, rows.getGroupController(group), userOrders, filters.userFilters);
    }
    // A TABLE of its KIND: its toolbar and what draws its rows, each of the kind the projection answers, the platform's
    // made only then (GReactFormData's create* factories), given back - what draws the rows and the toolbar - for what
    // is every table's (initializeTable): what is the kind's own are its classes, the rows its toolbar is over
    // (GToolbarController<R>), and a grid's update mode. A GRID - a list group's not in a tree -: its update mode as
    // the server starts it, which the platform's toolbar shows as it is made; its TOOLBAR - one the design hides too,
    // told of the changes the server holds back all the same -; then what draws the rows, which gives itself to the
    // toolbar as it is made, whoever draws them
    private Pair<GTableController, GToolbarController<?>> initializeGrid(GGrid grid) {
        GGroupObject group = grid.groupObject;
        manualUpdates.put(group, group.enableManualUpdate);
        pendingUpdates.put(group, false);
        GGridToolbarController toolbar = reactData.createGridToolbarController(grid, () -> new GPlatformGridToolbarController(this, grid));
        gridToolbarControllers.put(group, toolbar);
        GGridController rows = reactData.createGridController(grid, toolbar, () -> platformTable(grid, new GPlatformGridController(this, group, form.userPreferences != null ? extractUserPreferences(form.userPreferences, group) : null, toolbar)));
        return new Pair<>(rows, toolbar);
    }
    // ... a TREE, one for all its groups, the same way
    private Pair<GTableController, GToolbarController<?>> initializeTree(GTreeGroup tree) {
        GToolbarController<GTreeController> toolbar = reactData.createTreeToolbarController(tree, () -> new GPlatformTreeToolbarController(this, tree));
        GTreeController rows = reactData.createTreeController(tree, toolbar, () -> platformTable(tree, new GPlatformTreeController(tree, this, form, toolbar)));
        return new Pair<>(rows, toolbar);
    }
    // ... the platform's table of either, as the projection answers that the platform draws the rows
    private <R extends GPlatformTableController<?, ?, ?>> R platformTable(GGridProperty table, R rows) {
        platformTableControllers.put(table, rows);
        return rows;
    }

    // ... and a group's OWN controllers, once what draws its rows is made: the form's controller of it, what draws its
    // rows gives it - its rows' part where React draws them, else the platform's table (GTableController
    // .getGroupController) -, a panel group's in PANEL view; the models of its user orders and user filters, settled
    // by its table (userOrders, userFilters) - a list's group's, a tree's for all its groups -, none in PANEL view; and
    // where React draws the rows and the platform its platform-drawn properties into each of them - the only rows such
    // a property is drawn in (FormView.isPlatformDrawn) -, the controller of those, made before the properties, whose
    // controller it is (getPlatformPropertyController)
    private void initializeGroupControllers(GGroupObject group, GGroupController controller, GUserOrdersController userOrders, GUserFiltersController userFilters) {
        groupControllers.put(group, controller);
        userOrdersControllers.put(group, userOrders);
        userFiltersControllers.put(group, userFilters);
        for (GPropertyDraw draw : form.propertyDraws)
            if (draw.groupObject == group && draw.isPlatformDrawnPerRow()) {
                addRowsPanelController(group, reactData.getRows(group));
                break;
            }
    }
    // ... made with the view where that is a React component of the group's CUSTOM, and gone with it - the platform's
    // grid shows another view when its toolbar switches them (GReactCustom)
    public GPlatformRowsPanelController addRowsPanelController(GGroupObject group, GReactFormData.Rows rows) {
        GPlatformRowsPanelController rowsPanelController = new GPlatformRowsPanelController(this, group, rows);
        platformRowsPanelControllers.put(group, rowsPanelController);
        return rowsPanelController;
    }
    public void removeRowsPanelController(GGroupObject group) {
        platformRowsPanelControllers.remove(group).remove();
    }

    private GGridUserPreferences[] extractUserPreferences(GFormUserPreferences formPreferences, GGroupObject groupObject) {
        if (formPreferences != null) {
            GGridUserPreferences[] gridPreferences = new GGridUserPreferences[2];
            gridPreferences[0] = findGridUserPreferences(formPreferences.getGroupObjectGeneralPreferencesList(), groupObject);
            gridPreferences[1] = findGridUserPreferences(formPreferences.getGroupObjectUserPreferencesList(), groupObject);
            return gridPreferences;
        }
        return null;
    }

    private GGridUserPreferences findGridUserPreferences(List<GGroupObjectUserPreferences> groupObjectUserPreferences, GGroupObject groupObject) {
        for (GGroupObjectUserPreferences groupPreferences : groupObjectUserPreferences) {
            if (groupObject.getSID().equals(groupPreferences.getGroupObjectSID())) {
                Map<GPropertyDraw, GColumnUserPreferences> columnPreferences = new HashMap<>();
                for (Map.Entry<String, GColumnUserPreferences> entry : groupPreferences.getColumnUserPreferences().entrySet()) {
                    GPropertyDraw property = form.getProperty(entry.getKey());
                    if (property != null) {
                        columnPreferences.put(property, entry.getValue());
                    }
                }
                return new GGridUserPreferences(groupObject, columnPreferences, groupPreferences.getFont(), groupPreferences.getPageSize(), groupPreferences.getHeaderHeight(), groupPreferences.hasUserPreferences());
            }
        }
        return null;
    }

    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> getPivotColumns(GGroupObject groupObject) {
        return form.getPivotColumns(groupObject);
    }

    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> getPivotRows(GGroupObject groupObject) {
        return form.getPivotRows(groupObject);
    }

    public ArrayList<GPropertyDraw> getPivotMeasures(GGroupObject groupObject) {
        return form.getPivotMeasures(groupObject);
    }

    public void executeNotificationAction(final String notification) throws IOException {
        syncResponseDispatch(new ExecuteNotification(notification));
    }

    private void initializeFormSchedulers() {
        for(GFormEvent formEvent : form.asyncExecMap.keySet()) {
            if(formEvent instanceof GFormScheduler)
                scheduleFormScheduler((GFormScheduler) formEvent);
        }
    }

    public Widget getWidget() {
        return formLayout;
    }

    private void scheduleFormScheduler(GFormScheduler formScheduler) {

        Scheduler.get().scheduleFixedPeriod(new Scheduler.RepeatingCommand() {
            @Override
            public boolean execute() {
                if (isVisible()) {
                    if (isShowing(getWidget()) && !MainFrame.isModalPopup()) {
                        executeFormEventAction(formScheduler, new ServerResponseCallback() {
                            public void onSuccess(ServerResponseResult response, Runnable onDispatchFinished) {
                                super.onSuccess(response, onDispatchFinished);
                                if (isVisible() && !formScheduler.fixed) {
                                    scheduleFormScheduler(formScheduler);
                                }
                            }
                        });

//                        if(formScheduler.fixed) {
//                            scheduleFormScheduler(formScheduler);
//                        }
                        return formScheduler.fixed;
                    } else {
                        return true;
                    }
                }
                return false;
            }
        }, formScheduler.period * 1000);
    }

    public void closePressed(EndReason reason) {
        closePressed(reason, false);
    }

    // unshown: the client is closing a form it is not going to show - it arrived for an open answered with another
    // form, or its container was closed while it was on its way. Nobody asked for this close, so nobody is asked
    // about it either: the close carries its own confirmation, and none of what an ordinary one does around it -
    // no close reason to hand the response, no local question, and no optimistic hiding of a form that is in no
    // window to hide
    public void closePressed(EndReason reason, boolean unshown) {
        if (unshown) {
            ExecuteFormEventAction closeAction = new ExecuteFormEventAction(new GFormEventClose(false));
            closeAction.pushAsyncResult = new GPushAsyncClose();
            syncResponseDispatch(closeAction);
        } else
            closePressed(reason, requestIndex -> {});
    }
    // ... an ordinary one, what comes of it told: its request made, or none, the user saying no to closing a form with
    // unsaved changes (asyncCloseFormConfirmed) - what a call closing the form waits for (close)
    private void closePressed(EndReason reason, ExecCallback onExec) {
        executeFormEventAction(new GFormEventClose(reason instanceof CommitReason), new ServerResponseCallback() {
            @Override
            protected Runnable getOnRequestFinished() {
                Runnable requestFinished = super.getOnRequestFinished();
                return () -> {
                    actionDispatcher.editFormCloseReason = null;
                    requestFinished.run();
                };
            }

            @Override
            public void onSuccess(ServerResponseResult response, Runnable onDispatchFinished) {
                actionDispatcher.editFormCloseReason = reason;
                super.onSuccess(response, onDispatchFinished);
            }
        }, onExec);
    }

    private void executeFormEventAction(GFormEvent formEvent, ServerResponseCallback serverResponseCallback) {
        executeFormEventAction(formEvent, serverResponseCallback, requestIndex -> {});
    }
    // ... what comes of it told: the request made, or none, its async exec not run (GAsyncExecutor.cancel)
    private void executeFormEventAction(GFormEvent formEvent, ServerResponseCallback serverResponseCallback, ExecCallback onExec) {
        ExecuteFormEventAction executeFormEventAction = new ExecuteFormEventAction(formEvent);

        GAsyncExec asyncExec = getAsyncExec(form.asyncExecMap.get(formEvent));
        if (asyncExec != null) {
            // a form event is no event of the user's: editEvent is the one this form was opened with
            asyncExec.exec(formsController, this, formContainer, null, new GAsyncExecutor(actionDispatcher, pushAsyncResult -> {
                executeFormEventAction.pushAsyncResult = pushAsyncResult;
                long requestIndex = asyncDispatch(executeFormEventAction, serverResponseCallback);
                onExec.onSuccess(requestIndex);
                return requestIndex;
            }, onExec::onCancel));
        } else {
            onExec.onSuccess(syncDispatch(executeFormEventAction, serverResponseCallback));
        }
    }

    private GAsyncExec getAsyncExec(GAsyncEventExec asyncEventExec) {
        if(asyncEventExec instanceof GAsyncExec)
            return (GAsyncExec) asyncEventExec;
        return null;
    }

    public GPropertyDraw getProperty(String propertyFormName) {
        return form.getProperty(propertyFormName);
    }

    public GPropertyDraw getProperty(int id) {
        return form.getProperty(id);
    }

    public GGroupObject getGroupObject(int groupID) {
        return form.getGroupObject(groupID);
    }

    public void getRemoteChanges() {
        getRemoteChanges(false);
    }

    // the moves waiting stay waiting, to be merged: the server has it asked in its answers - of a LOCALASYNC form, those
    // to the moves that change its data among them -, for the changes made already
    public void getRemoteChanges(boolean forceLocalEvents) {
        asyncResponseDispatch(new GetRemoteChanges(forceLocalEvents), false);
    }

    private boolean formActive = true;

    public void gainedFocus() {
        asyncResponseDispatch(new GainedFocus());
        formActive = true;
    }

    public void lostFocus() {
        formActive = false;
    }

    public void applyRemoteChanges(GFormChangesDTO changesDTO) {
        applyRemoteChanges(GFormChanges.remap(form, changesDTO), changesDTO.requestIndex);
    }

    // a server's delta - the client's own answers to it merged in - is a change of what React draws: published once it
    // is applied whole (GReactFormData.change), a form's first one before its window is measured
    public void applyRemoteChanges(GFormChanges fc, int requestIndex) {
        reactData.change(() -> applyChanges(fc, requestIndex));
    }

    private void applyChanges(GFormChanges fc, int requestIndex) {
        if (hasColumnGroupObjects) // optimization
            fc.gridObjects.foreachEntry((key, value) -> currentGridObjects.put(key, value));

        modifyFormChangesWithModifyObjectAsyncs(requestIndex, fc);

        modifyFormChangesWithChangeCurrentObjectAsyncs(requestIndex, fc);

        modifyFormChangesWithChangeOrdersAsyncs(requestIndex, fc);

        modifyFormChangesWithChangeFiltersAsyncs(requestIndex, fc);

        modifyFormChangesWithChangeRegularFilterAsyncs(requestIndex, fc);

        modifyFormChangesWithChangeTabAsyncs(requestIndex, fc);

        modifyFormChangesWithChangeCollapsedAsyncs(requestIndex, fc);

        modifyFormChangesWithChangePropertyAsyncs(requestIndex, fc);

        modifyFormChangesWithLoadingPropertyAsyncs(requestIndex, fc);

        applyLoadingFilterAsyncs(requestIndex, fc);

        applyKeyChanges(fc, requestIndex);

        applyPropertyChanges(fc);

        applyOrderChanges(fc);

        update(fc, requestIndex);

        // after the update, which builds the platform's rows of the FILTERs the first time
        applyFilterChanges(fc);

        expandCollapseContainers(fc);

        updateRegularFilters(fc);

        activateElements(fc);

        applyNeedConfirm(fc);

        setActiveTabs(fc);

        formLayout.update(requestIndex);

        activateTabs(fc);

        expandContainers(fc);
    }

    public void applyKeyChanges(GFormChanges fc, int requestIndex) {
        fc.gridObjects.foreachEntry((key, value) -> {
            getGroupController(key).updateKeys(key, value, fc, requestIndex);

        });

        fc.objects.foreachEntry((key, value) -> getGroupController(key).updateCurrentKey(value));
    }

    // before the tables update: a pivot starts with the group's reported sortings
    private void applyOrderChanges(GFormChanges fc) {
        fc.userOrders.foreachEntry((group, orders) -> userOrdersControllers.get(group).updateOrders(group, orders));
    }

    // filters equal to the ones the client has are shown already: a condition the user is editing stays as it is;
    // other ones are the form's now, and the model of the group's user filters takes them
    // (GUserFiltersController.updateFilters)
    private void applyFilterChanges(GFormChanges fc) {
        fc.userFilters.foreachEntry((group, filters) -> {
            if (!filters.equals(currentFilters.get(group))) {
                currentFilters.put(group, filters);
                userFiltersControllers.get(group).updateFilters(group, GPropertyFilter.getConditions(form, group, filters));
            }
        });
    }

    private void applyPropertyChanges(GFormChanges fc) {
        // a drop is its property's values gone, so it goes where they go (updatePropertyChanges): to the property's
        // controller. It need not wait for the values: the server sends a property EITHER with its values OR in the
        // drop set (FormInstance: shown, else dropped if it was shown), and the optimistic reconciliation above never
        // puts a value back for a dropped one
        fc.dropProperties.forEach(property -> getPropertyController(property).dropProperty(property));

        // Native value readers create the property's view/state before extra readers address it.
        updatePropertyChanges(fc, false);
        updatePropertyChanges(fc, true);
    }

    // a reader's values go to the controller of its owner - the property, the group, the component it is of - told what
    // kind of reader it is (GPropertyReader.update)
    private void updatePropertyChanges(GFormChanges fc, boolean extras) {
        fc.properties.foreachEntry((reader, values) -> {
            if ((reader instanceof GExtraPropertyReader) != extras)
                return;
            boolean partial = fc.updateProperties.contains(reader);
            reader.update(this, values, partial);
        });
    }
    public void update(GFormChanges fc, int requestIndex) {
        fc.updateStateObjects.foreachEntry((group, pending) -> {
            GGridToolbarController toolbar = gridToolbarControllers.get(group);
            if (toolbar != null && pending != isUpdatePending(group)) {
                pendingUpdates.put(group, pending);
                toolbar.updateState(pending);
            }
        });

        tableControllers.foreachValue(table -> table.update(requestIndex, fc));

        platformRowsPanelControllers.foreachValue(GPlatformRowsPanelController::update);

        platformFormPanelController.update();
    }

    // the tabs the server has made active are the ones it has, before the layout selects a tab where none is selected
    private void setActiveTabs(GFormChanges fc) {
        for (GComponent component : fc.activateTabs) {
            TabbedContainerView tabbedView = getTabbedView(component);
            if (tabbedView != null)
                tabbedView.setActiveTab(component);
        }
    }

    // ... and selected once the layout has shown or hidden them
    private void activateTabs(GFormChanges fc) {
        for(GComponent component : fc.activateTabs)
            activateTab(component);
        if (!fc.activateTabs.isEmpty())
            formLayout.updatePanels(); // as a user's selection of a tab does (setTabActive)
    }

    private void activateElements(GFormChanges fc) {
        Scheduler.get().scheduleDeferred(() -> {
            for(GPropertyDraw propertyDraw : fc.activateProps)
                focusProperty(propertyDraw);
        });
    }

    private void applyNeedConfirm(GFormChanges fc) {
        needConfirm = fc.needConfirm;
    }

    // whether closing this form would ask the user first, as the server last said: what the async close goes by,
    // and what a FORMS window's close-delay goes by when it decides not to ask at all
    public boolean needConfirm() {
        return needConfirm;
    }

    // the filter the server reports selected in a filter group, which it has applied already, is shown by the filter
    // group's controller: nothing is sent
    private void updateRegularFilters(GFormChanges fc) {
        for (Map.Entry<GRegularFilterGroup, GRegularFilter> entry : fc.regularFilters.entrySet()) {
            GFilterGroupController controller = filterGroupControllers.get(entry.getKey());
            if (controller != null) // a filter group with no filters has no controller
                controller.showFilter(entry.getValue());
        }
    }

    private void expandCollapseContainers(GFormChanges formChanges) {
        for (GContainer container : formChanges.collapseContainers) {
            setContainerExtCollapsed(container, true);
        }

        for (GContainer container : formChanges.expandContainers) {
            setContainerExtCollapsed(container, false);
        }
    }

    private void setContainerExtCollapsed(GContainer container, boolean collapsed) {
        Collapsible collapsible = getCollapsible(container);
        if (collapsible != null)
            collapsible.setExtCollapsed(collapsed);
    }

    private void expandContainers(GFormChanges fc) {
        for (GContainer container : fc.expandContainers) {
            Collapsible collapsible = getCollapsible(container);
            if (collapsible != null)
                collapsible.expand();
        }
    }

    // what collapses a container, null where it has none - its caption, its popup's button: a container React draws has
    // no view, a platform-drawn one React places no caption -: what collapseContainer and expandContainer take, and the
    // form's state says (GFormState)
    public Collapsible getCollapsible(GContainer container) {
        Widget childWidget = getChildWidget(container);
        return childWidget instanceof Collapsible ? (Collapsible) childWidget : null;
    }
    // ... and whether its own tab or collapse hides a component from the user: a tab its tabbed container does not show
    // selected, a container collapsed - a popup container closed -: what the form's state says of what it gives
    // (GFormState: `components`' active and collapsed, and so what hides a property, up from its `component`), and what
    // no popup is opened under (PopupButton.canExpand)
    public boolean isNotShown(GComponent component) {
        TabbedContainerView tabbedView = getTabbedView(component);
        if (tabbedView != null)
            return tabbedView.getSelectedTab() != component;
        Collapsible collapsible = component instanceof GContainer ? getCollapsible((GContainer) component) : null;
        return collapsible != null && collapsible.isCollapsed();
    }
    private Widget getChildWidget(GContainer container) {
        GAbstractContainerView parentContainerView = container.container != null ? formLayout.getContainerView(container.container) : null;
        return parentContainerView != null ? parentContainerView.getChildWidget(container) : null;
    }

    private void modifyFormChangesWithModifyObjectAsyncs(final int currentDispatchingRequestIndex, GFormChanges fc) {
        for (Iterator<ModifyObject> iterator = pendingModifyObjectRequests.iterator(); iterator.hasNext(); ) {
            ModifyObject modifyObject = iterator.next();
            if (modifyObject.requestIndex <= currentDispatchingRequestIndex) {
                iterator.remove();

                GGroupObject groupObject = modifyObject.object.groupObject;
                // делаем обратный modify, чтобы удалить/добавить ряды, асинхронно добавленные/удалённые на клиенте, если с сервера не пришло подтверждение
                // возможны скачки и путаница в строках на удалении, если до прихода ответа position утратил свою актуальность
                // по этой же причине не заморачиваемся запоминанием соседнего объекта
                if(!fc.gridObjects.containsKey(groupObject)) {
                    getGroupController(groupObject).modifyGroupObject(modifyObject.value, !modifyObject.add, modifyObject.position);
                }
            }
        }

        for (Iterator<ModifyObject> iterator = pendingModifyObjectRequests.iterator(); iterator.hasNext(); ) {
            ModifyObject modifyObject = iterator.next();
            ArrayList<GGroupObjectValue> gridObjects = fc.gridObjects.get(modifyObject.object.groupObject);
            if (gridObjects != null) {
                if (modifyObject.add) {
                    gridObjects.add(modifyObject.value);
                } else {
                    if(!gridObjects.remove(modifyObject.value)) { //could be removed in previous formChange (for example, two async groupChanges)
                        iterator.remove();
                    }
                }
            }
        }
    }

    // an answer older than a pending choice of a group's current object reports nothing of it - and, in a tree,
    // nothing of any group of the tree: a row chosen there is the tree's current node, the path above it set and the
    // groups below it dropped with it (GroupObjectInstance.change), so a report of any of them older than the choice is
    // stale. The choice itself was shown as it was made (changeGroupObject); its answer reports the node only where the
    // server read the tree's rows anew for it
    private void modifyFormChangesWithChangeCurrentObjectAsyncs(final long currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangeCurrentObjectsRequests.foreachEntry((group, requestIndex) -> {
            if (requestIndex <= currentDispatchingRequestIndex)
                pendingChangeCurrentObjectsRequests.remove(group);
            else // ... of every group of its table: a tree's whole, a grid's one
                for (GGroupObject tableGroup : group.getDrawComponent().getGroups())
                    fc.objects.remove(tableGroup);
        });
    }

    private void modifyFormChangesWithChangeOrdersAsyncs(final long currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangeOrdersRequests.foreachEntry((group, requestIndex) -> {
            if (requestIndex > currentDispatchingRequestIndex)
                fc.userOrders.remove(group);
        });
    }

    private void modifyFormChangesWithChangeFiltersAsyncs(final long currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangeFiltersRequests.foreachEntry((group, requestIndex) -> {
            if (requestIndex > currentDispatchingRequestIndex)
                fc.userFilters.remove(group);
        });
    }

    // the filter the server reports selected in a filter group while a request selecting one there is not answered is
    // older than what the filter group shows
    private void modifyFormChangesWithChangeRegularFilterAsyncs(final long currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangeRegularFilterRequests.foreachEntry((filterGroup, requestIndex) -> {
            if (requestIndex <= currentDispatchingRequestIndex)
                pendingChangeRegularFilterRequests.remove(filterGroup);
            else
                fc.regularFilters.remove(filterGroup);
        });
    }

    // the tab the server reports made active in a tabbed container while a request selecting one there is not answered
    // is older than the tab shown
    private void modifyFormChangesWithChangeTabAsyncs(final long currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangeTabRequests.foreachEntry((tabbedPane, requestIndex) -> {
            if (requestIndex <= currentDispatchingRequestIndex)
                pendingChangeTabRequests.remove(tabbedPane);
            else
                fc.activateTabs.removeIf(tab -> tabbedPane.equals(tab.container));
        });
    }

    // a container the server reports collapsed or expanded while a request collapsing or expanding it is not answered
    // is older than what the container shows
    private void modifyFormChangesWithChangeCollapsedAsyncs(final long currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangeCollapsedRequests.foreachEntry((container, requestIndex) -> {
            if (requestIndex <= currentDispatchingRequestIndex)
                pendingChangeCollapsedRequests.remove(container);
            else {
                fc.collapseContainers.removeIf(container::equals);
                fc.expandContainers.removeIf(container::equals);
            }
        });
    }

    private void modifyFormChangesWithChangePropertyAsyncs(final int currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingChangePropertyRequests.foreachEntry((property, values) -> values.foreachEntry((keys, change) -> {
            long requestIndex = change.requestIndex;
            if (requestIndex <= currentDispatchingRequestIndex) {
                removeFromDoubleMap(pendingChangePropertyRequests, property, keys);

                // whether the form shows it now is its controller's answer: the platform's, or what React has of it
                boolean propertyShown = !(property instanceof GPropertyDraw)
                        || (!fc.dropProperties.contains((GPropertyDraw) property) && getPropertyController((GPropertyDraw) property).isPropertyShown((GPropertyDraw) property));
                // an answer that holds the property's values back brings none of them, but the server may have changed
                // them: the change stays as the cell shows it
                if(propertyShown && !isPendingRead(fc, property)) {
                    NativeHashMap<GGroupObjectValue, PValue> propertyValues = fc.properties.get(property);
                    if (propertyValues == null) {
                        // включаем изменение на старое значение, если ответ с сервера пришел, а новое значение нет
                        propertyValues = new NativeHashMap<>();
                        fc.properties.put(property, propertyValues);
                        fc.updateProperties.add(property);
                    }

                    if (fc.updateProperties.contains(property) && !propertyValues.containsKey(keys)) {
                        propertyValues.put(keys, change.oldValue);
                    }
                }
            }
        }));

        pendingChangePropertyRequests.foreachEntry((property, values) -> {
            final NativeHashMap<GGroupObjectValue, PValue> propertyValues = fc.properties.get(property);
            if (propertyValues != null) {
                values.foreachEntry((key, change) -> {
                    // the value the server has made of the requests before this one: the one it goes back to if it fails
                    if (propertyValues.containsKey(key))
                        change.oldValue = propertyValues.get(key);
                    propertyValues.put(key, change.newValue);
                });
            }
        });
    }

    // whether the delta says the server holds the property's values back (GPendingReader)
    private static boolean isPendingRead(GFormChanges fc, GPropertyReader property) {
        NativeHashMap<GGroupObjectValue, PValue> pending = property instanceof GPropertyDraw ? fc.properties.get(((GPropertyDraw) property).pendingReader) : null;
        return pending != null && PValue.getBooleanValue(pending.get(GGroupObjectValue.EMPTY));
    }

    private void modifyFormChangesWithLoadingPropertyAsyncs(final int currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingLoadingPropertyRequests.foreachEntry((property, values) -> values.foreachEntry((keys, requestIndex) -> {
            if (requestIndex <= currentDispatchingRequestIndex) {

                removeFromDoubleMap(pendingLoadingPropertyRequests, property, keys);

                // as its controller has it
                if(!fc.dropProperties.contains(property) && getPropertyController(property).isPropertyShown(property)) {
                    NativeHashMap<GGroupObjectValue, PValue> propertyLoadings = fc.properties.get(property.loadingReader);
                    if (propertyLoadings == null) {
                        propertyLoadings = new NativeHashMap<>();
                        fc.properties.put(property.loadingReader, propertyLoadings);
                        // the cells whose requests are answered, the others' loading kept: what React keeps of the
                        // reader merges it (the platform's views merge every loading they are given)
                        fc.updateProperties.add(property.loadingReader);
                    }
                    propertyLoadings.put(keys, null);
                }
            }
        }));
    }

    private void applyLoadingFilterAsyncs(final int currentDispatchingRequestIndex, final GFormChanges fc) {
        pendingLoadingFilterRequests.foreachEntry((filter, requestIndex) -> {
            if (requestIndex <= currentDispatchingRequestIndex) {

                pendingLoadingFilterRequests.remove(filter);

                filter.updateLoading(false);
            }
        });
    }

    public GPlatformPropertyController getPlatformPropertyController(GPropertyDraw property) {
        // a platform-drawn property is a grid property, so without this it would be routed to its group's controller -
        // which for a group React draws is a set of deliberate no-ops, and its values would be dropped on the way
        if (property.isPlatformDrawnPerRow()) {
            // initializeControllers makes one for every group holding such a property, by this very predicate, so a
            // miss is a broken invariant rather than a case to fall through - falling through would route the property
            // to its group's controller and drop its values there in silence
            GPlatformRowsPanelController rowsPanelController = platformRowsPanelControllers.get(property.groupObject);
            assert rowsPanelController != null;
            return rowsPanelController;
        }

        if(property.isList) // its table's, where the platform draws the rows - none where React does
            return platformTableControllers.get(property.groupObject.getDrawComponent());
        else
            return platformFormPanelController;
    }

    // the form's controller of an owner: where all it sends for the owner goes (initializeControllers). What React
    // draws and keeps nothing of has the one that keeps nothing, and nothing is sent for it: a property React carries by
    // no name - the platform's own COUNT of a list group, the pivot's - (GPropertyController.NONE), a component React
    // draws that the design does not name (GComponentController.NONE); what a delta carries of it all the same is
    // dropped, the rest of the delta applied
    public GGroupController getGroupController(GGroupObject group) {
        return groupControllers.get(group);
    }
    public GPropertyController getPropertyController(GPropertyDraw property) {
        return propertyControllers.get(property);
    }
    public GComponentController getComponentController(GComponent component) {
        return componentControllers.get(component);
    }
    // THE FORM ITSELF as the user changes it (controller.form.activate, close) - what ACTIVATE FORM and CLOSE FORM do
    // of the forms their address names (FormsController), for this one: what a click on its tab does, and on the tab's
    // close button. So of a form a forms window holds: what is in none - a float, a popup, an in-place editor, a form
    // in a container of another - has no tab, and what closes it is where it is shown. Neither is made in a batch: the
    // requests they make - the form's focus, its close - are none a batch carries (FormDispatchAsync.sendBatch), and a
    // call after a close would be made in a form that goes
    private FormDockable getDockable(String surface, String asked) {
        String refusal = getBatchOrClosedRefusal(surface);
        if (refusal != null)
            throw GwtClientUtils.refusal(refusal);
        if (!(formContainer instanceof FormDockable))
            throw GwtClientUtils.refusal(controllerPrefix(surface) + "the form is in no FORMS window: only a form docked into one is " + asked + " by this call");
        return (FormDockable) formContainer;
    }
    // ... made the current one - and said not to be where its window did not make it so: a window that is not shown,
    // a form that one opened from it blocks, a modal popup over the page
    public void activate(String surface) {
        FormDockable dockable = getDockable(surface, "made the current one");
        formsController.setCurrentForm(dockable);
        if (MainFrame.getCurrentForm() != dockable)
            throw GwtClientUtils.refusal(controllerPrefix(surface) + "the form is not made the current one: its FORMS window is not shown, a form"
                    + " opened from it blocks it, or a modal popup is open");
    }
    // ... and closed, by the ordinary close - a request: a form with unsaved changes asks the user first, and stays if
    // the answer is no -, the Promise of the close returned, its request's or, with a no, resolved (requestPromise). An
    // edit under way in it is committed first, as a key of the form's commits it (checkCommitEditing): the answer to
    // the close would wait for the editor to end. A form that one opened from it blocks is not closed while that one
    // is open: its tab offers no close then
    public JavaScriptObject close(String surface) {
        getDockable(surface, "closed");
        if (isBlocked())
            throw GwtClientUtils.refusal(controllerPrefix(surface) + "the form is blocked by a form opened from it, and is not closed while that one is open");
        checkCommitEditing();
        return requestPromise(call -> closePressed(CancelReason.HIDE, call));
    }

    // THE FORM'S CHROME as the user changes it (controller.form.activateTab, collapseContainer, expandContainer): what a
    // click on a tab's header, or on a container's caption, does, its request sent as the click sends it (setTabActive,
    // setContainerCollapsed) - the server goes by it: ACTIVE TAB, ON TAB, ON COLLAPSE / EXPAND, a tab's data. What the
    // server decides the client only shows (setActiveTabs, setContainerExtCollapsed), telling it nothing. A component
    // is named by its name in the design - a tab may be a property, PROPERTY(...), or a table, GRID(...), a tabbed
    // container has as a tab of its own, as the server's ACTIVATE TAB takes them -; what a CUSTOM REACT component draws
    // or places that component shows, and is refused, as the server refuses its ACTIVATE TAB and COLLAPSE / EXPAND there
    private GComponent readComponent(String errorPrefix, String name, String kind) {
        if (name == null)
            throw refusal(errorPrefix + "takes the name of a " + kind + ", as a string");
        GComponent component = form.mainContainer.findComponentBySID(name);
        if (component == null)
            throw refusal(errorPrefix + "unknown " + kind + " '" + name + "'");
        if (component.getReactPlace() != null)
            throw refusal(errorPrefix + "'" + name + "' is drawn or placed by a CUSTOM REACT component, which shows it itself");
        return component;
    }
    private GContainer readContainer(String errorPrefix, String name) {
        GComponent component = readComponent(errorPrefix, name, "container");
        if (!(component instanceof GContainer))
            throw refusal(errorPrefix + "'" + name + "' is no container");
        return (GContainer) component;
    }
    // ... a tab selected: one shown in its tabbed container - the user selects no other -, and only in that container:
    // a tab inside a tab not selected is selected there all the same, shown once the outer one is
    public JavaScriptObject activateUserTab(String surface, String name) {
        String errorPrefix = controllerPrefix(surface);
        GComponent tab = readComponent(errorPrefix, name, "tab");
        TabbedContainerView tabbedView = getTabbedView(tab);
        if (tabbedView == null)
            throw refusal(errorPrefix + "'" + name + "' is no tab: the container it is in is not tabbed");
        if (!tabbedView.isTabVisible(tab))
            throw refusal(errorPrefix + "tab '" + name + "' is not shown, so it cannot be selected");
        return requestPromise(call -> {
            // the click sends the tab unless it is selected already (TabbedContainerView.onTabSelected), its request
            // then kept as the container's (setTabActive)
            Long selected = pendingChangeTabRequests.get(tab.container);
            tabbedView.activateTab(tab);
            Long requestIndex = pendingChangeTabRequests.get(tab.container);
            if (requestIndex != null && !requestIndex.equals(selected))
                call.onSuccess(requestIndex);
            else
                call.onCancel();
        });
    }
    // ... and a container collapsed or expanded: one with a caption that collapses it, or a popup container, closed or
    // opened - the user has nothing else to click
    public JavaScriptObject changeUserCollapsed(String surface, String name, boolean collapsed) {
        String errorPrefix = controllerPrefix(surface);
        GContainer container = readContainer(errorPrefix, name);
        Collapsible collapsible = getCollapsible(container);
        if (collapsible == null)
            throw refusal(errorPrefix + "container '" + name + "' is not collapsible: it has no caption that collapses it, nor is it a popup");
        if (!collapsed && !collapsible.canExpand())
            throw refusal(errorPrefix + "container '" + name + "' is not shown, so it cannot be expanded");
        return requestPromise(call -> {
            if (collapsible.isCollapsed() == collapsed)
                call.onCancel();
            else { // shown and sent, as a click on its caption or its button shows and sends it
                collapsible.setCollapsed(collapsed);
                call.onSuccess(setContainerCollapsed(container, collapsed));
            }
        });
    }
    // a ROW of a group as a call names it - by its KEY, as the page shows it (lsfusion-row, a React view's rows), or by
    // its OBJECTS' VALUES (GGroupObjectValue.readObjectValues) -: the row of the key among the rows the form has of the
    // group, whoever draws them. A key is looked up as it is first, as a view's is among its own rows - a tree's too,
    // which no group's objects read back -, then read back (fromKeyString): another spelling of a row's key - 250.0 for
    // 250 - is that row. Of a group not in a tree, what names no row the form has is a row the client may not have read,
    // each object given by its value (GUnreadObject), which the server finds in the request the row is sent with
    // (RemoteForm.deserializeRowKeysValues). What names no row is refused; null for what is no group of the form's, for
    // the method to say. What the page's tool reads a row by (WebMCP). Beside a group it is the row the call makes the
    // current one: one the client has not read not in a batch, whose calls after it would take the current row the page
    // has, the one before
    public GGroupObjectValue readRow(String groupSID, JavaScriptObject row) {
        GGroupObject group = form.getGroupObject(groupSID);
        if (group == null)
            return null;
        GGroupObjectValue read = readRow(group, row);
        if (read.hasUnreadObject() && dispatcher.isBatching())
            throw GwtClientUtils.refusal(describeRow(row) + " names a row of group '" + groupSID + "' the client has not read, which"
                    + " becomes the current one when the server answers: a call beside a group takes it alone, not in `batch`");
        return read;
    }
    private GGroupObjectValue readRow(GGroupObject group, JavaScriptObject row) {
        String key = GGroupObjectValue.readKeyString(row);
        GGroupObjectValue found = key != null ? findRow(group, key) : null;
        if (found != null)
            return found;
        GGroupObjectValue read = key == null ? GGroupObjectValue.readObjectValues(group.getRowObjects(), row)
                : !group.isInTree() ? GGroupObjectValue.fromKeyString(group, key) : null;
        if (read != null) {
            GGroupObjectValue had = findRow(group, read.toKeyString(form));
            if (had != null)
                return had;
            if (!group.isInTree())
                return read.toUnread();
        }
        throw GwtClientUtils.refusal(describeRow(row) + " is no row the form has of group '" + group.getSID() + "': a row is named"
                + " by its key, as the state gives it, or by the values of its objects, `{object: value}`, each by its name - "
                + GGroupObjectValue.getNames(group.getRowObjects()).replace(",", ", "));
    }
    // ... and the row as a message names it: a key quoted, the objects' values as JSON
    private static String describeRow(JavaScriptObject row) {
        String key = GGroupObjectValue.readKeyString(row);
        return key != null ? "'" + key + "'" : GwtClientUtils.jsonStringify(row);
    }
    // ... the row of a key among the rows the form has of a group, whoever draws them, null for none: what the form's
    // controller names a row by too (GReactFormData.Verbs.findRow)
    @Override
    public GGroupObjectValue findRow(GGroupObject group, String key) {
        return getGroupController(group).findRow(form, group, key);
    }
    // ... and a row of a property's group, the property named as the form's controller names one (readFormProperty) -
    // one grouped in COLUMNS too, whose column a call names apart (getValues): a property of the form level has no rows
    public GGroupObjectValue readPropertyRow(String name, JavaScriptObject row) {
        GPropertyDraw property = readFormProperty(form, "", name);
        if (property.groupObject == null)
            throw noRowsOfFormLevel("", name);
        return readRow(property.groupObject, row);
    }

    // the controller drawing this platform-drawn property, for whoever is placing one of its per-row renderers
    public GPlatformRowsPanelController getRowsPanelController(GPropertyDraw property) {
        return platformRowsPanelControllers.get(property.groupObject);
    }

    public FormDockable getFormDockableContainer(boolean isDockedModal) {
        if (isDockedModal) {
            FormContainer contextContainer = getContextContainer();
            return contextContainer instanceof FormDockable ? (FormDockable) contextContainer : null;
        } else {
            return null;
        }
    }

    private FormContainer getContextContainer() {
        GFormController contextForm = getContextForm();
        return contextForm != null ? contextForm.formContainer : null;
    }

    private GFormController getContextForm() {
        if (formHidden) {
            GFormController contextForm = formContainer.getContextForm();
            return contextForm != null ? contextForm.getContextForm() : null;
        } else {
            return this;
        }
    }

    public void onServerInvocationResponse(ServerResponseResult response) {
        formsController.onServerInvocationResponse(response, getAsyncFormController(response.requestIndex));
    }

    public void onServerInvocationFailed(ExceptionResult exceptionResult) {
        formsController.onServerInvocationFailed(getAsyncFormController(exceptionResult.requestIndex));
        applyRemoteChanges(new GFormChanges(), (int) exceptionResult.requestIndex);
    }

    // a current object chosen and sent at once - by a view of the platform's that waits for the answer (a popup of its
    // record), by a view's call (changeCurrentObject) -: as one sent later (changeGroupObjectLater), sent now with every
    // move still waiting, as the last one made; the index of its request
    public long changeGroupObject(final GGroupObject group, GGroupObjectValue key, GChangeSelection changeSelection, NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows) {
        changeGroupObjectLater(group, key, changeSelection, changeSelectionRows);
        commitDelayedGroupObjectChanges();
        return pendingChangeCurrentObjectsRequests.get(group);
    }

    private void pendingChangeGroupObject(GGroupObject group, NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows, long requestIndex) {
        pendingChangeCurrentObjectsRequests.put(group, requestIndex);
        if(changeSelectionRows != null)
            pendingChangeSelectionRows(group, changeSelectionRows, requestIndex);
    }
    private void pendingChangeSelectionRows(GGroupObject group, NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows, long requestIndex) {
        changeSelectionRows.foreachEntry((k, v) -> putToDoubleNativeMap(pendingChangePropertyRequests, group.rowSelectReader, k, new Change(requestIndex, v, getPendingOldValue(group.rowSelectReader, k, GridDataRecord.invertSelect(v)))));
    }

    private final NativeSIDMap<GGroupObject, NativeHashMap<GGroupObjectValue, PValue>> delayedChangeSelectionRows = new NativeSIDMap<>();
    private final NativeLinkedSIDMap<GGroupObject, GChangeSelection> delayedChangeSelections = new NativeLinkedSIDMap<>();

    // a current object chosen - a move in the platform's grid or tree, a column of a property in columns -, sent 50 ms
    // later, the last of a group's moves made by then (a move in another selection mode sends the one before it at once,
    // and what waits with it)
    public void changeGroupObjectLater(final GGroupObject group, final GGroupObjectValue key, GChangeSelection changeSelection, NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows) {
        GChangeSelection delayedChangeSelection = delayedChangeSelections.get(group);
        if (delayedChangeSelections.containsKey(group) && delayedChangeSelection != changeSelection) {
            commitDelayedGroupObjectChanges();
        }

        // we need to pend at once until we'll get the real request index
        pendingChangeGroupObject(group, changeSelectionRows, Long.MAX_VALUE);
        if(changeSelectionRows != null)
            delayedChangeSelectionRows.computeIfAbsent(group, g -> new NativeHashMap<>()).putAll(changeSelectionRows);
        delayedChangeSelections.put(group, changeSelection); // put last: the last one made, of the moves waiting
        // ... and told at once to whoever draws the rows, as it is chosen (reconciled later by fc.objects): told when
        // sent, it would take the place of a choice made since - but a row named by its key (GUnreadObject), which the
        // client has not read: no view has it, so the row comes as the current one with the answer
        if (!key.hasUnreadObject())
            getGroupController(group).changeCurrentKey(key);

        DeferredRunner.get().scheduleGroupObjectChange(group, new DeferredRunner.AbstractCommand() {
            @Override
            public void execute() {
                delayedChangeSelections.remove(group);
                // the other groups' moves wait on, or are sent after it, in their order
                long requestIndex = asyncResponseDispatch(new ChangeGroupObject(group.ID, key, changeSelection), false);
                pendingChangeGroupObject(group, delayedChangeSelectionRows.remove(group), requestIndex);
            }
        });
    }
    // the moves of the form's groups still waiting, sent now, in the order they were made, as they would go - a tree's
    // wait one per group, and the last one made is where the tree is -, before what has to come after them
    private void commitDelayedGroupObjectChanges() {
        delayedChangeSelections.foreachKey(DeferredRunner.get()::commitDelayedGroupObjectChange);
    }

    public void pasteExternalTable(ArrayList<GPropertyDraw> propertyList, ArrayList<GGroupObjectValue> columnKeys, List<List<String>> table, List<List<String>> patterns) {
        pasteExternalTable(propertyList, columnKeys, table, patterns, false);
    }

    public long pasteExternalTable(ArrayList<GPropertyDraw> propertyList, ArrayList<GGroupObjectValue> columnKeys, List<List<String>> table, List<List<String>> patterns, boolean forceGroupChange) {
        ArrayList<ArrayList<Object>> values = new ArrayList<>();
        ArrayList<ArrayList<String>> rawValues = new ArrayList<>();

        for (int j = 0; j < table.size(); j++) {
            List<String> sRow = table.get(j);
            List<String> pRow = patterns.get(j);
            ArrayList<Object> valueRow = new ArrayList<>();
            ArrayList<String> rawValueRow = new ArrayList<>();

            for (int i = 0, propertyColumns = propertyList.size(); i < propertyColumns; i++) {
                GPropertyDraw property = propertyList.get(i);
                String sCell = i < sRow.size() ? sRow.get(i) : null;
                String pCell = i < pRow.size() ? pRow.get(i) : null;

                valueRow.add(parsePasteCell(property, sCell, pCell));
                rawValueRow.add(sCell);
            }
            values.add(valueRow);
            rawValues.add(rawValueRow);
        }

        final ArrayList<Integer> propertyIdList = new ArrayList<>();
        for (GPropertyDraw propertyDraw : propertyList) {
            propertyIdList.add(propertyDraw.ID);
        }

        return syncResponseDispatch(new PasteExternalTable(propertyIdList, columnKeys, values, rawValues, forceGroupChange));
    }

    public void copyExternalTable(ArrayList<GPropertyDraw> propertyList, ArrayList<GGroupObjectValue> columnKeys, Consumer<List<List<String>>> callback, Consumer<Throwable> failed) {
        final ArrayList<Integer> propertyIdList = new ArrayList<>();
        for (GPropertyDraw propertyDraw : propertyList) {
            propertyIdList.add(propertyDraw.ID);
        }

        asyncDispatch(new CopyExternalTable(propertyIdList, columnKeys), new SimpleRequestCallback<CopyExternalTableResult>() {
            @Override
            protected void onSuccess(CopyExternalTableResult result) {
                // Process values with convertFileValue and formatCopy (symmetrical to paste)
                ArrayList<ArrayList<Object>> values = result.getValues();
                ArrayList<ArrayList<String>> rawValues = result.getRawValues();
                List<List<String>> table = new ArrayList<>();

                for (int j = 0; j < values.size(); j++) {
                    ArrayList<Object> valueRow = values.get(j);
                    ArrayList<String> rawValueRow = rawValues.get(j);
                    ArrayList<String> stringRow = new ArrayList<>();

                    for (int i = 0; i < propertyList.size() && i < valueRow.size(); i++) {
                        GPropertyDraw property = propertyList.get(i);
                        Object value = valueRow.get(i);
                        String rawValue = rawValueRow.get(i);

                        // Convert file values (symmetrical to convertFileValueBack in paste)
                        PValue pValue = PValue.convertFileValue((Serializable) value);

                        // Format for clipboard (symmetrical to parsePaste in paste)
                        GType copyType = property.getPasteType();

                        stringRow.add(copyType != null ? property.formatCopy(pValue, copyType, property.getPattern()) : rawValue);
                    }
                    table.add(stringRow);
                }

                callback.accept(table);
            }
            @Override
            public void onFailure(ExceptionResult exceptionResult) {
                super.onFailure(exceptionResult);
                failed.accept(exceptionResult.throwable);
            }
        });
    }

    // a cell's pasted text as the server takes it, of a table pasted or of one cell: parsed by the type the property's
    // change takes a paste in, else by its paste type, and put as the server reads it (PValue.convertFileValueBack)
    private static Serializable parsePasteCell(GPropertyDraw property, String text, String pattern) {
        GType type = property.getPasteChangeType();
        return PValue.convertFileValueBack(property.parsePaste(text, type != null ? type : property.getPasteType(), pattern));
    }

    public void pasteValue(ExecuteEditContext editContext, String sValue, boolean forceGroupChange) {
        GPropertyDraw property = editContext.getProperty();
        GType externalType = property.getPasteChangeType();
        String pattern = editContext.getUpdateContext().getPattern();
        if(externalType != null) {
            changeProperty(editContext, property.parsePaste(sValue, externalType, pattern), forceGroupChange, GEventSource.PASTE, null);
        } else if (!forceGroupChange) {
            Serializable value = parsePasteCell(property, sValue, pattern);
            syncResponseDispatch(new PasteValue(property.ID, getFullCurrentKey(property, editContext.getFullKey()), value, sValue));
        } else {
            ArrayList<GPropertyDraw> propertyList = new ArrayList<>();
            propertyList.add(property);
            ArrayList<GGroupObjectValue> columnKeys = new ArrayList<>();
            columnKeys.add(editContext.getColumnKey());
            ArrayList<String> row = new ArrayList<>();
            row.add(sValue);
            List<List<String>> table = new ArrayList<>();
            table.add(row);
            ArrayList<String> rowPattern = new ArrayList<>();
            rowPattern.add(pattern);
            List<List<String>> tablePattern = new ArrayList<>();
            tablePattern.add(rowPattern);

            pasteExternalTable(propertyList, columnKeys, table, tablePattern, forceGroupChange);
        }
    }

    public void changePageSizeAfterUnlock(final GGroupObject groupObject, final int pageSize) {
        Scheduler.get().scheduleFixedPeriod(new Scheduler.RepeatingCommand() {
            @Override
            public boolean execute() {
                if (dispatcher.getBusyDialogDisplayer().isVisible()) {
                    return true;
                } else {
                    changePageSizeLater(groupObject, pageSize);
                    return false;
                }
            }
        }, 1000);
    }

    private void changePageSizeLater(final GGroupObject groupObject, final int pageSize) {
        DeferredRunner.get().scheduleChangePageSize(groupObject, new DeferredRunner.AbstractCommand() {
            @Override
            public void execute() {
                changePageSize(groupObject, pageSize);
            }
        });
    }

    private void changePageSize(GGroupObject groupObject, int pageSize) {
        asyncResponseDispatch(new ChangePageSize(groupObject.ID, pageSize), false);
    }

    // a group scrolled to its first or last row (Ctrl+Home / Ctrl+End)
    public long scrollToEnd(GGroupObject group, boolean toEnd, GChangeSelection changeSelection) {
        return syncResponseDispatch(new ScrollToEnd(group.ID, toEnd, changeSelection));
    }

    public long selectAll(GGroupObject group, NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows, ArrayList<GGridTable.ColumnSelection> changeSelectionColumns) {
        int size = changeSelectionColumns.size();
        int[] changeSelectionProps = new int[size];
        GGroupObjectValue[] changeSelectionColumnKeys = new GGroupObjectValue[size];
        boolean[] changeSelectionValues = new boolean[size];
        for (int i = 0; i < size; i++) {
            GGridTable.ColumnSelection selection = changeSelectionColumns.get(i);
            changeSelectionProps[i] = selection.property.ID;
            changeSelectionColumnKeys[i] = selection.columnKey;
            changeSelectionValues[i] = selection.set;
        }

        long requestIndex = syncResponseDispatch(new SelectAll(group.ID, changeSelectionProps, changeSelectionColumnKeys, changeSelectionValues));
        pendingChangeSelectionRows(group, changeSelectionRows, requestIndex); // the rows only: the current one is not moved
        return requestIndex;
    }

    public void onPropertyBinding(Event bindingEvent, ExecuteEditContext editContext) {
        if(GKeyStroke.isKeyEvent(bindingEvent) && editContext.isFocusable()) // we don't want to set focus on mouse binding (it's pretty unexpected behaviour)
            editContext.focus(FocusUtils.Reason.BINDING); // we want element to be focused on key binding (if it's possible)

        executePropertyEventAction(new EventHandler(bindingEvent), true, editContext);
    }
    // ... and of a property or an action no cell of which the platform draws - a React view draws it
    // (GReactFormData.ReactPropertyEntry.onBinding): what the binding of a cell does, with no cell to focus - its change
    // event, asked first where the property asks (CONFIRM), for the current objects, the cell loading as a member's
    // change leaves it
    @Override
    public void pressProperty(GPropertyDraw property, GGroupObjectValue columnKey, Event event) {
        String actionSID = property.getEventSID(event, true, null, null);
        confirmPropertyEventAction(property, actionSID, getPopupOwner(), () -> executePropertyEventAction(property, columnKey, actionSID,
                GEventSource.BINDING, requestIndex -> setLoadingValueAt(property, columnKey, PValue.UNDEFINED, requestIndex)));
    }

    public void executePropertyEventAction(EventHandler handler, ExecuteEditContext editContext) {
        executePropertyEventAction(handler, false, editContext);
    }

    public void executePropertyEventAction(EventHandler handler, boolean isBinding, ExecuteEditContext editContext) {
        Event event = handler.event;
        GPropertyDraw property = editContext.getProperty();

        GEventSource eventSource = isBinding ? GEventSource.BINDING : GEventSource.EDIT;
        if(BrowserEvents.CONTEXTMENU.equals(event.getType())) {
            handler.consume();
            GPropertyContextMenuPopup.show(new PopupOwner(editContext.getPopupOwnerWidget(), Element.as(event.getEventTarget())), property, actionSID -> {
                executePropertyEventAction(editContext, actionSID, eventSource, handler);
            });
        } else {
            lsfusion.gwt.client.base.Result<Integer> contextAction = new lsfusion.gwt.client.base.Result<>();
            String actionSID = property.getEventSID(event, isBinding, editContext, contextAction);
            if(actionSID == null) {
                if(this.editContext != editContext && property.isSuppressedPanelSingleClick(event, editContext)) {
                    Element editElement = editContext.getEditElement();
                    Element nativeEventElement = editElement != null ? InputBasedCellRenderer.getFocusEventTarget(editElement, event) : null;
                    if(nativeEventElement != null)
                        MainFrame.preventClickAfterDown(nativeEventElement, event);
                    handler.consume(false, true);
                }
                return;
            }

            // hasChangeAction check is important for quickfilter not to consume event (however with propertyReadOnly, checkCanBeChanged there will be still some problems)
            if (isChangeEvent(actionSID) && (editContext.isReadOnly() != null || (contextAction.result == null && !property.hasUserChangeAction)))
                return;
            if(GEditBindingMap.EDIT_OBJECT.equals(actionSID) && !property.hasEditObjectAction)
                return;

            if(contextAction.result != null)
                executeContextAction(handler, editContext, actionSID, eventSource, contextAction.result);
            else
                executePropertyEventAction(editContext, actionSID, eventSource, handler);

            if(!handler.consumed)
                handler.consume();
        }
    }

    public void executePropertyEventAction(ExecuteEditContext editContext, String actionSID, GEventSource eventSource, EventHandler handler) {
        confirmPropertyEventAction(editContext.getProperty(), actionSID, editContext.getPopupOwner(), () -> executePropertyEventActionConfirmed(editContext, actionSID, eventSource, handler));
    }
    // a change of a property that asks first (CONFIRM), run once the user says yes; any other event at once
    private void confirmPropertyEventAction(GPropertyDraw property, String actionSID, PopupOwner popupOwner, Runnable run) {
        if (isChangeEvent(actionSID) && property.askConfirm) {
            DialogBoxHelper.showConfirmBox("lsFusion", EscapeUtils.toHTML(property.askConfirmMessage, StaticImage.MESSAGE_WARN), popupOwner, chosenOption -> {
                        if (chosenOption == DialogBoxHelper.OptionType.YES)
                            run.run();
                    });
        } else
            run.run();
    }

    public void executePropertyEventActionConfirmed(ExecuteEditContext editContext, String actionSID, GEventSource eventSource, EventHandler handler) {
        executePropertyEventAction(handler, editContext, editContext, actionSID, eventSource, requestIndex -> setLoading(editContext, requestIndex));
    }

    // the event a custom view's change of a cell runs: the property's change - a group change, while the group change
    // mode is on, of a list property where no value is given. The guard GPropertyDraw states for the same mistake, in
    // the terms this path has: a property that is not a list has no group to change, and a call that CARRIES a value
    // carries the value its caller wrote, which is not the cell gesture a group change is for. Without it a change made
    // while the user happens to hold Shift - typing a capital letter into a view's own input does exactly that - became
    // a GROUP change and the value was dropped. A call with no value is left alone: that is a view forwarding a click,
    // where a held modifier still means what it means anywhere else. GPropertyDraw says it as
    // changeOrGroupChange(isCharAddKeyEvent(editEvent))
    public static String getCellChangeSID(GPropertyDraw property, boolean valueGiven) {
        return GEditBindingMap.changeOrGroupChange(!property.isList || valueGiven);
    }
    // a custom view's event of one cell - a React member's, a custom grid view's: the value pushed, the event taking it
    // instead of the user's input, or, with PValue.UNDEFINED, the event run with none -, the Promise of its request
    // returned (requestPromise); refused on a closed form, whose requests are not sent (RemoteDispatchAsync.gwtExecute).
    // Several cells are changed in a batch (batch), each by its own event
    public JavaScriptObject executePropertyEventAction(GPropertyDraw property, GGroupObjectValue fullKey, String actionSID, PValue newValue, ExecCallback onExec) {
        return requestPromise(call -> changeCell(property, fullKey, actionSID, newValue, call.andThen(onExec::onSuccess)));
    }
    private void changeCell(GPropertyDraw property, GGroupObjectValue fullKey, String actionSID, PValue newValue, ExecCallback onRequest) {
        GPushAsyncResult pushAsyncResult = newValue == PValue.UNDEFINED ? null : new GPushAsyncInput(GUserInputResult.singleValue(newValue));
        // an action / event run goes as the click it is - in a batch as its plain request, which the batch's request
        // carries: a click's predictions are keyed by its request's index, which all the parts of a batch share; and so in
        // a row named by its key (GUnreadObject), which the client has not read: no row to predict anything of
        if(pushAsyncResult == null && !dispatcher.isBatching() && !fullKey.hasUnreadObject()) // execute action / event
            executePropertyEventAction(property, fullKey, actionSID, GEventSource.CUSTOM, onRequest);
        else // change the property with the value
            onRequest.onSuccess(asyncExecutePropertyEventAction(actionSID, null, null, property, GEventSource.CUSTOM, fullKey, pushAsyncResult));
    }

    public void executePropertyEventAction(GPropertyDraw property, GGroupObjectValue fullKey, String actionSID, GEventSource eventSource, ExecCallback onExec) {
        executePropertyEventAction(null, null, new ExecContext() {
            @Override
            public GPropertyDraw getProperty() {
                return property;
            }

            @Override
            public GGroupObjectValue getFullKey() {
                return fullKey;
            }
        }, actionSID, eventSource, onExec);
    }

    public void executePropertyEventAction(EventHandler handler, EditContext editContext, ExecContext execContext, String actionSID, GEventSource eventSource, ExecCallback onExec) {
        executePropertyEventAction(execContext.getProperty().getAsyncEventExec(actionSID), handler, editContext, execContext, actionSID, null, eventSource, onExec);
    }

    private void executePropertyEventAction(GAsyncEventExec asyncEventExec, EventHandler handler, EditContext editContext, ExecContext execContext, String actionSID, GUserInputResult value, GEventSource eventSource, ExecCallback onExec) {
        GPushAsyncInput pushAsyncInput = value != null ? new GPushAsyncInput(value) : null;
        if (asyncEventExec != null)
            asyncEventExec.exec(this, handler, editContext, execContext, actionSID, pushAsyncInput, eventSource, onExec);
        else
            syncExecutePropertyEventAction(editContext, handler, execContext.getProperty(), execContext.getFullKey(), pushAsyncInput, actionSID, eventSource, onExec);
    }

    public void asyncExecutePropertyEventAction(String actionSID, EditContext editContext, ExecContext execContext, EventHandler handler, GPushAsyncResult pushAsyncResult, GEventSource eventSource, Consumer<Long> onRequestExec, ExecCallback onExec) {
        // a request due once the form's dispatcher is closed - a NEW's id answered, a close confirmed after it - is not
        // made, such a dispatcher sending nothing (RemoteDispatchAsync.gwtExecute), and is refused as a call on a closed
        // form is: nothing queued or predicted that no answer would clear. A form only off the page still sends it - an
        // editor's form commits its input as it closes (EditingForm.finishEditing)
        if (dispatcher.isFormClosed()) {
            onExec.onFailure(GController.CLOSED_REFUSAL);
            return;
        }
        long requestIndex = asyncExecutePropertyEventAction(actionSID, editContext, handler, execContext.getProperty(), eventSource, execContext.getFullKey(), pushAsyncResult);

        onExec.onSuccess(requestIndex);

        // should be after because for example onExec can setRemoteValue, but onRequestExec also does that and should have higher priority
        onRequestExec.accept(requestIndex);
    }

    public void syncExecutePropertyEventAction(EditContext editContext, EventHandler handler, GPropertyDraw property, GGroupObjectValue fullKey, GPushAsyncInput pushAsyncResult, String actionSID, GEventSource eventSource, ExecCallback onExec) {
        long requestIndex = executePropertyEventAction(actionSID, true, editContext, handler, property, eventSource, fullKey, pushAsyncResult);

        onExec.onSuccess(requestIndex);
    }

    public long asyncExecutePropertyEventAction(String actionSID, EditContext editContext, EventHandler handler, GPropertyDraw property, GEventSource eventSource, GGroupObjectValue fullKey, GPushAsyncResult pushAsyncResult) {
        return executePropertyEventAction(actionSID, false, editContext, handler, property, eventSource, fullKey, pushAsyncResult);
    }

    // the request of an event action of one cell - its arrays, which the server takes for several, hold one
    private long executePropertyEventAction(String actionSID, boolean sync, EditContext editContext, EventHandler handler, GPropertyDraw property, GEventSource eventSource, GGroupObjectValue fullKey, GPushAsyncResult pushAsyncResult) {
        ExecuteEventAction executeEventAction = new ExecuteEventAction(new int[]{property.ID}, new GGroupObjectValue[]{getFullCurrentKey(property, fullKey)},
                actionSID, new GEventSource[]{eventSource}, new GPushAsyncResult[]{pushAsyncResult});
        ServerResponseCallback serverResponseCallback = getEventActionCallback(editContext, handler);
        if(sync)
            return syncDispatch(executeEventAction, serverResponseCallback);
        else
            return asyncDispatch(executeEventAction, serverResponseCallback);
    }
    // the answer to an event action, dispatched in the edit it was made in - and to a React view's batch, in none
    private ServerResponseCallback getEventActionCallback(EditContext editContext, EventHandler handler) {
        return new ServerResponseCallback() {
            @Override
            protected Runnable getOnRequestFinished() {
                Runnable requestFinished = super.getOnRequestFinished();
                return () -> {
                    actionDispatcher.editContext = null;
                    actionDispatcher.editEventHandler = null;
                    requestFinished.run();
                };
            }

            @Override
            public void onSuccess(ServerResponseResult response, Runnable onDispatchFinished) {
                actionDispatcher.editContext = editContext;
                actionDispatcher.editEventHandler = handler;
                super.onSuccess(response, onDispatchFinished);
            }

            @Override
            public void onFailure(ExceptionResult exceptionResult) {
                actionDispatcher.editContext = editContext;
                super.onFailure(exceptionResult);
            }
        };
    }

    public long asyncResponseDispatch(final FormRequestCountingAction<ServerResponseResult> action) {
        return asyncResponseDispatch(action, true);
    }
    private long asyncResponseDispatch(final FormRequestCountingAction<ServerResponseResult> action, boolean commitDelayed) {
        return asyncDispatch(action, new ServerResponseCallback(), commitDelayed);
    }
    public long syncResponseDispatch(final FormRequestCountingAction<ServerResponseResult> action) {
        return syncDispatch(action, new ServerResponseCallback());
    }

    public void asyncInput(EventHandler handler, EditContext editContext, ExecContext execContext, String actionSID, GAsyncInput asyncChange, GEventSource eventSource, ExecCallback onExec) {
        GInputList inputList = asyncChange.inputList;
        GInputListAction[] inputListActions = asyncChange.inputListActions;

        // when the value list is disabled the change type is not something to edit (for an object input without an explicit LIST it's the object's id), so the picker dialog is executed instead -
        // a mouse change is resolved to that action already (see GPropertyDraw.getEditEventSID), any other trigger would edit the raw id
        Integer dialogActionIndex = execContext.getProperty().getDialogInputActionIndex(inputListActions);
        if(dialogActionIndex != null) {
            executePropertyEventAction(handler, editContext, execContext, inputListActions, GUserInputResult.singleValue(null, dialogActionIndex), actionSID, eventSource, onExec);
            return;
        }

        // no cell to host the editor - none on the controller / global change path, or one that can not take the type's
        // editor -: run on the server, which asks for the value (GFormActionDispatcher.execute)
        if (editContext == null || !(RequestValueCellEditor.hasCustomEditor(asyncChange.customEditFunction) || asyncChange.changeType.canEditIn(editContext))) {
            syncExecutePropertyEventAction(editContext, handler, execContext.getProperty(), execContext.getFullKey(), null, actionSID, eventSource, onExec);
            return;
        }

        edit(asyncChange.changeType, handler, false, null, asyncChange.multipleInput, inputList, inputListActions, (value, onRequestExec) ->
            executePropertyEventAction(handler, editContext, execContext, inputListActions, value, actionSID, eventSource, onExec.andThen(requestIndex -> { // onExec - setLoading
                // doing that after to set the last value (onExec recursively can also set value)
                onRequestExec.accept(requestIndex); // pendingChangeProperty
        })), cancelReason -> onExec.onCancel(), editContext, actionSID, asyncChange.customEditFunction);
    }

    private final static GAsyncNoWaitExec asyncExec = new GAsyncNoWaitExec();

    private void executePropertyEventAction(EventHandler handler, EditContext editContext, ExecContext execContext, GInputListAction[] inputListActions, GUserInputResult value, String actionSID, GEventSource eventSource, ExecCallback onExec) {
        GInputListAction contextAction = getContextAction(inputListActions, value);
        executePropertyEventAction(contextAction != null ? contextAction.asyncExec : asyncExec, handler, editContext, execContext, actionSID, value, eventSource, onExec);
    }

    private GInputListAction getContextAction(GInputListAction[] inputListActions, GUserInputResult value) {
        Integer contextActionIndex = value != null ? value.getContextAction() : null;
        if (contextActionIndex != null) {
            for (GInputListAction action : inputListActions) {
                if (action.index == contextActionIndex)
                    return action;
            }
        }
        return null;
    }

    public void asyncOpenForm(GAsyncOpenForm asyncOpenForm, EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GPushAsyncInput pushAsyncResult, GEventSource eventSource, ExecCallback onExec) {
        // External changes can use a different prediction on the server, including another open form.
        GPushAsyncResult activated = pushAsyncResult == null && (eventSource == GEventSource.EDIT || eventSource == GEventSource.BINDING)
                ? formsController.reuseOpenForm(asyncOpenForm, handler != null ? handler.event : null) : null;
        asyncExecutePropertyEventAction(actionSID, editContext, execContext, handler,
                activated != null ? activated : pushAsyncResult, eventSource, requestIndex -> {
            if (activated == null)
                formsController.asyncOpenForm(getAsyncFormController(requestIndex), asyncOpenForm, handler != null ? handler.event : null, editContext, execContext, this);
        }, onExec);
    }

    public GAsyncFormController getAsyncFormController(long requestIndex) {
        return actionDispatcher.getAsyncFormController(requestIndex);
    }

    public PopupOwner getPopupOwner() {
        return new PopupOwner(getWidget());
    }
    // a close the user is asked about first if the form has unsaved changes: runnable once they say yes, onCancel once
    // they say no. The agent's call closing it, if one does, waits for the question (GwtActionDispatcher.shown), and goes
    // on with the answer, the user's or its own: the close's request takes the call's Promise (close, changeProperty),
    // and the call with it
    public void asyncCloseFormConfirmed(Runnable runnable, Runnable onCancel) {
        if(needConfirm) {
            DialogBoxHelper.showConfirmBox("lsFusion", messages.doYouReallyWantToCloseForm(), getPopupOwner(), chosenOption -> {
                if(chosenOption == DialogBoxHelper.OptionType.YES) {
                    runnable.run();
                } else
                    onCancel.run();
            });
        } else {
            runnable.run();
        }
    }

    public void asyncCloseForm(GAsyncExecutor asyncExecutor) {
        asyncCloseFormConfirmed(() -> formsController.asyncCloseForm(asyncExecutor, formContainer), asyncExecutor::cancel);
    }

    public void asyncCloseForm(EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GPushAsyncInput pushAsyncResult, GEventSource eventSource, ExecCallback onExec) {
        asyncCloseFormConfirmed(() -> asyncCloseForm(editContext, execContext, handler, actionSID, eventSource, onExec), onExec::onCancel);
    }

    private void asyncCloseForm(EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GEventSource eventSource, ExecCallback onExec) {
        asyncExecutePropertyEventAction(actionSID, editContext, execContext, handler, new GPushAsyncClose(), eventSource, requestIndex ->
                formsController.asyncCloseForm(getAsyncFormController(requestIndex), formContainer), onExec);
    }

    public void continueServerInvocation(long requestIndex, Object actionResult, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
        syncDispatch(new ContinueInvocation(requestIndex, actionResult, continueIndex), callback, true);
    }

    public void throwInServerInvocation(long requestIndex, Throwable throwable, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
        syncDispatch(new ThrowInInvocation(requestIndex, throwable, continueIndex), callback, true);
    }

    // a request of the form: every group's move still waiting is sent first (commitDelayed) - what the server does on the
    // request may take the current objects and the rows selected of any group. One the client sends by itself, on an
    // answer or a layout, may go without them: it tells what has come of the moves already sent - after the next one it
    // would undo what that one does (a tab made active, ACTIVATE TAB), and sent on every answer while a key is held down,
    // it would send each next move before its time
    public <T extends Result> long asyncDispatch(final FormRequestCountingAction<T> action, RequestCountingAsyncCallback<T> callback) {
        return asyncDispatch(action, callback, true);
    }
    private <T extends Result> long asyncDispatch(final FormRequestCountingAction<T> action, RequestCountingAsyncCallback<T> callback, boolean commitDelayed) {
        if (commitDelayed)
            commitDelayedGroupObjectChanges();
        return dispatcher.asyncExecute(action, callback);
    }

    public <T extends Result> long syncDispatch(final FormRequestCountingAction<T> action, RequestCountingAsyncCallback<T> callback) {
        return syncDispatch(action, callback, false);
    }

    public <T extends Result> long syncDispatch(final FormRequestAction<T> action, RequestAsyncCallback<T> callback, boolean continueInvocation) {
        if (!continueInvocation)
            commitDelayedGroupObjectChanges();
        return dispatcher.syncExecute(action, callback, continueInvocation);
    }

    // the current objects of every group, the property's key over them
    public GGroupObjectValue getFullCurrentKey(GPropertyDraw property, GGroupObjectValue fullKey) {
        GGroupObjectValueBuilder fullCurrentKey = new GGroupObjectValueBuilder();

        // there was a check that if groupObject is list, then currentKey should not be empty, but I'm not sure what for this check was needed
//        property.groupObject isList isEmpty() ??

        for (GGroupObject group : form.groupObjects) {
            GGroupObjectValue current = getGroupController(group).getSelectedKey();
            if (current != null)
                fullCurrentKey.putAll(current);
        }

        fullCurrentKey.putAll(fullKey);

        return fullCurrentKey.toGroupObjectValue();
    }

    public void changeProperty(ExecuteEditContext editContext, PValue changeValue, ChangedRenderValueSupplier renderValueSupplier) {
        changeProperty(editContext, changeValue, false, GEventSource.CUSTOM, renderValueSupplier);
    }

    // for custom renderer, paste
    public void changeProperty(ExecuteEditContext editContext, PValue changeValue, boolean forceGroupChange, GEventSource eventSource, ChangedRenderValueSupplier renderValueSupplier) {
        ChangedRenderValue changedRenderValue = changeValue != PValue.UNDEFINED ? setLocalValue(editContext, changeValue, renderValueSupplier) : null;
        // noGroupChange is needed for custom renderers that use onBlur to change values:
        // a) when ALT+TAB pressed there is no keydown previewed to disable group change mode, which is not what we want
        // b) when binding with ALT calls check commit editing, we don't want it to be treated as the group change
        String actionSID = forceGroupChange ? GEditBindingMap.GROUP_CHANGE : GEditBindingMap.changeOrGroupChange(!editContext.getProperty().isList || MainFrame.switchedToAnotherWindow || forcedBlurCustom);
        executePropertyEventAction(null, editContext, actionSID, eventSource, changeValue == PValue.UNDEFINED ? null : GUserInputResult.singleValue(changeValue), requestIndex -> {
            setRemoteValue(editContext, changedRenderValue, requestIndex);
        });
    }

    // for quick access actions (in toolbar and keypress)
    public void executeContextAction(EventHandler handler, ExecuteEditContext editContext, String actionSID, GEventSource eventSource, int contextAction) {
        executePropertyEventAction(handler, editContext, actionSID, eventSource, GUserInputResult.singleValue(null, contextAction), requestIndex -> {});
    }

    // for custom renderer, paste, quick access actions (in toolbar and keypress)
    private void executePropertyEventAction(EventHandler handler, ExecuteEditContext editContext, String actionSID, GEventSource eventSource, GUserInputResult value, ExecCallback onExec) {
        executePropertyEventAction(handler, editContext, editContext, editContext.getProperty().getInputListActions(), value, actionSID, eventSource, onExec.andThen(requestIndex -> {
            setLoading(editContext, requestIndex);
        }));
    }

    public interface ChangedRenderValueSupplier {
        PValue getValue(PValue oldValue, PValue changeValue);
    }
    private static class ChangedRenderValue {
        public final PValue oldValue;
        public final PValue newValue;

        public ChangedRenderValue(PValue oldValue, PValue newValue) {
            this.oldValue = oldValue;
            this.newValue = newValue;
        }
    }

    public ChangedRenderValue setLocalValue(EditContext editContext, PValue changeValue, ChangedRenderValueSupplier renderValueSupplier) {
        return setLocalValue(editContext, editContext.getProperty().getExternalChangeType(), changeValue, renderValueSupplier);
    }
    public ChangedRenderValue setLocalValue(EditContext editContext, GType changeType, PValue changeValue, ChangedRenderValueSupplier renderValueSupplier) {
        if(renderValueSupplier != null || editContext.canUseChangeValueForRendering(changeType)) {
            PValue oldValue = editContext.getValue();

            PValue newValue = renderValueSupplier != null ? renderValueSupplier.getValue(oldValue, changeValue) : changeValue;
            editContext.setValue(newValue);

            return new ChangedRenderValue(oldValue, newValue);
        }
        return null;
    }

    public void setRemoteValue(EditContext editContext, ChangedRenderValue changedRenderValue, long requestIndex) {
        if(changedRenderValue != null)
            pendingChangeProperty(editContext.getProperty(), editContext.getFullKey(), changedRenderValue.newValue, changedRenderValue.oldValue, requestIndex);
    }

    public void pendingChangeProperty(GPropertyDraw property, GGroupObjectValue fullKey, PValue value, PValue oldValue, long changeRequestIndex) {
        putToDoubleNativeMap(pendingChangePropertyRequests, property, fullKey, new Change(changeRequestIndex, value, getPendingOldValue(property, fullKey, oldValue)));
    }
    // a cell - a row's selection too - changed again before the server has answered its earlier change - by a later
    // request, or under the same one: twice in a React batch, which is one request; by an editor and by the prediction
    // of its change (asyncExecutePropertyEventAction: onExec, then onRequestExec) - goes back, if the requests fail, to
    // the value the server last gave it, not to the earlier change's: the server may have made neither
    private PValue getPendingOldValue(GPropertyReader property, GGroupObjectValue fullKey, PValue oldValue) {
        Change pending = getFromDoubleMap(pendingChangePropertyRequests, property, fullKey);
        return pending != null ? pending.oldValue : oldValue;
    }

    public void asyncNoWait(EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GAsyncNoWaitExec asyncNoWait, GPushAsyncInput pushAsyncResult, GEventSource eventSource, ExecCallback onExec) {
        asyncExecutePropertyEventAction(actionSID, editContext, execContext, handler, pushAsyncResult, eventSource, requestIndex -> {}, onExec);
    }

    public void asyncChange(EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GAsyncChange asyncChange, GPushAsyncInput pushAsyncResult, GEventSource eventSource, ExecCallback onExec) {
        asyncExecutePropertyEventAction(actionSID, editContext, execContext, handler, pushAsyncResult, eventSource, requestIndex -> {
            for (int propertyID : asyncChange.propertyIDs)
                setLoadingValueAt(getProperty(propertyID), execContext.getFullKey(), PValue.convertFileValue(asyncChange.value), requestIndex);
        }, onExec);
    }


    public void asyncAddRemove(EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GAsyncAddRemove asyncAddRemove, GPushAsyncInput pushAsyncResult, GEventSource eventSource, ExecCallback onExec) {
        final GObject object = form.getObject(asyncAddRemove.object);
        final boolean add = asyncAddRemove.add;

        GGroupController controller = getGroupController(object.groupObject);

        if (add) {
            MainFrame.logicsDispatchAsync.executePriority(new GenerateID(), new PriorityErrorHandlingCallback<GenerateIDResult>(editContext != null ? editContext.getPopupOwner() : getPopupOwner()) { // no cell on the controller path - form popup owner
                @Override
                public void onSuccess(GenerateIDResult result) {
                    asyncAddRemove(editContext, execContext, handler, actionSID, object, add, new GPushAsyncAdd(result.ID), new GGroupObjectValue(object.ID, new GCustomObjectValue(result.ID, null)), -1, eventSource, onExec);
                }

                @Override
                public void onFailure(Throwable caught) {
                    super.onFailure(caught);
                    onExec.onFailure(caught.getMessage());
                }
            });
        } else {
            // the optimistic removal must drop the row the action RUNS ON, not whichever row happens to be selected: a
            // custom view can exec the delete on any row (controller.changeProperty('DELETE', row)), and the server does
            // delete that row — predicting the selected one instead made the wrong row vanish until the server corrected
            // it. On the classic toolbar path the action runs on the current row, so the two agree.
            GGroupObjectValue value = object.groupObject.filterRowKeys(execContext.getFullKey());
            if(value == null || value.isEmpty())
                value = controller.getSelectedKey();
            if(value == null || value.isEmpty()) {
                onExec.onCancel();
                return;
            }
            // ... and where it goes back if the server keeps it: its own position, not the selected row's
            asyncAddRemove(editContext, execContext, handler, actionSID, object, add, pushAsyncResult, value, controller.getRow(value), eventSource, onExec);
        }
    }

    private void asyncAddRemove(EditContext editContext, ExecContext execContext, EventHandler handler, String actionSID, GObject object, boolean add, GPushAsyncResult pushAsyncResult, GGroupObjectValue value, int position, GEventSource eventSource, ExecCallback onExec) {
        asyncExecutePropertyEventAction(actionSID, editContext, execContext, handler, pushAsyncResult, eventSource, requestIndex -> {
            pendingChangeCurrentObjectsRequests.put(object.groupObject, requestIndex);
            pendingModifyObjectRequests.add(new ModifyObject(requestIndex, object, add, value, position));

            getGroupController(object.groupObject).modifyGroupObject(value, add, -1);
        }, onExec);
    }

    public long expandGroupObjectRecursive(GGroupObject group, boolean current, boolean open) {
        long requestIndex = asyncResponseDispatch(open ? new ExpandGroupObjectRecursive(group.ID, current) : new CollapseGroupObjectRecursive(group.ID, current));
        pendingExpandRequests.put(group, requestIndex);
        return requestIndex;
    }

    public long expandGroupObject(GGroupObject group, GGroupObjectValue value, boolean open) {
        long requestIndex = asyncResponseDispatch(open ? new ExpandGroupObject(group.ID, value) : new CollapseGroupObject(group.ID, value));
        pendingExpandRequests.put(group, requestIndex);
        return requestIndex;
    }

    public void setTabActive(GContainer tabbedPane, GComponent visibleComponent, boolean event, boolean commitDelayed) {
        long requestIndex = asyncResponseDispatch(new SetTabActive(visibleComponent.ID, event), commitDelayed);
        pendingChangeTabRequests.put(tabbedPane, requestIndex);

        formLayout.updatePanels(); // maybe it's not needed, but we want to make it symmetrical to the container collapsed call
    }

    private GPropertyDraw prevPropertyActive;
    private GGroupObjectValue prevPropertyActiveColumnKey;
    private boolean prevPropertyActiveFocused;

    // what a change of a grid's columns changes of the selection. The server sets the active property with it
    // (FormInstance.updateActiveProperty), so it is told the form's own again - the user may be in a panel field
    // or another grid - unless it was the current column that went, each property belonging to one grid;
    // the column groups follow the new current column either way
    @Override
    public void updateGridSelection(GPropertyDraw gone, GPropertyDraw current, GGroupObjectValue columnKey,
                                    ArrayList<GGridTable.ColumnSelection> changes) {
        if (gone != null && current != null)
            current.forColumnGroupRows(columnKey, (group, key) -> changeGroupObjectLater(group, key, null, null));

        boolean activeGone = gone != null && gone == prevPropertyActive;
        updatePropertyActive(activeGone ? current : prevPropertyActive,
                activeGone ? columnKey : prevPropertyActiveColumnKey, activeGone || prevPropertyActiveFocused, changes,
                requestIndex -> {}, false);
    }

    public void updatePropertyActive(GPropertyDraw property, GGroupObjectValue columnKey, boolean focused,
                                     ArrayList<GGridTable.ColumnSelection> changeSelectionColumns) {
        updatePropertyActive(property, columnKey, focused, changeSelectionColumns, requestIndex -> {}, true);
    }

    // ... its request told to who asks for it (changeActiveProperty) - none made where the form follows nothing of it, or
    // what it follows stays: another column of the active property (COLUMNS) is the same property active
    private void updatePropertyActive(GPropertyDraw property, GGroupObjectValue columnKey, boolean focused,
                                      ArrayList<GGridTable.ColumnSelection> changeSelectionColumns, ExecCallback onExec, boolean commitDelayed) {
        boolean activeChanged = (property != prevPropertyActive || focused != prevPropertyActiveFocused) &&
                (prevPropertyActive != null && prevPropertyActive.hasActiveProperty || property != null && property.hasActiveProperty);
        if (activeChanged || changeSelectionColumns != null && !changeSelectionColumns.isEmpty()) {
            int[] changeSelectionProps = null;
            GGroupObjectValue[] changeSelectionColumnKeys = null;
            boolean[] changeSelectionValues = null;
            if(changeSelectionColumns != null) {
                int size = changeSelectionColumns.size();
                changeSelectionProps = new int[size];
                changeSelectionColumnKeys = new GGroupObjectValue[size];
                changeSelectionValues = new boolean[size];
                for (int i = 0; i < size; i++) {
                    GGridTable.ColumnSelection selection = changeSelectionColumns.get(i);
                    changeSelectionProps[i] = selection.property.ID;
                    changeSelectionColumnKeys[i] = selection.columnKey;
                    changeSelectionValues[i] = selection.set;
                }
            }

            onExec.onSuccess(asyncResponseDispatch(new ChangePropertyActive(property != null ? property.ID : -1, columnKey, focused,
                    changeSelectionProps, changeSelectionColumnKeys, changeSelectionValues), commitDelayed));
        } else
            onExec.onCancel();
        prevPropertyActive = property;
        prevPropertyActiveColumnKey = columnKey;
        prevPropertyActiveFocused = focused;
    }
    
    public long setContainerCollapsed(GContainer container, boolean collapsed) {
        long requestIndex = setUserHidden(container, collapsed);
        pendingChangeCollapsedRequests.put(container, requestIndex);

        formLayout.updatePanels(); // we want to avoid blinking between setting visibility and getting response (and having updatePanels there)
        return requestIndex;
    }

    // one RPC for every user-driven hide: a collapsed container (above), or a CUSTOM REACT component showing / hiding a
    // platform-drawn child so its data is not read while React does not show it
    public long setUserHidden(GComponent component, boolean hidden) {
        return asyncResponseDispatch(new SetUserHidden(component.ID, hidden));
    }

    // the filter selected in the platform's view of a filter group (GPlatformFilterGroupController), sent at once
    public void setRemoteRegularFilter(GRegularFilterGroup filterGroup, GRegularFilter filter) {
        long requestIndex = syncResponseDispatch(new SetRegularFilter(filterGroup.ID, (filter == null) ? -1 : filter.ID));
        pendingChangeRegularFilterRequests.put(filterGroup, requestIndex);
    }
    // ... as a view's filter group member selects one (GReactFormData.FilterGroupPart): sent as a React view's edit is
    // - at once, or in its batch's one request -, and shown at once; the answer reports it, or the one the server holds
    @Override
    public JavaScriptObject changeRegularFilter(GRegularFilterGroup filterGroup, GRegularFilter filter) {
        return requestPromise(call -> {
            long requestIndex = asyncResponseDispatch(new SetRegularFilter(filterGroup.ID, filter == null ? -1 : filter.ID));
            pendingChangeRegularFilterRequests.put(filterGroup, requestIndex);
            filterGroupControllers.get(filterGroup).showFilter(filter);
            call.onSuccess(requestIndex);
        });
    }

    // the user orders as the table's model sends them - one group's or the whole tree's, each group's in its
    // priority order, all in one request
    @Override
    public void changeOrders(List<GGroupObject> groups, Function<GGroupObject, LinkedHashMap<Column, Boolean>> orders) {
        Map<Integer, List<GPropertyOrderDTO>> sent = new LinkedHashMap<>();
        for (GGroupObject group : groups) {
            List<GPropertyOrderDTO> groupSent = new ArrayList<>();
            for (Map.Entry<Column, Boolean> order : orders.apply(group).entrySet())
                groupSent.add(new GPropertyOrderDTO(order.getKey().property.ID, order.getKey().columnKey, order.getValue()));
            sent.put(group.ID, groupSent);
        }
        long requestIndex = asyncResponseDispatch(new SetPropertyOrders(sent));
        for (GGroupObject group : groups)
            pendingChangeOrdersRequests.put(group, requestIndex);
    }

    @Override
    public ArrayList<GGroupObjectValue> getColumnKeys(GPropertyDraw property) {
        return GPropertyDraw.getColumnKeys(property, currentGridObjects);
    }

    public GUserOrdersController getUserOrdersController(GGroupObject group) {
        return userOrdersControllers.get(group);
    }

    // the user filters of a table's groups as its model sends them (GUserFiltersController) - a group's, or a tree's,
    // one box for all its groups -: each group's conditions its list (GPropertyFilter.getGroupConditions - a condition
    // on a property of no group of the box is left out there, said on the console), the form's now, all sent in one
    // request (applyCurrentFilters)
    @Override
    public long changeFilters(List<GGroupObject> groups, ArrayList<GPropertyFilter> conditions) {
        NativeSIDMap<GGroupObject, ArrayList<GPropertyFilter>> filters = GPropertyFilter.getGroupConditions(groups, conditions);
        for (GGroupObject group : groups)
            currentFilters.put(group, GPropertyFilter.getFilterDTOs(filters.get(group)));
        return applyCurrentFilters(groups);
    }

    // a group's user filters as the form has them - as it sent them last, or as the server reported them -, as they
    // are sent (GUserFiltersController.isPending)
    @Override
    public ArrayList<GPropertyFilterDTO> getFilterDTOs(GGroupObject group) {
        ArrayList<GPropertyFilterDTO> filters = currentFilters.get(group);
        return filters != null ? filters : new ArrayList<>();
    }
    // ... and the model of them, its table's (GUserFiltersController): what a pivot's drill-down states its list in, and
    // what the form's state lists (GFormState)
    public GUserFiltersController getUserFiltersController(GGroupObject group) {
        return userFiltersControllers.get(group);
    }
    // ... and whether the platform's filter controls of a table are shown (GReactFormData.isFilterControlsVisible),
    // which the form's state gives (GFormState)
    public boolean isFilterControlsVisible(GGridProperty table) {
        return reactData.isFilterControlsVisible(table);
    }
    // ... and the controller of a filter group, none of one with no filters: what the form's state reads the filter
    // selected of (GFormState)
    public GFilterGroupController getFilterGroupController(GRegularFilterGroup filterGroup) {
        return filterGroupControllers.get(filterGroup);
    }
    // ... and the FORMS window the form is docked into, none for a form docked into none: a part of its address
    // (GFormState.writeAddress), which the page shows as lsfusion-form-window
    public String getDockedWindow() {
        return formContainer.getDockedWindow();
    }
    // ... whether it is the current form - the one the user is in, none under a modal popup -, and whether a docked
    // modal form opened from it masks it, which its close is refused by: what its state and the navigator's say of it
    // (GFormState.writeAddress)
    public boolean isCurrent() {
        return MainFrame.getCurrentForm() == formContainer;
    }
    public boolean isBlocked() {
        return formContainer instanceof FormDockable && ((FormDockable) formContainer).hasBlockingForm();
    }
    // ... and what draws a table's rows, whoever it is: the columns its lists and its properties' FILTERs are said by
    // (GFormState)
    public GTableController getTableController(GGridProperty table) {
        return tableControllers.get(table);
    }
    // ... and the views a grid's rows may be shown as, and the one they are, the grid's table's (GGridController): none
    // where React draws the rows - what the form's state says of them (GFormState)
    public GListViewController getListViewController(GGrid grid) {
        return ((GGridController) tableControllers.get(grid)).getListViewController();
    }
    // ... and the controller of a tree's rows, whoever draws them (GTreeController): what the form's state reads the rows
    // of a group of a tree of, as they hang (GFormState)
    public GTreeController getTreeController(GTreeGroup tree) {
        return (GTreeController) tableControllers.get(tree);
    }

    private long applyCurrentFilters(List<GGroupObject> groups) {
        Map<Integer, List<GPropertyFilterDTO>> filters = new LinkedHashMap<>();
        for (GGroupObject group : groups) {
            filters.put(group.ID, currentFilters.get(group));
        }
        long requestIndex = asyncResponseDispatch(new SetUserFilters(filters));
        for (GGroupObject group : groups)
            pendingChangeFiltersRequests.put(group, requestIndex);
        return requestIndex;
    }

    // a group's view filters as the view that draws its rows states them - a custom grid view's, with the page size it
    // asks for with them (GSimpleStateTableView), a React view's, which asks for none (GReactFormData.Verbs) -: the
    // whole list, sent with its group, as an empty one takes them all off, and shown at once by what draws the rows
    // (GGroupController.changeViewFilters)
    @Override
    public JavaScriptObject changeViewFilters(GGroupObject group, List<GPropertyFilter> conditions, Integer pageSize) {
        return requestPromise(call -> {
            getGroupController(group).changeViewFilters(conditions);
            call.onSuccess(asyncResponseDispatch(new SetViewFilters(group.ID, conditions.stream().map(GPropertyFilter::getFilterDTO).collect(Collectors.toCollection(ArrayList::new)), pageSize)));
        });
    }

    public void focusProperty(GPropertyDraw propertyDraw) {
        // the controller of what draws it: a React view makes a column of a grid's rows it draws the current column
        // (GReactFormData's activateColumn) and has nowhere to focus anything else it draws - which the server refuses
        // (FormInstance.activateProperty) -, the platform focuses its own field
        getPropertyController(propertyDraw).focusProperty(propertyDraw);
    }

    // a cell's change, shown at once, loading until the answer comes - none in a row named by its key
    // (GUnreadObject), which the client has not read: no view has a cell of it
    public void setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullKey, PValue value, long requestIndex) {
        if (fullKey.hasUnreadObject())
            return;
        GGroupObjectValue fullCurrentKey = getFullCurrentKey(property, fullKey);
        Pair<GGroupObjectValue, PValue> propertyCell = getPropertyController(property).setLoadingValueAt(property, fullCurrentKey, value);

        if(propertyCell != null) {
            if(value != PValue.UNDEFINED) // the value shown is taken back if the request fails
                pendingChangeProperty(property, propertyCell.first, value, propertyCell.second, requestIndex);
            pendingLoadingProperty(property, propertyCell.first, requestIndex);
        }
    }
    // once the projection is published, the per-row editors follow the rows it holds - an optimistically added row gets its
    // editors now, not when the server confirms it -, unless the form is gone: made again, they would register in the
    // theme's listeners its destroy has cleared
    @Override
    public void published() {
        if (!formDestroyed)
            updateRowRenderers();
    }

    private void updateRowRenderers() {
        platformRowsPanelControllers.foreachValue(GPlatformRowsPanelController::updateRowRenderers);
    }

    private Map<Integer, Integer> getTabMap(TabbedContainerView containerView, GContainer component) {
        Map<Integer, Integer> tabMap = new HashMap<>();
        ArrayList<GComponent> tabs = component.children;
        if (tabs != null) {
            int c = 0;
            for (int i = 0; i < tabs.size(); i++) {
                GComponent tab = tabs.get(i);
                if (containerView.isTabVisible(tab)) {
                    tabMap.put(tab.ID, c++);
                }
            }
        }
        return tabMap;
    }

    public void activateTab(GComponent component) {
        TabbedContainerView tabbedView = getTabbedView(component);
        if(tabbedView != null)
            tabbedView.activateServerTab(component);
    }

    // the tabbed container a tab is in, null where it has none - a container React draws has no view, nothing to
    // switch -: what activateTab selects the tab in, and the form's state reads (GFormState)
    public TabbedContainerView getTabbedView(GComponent component) {
        GAbstractContainerView parentView = component.container != null ? formLayout.getContainerView(component.container) : null;
        return component.isTab() && parentView instanceof TabbedContainerView ? (TabbedContainerView) parentView : null;
    }

    public abstract static class CustomCallback<T> implements RequestCountingAsyncCallback<T> {

        protected abstract void onSuccess(T result);

        @Override
        public void onSuccess(T result, Runnable onDispatchFinished) {
            onSuccess(result);

            if(onDispatchFinished != null)
                onDispatchFinished.run();
        }
    }

    private abstract class SimpleRequestCallback<R> extends lsfusion.gwt.client.form.controller.SimpleRequestCallback<R> {

        public SimpleRequestCallback() {
        }

        @Override
        public PopupOwner getPopupOwner() {
            return GFormController.this.getPopupOwner();
        }
    }

    // the statistics of a group's rows - their count, or of a column of them the sum or all its statistics
    // (GStatisticsType), the column none for the count -, asked of the server for whoever shows them - the platform's
    // toolbar in a popup, a view's member as the Promise it returned (GReactFormData.GridToolbarPart), as the object of
    // their fields (GReactFormData.writeStatistics), their values in the format asked: the answer given them, or the
    // failure told, which is shown as any other; null for a late request, which the server did not run
    @Override
    public JavaScriptObject getStatistics(String surface, GGroupObject groupObject, GStatisticsType type, GPropertyDraw property, GGroupObjectValue columnKey, GValueFormat format) {
        String refusal = getBatchOrClosedRefusal(surface);
        if (refusal != null)
            return GController.rejectedControllerPromise(refusal);
        return answerPromise((answer, failed) -> getStatistics(groupObject, type, property, columnKey, answer, failed),
                (GColumnStatistics statistics) -> statistics != null ? GReactFormData.writeStatistics(property, statistics, format) : null);
    }

    private void getStatistics(final GGroupObject groupObject, GStatisticsType type, final GPropertyDraw property, GGroupObjectValue columnKey, Consumer<GColumnStatistics> answer, Consumer<Throwable> failed) {
        asyncDispatch(new GetStatistics(groupObject.ID, type, property != null ? property.ID : null, columnKey), new SimpleRequestCallback<GColumnStatistics>() {
            @Override
            public void onSuccess(GColumnStatistics result) {
                answer.accept(result);
            }
            @Override
            public void onFailure(ExceptionResult exceptionResult) {
                super.onFailure(exceptionResult);
                failed.accept(exceptionResult.throwable);
            }
        });
    }
    // ... the platform's toolbar's, which shows the answer, not a late one
    public void getStatistics(GGroupObject groupObject, GStatisticsType type, GPropertyDraw property, GGroupObjectValue columnKey, Consumer<GColumnStatistics> show) {
        getStatistics(groupObject, type, property, columnKey, statistics -> {
            if (statistics != null)
                show.accept(statistics);
        }, error -> { });
    }

    // the update mode a user chose for each list group - manual or not -, as the server starts it (enableManualUpdate)
    // and a toolbar's manual update changes it (changeUpdateMode), whichever kind the toolbar is and whether the design
    // shows its toggle or not: what the toolbars show, and what a pivot restores once it has filled its table
    // (GPlatformGridController.changeGroups) - not the MANUAL a pivot asks for while it fills it, which goes by
    // changeMode
    private final NativeSIDMap<GGroupObject, Boolean> manualUpdates = new NativeSIDMap<>();
    @Override
    public boolean isManualUpdate(GGroupObject group) {
        return manualUpdates.get(group);
    }
    // ... and whether the server holds a grid's changes back while its update is manual - its rows behind the data till
    // an update brings them (changeUpdateMode, FORCE) -, as the server says with the delta that changes it (update) -
    // a change of the mode changes it only where the server then reads the group: one the user does not see stays
    // behind -: kept here, as the mode is, not by a toolbar - the platform's shows it as
    // its update button only, and only where the design shows the button -, so that the form's state (GFormState) and a
    // toolbar a view draws (GReactFormData.GridToolbarPart) read one value
    private final NativeSIDMap<GGroupObject, Boolean> pendingUpdates = new NativeSIDMap<>();
    @Override
    public boolean isUpdatePending(GGroupObject group) {
        return pendingUpdates.get(group);
    }
    // the update mode of a group, as its toolbar's manual update sets it: manual, automatic - which the form keeps, and
    // tells what shows the group's toolbar; the mode the group has changes nothing -, or the changes the server holds
    // back brought now
    @Override
    public JavaScriptObject changeUpdateMode(GGroupObject groupObject, GUpdateMode updateMode) {
        return requestPromise(call -> {
            if (updateMode != GUpdateMode.FORCE) {
                boolean manual = updateMode == GUpdateMode.MANUAL;
                if (isManualUpdate(groupObject) == manual) {
                    call.onCancel();
                    return;
                }
                manualUpdates.put(groupObject, manual);
                gridToolbarControllers.get(groupObject).showUpdateMode(manual);
            }
            call.onSuccess(changeMode(groupObject, false, null, null, 0, null, null, false, updateMode, null, true));
        });
    }

    @Override
    public JavaScriptObject changeListView(GListViewController views, GListViewType view) {
        return requestPromise(call -> views.changeListView(view, call));
    }

    // change group mode with force refresh
    public long changeListViewType(final GGroupObject groupObject, int pageSize, GListViewType viewType, GUpdateMode updateMode) {
        boolean enableGroup = viewType == GListViewType.PIVOT;
        return changeMode(groupObject, true, enableGroup ? new ArrayList<>() : null, enableGroup ? new ArrayList<>() : null, 0, null, pageSize, true, updateMode, viewType, true);
    }
    public long changeMode(final GGroupObject groupObject, boolean setGroup, List<GPropertyDraw> properties, List<GGroupObjectValue> columnKeysList, int aggrProps, GPropertyGroupType aggrType, Integer pageSize, boolean forceRefresh, GUpdateMode updateMode, GListViewType viewType, boolean commitDelayed) {
        int[] propertyIDs = null;
        GGroupObjectValue[] columnKeys = null;
        if(properties != null) {
            propertyIDs = new int[properties.size()];
            columnKeys = new GGroupObjectValue[properties.size()];
            for(int i=0;i<propertyIDs.length;i++) {
                propertyIDs[i] = properties.get(i).ID;
                columnKeys[i] = columnKeysList.get(i);
            }
        }
        return asyncResponseDispatch(new ChangeMode(groupObject.ID, setGroup, propertyIDs, columnKeys, aggrProps, aggrType, pageSize, forceRefresh, updateMode, viewType), commitDelayed);
    }

    public GFormUserPreferences getUserPreferences() {
        List<GGroupObjectUserPreferences> groupObjectUserPreferencesList = new ArrayList<>();
        List<GGroupObjectUserPreferences> groupObjectGeneralPreferencesList = new ArrayList<>();
        tableControllers.foreachValue(table -> table.addUserPreferences(groupObjectUserPreferencesList, groupObjectGeneralPreferencesList));
        return new GFormUserPreferences(groupObjectGeneralPreferencesList, groupObjectUserPreferencesList);
    }

    // the server's report of a table's rows: a grid's group's, or a tree's, of all its groups
    @Override
    public JavaScriptObject runTableReport(String surface, GGridProperty table) {
        String refusal = getBatchOrClosedRefusal(surface);
        if (refusal != null)
            return GController.rejectedControllerPromise(refusal);
        return reportPromise(table);
    }

    // ... the platform's export, which drops the Promise: a closed form's refusal handled
    public JavaScriptObject runTableReport(GGridProperty table) {
        String refusal = gController.getClosedRefusal();
        if (refusal != null)
            return closedPromise(refusal);
        return reportPromise(table);
    }

    private JavaScriptObject reportPromise(GGridProperty table) {
        PendingPromise promise = newRequestPromise();
        GFormUserPreferences preferences = getUserPreferences();
        TableReport report = table.match(
                grid -> new GroupReport(grid.groupObject.ID, preferences, MainFrame.jasperReportsIgnorePageMargins),
                tree -> new TreeGroupReport(tree.groups.get(0).ID, preferences));
        // a report an agent's call asks for answers the call its file instead of opening it for the user - decided as the
        // request is made: the call runs up to it, and the answer comes later
        report.returnFile = actionDispatcher.isRunningOperation();
        syncDispatch(report, new SimpleRequestCallback<GroupReportResult>() {
            @Override
            public void onSuccess(GroupReportResult result) {
                if (report.returnFile) {
                    JavaScriptObject file = jsonParse(result.file);
                    String url = JSValueConverter.toString(getOwnField(file, "url"));
                    if (url != null)
                        setField(file, "url", getAppStaticWebURL(url));
                    promise.resolve(file);
                } else {
                    GwtClientUtils.openFile(result.file, false, null);
                    promise.resolve();
                }
            }

            @Override
            public void onFailure(ExceptionResult exceptionResult) {
                super.onFailure(exceptionResult);
                promise.reject(exceptionResult.throwable.getMessage());
            }
        });
        return promise.promise;
    }

    public void executeVoidAction() {
        syncResponseDispatch(new VoidFormAction());
    }

    public void saveUserPreferences(GGridUserPreferences userPreferences, boolean forAllUsers, boolean completeOverride, String[] hiddenProps, final AsyncCallback<ServerResponseResult> callback) {
        syncDispatch(new SaveUserPreferencesAction(userPreferences.convertPreferences(), forAllUsers, completeOverride, hiddenProps), new SimpleRequestCallback<ServerResponseResult>() {
            @Override
            public void onSuccess(ServerResponseResult response) {
                for (GAction action : response.actions) {
                    if (action instanceof GMessageAction) {
                        actionDispatcher.execute((GMessageAction) action);
                        callback.onFailure(new Throwable());
                        return;
                    }
                }
                callback.onSuccess(response);
            }

            @Override
            public void onFailure(ExceptionResult exceptionResult) {
                callback.onFailure(exceptionResult.throwable);

                super.onFailure(exceptionResult);
            }
        });
    }

    public void refreshUPHiddenProps(String groupObjectSID, String[] propSids) {
        syncResponseDispatch(new RefreshUPHiddenPropsAction(groupObjectSID, propSids));
    }

    public List<GPropertyDraw> getPropertyDraws() {
        return form.propertyDraws;
    }

    private Consumer<Boolean> asyncView;
    @Override
    public void setAsyncView(Consumer<Boolean> asyncView) {
        this.asyncView = asyncView;
    }
    public void showAsync(boolean set) {
        if(asyncView != null)
            asyncView.accept(set);
    }

    public Element getTargetAndPreview(Element element, Event event) {
        // there is a problem with non-bubbling events (there are not many such events, see CellBasedWidgetImplStandard.nonBubblingEvents, so basically focus events):
        // handleNonBubblingEvent just looks for the first event listener
        // but if there are 2 widgets listening to the focus events (for example when in ActionOrPropertyValue there is an embedded form and there is a TableContainer inside)
        // then the lower widget gets both blur events (there 2 of them with different current targets, i.e supposed to be handled by different elements) and the upper widget gets none of them (which leads to the very undesirable behaviour with the "double" finishEditing, etc.)
        // WE DON'T NEED IT NOW SINCE WE RELY ON FOCUSOUT
//        if(DataGrid.checkNonBubblingEvents(event)) { // there is a bubble field, but it does
//            EventTarget currentEventTarget = event.getCurrentEventTarget();
//            if(Element.is(currentEventTarget)) {
//                Element currentTarget = currentEventTarget.cast();
//                 maybe sinked focus events should be checked for the currentTarget
//                if(!currentTarget.equals(element) && DOM.dispatchEvent(event, currentTarget))
//                    return null;
//            }
//        }

        Element target = Element.as(event.getEventTarget());
        if(target == null)
            return null;

        if(DataGrid.FOCUSPREVIEWOUT.equals(event.getType()))
            FocusUtils.setLastBlurredElement(Element.as(event.getEventTarget()));

        formsController.checkEditModeEvents(event);

        //focus() can trigger blur event, blur finishes editing. Editing calls syncDispatch.
        //If isEditing() and busyDialogDisplayer isVisible() then flushCompletedRequests is not executed and syncDispatch is blocked.
        if(dispatcher.getBusyDialogDisplayer().isVisible() && (DataGrid.checkSinkEvents(event) || DataGrid.checkSinkFocusEvents(event)))
            return null;

        if(!DataGrid.checkSinkFocusEvents(event))
            SmartScheduler.getInstance().flush();

        if(!MainFrame.previewClickEvent(target, event))
            return null;

        // see GEditBindingMap.changeOrGroupChange
        boolean isEditing = isEditing();
        if (isEditing || getFocusedCustom() != null) { // we need switchedToAnotherWindow to be filled - see it's usages
            boolean switched = MainFrame.previewSwitchToAnotherWindow(event);
            if(switched && isEditing) // we don't want to stop additing when switching to another window
                return null;
        }

        return target;
    }

    public boolean previewCustomEvent(Event event, Element element) {
        return getTargetAndPreview(element, event) != null;
    }

    // need this because hideForm can be called twice, which will lead to several continueDispatching
    private boolean formHidden;
    public void hideForm(GAsyncFormController asyncFormController, GActionDispatcherLookAhead lookAhead, EndReason editFormCloseReason) {
        if(formHidden)
            return;

        // closed as the user closes them: one whose form is still on its way is taken out, and that form, once it comes,
        // is closed unshown - and leaves the set as it is taken out, hence the copy
        for(ContainerForm containerForm : new ArrayList<>(containerForms))
            containerForm.closePressed(editFormCloseReason);

        // because when recreating, there should not be tooltip in the caption (it will break the assertion)
        // an embedded / popup form (EditingForm) has no caption, see also GFormLayout.addContainers
        Widget captionWidget = getCaptionWidget().first;
        if(captionWidget != null)
            TooltipManager.removeTooltip(captionWidget);

        formHidden = true;

        hiddenHandler.onHidden(lookAhead, asyncFormController, editFormCloseReason);
    }

    private boolean formDestroyed;
    public void destroyForm(int closeDelay) {
        if(formDestroyed)
            return;

        // every panel renderer registers in MainFrame's static color-theme listener list, and nothing on a closing
        // form unregisters it - each one would stay reachable for the life of the page: the form panel's, and the
        // per-row ones multiplied by the size of the key window
        platformFormPanelController.destroy();
        platformRowsPanelControllers.foreachValue(GPlatformRowsPanelController::destroy);

        // the same for the table views (grid / pivot / calendar / custom / map and the tree table) - each of them
        // registers in that list too, and each of them holds this form controller
        tableControllers.foreachValue(GTableController::destroy);

        FormDispatchAsync closeDispatcher = dispatcher;
        Scheduler.get().scheduleDeferred(() -> {
            closeDispatcher.executePriority(new Close(closeDelay), new PriorityErrorHandlingCallback<VoidResult>(getPopupOwner()) {
                @Override
                public void onFailure(Throwable caught) { // supressing errors
                }
            });
            closeDispatcher.close();
        });

//        dispatcher = null; // so far there are no null checks (for example, like in desktop-client), so changePageSize can be called after (apparently close will suppress it)
        formDestroyed = true;
    }

    public void initPreferredSize(Widget maxWindow, GSize maxWidth, GSize maxHeight) {
        formLayout.initPreferredSize(maxWindow, maxWidth, maxHeight);
    }

    // this form is shown in a window whose size is measured once when it is shown and then fixed (a -3 main container,
    // see GFormLayout.initPreferredSize) - the only case where a component has to have drawn before that measurement.
    // A docked form is never measured, and a -1 main container stays dynamic and follows its content afterwards
    public boolean isSizeFixedOnShow() {
        return formContainer instanceof ModalForm && formLayout.isFixedSizeOnInit();
    }

    public boolean isWindow() {
        return nvl(getContextContainer(), formContainer) instanceof ModalForm;
    }

    public boolean isDialog() {
        return isDialog;
    }

    public boolean isVisible() {
        return !formHidden;
    }

    public boolean isActive() {
        return isVisible() && formActive;
    }

    public GForm getForm() {
        return form;
    }

    public List<GObject> getObjects() {
        ArrayList<GObject> objects = new ArrayList<>();
        for (GGroupObject groupObject : form.groupObjects) {
            for (GObject object : groupObject.objects) {
                objects.add(object);
            }
        }
        return objects;
    }

    public void setContainerCaption(GContainer container, String caption) {
        container.caption = caption;
        updateCaption(container); // a platform-drawn container's caption is drawn by React: its reader is react-owned (rerouted into its entry), so this runs only for GWT containers
    }

    public void setContainerImage(GContainer container, AppBaseImage image) {
        container.image = image;
        updateImage(container); // a platform-drawn container's image goes to React (its entry); its reader never reaches here
    }

    private Widget getCaptionWidget(GContainer container) {
        return formLayout.getContainerCaption(container);
    }

    public void updateCaption(GContainer container) {
        Widget captionWidget = getCaptionWidget(container);
        if(captionWidget != null)
            BaseImage.updateText(captionWidget, container.caption);
        updateFormsView(container);
    }
    public void updateImage(GContainer container) {
        Widget captionWidget = getCaptionWidget(container);
        if(captionWidget != null)
            BaseImage.updateImage(container.image, captionWidget);
        updateFormsView(container);
    }

    // a form's caption and image ARE its main container's, so this is also where they change for a custom forms view,
    // which reads them from its projection rather than from the tab widget the lines above write into
    private void updateFormsView(GContainer container) {
        if(container.main)
            formsController.requestViewUpdate();
    }

    public void setContainerCustom(GContainer container, String custom) {
        GAbstractContainerView containerView = formLayout.getContainerView(container);
        ((TemplateContainerView)containerView).updateCustom(custom);
    }

    private static final class Change {
        public final long requestIndex;
        public final PValue newValue;
        public PValue oldValue; // the server's, as its answers to the earlier requests bring it

        private Change(long requestIndex, PValue newValue, PValue oldValue) {
            this.requestIndex = requestIndex;
            this.newValue = newValue;
            this.oldValue = oldValue;
        }
    }

    private static class ModifyObject {
        public final long requestIndex;

        public final GObject object;
        public final boolean add;
        public final GGroupObjectValue value;
        public final int position;

        private ModifyObject(long requestIndex, GObject object, boolean add, GGroupObjectValue value, int position) {
            this.requestIndex = requestIndex;
            this.object = object;
            this.add = add;
            this.value = value;
            this.position = position;
        }
    }

    public boolean focusDefaultWidget() {
        FocusUtils.Reason reason = FocusUtils.Reason.SHOW;
        if (formLayout.focusDefaultWidget(reason)) {
            return true;
        }

        return focusNextElement(reason, true);
    }

    public boolean focusNextElement(FocusUtils.Reason reason, boolean forward) {
        return FocusUtils.focusNextElement(formLayout.getElement(), reason, forward);
    }

    // the answer to a request of the form's: the request over, the expansions, orders and filters it was asked for no more
    // pending - its Promise, if a view's call returned one, resolved after that (GwtActionDispatcher.finishRequest)
    private class ServerResponseCallback extends GwtActionDispatcher.ServerResponseCallback {
        private long requestIndex; // the request's, which its answer names

        public ServerResponseCallback() {
            super(false);
        }

        @Override
        protected GwtActionDispatcher getDispatcher() {
            return actionDispatcher;
        }

        private void finishRequests(NativeSIDMap<GGroupObject, Long> requests) {
            requests.foreachEntry((group, pendingIndex) -> {
                if (pendingIndex <= requestIndex)
                    requests.remove(group);
            });
        }

        @Override
        protected Runnable getOnRequestFinished() {
            return () -> {
                // State reads keep the request's Promise through publication and continuations, with or without a delta.
                finishRequests(pendingExpandRequests);
                finishRequests(pendingChangeOrdersRequests);
                finishRequests(pendingChangeFiltersRequests);
            };
        }

        @Override
        public void onSuccess(ServerResponseResult response, Runnable onDispatchFinished) {
            requestIndex = response.requestIndex;
            super.onSuccess(response, onDispatchFinished);
        }

        @Override
        public void onFailure(ExceptionResult exceptionResult) {
            requestIndex = exceptionResult.requestIndex;
            super.onFailure(exceptionResult);
        }
    }

    public abstract static class Binding implements BindingExec {

        public GGroupObject groupObject;

        public Binding(GGroupObject groupObject) {
            this.groupObject = groupObject;
        }

        public abstract boolean showing();

        public boolean enabled() {
            return true;
        }
    }

    private final ArrayList<GBindingEvent> bindingEvents = new ArrayList<>();
    private final ArrayList<Binding> bindings = new ArrayList<>();

    public interface BindingCheck {
        boolean check(Event event);
    }
    public interface BindingExec {
        void exec(Event event);
    }
    public void addDynamicBinding(GInputBindingEvent inputBindingEvent, GPropertyDraw property, boolean mouse) {
        for (int i = 0, size = bindingEvents.size(); i < size; i++) {
            GBindingEvent bindingEvent = bindingEvents.get(i);
            if (bindingEvent == null) // a cleared slot
                continue;
            if (property.equals(bindingEvent.property) && mouse == bindingEvent.mouse) {
                if(inputBindingEvent == null)
                    inputBindingEvent = GInputBindingEvent.dumb;
                // the same binding under another event, put back where it was: this runs on ordinary state updates,
                // so spending a slot each time would grow the list - and everything dispatched through it - endlessly
                replaceBinding(i, createBindingEvent(inputBindingEvent.inputEvent, inputBindingEvent.env, property, mouse),
                        bindings.get(i));
            }
        }
    }

    // the widget of the React view that draws what scope holds (GReactFormData's entries and parts): what its keys are
    // taken with, as a widget of the platform's is - the platform's widget is that view there
    @Override
    public Widget getViewWidget(GComponent scope) {
        return scope instanceof GContainer ? formLayout.getContainerView((GContainer) scope).getView()
                : formLayout.getBaseComponentViews().get(scope).getShowingWidget();
    }
    public int addBinding(GInputEvent event, GBindingEnv env, BindingExec pressed, Widget component, GGroupObject groupObject) {
        return addBinding(event::isEvent, env, null, pressed, component, groupObject);
    }
    // the event half of a property's binding, built the same way whether the binding is being added or replaced: of
    // the kind it is bound as, a key's or a mouse one's, for good - a NULL a property gives itself leaves its slot for
    // the next one of that kind
    private GBindingEvent createBindingEvent(GInputEvent event, GBindingEnv env, GPropertyDraw property, boolean mouse) {
        //event != null - dumb check (see InputBindingEvent.dumb)
        return new GBindingEvent(e -> event != null && event.isEvent(e), env, property, null, mouse);
    }
    public int addBinding(BindingCheck event, GBindingEnv env, Supplier<Boolean> enabled, BindingExec pressed, Widget component, GGroupObject groupObject) {
        return addBinding(event, env, null, false, enabled, pressed, component, groupObject);
    }
    public int addBinding(BindingCheck event, GBindingEnv env, GPropertyDraw property, boolean mouse, Supplier<Boolean> enabled, BindingExec pressed, Widget component, GGroupObject groupObject) {
        return addBinding(new GBindingEvent(event, env, property, component, mouse), createBinding(enabled, pressed, component, groupObject));
    }
    private Binding createBinding(Supplier<Boolean> enabled, BindingExec pressed, Widget component, GGroupObject groupObject) {
        return new Binding(groupObject) {
            @Override
            public boolean showing() {
                return component == null || isShowing(component);
            }

            @Override
            public boolean enabled() {
                return enabled != null ? enabled.get() : super.enabled();
            }

            @Override
            public void exec(Event event) {
                pressed.exec(event);
            }
        };
    }
    public int addBinding(GBindingEvent event, Binding action) {
        int index = bindings.size();
        bindingEvents.add(event);
        bindings.add(action);
        return index;
    }
    // a binding put back where it already is, keeping the index that names it. Adding instead would spend a slot on
    // every replacement, and taking the entry out would shift every later one - and the index is the only handle a
    // caller has for taking its own binding back later. Kept to this class: a slot belongs to whoever added it
    private void replaceBinding(int index, GBindingEvent event, Binding action) {
        bindingEvents.set(index, event);
        bindings.set(index, action);
    }
    // cleared in place, for the same reason: an index kept elsewhere must go on naming its own binding. A cleared
    // slot is not reused, so the lists keep the length of everything a form ever bound - two null references per
    // binding that came and went, which is the price of the index staying a handle
    public void removeBinding(int index) {
        replaceBinding(index, null, null);
    }
    // every binding a widget was given, taken back with the widget - a filter condition removed, a value cell rebuilt
    // for another property. The list lives as long as the form, so a binding left behind keeps the widget it names,
    // and through it everything that widget draws
    public void removeBindings(Widget component) {
        for(int i = bindings.size() - 1; i >= 0; i--)
            if(bindingEvents.get(i) != null && bindingEvents.get(i).widget == component)
                removeBinding(i);
    }

    public void addEnterBindings(GBindingMode bindGroup, BiConsumer<Boolean, NativeEvent> selectNextElement, GGroupObject groupObject) {
        addEnterBinding(false, bindGroup, selectNextElement, groupObject);
        addEnterBinding(true, bindGroup, selectNextElement, groupObject);
    }

    private void addEnterBinding(boolean shiftPressed, GBindingMode bindGroup, BiConsumer<Boolean, NativeEvent> selectNextElement, GGroupObject groupObject) {
        addBinding(new GKeyInputEvent(new GKeyStroke(KeyCodes.KEY_ENTER, false, false, shiftPressed)),
                new GBindingEnv(-100, GBindingMode.NO, null, null, bindGroup, GBindingMode.NO, null, null, null),  // bindEditing - NO, because we don't want for example when editing text in grid to catch enter
                event -> selectNextElement.accept(!shiftPressed, event),
                null,
                groupObject);
    }

    private static final String bindingGroupObject = "groupObject";
    public static void setBindingGroupObject(Widget widget, GGroupObject groupObject) {
        widget.getElement().setPropertyObject(bindingGroupObject, groupObject);
    }

    private static GGroupObject getBindingGroupObject(Element elementTarget) {
        while (elementTarget != null) {     // пытаемся найти GroupObject, к которому относится элемент с фокусом
            GGroupObject targetGO = (GGroupObject) elementTarget.getPropertyObject(bindingGroupObject);
            if (targetGO != null)
                return targetGO;
            elementTarget = elementTarget.getParentElement();
        }
        return null;
    }

    public void processBinding(EventHandler handler, boolean preview, boolean isCell, boolean panel) {
        ProcessBinding.processBinding(handler, preview, isCell, panel, bindingEvents, bindings,
                target -> getBindingGroupObject(Element.as(target)),
                this::bindPreview, this::bindDialog, this::bindWindow, this::bindGroup, this::bindEditing, this::bindShowing,
                this::bindPanel, this::bindCell, this::checkCommitEditing);
    }

    // ends any edit, wherever it is: what follows - an action, another editor, the form's close - needs the value typed
    public void checkCommitEditing() {
        checkCommitEditing(null);
    }
    // ... and when a table goes to another cell by the event: a CUSTOM pressed is where it goes, not what it leaves
    public void checkCommitEditing(NativeEvent event) {
        RequestCellEditor requestCellEditor = getRequestCellEditor();
        if(requestCellEditor != null)
            requestCellEditor.commit(getEditElement(), CommitReason.FORCED_BLURRED);
        else {
            Element focusedCustom = getFocusedCustom();
            // a CUSTOM can take the focus itself when it is pressed (and open its list), so the edit in the pressed one is just starting
            boolean pressed = event != null && GMouseStroke.isChangeEvent(event) && getCustom(Element.as(event.getEventTarget())) == focusedCustom;
            if(focusedCustom != null && !pressed) { // we do the fake blur to call onBlur, because custom render
                forcedBlurCustom = true;
                try {
                    // move focus "outside" the element (to the first with tabIndex ???, that what blur actually does) and then return back to the element ???
                    FocusUtils.triggerFocus(reason -> FocusUtils.focusOut(focusedCustom, reason), FocusUtils.getFocusedElement());
                } finally {
                    forcedBlurCustom = false;
                }
            }
        }
    }

    private boolean bindPreview(GBindingEnv binding, boolean preview) {
        switch (binding.bindPreview) {
            case AUTO:
            case ONLY:
                return preview;
            case NO:
                return !preview;
            case ALL: // actually makes no since if previewed, than will be consumed so equivalent to only
                return true;
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindPreview);
        }
    }

    private boolean bindDialog(GBindingEnv binding) {
        switch (binding.bindDialog) {
            case AUTO:
            case ALL:
                return true;
            case ONLY:
                return isDialog();
            case NO:
                return !isDialog();
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindDialog);
        }
    }

    private boolean bindWindow(GBindingEnv binding) {
        switch (binding.bindWindow) {
            case AUTO:
            case ALL:
                return true;
            case ONLY:
                return isWindow();
            case NO:
                return !isWindow();
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindWindow);
        }
    }

    private boolean bindGroup(GBindingEnv bindingEvent, GGroupObject groupObject, boolean equalGroup) {
        switch (bindingEvent.bindGroup) {
            case AUTO:
            case ALL:
                return true;
            case ONLY:
                return equalGroup;
            case NO:
                return !equalGroup;
            case INPUT:
                return groupObject != null && form.inputGroupObjects.contains(groupObject);
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode");
        }
    }

    private boolean bindEditing(GBindingEnv binding, Event event) {
        Element editing = getEditingElement();
        switch (binding.bindEditing) {
            case AUTO:
                return !(editing != null && editing.isOrHasChild(Element.as(event.getEventTarget())));
            case ALL:
                return true;
            case ONLY:
                return editing != null;
            case NO:
                return editing == null;
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindEditing);
        }
    }

    private boolean bindShowing(GBindingEnv binding, boolean showing) {
        switch (binding.bindShowing) {
            case ALL:
                return true;
            case AUTO:
            case ONLY:
                return showing;
            case NO:
                return !showing;
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindShowing);
        }
    }

    private boolean bindPanel(GBindingEnv binding, boolean isMouse, boolean panel) {
        switch (binding.bindPanel) {
            case ALL:
                return true;
            case AUTO:
                return !isMouse || !panel;
            case ONLY:
                return panel;
            case NO:
                return !panel;
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindPanel);
        }
    }

    private boolean bindCell(GBindingEnv binding, boolean isMouse, boolean isCell) {
        switch (binding.bindCell) {
            case ALL:
                return true;
            case AUTO:
                return !isMouse || isCell;
            case ONLY:
                return isCell;
            case NO:
                return !isCell;
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + binding.bindCell);
        }
    }

    private CellEditor cellEditor;
    private static boolean forcedBlurCustom; // of all the forms, as the focus is: the CUSTOM may be of a form shown in this one

    public Element getEditElement() {
        return editContext.getEditElement();
    }

    private EditContext editContext;
    // the CUSTOM branch of the same state: what a view that draws its own content said the user is editing in.
    // The form cannot open an edit for such content - an edit is a property's, with a value to commit or to cancel,
    // and only one is live at a time - but it can be TOLD, and the editing scope below reads the two branches the
    // same way. Set and cleared by controller.startEditing / stopEditing
    private Element customEditElement;
    private long editRequestIndex = -1;

    private BiConsumer<GUserInputResult, CommitReason> editBeforeCommit;
    private BiConsumer<GUserInputResult, CommitReason> editAfterCommit;
    private Consumer<CancelReason> editCancel;

    private Element focusedElement;
    private Object forceSetFocus;

    public boolean isEditing() {
        return editContext != null;
    }

    public void startCustomEditing(Element element) {
        customEditElement = element;
    }
    public void stopCustomEditing(Element element) {
        if (customEditElement == element) // a view stops its own editing, never somebody else's
            customEditElement = null;
    }
    public boolean isCustomEditing(Element element) {
        return customEditElement == element;
    }

    // the element the user is editing in, whichever branch it is. The form's own editor wins while it is open, which
    // is all "one live input" needs here: a view's word is simply not consulted meanwhile, and is still there when
    // the form's edit ends - which matters, since a view can declare on a wrapper that holds a platform-drawn child
    // and the form opens its editor inside that. Stopping is the view's to say; a view that never says it holds its
    // form's ENTER and ESCAPE, and that is the view's bug to see
    private Element getEditingElement() {
        assert customEditElement == null || Document.get().getBody().isOrHasChild(customEditElement);
        return editContext != null ? editContext.getEditElement() : customEditElement;
    }


    public long getEditingRequestIndex() {
        return editRequestIndex;
    }

    private String editAsyncValuesSID;
    private EditContext editAsyncPessimisticContext; // optimization: a lookup of this editing got no answer beside the queue, its next ones are queued at once

    // synchronous call (with request indices, etc.)
    private void getPessimisticValues(int propertyID, GGroupObjectValue columnKey, String actionSID, String value, int index, int increaseValuesNeededCount, AsyncCallback<GAsyncResult> callback) {
        asyncDispatch(new GetAsyncValues(propertyID, columnKey, actionSID, value, index, increaseValuesNeededCount), new CustomCallback<ListResult>() {
            @Override
            public void onFailure(ExceptionResult exceptionResult) {
                callback.onFailure(exceptionResult.throwable);
            }

            @Override
            public void onSuccess(ListResult result) {
                callback.onSuccess(AsyncLookup.convertResult(result));
            }
        });
    }

    public void getAsyncValues(String value, AsyncCallback<GAsyncResult> callback) {
        if(editContext != null) // just in case
            getAsyncValues(value, editContext, editAsyncValuesSID, callback, 0);
    }

    public void getAsyncValues(String value, EditContext editContext, String actionSID, AsyncCallback<GAsyncResult> callback, int increaseValuesNeededCount) {
        getAsyncValues(value, editContext.getProperty(), editContext.getFullKey(), actionSID, callback, increaseValuesNeededCount);
    }

    public static class GAsyncResult {
        public final ArrayList<GAsync> asyncs;
        public final boolean needMoreSymbols;
        public final boolean moreRequests;

        public GAsyncResult(ArrayList<GAsync> asyncs, boolean needMoreSymbols, boolean moreRequests) {
            this.asyncs = asyncs;
            this.needMoreSymbols = needMoreSymbols;
            this.moreRequests = moreRequests;
        }
    }
    public void getAsyncValues(String value, GPropertyDraw property, GGroupObjectValue columnKey, String actionSID, AsyncCallback<GAsyncResult> callback, int increaseValuesNeededCount) {
        if (refusesLookup(property, callback))
            return;
        if (ServerResponse.INPUT.equals(actionSID)) // null: a lookup that cancels the last one as the editing ends
            getInputAsyncValues(value, property.ID, callback);
        else
            dispatcher.asyncLookup.request(callback, (editIndex, fCallback) -> getAsyncValues(value, property, columnKey, actionSID, editIndex, fCallback, increaseValuesNeededCount));
    }

    // suggestions for an INPUT asked on this form with no cell to enter it in (InputDialog)
    public void getInputAsyncValues(String value, AsyncCallback<GAsyncResult> callback) {
        getInputAsyncValues(value, -1, callback);
    }

    // the server takes the list of the input it waits for (FormInstance.getInputAsyncValues), so the request names no row
    private void getInputAsyncValues(String value, int propertyID, AsyncCallback<GAsyncResult> callback) {
        dispatcher.getInputAsyncValues(index -> new GetPriorityAsyncValues(propertyID, GGroupObjectValue.EMPTY, ServerResponse.INPUT, value, index, 0), callback);
    }

    private void getAsyncValues(String value, GPropertyDraw property, GGroupObjectValue columnKey, String actionSID, int editIndex, AsyncCallback<GAsyncResult> fCallback, int increaseValuesNeededCount) {
        GGroupObjectValue currentKey = getFullCurrentKey(property, columnKey);

        Runnable runPessimistic = () -> getPessimisticValues(property.ID, currentKey, actionSID, value, editIndex, increaseValuesNeededCount, fCallback);
        EditContext editing = editContext != null && editContext.getProperty() == property ? editContext : null; // the editing the lookup is of, if any
        // a row named by its key (GUnreadObject) the server finds among its group's rows under the form's lock, which
        // the optimistic request goes around (RemoteForm.getAsyncValues): such a lookup is queued at once
        if ((editing == null || editing != editAsyncPessimisticContext) && !currentKey.hasUnreadObject())
            dispatcher.executePriority(new GetPriorityAsyncValues(property.ID, currentKey, actionSID, value, editIndex, increaseValuesNeededCount), new PriorityAsyncCallback<ListResult>() {
                @Override
                public void onFailure(Throwable caught) {
                    fCallback.onFailure(caught);
                }

                @Override
                public void onSuccess(ListResult result) {
                    if (result.value == null) { // optimistic request failed, running pessimistic one, with request indices, etc.
                        if (editing != null && editing == editContext) // not closed meanwhile
                            editAsyncPessimisticContext = editing;
                        runPessimistic.run();
                    } else {
                        GAsyncResult asyncResult = AsyncLookup.convertResult(result);
                        if(asyncResult.moreRequests)
                            runPessimistic.run();
                        fCallback.onSuccess(asyncResult);
                    }
                }
            });
        else
            runPessimistic.run();
    }

    // single source of truth for the async-value callback: converts a GAsyncResult to the JS shape custom views consume
    // ({data:[{displayString,rawString,objects}], more}). Shared by the grid custom view (GSimpleStateTableView) and
    // the custom cell renderer (CustomCellRenderer); a React member returns a Promise of an answer of its own
    public AsyncCallback<GAsyncResult> getJSCallback(JavaScriptObject successCallBack, JavaScriptObject failureCallBack) {
        return new AsyncCallback<GAsyncResult>() {
            @Override
            public void onFailure(Throwable caught) {
                if (failureCallBack != null)
                    GwtClientUtils.call(failureCallBack);
            }

            @Override
            public void onSuccess(GAsyncResult result) {
                assert !result.needMoreSymbols;
                ArrayList<GAsync> asyncs = result.asyncs;
                if (asyncs == null) {
                    if (!result.moreRequests && failureCallBack != null)
                        GwtClientUtils.call(failureCallBack);
                    return;
                }

                JavaScriptObject answer = convertToJSObject(result);
                GwtClientUtils.setField(answer, "more", JSValueConverter.fromBoolean(result.moreRequests));
                GwtClientUtils.call(successCallBack, answer);
            }
        };
    }

    // ... whose `more` is the caller's: a boolean for the classic callbacks, a member's the Promise of the final answer
    // where one follows (getPropertyValues). A suggestion of the objects mode is of a row of the property's group: it
    // has the row's `objects` handle and its `key`, as every row the controllers give has (GGroupObjectValue.registerRow),
    // so it is named by what JSON has too - the form's state's key; a JSON property's change has the objects of its
    // row as JSON, the other modes none
    private JavaScriptObject convertToJSObject(GAsyncResult result) {
        JavaScriptObject[] results = new JavaScriptObject[result.asyncs.size()];
        for (int i = 0; i < result.asyncs.size(); i++) {
            JavaScriptObject object = GwtClientUtils.newObject();
            GAsync suggestion = result.asyncs.get(i);
            GwtClientUtils.setField(object, "displayString", JSValueConverter.fromString(PValue.getStringValue(suggestion.getDisplayValue())));
            GwtClientUtils.setField(object, "rawString", JSValueConverter.fromString(PValue.getStringValue(suggestion.getRawValue())));
            if (suggestion.key instanceof GGroupObjectValue)
                GGroupObjectValue.registerRow(object, (GGroupObjectValue) suggestion.key, form);
            else
                GwtClientUtils.setField(object, "objects", GwtClientUtils.jsonParse((String) suggestion.key));
            results[i] = object;
        }
        JavaScriptObject data = GwtClientUtils.newObject();
        GwtClientUtils.setField(data, "data", JSValueConverter.fromObject(results));
        return data;
    }

    public void edit(GType type, EventHandler handler, boolean hasOldValue, PValue setOldValue, GInputList inputList, GInputListAction[] inputListActions, BiConsumer<GUserInputResult, Consumer<Long>> afterCommit, Consumer<CancelReason> cancel, EditContext editContext, String actionSID, String customChangeFunction) {
        edit(type, handler, hasOldValue, setOldValue, false, inputList, inputListActions, afterCommit, cancel, editContext, actionSID, customChangeFunction);
    }

    public void edit(GType type, EventHandler handler, boolean hasOldValue, PValue setOldValue, boolean multipleInput, GInputList inputList, GInputListAction[] inputListActions, BiConsumer<GUserInputResult, Consumer<Long>> afterCommit, Consumer<CancelReason> cancel, EditContext editContext, String actionSID, String customChangeFunction) {
        assert type != null;
        lsfusion.gwt.client.base.Result<ChangedRenderValue> changedRenderValue = new lsfusion.gwt.client.base.Result<>();
        edit(type, handler, hasOldValue, setOldValue, multipleInput, inputList, inputListActions, // actually it's assumed that actionAsyncs is used only here, in all subsequent calls it should not be referenced
                (inputResult, commitReason) -> changedRenderValue.set(setLocalValue(editContext, type, inputResult.getPValue(), null)),
                (inputResult, commitReason) -> afterCommit.accept(inputResult, requestIndex -> setRemoteValue(editContext, changedRenderValue.result, requestIndex)),
                cancel, editContext, actionSID, customChangeFunction);
    }

    public void edit(GType type, EventHandler handler, boolean hasOldValue, PValue oldValue, GInputList inputList, GInputListAction[] inputListActions, BiConsumer<GUserInputResult, CommitReason> beforeCommit, BiConsumer<GUserInputResult, CommitReason> afterCommit,
                     Consumer<CancelReason> cancel, EditContext editContext, String editAsyncValuesSID, String customChangeFunction) {
        edit(type, handler, hasOldValue, oldValue, false, inputList, inputListActions, beforeCommit, afterCommit, cancel, editContext, editAsyncValuesSID, customChangeFunction);
    }

    public void edit(GType type, EventHandler handler, boolean hasOldValue, PValue oldValue, boolean multipleInput, GInputList inputList, GInputListAction[] inputListActions, BiConsumer<GUserInputResult, CommitReason> beforeCommit, BiConsumer<GUserInputResult, CommitReason> afterCommit,
                     Consumer<CancelReason> cancel, EditContext editContext, String editAsyncValuesSID, String customChangeFunction) {
        GPropertyDraw property = editContext.getProperty();

        RequestValueCellEditor cellEditor = RequestValueCellEditor.create(this, property, type, inputList, inputListActions, editContext, multipleInput, customChangeFunction);

        if (cellEditor != null) {
            boolean canUseChangeValueForRendering = editContext.canUseChangeValueForRendering(type);
            if(canUseChangeValueForRendering)
                cellEditor.setCancelTheSameValueOnBlur(editContext.getValue());

            if(!hasOldValue) { // property.baseType.equals(type) actually there should be something like compatible, but there is no such method for now, so we'll do this check in editors
                assert oldValue == null;
                oldValue = property.isAction() ? null : editContext.getValue(); // the server sends TRUE as an action's
                if(oldValue != null && !canUseChangeValueForRendering && !RequestValueCellEditor.hasCustomEditor(customChangeFunction)) {
                    try {
                        oldValue = type.parseString(PValue.getStringValue(oldValue), editContext.getRenderContext().getPattern());
                    } catch (ParseException e) {
                        oldValue = null;
                    }
                }
            }

            edit(cellEditor, handler, oldValue, beforeCommit, afterCommit, cancel, editContext, editAsyncValuesSID, -1);
        } else
            cancel.accept(CancelReason.FORCED);
    }

    public void edit(CellEditor cellEditor, EventHandler handler, PValue oldValue, BiConsumer<GUserInputResult, CommitReason> beforeCommit, BiConsumer<GUserInputResult, CommitReason> afterCommit,
                     Consumer<CancelReason> cancel, EditContext editContext, String editAsyncValuesSID, long editRequestIndex) {
        while(this.editContext != null) {
            EditContext prevEditContext = this.editContext;
            checkCommitEditing();
            if(this.editContext == prevEditContext)
                cancelEditing(CancelReason.FORCED);
        }
        assert this.editContext == null;
        editBeforeCommit = beforeCommit;
        editAfterCommit = afterCommit;
        editCancel = cancel;

        this.editAsyncValuesSID = editAsyncValuesSID;

        this.editContext = editContext;
        this.editRequestIndex = editRequestIndex;  // we need to force dispatch responses till this index because otherwise we won't

        focusedElement = FocusUtils.getFocusedElement();

        Element element = getEditElement();
        FocusUtils.startFocusTransaction(element);

        editContext.startEditing();

        boolean notFocusable = !editContext.isFocusable();
        if(notFocusable) // assert that otherwise it's already has focus
            forceSetFocus = editContext.forceSetFocus();

        RenderContext renderContext = editContext.getRenderContext();
        if (cellEditor instanceof ReplaceCellEditor && ((ReplaceCellEditor) cellEditor).needReplace(element, renderContext)) {
            GPropertyDraw property = editContext.getProperty();
            CellRenderer cellRenderer = property.getCellRenderer(renderContext.getRendererType());

            // we need to do it before clearRender to have actual sizes + we need to remove paddings since we're setting width for wrapped component
            Integer renderedWidth = null;
            if(property.hasAutoWidth())
                renderedWidth = GwtClientUtils.getWidth(element);
            Integer renderedHeight = null;
//            if(property.hasAutoHeight()) // now we don't need to set autosize height, since input works without it, and for textarea special auto size library is used
//                renderedHeight = GwtClientUtils.getHeight(element);

            cellRenderer.clearRender(element, renderContext); // dropping previous render

            ((ReplaceCellEditor)cellEditor).render(element, renderContext, oldValue, renderedWidth, renderedHeight); // rendering new one, filling inputElement
        }

        this.cellEditor = cellEditor; // not sure if it should before or after startEditing, but definitely after removeAllChildren, since it leads to blur for example
        cellEditor.start(handler != null ? handler : EventHandler.none(), element, renderContext, notFocusable, oldValue); //need to be after this.cellEditor = cellEditor, because there is commitEditing in start in LogicalCellEditor

        FocusUtils.endFocusTransaction();
    }

    // only request cell editor can be long-living
    protected RequestCellEditor getRequestCellEditor() {
        return (RequestCellEditor)cellEditor;
    }

    @Override
    public void commitEditing(GUserInputResult result, CommitReason commitReason) {
        editBeforeCommit.accept(result, commitReason);
        editBeforeCommit = null;

        finishEditing(commitReason.isBlurred(), false);

        BiConsumer<GUserInputResult, CommitReason> editAfterCommit = this.editAfterCommit;
        this.editAfterCommit = null; // it seems this is needed because after commit another editing can be started
        editAfterCommit.accept(result, commitReason);

        onEditingFinished();
    }

    @Override
    public boolean isThisCellEditing(CellEditor cellEditor) {
        return cellEditor == this.cellEditor;
    }

    // a renderer about to be dropped must not stay the edit context: the editor would later be committed or cancelled
    // against a detached element, and the value would be written for a row that is no longer there
    public void cancelEditing(EditContext context, CancelReason cancelReason) {
        if (editContext == context)
            cancelEditing(cancelReason);
    }

    @Override
    public void cancelEditing(CancelReason cancelReason) {
        finishEditing(cancelReason.isBlurred(), true);

        editCancel.accept(cancelReason);
        editCancel = null;

        onEditingFinished();
    }

    // we have to do it after "after commit" is called because there can be for example applyRemoteChanges, and pendingChangeProperty not yet called (so there will be previous value set)
    private void onEditingFinished() {
        dispatcher.onEditingFinished();
    }

    private void finishEditing(boolean blurred, boolean cancel) {
        Element renderElement = getEditElement();
        FocusUtils.startFocusTransaction(renderElement);

        CellEditor cellEditor = this.cellEditor;
        this.cellEditor = null;

        EditContext editContext = this.editContext;
//        this.editRequestIndex = -1; //it doesn't matter since it is not used when editContext / cellEditor is null
        this.editAsyncPessimisticContext = null;
        this.editAsyncValuesSID = null;

        if(cellEditor instanceof RequestCellEditor)
            ((RequestCellEditor)cellEditor).stop(renderElement, cancel, blurred);

        boolean isReplace = cellEditor instanceof ReplaceCellEditor && ((ReplaceCellEditor) cellEditor).needReplace(renderElement, editContext.getRenderContext());
        if(isReplace)
            ((ReplaceCellEditor) cellEditor).clearRender(renderElement, editContext.getRenderContext(), cancel);

        //getAsyncValues need editContext, so it must be after clearRenderer
        this.editContext = null;

        if(isReplace)
            render(editContext);

        update(editContext);

        editContext.stopEditing();

        if(forceSetFocus != null) {
            editContext.restoreSetFocus(forceSetFocus);
            forceSetFocus = null;
        }

        if(blurred) { // when editing is commited (thus editing element is removed), set last blurred element to main widget to keep focus there
            if(editContext.isSetLastBlurred()) {
                Element focusElement = editContext.getFocusElement();
                if(focusElement != null)
                    FocusUtils.setLastBlurredElement(focusElement);
            }
        } else {
            if (focusedElement != null) {
                FocusUtils.focus(focusedElement, FocusUtils.Reason.RESTOREFOCUS);
                focusedElement = null;
            }
        }

        FocusUtils.endFocusTransaction();
    }

    public void render(EditContext editContext) {
        render(editContext.getProperty(), editContext.getEditElement(), editContext.getRenderContext());
    }
    public void render(GPropertyDraw property, Element element, RenderContext renderContext) {
        if(isEdited(element)) {
            assert false;
            return;
        }

        property.getCellRenderer(renderContext.getRendererType()).render(element, renderContext);
    }

    // setting loading
    public void setLoading(ExecuteEditContext editContext, long requestIndex) {
        // actually this part we can do before sending request
        editContext.setLoading();

        // RERENDER IF NEEDED : we have the previous state
        // but in that case we need to move GridPropertyColumn.renderDom logics to GFormController.render here (or have some callbacks)
        update(editContext);

        // the loading mark must be keyed exactly as the change it waits for, so it's the same key the request was sent with
        pendingLoadingProperty(editContext.getProperty(), editContext.getFullKey(), requestIndex);
    }

    private void pendingLoadingProperty(GPropertyDraw property, GGroupObjectValue fullKey, long requestIndex) {
        putToDoubleNativeMap(pendingLoadingPropertyRequests, property, fullKey, requestIndex);
    }

    public void setLoading(GFilterConditionView filterView, long requestIndex) {

        // RERENDER IF NEEDED : we have the previous state

        filterView.updateLoading(true);

        pendingLoadingFilterRequests.put(filterView, requestIndex);
    }
    // ... and none, whatever was sent: the row shows another condition now (GPlatformFilterRowsController)
    public void clearLoading(GFilterConditionView filterView) {
        pendingLoadingFilterRequests.remove(filterView);
        filterView.updateLoading(false);
    }
    // "external" update - paste + server update edit value
    public void setValue(EditContext editContext, PValue value) {
        if(setLocalValue(editContext, value, null) != null)
            update(editContext);
    }
    public void update(EditContext editContext) {
        update(editContext.getProperty(), editContext.getEditElement(), editContext.getUpdateContext());
    }
    public void update(GPropertyDraw property, Element element, UpdateContext updateContext) {
        if(isEdited(element))
            return;

        property.getCellRenderer(updateContext.getRendererType()).update(element, updateContext);
    }

    public boolean isEdited(Element element) {
        return editContext != null && getEditElement() == element;
    }


    // we want to set the colors for the td (not the sized element), since we usually want the background color to include td paddings
    // it's not pretty, but other solutions also are not (for example pulling td all over the stack, or including it in the update contexts, however later this might change)
    private static Element getColorElement(Element element) {
        Element parentElement = element.getParentElement();
        if(isTDorTH(parentElement))
            return parentElement;
        return element;
    }

    public static void updateFontColors(Element element, GFont font, String backgroundColor, String foregroundColor) {
        setFont(element, font);
        setBackgroundColor(element, backgroundColor);
        setForegroundColor(element, foregroundColor);
    }

    public static void clearColors(Element element) {
        setBackgroundColor(element, null);
        setForegroundColor(element, null);
    }

    private static void setBackgroundColor(Element element, String color) {
        element = getColorElement(element);

        if(color != null) {
            GwtClientUtils.addClassName(element, "cell-with-background");
        } else {
            GwtClientUtils.removeClassName(element, "cell-with-background");
        }
        setCellBackgroundColor(element, color);
    }

    private static native void setCellBackgroundColor(Element element, String background) /*-{
        // if pass null as a value, it will be undefined in browser.
        // in this case, the sticky column will become transparent in TREE view
        if (background != null) {
            element.style.setProperty("--bs-table-bg", background);
            element.style.setProperty("--bs-body-bg", background);
        } else {
            element.style.removeProperty("--bs-table-bg");
            element.style.removeProperty("--bs-body-bg");
        }
    }-*/;

    private static void setForegroundColor(Element element, String color) {
        if(color != null)
            GwtClientUtils.addClassName(element, "cell-with-foreground");
        else
            GwtClientUtils.removeClassName(element, "cell-with-foreground");

        setCellForegroundColor(element, color);
    }

    private static native void setCellForegroundColor(Element element, String color) /*-{
        // if pass null as a value, it will be undefined in browser
        if (color != null)
            element.style.setProperty("--foreground-color", color);
        else
            element.style.removeProperty("--foreground-color");
    }-*/;

    public static void setFont(Element element, GFont font) {
        if(font != null) {
            GwtClientUtils.addClassName(element, "cell-with-custom-font");
            setCellFont(element, font.family, font.size, font.italic, font.bold);
        } else {
            GwtClientUtils.removeClassName(element, "cell-with-custom-font");
            clearCellFont(element);
        }
    }

    public static void clearFont(Element element) {
        setFont(element, null);
    }

    private static native void setCellFont(Element element, String family, int size, boolean italic, boolean bold)/*-{
        if (family != null)
            element.style.setProperty("--custom-font-family", family);
        if (size > 0)
            element.style.setProperty("--custom-font-size", size + "px");
        element.style.setProperty("--custom-font-style", italic ? "italic" : "normal");
        element.style.setProperty("--custom-font-weight", bold ? "bold" : "normal");
    }-*/;

    private static native void clearCellFont(Element element)/*-{
        element.style.removeProperty("--custom-font-family");
        element.style.removeProperty("--custom-font-size");
        element.style.removeProperty("--custom-font-style");
        element.style.removeProperty("--custom-font-weight");
    }-*/;

    public static GFont getFont(GPropertyDraw property, RenderContext renderContext) {
        return property.font != null ? property.font : renderContext.getFont();
    }

    // in the inputs the native select all is scoped to the input itself, so there it shouldn't be overridden
    private static boolean isTextTarget(EventHandler handler) {
        EventTarget target = handler.event.getEventTarget();
        return Element.is(target) && GwtClientUtils.isInput(Element.as(target));
    }

    public void onPropertyBrowserEvent(EventHandler handler, Element renderElement, boolean isCell, Element focusElement, Consumer<EventHandler> onOuterEditBefore,
                                       Consumer<EventHandler> onEdit, Consumer<EventHandler> onOuterEditAfter, Consumer<EventHandler> onCut,
                                       Consumer<EventHandler> onPaste, boolean panel, boolean customRenderer, boolean focusable) {
        RequestCellEditor requestCellEditor = getRequestCellEditor();
        boolean isPropertyEditing = requestCellEditor != null && getEditElement() == renderElement;
        if(isPropertyEditing)
            requestCellEditor.onBrowserEvent(renderElement, handler);

//        used in dragging selection
//        if(DataGrid.getBrowserTooltipMouseEvents().contains(handler.event.getType())) // just not to have problems in debugger
//            return;

        if(handler.consumed)
            return;

        if(GMouseStroke.isChangeEvent(handler.event) && focusElement != null &&
                FocusUtils.getFocusedChild(focusElement) == null) { // need to check that focus is not on the grid, otherwise when editing for example embedded form, any click will cause moving focus to grid, i.e. stopping the editing
            if(focusable)
                FocusUtils.focus(focusElement, FocusUtils.Reason.MOUSECHANGE, handler.event); // it should be done on CLICK, but also on MOUSEDOWN, since we want to focus even if mousedown is later consumed
            else
                checkCommitEditing();
        }

        /*if(!previewBusyDialogDisplayerSinkEvents(handler.event)) {
            return;
        }*/
        if (renderElement != null)
            checkChangeEvent(handler, renderElement);

        if(handler.consumed)
            return;

        checkMouseKeyEvent(handler, true, isCell, panel, customRenderer);

        if(handler.consumed)
            return;

        onOuterEditBefore.accept(handler);

        if(handler.consumed)
            return;

        if (!isPropertyEditing) { // if editor did not consume event, we don't want it to be handled by "renderer" since it doesn't exist
            onEdit.accept(handler);
            if(handler.consumed)
                return;

            if (GKeyStroke.isCopyToClipboardEvent(handler.event)) {
                onCut.accept(handler);
            } else if (GKeyStroke.isPasteFromClipboardEvent(handler.event)) {
                onPaste.accept(handler);
            } else if (panel && renderElement != null && GKeyStroke.isSelectAllKeyEvent(handler.event) && !isTextTarget(handler)) {
                handler.consume();
                CopyPasteUtils.selectElement(renderElement);
            }
        }

        if(handler.consumed)
            return;

        onOuterEditAfter.accept(handler);

        if(handler.consumed)
            return;

        // if we consume mouse down we disable "text selection" feature
//        if(GMouseStroke.isDownEvent(handler.event)) // we want to cancel focusing (to avoid blinking if change event IS CLICK) + native selection odd behaviour (when some events are consumed, and some - not)
//            handler.consume(false, true); // but we want to propagate event upper (to GFormController to proceed bindings)

        checkMouseKeyEvent(handler, false, isCell, panel, customRenderer);
    }

    public void checkChangeEvent(EventHandler handler, Element renderElement) {
        InputElement inputElement;
        // there can be the CHANGE event that wasn't started with regular edit mechanism (for example if !isChangeOnSingleClick and user clicks on the input)
        // in this case we have to "cancel" the change
        // probably the same should be done for SimpleTextBasedRenderer but there are no such scenarios for now
        if(GKeyStroke.isChangeEvent(handler.event) &&
                (inputElement = InputBasedCellRenderer.getInputEventTarget(renderElement, handler.event)) != null &&
                InputBasedCellRenderer.getInputElementType(inputElement).isLogical()) {
            LogicalCellRenderer.cancelChecked(inputElement);
            handler.consume();
        }
    }
}
