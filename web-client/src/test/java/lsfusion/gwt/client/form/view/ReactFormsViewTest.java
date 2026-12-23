package lsfusion.gwt.client.form.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.Style;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.base.log.GLog;
import lsfusion.gwt.client.base.log.LogPanel;
import lsfusion.gwt.client.base.log.ReactLogPanel;
import lsfusion.gwt.client.controller.remote.action.RequestCountingAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.controller.remote.action.navigator.ExecuteNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorRequestAction;
import lsfusion.gwt.client.form.controller.EditMode;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.FormsWindowController;
import lsfusion.gwt.client.form.controller.GFormControllerTest;
import lsfusion.gwt.client.navigator.controller.GNavigatorController;
import lsfusion.gwt.client.navigator.controller.dispatch.GNavigatorActionDispatcher;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.navigator.window.view.WindowsController;
import lsfusion.gwt.client.view.MainFrame;
import net.customware.gwt.dispatch.shared.Result;

import java.util.Map;

// the forms window a React component draws (WINDOW ... CUSTOM): what it is given of the open forms, and a form placed in
// a host. No React draws anything here, HtmlUnit has none: the root is never mounted, the snapshots are read from the
// store a component's hooks read, and the component's side is played through the context a <Platform> works with
public class ReactFormsViewTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    private FormsController formsController;
    private FormsWindowController formsWindow;
    private ReactFormsView view;
    private JavaScriptObject navigatorController;

    @Override
    protected void gwtSetUp() {
        JsniTestSupport.installMapDelete();
        JsniTestSupport.installResizeObserver(); // the hosts are watched for their size
        GFormControllerTest.installPageHelpers(); // the forms controller builds its toolbar's buttons
        JsniTestSupport.installPageSetup(); // ... and the edit modes their images

        formsController = new FormsController(new WindowsController() {
            public Widget getWindowView(GAbstractWindow window) { return null; }
        }) { // nothing is sent: no form here asks the server anything
            public <T extends Result> long syncDispatch(NavigatorRequestAction<T> action, RequestCountingAsyncCallback<T> callback) { return -1; }
            public long asyncDispatch(ExecuteNavigatorAction action, RequestCountingAsyncCallback<ServerResponseResult> callback) { return -1; }
            public GNavigatorActionDispatcher getDispatcher() { return null; }
        };
        GNavigatorController navigator = new GNavigatorController(formsController) {
            @Override public void updateVisibility(Map<GAbstractWindow, Boolean> visibleWindows) { }
        };
        navigatorController = JsniTestSupport.navigatorController();
        navigator.setController(navigatorController);
        formsController.setNavigatorController(navigator);
        GAbstractWindow window = new GAbstractWindow();
        window.canonicalName = "System.forms";
        window.react = true;
        window.custom = "NoSuchComponent";
        formsWindow = new FormsWindowController(formsController, window, true, null);
        view = (ReactFormsView) formsView(formsWindow);
    }

    // every window component can call the navigator's session beside its own operations
    public void testFormsControllerHasNavigatorMethods() {
        JavaScriptObject controller = controller(view);
        JsniTestSupport.assertNavigatorController(navigatorController, controller);
        for (String method : new String[] {"activateForm", "closeForm", "closeAllForms", "setEditMode", "toggleFullScreen"}) {
            assertTrue(method, JsniTestSupport.own(controller, method));
            assertFalse(method, JsniTestSupport.own(navigatorController, method));
        }
    }

    public void testLogControllerHasNavigatorMethods() {
        LogPanel previous = logPanel();
        boolean mobile = MainFrame.mobile;
        int[] toggled = {0};
        try {
            MainFrame.mobile = false;
            GAbstractWindow window = new GAbstractWindow();
            window.react = true;
            window.custom = "NoSuchComponent";
            ReactLogPanel panel = (ReactLogPanel) GLog.createLogPanel(window, navigatorController, () -> toggled[0]++);
            JavaScriptObject controller = logController(panel);
            JsniTestSupport.assertNavigatorController(navigatorController, controller);
            assertTrue(JsniTestSupport.own(controller, "togglePin"));
            assertFalse(JsniTestSupport.own(navigatorController, "togglePin"));
            JsniTestSupport.call(controller, "togglePin");
            assertEquals(1, toggled[0]);
        } finally {
            restoreLogPanel(previous);
            MainFrame.mobile = mobile;
        }
    }

    // a window HIDE WINDOW has taken away still builds its component, as the navigator and forms windows do
    public void testAHiddenLogWindowStillBuildsItsComponent() {
        LogPanel previous = logPanel();
        boolean mobile = MainFrame.mobile;
        try {
            MainFrame.mobile = false;
            GAbstractWindow window = new GAbstractWindow();
            window.canonicalName = "System.log";
            window.react = true;
            window.custom = "NoSuchComponent";
            window.visible = false;
            Widget panel = GLog.createLogPanel(window, navigatorController, () -> {});
            assertTrue("a hidden log window must use ReactLogPanel, got " + panel.getClass().getName(),
                    panel instanceof ReactLogPanel);
        } finally {
            restoreLogPanel(previous);
            MainFrame.mobile = mobile;
        }
    }

    // what changed is drawn again, and only that: an entry of a form that did not change is the very object pushed
    // before - when another form opens, and when another form's caption changes -, so a tab memoized on it is not
    // redrawn; the order of the forms is the same array while no form opens or closes, and a change of nothing at all
    // is the snapshot already there
    public void testAnEntryOfAFormThatDidNotChangeKeepsItsReference() {
        FormDockable first = open("First"), second = open("Second");
        JavaScriptObject two = data(view);
        open("Third");
        JavaScriptObject three = data(view);
        assertSame(entry(two, first), entry(three, first));
        assertSame(entry(two, second), entry(three, second));
        assertNotSame(JsniTestSupport.field(two, "open"), JsniTestSupport.field(three, "open"));

        second.requestedCaption = "Second, renamed";
        view.formsChanged();
        JavaScriptObject renamed = data(view);
        assertSame(entry(three, first), entry(renamed, first));
        assertNotSame(entry(three, second), entry(renamed, second));
        assertEquals("Second, renamed", caption(entry(renamed, second)));
        assertEquals("Second", caption(entry(three, second))); // a snapshot pushed is never changed
        assertSame(JsniTestSupport.field(three, "open"), JsniTestSupport.field(renamed, "open"));

        view.formsChanged();
        assertSame(renamed, data(view));
    }

    // a form placed goes into its host and fills it, and taken away it goes back to wait in the park - not shown, as a
    // background tab is, and still the window's
    public void testAFormIsPlacedInItsHostAndParkedAgain() {
        FormDockable form = open("First");
        Element content = form.getContentWidget().getElement(), host = host();
        JavaScriptObject unmount = mount(view, form.formName, host, null);
        assertSame(host, content.getParentElement());
        assertTrue(content.hasClassName("fill-parent-flex"));

        GwtClientUtils.call(unmount);
        Element park = content.getParentElement();
        assertNotSame(host, park);
        assertEquals(Style.Display.NONE.getCssName(), park.getStyle().getDisplay());
        assertSame(view.getView(), form.getContentWidget().getParent());
    }

    // a form has one view: a row or column is refused, and cleanup leaves the host that asked for it whole alone
    public void testAFormRefusesAPlaceWithARowOrColumn() {
        FormDockable form = open("First");
        Element content = form.getContentWidget().getElement(), park = content.getParentElement();
        Element refused = host(), accepted = host();
        JavaScriptObject row = JavaScriptObject.createObject();

        JavaScriptObject unmountRefused = mount(view, form.formName, refused, row);
        assertSame(park, content.getParentElement());
        assertEquals(1, refused.getChildCount());
        assertTrue(refused.getFirstChildElement().hasClassName("lsf-view-error"));
        assertEquals("lsFusion: '" + form.formName + "' takes no row and no column", refused.getInnerText());

        GwtClientUtils.call(unmountRefused);
        assertEquals(0, refused.getChildCount());
        assertSame(park, content.getParentElement());
        JavaScriptObject unmountAccepted = mount(view, form.formName, accepted, null);
        assertSame(accepted, content.getParentElement());

        unmountRefused = mount(view, form.formName, refused, row);
        assertTrue(refused.getFirstChildElement().hasClassName("lsf-view-error"));
        assertEquals("lsFusion: '" + form.formName + "' takes no row and no column", refused.getInnerText());
        assertSame(accepted, content.getParentElement());
        GwtClientUtils.call(unmountRefused);
        assertEquals(0, refused.getChildCount());
        assertSame(accepted, content.getParentElement());

        unmountRefused = mountWithColumn(view, form.formName, refused, 0);
        assertEquals("lsFusion: '" + form.formName + "' takes no row and no column", refused.getInnerText());
        GwtClientUtils.call(unmountRefused);
        assertEquals(0, refused.getChildCount());
        assertSame(accepted, content.getParentElement());
        // ... and so it does in the element that holds the form: the refusal's unmount leaves the form in its place
        GwtClientUtils.call(mountWithColumn(view, form.formName, accepted, 0));
        assertSame(accepted, content.getParentElement());

        GwtClientUtils.call(unmountAccepted);
        assertSame(park, content.getParentElement());
    }

    // a second place of a form says the first keeps it, and once the component takes the first away the eldest place
    // still waiting takes the form, the mistake it showed gone - not one the component took away meanwhile, nor one no
    // longer in the page (removed with the first, in one render) -, and the next one in line once that one goes
    public void testAPlaceRefusedAFormTakesItOnceTheFirstGoes() {
        FormDockable form = open("First");
        Element content = form.getContentWidget().getElement();
        Element first = host(), withdrawn = host(), removed = host(), next = host(), last = host();
        JavaScriptObject unmountFirst = mount(view, form.formName, first, null), unmountWithdrawn = mount(view, form.formName, withdrawn, null);
        mount(view, form.formName, removed, null);
        JavaScriptObject unmountNext = mount(view, form.formName, next, null);
        mount(view, form.formName, last, null);
        assertSame(first, content.getParentElement());
        assertTrue(next.getInnerText(), next.getInnerText().contains("already placed by another <Platform>"));

        GwtClientUtils.call(unmountWithdrawn);
        removed.removeFromParent();
        GwtClientUtils.call(unmountFirst);
        assertSame(next, content.getParentElement());
        assertFalse(next.getInnerText(), next.getInnerText().contains("already placed"));
        assertTrue(last.getInnerText(), last.getInnerText().contains("already placed by another <Platform>"));

        GwtClientUtils.call(unmountNext);
        assertSame(last, content.getParentElement());
    }

    // a refused call reaches the component as an Error with the reason alone, so it can catch and show that reason
    public void testControllerRefusesSelectingAFormThatIsNotOpen() {
        assertEquals("'nope' is not an open form, so it cannot be made the current one",
                refusalOf(controller(view), "activateForm", "nope"));
    }

    public void testControllerRefusesClosingAFormThatIsNotOpen() {
        assertEquals("'nope' is not an open form, so it cannot be closed",
                refusalOf(controller(view), "closeForm", "nope"));
    }

    public void testControllerRefusesClosingAFormBlockedByItsChild() {
        FormDockable form = open("First"), child = open("Child");
        form.setBlockingForm(child);
        view.formsChanged();
        assertEquals("form '" + form.formName + "' is blocked by a form opened from it and cannot be closed"
                        + "; the entry's `blocked` says so before it is tried",
                refusalOf(controller(view), "closeForm", form.formName));
        assertTrue(formsWindow.getForms().contains(form));
    }

    public void testControllerRefusesAnUnknownEditMode() {
        assertEquals("'nope' is not an edit mode; `editModes` in the projection has the ones there are",
                refusalOf(controller(view), "setEditMode", "nope"));
    }

    public void testControllerChoosesAKnownEditMode() {
        int previous = FormsController.getEditModeIndex();
        EditMode mode = previous == EditMode.DIALOG.getIndex() ? EditMode.DEFAULT : EditMode.DIALOG;
        try {
            JsniTestSupport.call(controller(view), "setEditMode", mode.name());
            assertEquals(mode.getIndex(), FormsController.getEditModeIndex());
        } finally {
            formsController.setEditMode(EditMode.getMode(previous));
        }
    }

    // a form the window is waiting for - an async open's placeholder, so with the caption its open asked for -, put in
    // as FormsWindowController puts it, and the window told
    private FormDockable open(String caption) {
        FormDockable dockable = new FormDockable(formsController, null, "ReactFormsViewTest." + caption, true, null, null);
        dockable.requestedCaption = caption;
        formsWindow.getForms().add(dockable);
        view.formAdded(dockable, null);
        view.formsChanged();
        return dockable;
    }

    private static Element host() {
        Element host = Document.get().createDivElement();
        RootPanel.getBodyElement().appendChild(host);
        return host;
    }

    private static JavaScriptObject entry(JavaScriptObject data, FormDockable dockable) {
        return JsniTestSupport.field(JsniTestSupport.field(data, "byName"), dockable.formName);
    }

    private static native LogPanel logPanel() /*-{
        return @lsfusion.gwt.client.base.log.GLog::logPanel;
    }-*/;
    private static native void restoreLogPanel(LogPanel panel) /*-{
        @lsfusion.gwt.client.base.log.GLog::logPanel = panel;
    }-*/;
    private static native FormsView formsView(FormsWindowController formsWindow) /*-{
        return formsWindow.@lsfusion.gwt.client.form.controller.FormsWindowController::formsView;
    }-*/;
    private static native JavaScriptObject data(ReactFormsView view) /*-{
        return view.@lsfusion.gwt.client.form.view.ReactFormsView::root.@lsfusion.gwt.client.base.view.ReactRoot::store.getSnapshot();
    }-*/;
    private static native JavaScriptObject controller(ReactFormsView view) /*-{
        return view.@lsfusion.gwt.client.form.view.ReactFormsView::root.@lsfusion.gwt.client.base.view.ReactRoot::context.controller;
    }-*/;
    private static native JavaScriptObject logController(ReactLogPanel panel) /*-{
        return panel.@lsfusion.gwt.client.base.log.ReactLogPanel::root.@lsfusion.gwt.client.base.view.ReactRoot::context.controller;
    }-*/;
    private static native String refusalOf(JavaScriptObject controller, String method, String name) /*-{
        try {
            controller[method](name);
        } catch (error) {
            if (error instanceof Error)
                return error.message;
            throw error;
        }
        return null;
    }-*/;
    // the placement a <Platform> asks for: its unmount
    private static native JavaScriptObject mount(ReactFormsView view, String name, Element host, JavaScriptObject row) /*-{
        return view.@lsfusion.gwt.client.form.view.ReactFormsView::root.@lsfusion.gwt.client.base.view.ReactRoot::context.view.mount(name, host, row);
    }-*/;
    private static native JavaScriptObject mountWithColumn(ReactFormsView view, String name, Element host, int column) /*-{
        return view.@lsfusion.gwt.client.form.view.ReactFormsView::root.@lsfusion.gwt.client.base.view.ReactRoot::context.view.mount(name, host, null, column);
    }-*/;
    private static native String caption(JavaScriptObject entry) /*-{ return entry.caption; }-*/;
}
