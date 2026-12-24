package lsfusion.gwt.client.navigator.controller.dispatch;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.SimplePanel;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.action.GClientWebAction;
import lsfusion.gwt.client.action.GRequestUserInputAction;
import lsfusion.gwt.client.base.GAsync;
import lsfusion.gwt.client.base.Result;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.base.result.ListResult;
import lsfusion.gwt.client.base.view.DialogModalWindow;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GDateType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.controller.remote.action.BaseAction;
import lsfusion.gwt.client.controller.remote.action.RequestAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.RequestCountingAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.controller.remote.action.navigator.ExecuteNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.GetNavigatorAsyncValues;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorRequestAction;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GFormControllerTest;
import lsfusion.gwt.client.form.property.GExtInt;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GAsyncNoWaitExec;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.cell.classes.controller.suggest.GCompletionType;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;
import lsfusion.gwt.client.navigator.GNavigatorAction;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.GNavigatorFolder;
import lsfusion.gwt.client.navigator.GShowIfElementNavigator;
import lsfusion.gwt.client.navigator.controller.GINavigatorController;
import lsfusion.gwt.client.navigator.controller.GNavigatorController;
import lsfusion.gwt.client.navigator.view.GAbstractNavigatorView;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.navigator.window.GCustomWindowNavigator;
import lsfusion.gwt.client.navigator.window.GNavigatorWindow;
import lsfusion.gwt.client.navigator.window.view.WindowsController;
import lsfusion.gwt.client.view.MainFrame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// activate(canonicalName) of the navigator's controller does what clicking the element does, so it refuses what the
// navigator does not show: an element hidden by its SHOWIF, or one in a folder hidden by its own
public class GNavigatorActionDispatcherTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    private final List<GNavigatorElement> activated = new ArrayList<>();
    private GNavigatorController navigator;
    private GNavigatorElement folder, users;
    private GNavigatorActionDispatcher dispatcher;
    private NavigatorDispatchAsync pageQueue;

    @Override protected void gwtSetUp() {
        JsniTestSupport.installMapDelete();
        pageQueue = MainFrame.navigatorDispatchAsync;
        navigator = new GNavigatorController(null) {
            @Override public Long activate(GNavigatorElement element, NativeEvent event) { activated.add(element); return null; }
            @Override public void updateVisibility(Map<GAbstractWindow, Boolean> visibleWindows) { }
        };
        GNavigatorElement root = element(new GNavigatorFolder(), "System.root", null);
        folder = element(new GNavigatorFolder(), "Test.admin", root);
        users = element(new GNavigatorAction(), "Test.users", folder);
        navigator.setRoot(root);
        dispatcher = new GNavigatorActionDispatcher(null, navigator); // gives the navigator its controller
    }

    @Override protected void gwtTearDown() {
        MainFrame.navigatorDispatchAsync = pageQueue;
        RootPanel root = RootPanel.get();
        for (int i = root.getWidgetCount() - 1; i >= 0; i--)
            if (root.getWidget(i) instanceof DialogModalWindow)
                ((DialogModalWindow) root.getWidget(i)).hide();
    }
    private static GNavigatorElement element(GNavigatorElement element, String canonicalName, GNavigatorElement parent) {
        element.canonicalName = canonicalName;
        element.children = new ArrayList<>();
        element.parent = parent;
        if (parent != null)
            parent.children.add(element);
        return element;
    }
    // the message controller.activate throws, null when it throws nothing
    private static native String activate(JavaScriptObject controller, String canonicalName) /*-{
        try {
            controller.activate(canonicalName);
            return null;
        } catch (e) {
            return e.message;
        }
    }-*/;

    public void testAnElementShownIsActivated() {
        assertNull(activate(navigator.getController(), "Test.users"));
        assertEquals(1, activated.size());
        assertSame(users, activated.get(0));
    }

    // Both an ordinary action and one the client starts optimistically send their request during activate. The caller
    // gets that request's Promise and can read what the action changed as soon as it resolves.
    public void testActivateWaitsForItsRequest() {
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup();
        GFormControllerTest.installPageHelpers();
        FormsController forms = new FormsController(new WindowsController() {
            public Widget getWindowView(GAbstractWindow window) { return null; }
        }) {
            public <T extends net.customware.gwt.dispatch.shared.Result> long syncDispatch(NavigatorRequestAction<T> action, RequestCountingAsyncCallback<T> callback) { return 7; }
            public long asyncDispatch(ExecuteNavigatorAction action, RequestCountingAsyncCallback<ServerResponseResult> callback) { return 8; }
            public GNavigatorActionDispatcher getDispatcher() { return dispatcher; }
        };
        GNavigatorController actions = new GNavigatorController(forms) {
            @Override public void updateVisibility(Map<GAbstractWindow, Boolean> visibleWindows) { }
        };
        actions.setRoot(navigator.getRoot());
        dispatcher = new GNavigatorActionDispatcher(forms, actions);
        JavaScriptObject controller = actions.getController();
        JavaScriptObject first = dispatcher.requestPromise(7).promise;
        assertTrue("An ignored activate could give an unhandled rejection", activateHandled(controller, users.canonicalName, first));
        users.asyncExec = new GAsyncNoWaitExec();
        JavaScriptObject second = (JavaScriptObject) JsniTestSupport.call(controller, "activate", users.canonicalName);
        assertSame(dispatcher.requestPromise(8).promise, second);

        List<String> settled = new ArrayList<>();
        JsniTestSupport.then(first, value -> settled.add("first"), error -> fail(error));
        JsniTestSupport.then(second, value -> settled.add("second"), error -> fail(error));
        delayTestFinish(5000);
        JsniTestSupport.later(this::reportUncaughtException, () -> {
            assertTrue(settled.isEmpty());
            dispatcher.dispatchServerResponse(new ServerResponseResult(new GAction[0], 7, false), null, null);
            JsniTestSupport.later(this::reportUncaughtException, () -> {
                assertEquals(Collections.singletonList("first"), settled);
                dispatcher.dispatchServerResponse(new ServerResponseResult(new GAction[0], 8, false), null, null);
                JsniTestSupport.later(this::reportUncaughtException, () -> {
                    assertEquals(Arrays.asList("first", "second"), settled);
                    finishTest();
                });
            });
        });
    }

    // A view that used activate before it returned a Promise ignores it. The platform already shows the failure.
    private static native boolean activateHandled(JavaScriptObject controller, String name, JavaScriptObject promise) /*-{
        var caught = promise['catch'], handled = false;
        promise['catch'] = function (handler) {
            handled = true;
            return caught.call(this, handler);
        };
        try {
            return controller.activate(name) === promise && handled;
        } finally {
            promise['catch'] = caught;
        }
    }-*/;

    public void testAnElementHiddenIsRefused() {
        users.hide = true;
        assertEquals("Navigator element 'Test.users' is hidden", activate(navigator.getController(), "Test.users"));
        assertTrue(activated.isEmpty());
    }
    // the standard views draw no child of a hidden folder (GAbstractNavigatorView.forEachDrawn)
    public void testAnElementOfAHiddenFolderIsRefused() {
        folder.hide = true;
        assertEquals("Navigator element 'Test.users' is hidden, as its folder 'Test.admin' is",
                activate(navigator.getController(), "Test.users"));
        assertTrue(activated.isEmpty());
    }
    // a window's CUSTOM is written as every change of the navigator is, and draws nothing itself: the navigator is drawn
    // once all of them are (MainFrame.applyNavigatorChanges) - and the mobile layout, which a computed CUSTOM of its
    // logo, toolbar or system window reaches, has no windows' views to draw, so a draw of its own failed there
    public void testAWindowsCustomIsWrittenAndDrawsNothingItself() {
        GNavigatorWindow window = new GNavigatorWindow();
        new GCustomWindowNavigator().updateWindow(window, navigator, null, PValue.getPValue("<div></div>"));
        assertEquals("<div></div>", window.custom);
    }
    // at start the navigator opens the first folder of the root window that is shown: what is in a hidden one no window
    // draws (GAbstractNavigatorView.forEachDrawn), so it would open to nothing. The navigator is drawn once the changes
    // the start brings are all written, as MainFrame.applyNavigatorChanges writes them - a window's CUSTOM before the
    // folder's SHOWIF here
    public void testTheFolderOpenedAtStartIsTheFirstOneShown() {
        GNavigatorWindow rootWindow = new GNavigatorWindow() {
            @Override public GAbstractNavigatorView createView(GINavigatorController controller) {
                return new GAbstractNavigatorView(this, new SimplePanel()) {
                    @Override public void refresh(LinkedHashSet<GNavigatorElement> elements, GNavigatorElement selected) { }
                };
            }
        };
        rootWindow.canonicalName = "System.root";
        navigator.getRoot().window = rootWindow;
        GNavigatorElement other = element(new GNavigatorFolder(), "Test.other", navigator.getRoot());
        navigator.initializeNavigatorViews(Collections.singletonList(rootWindow));
        new GCustomWindowNavigator().updateWindow(new GNavigatorWindow(), navigator, null, PValue.getPValue("<div></div>"));
        new GShowIfElementNavigator("Test.admin").update(navigator, null, null); // its SHOWIF false
        navigator.update(); // the first one, which opens the folder
        assertEquals(Collections.singletonList(other), activated);
    }
    // a SHOWIF of the root - the navigator's own folder - reaches it by its name, as any element's change does, and
    // hides everything under it, as any folder's does; the root is no element to activate
    public void testTheRootsShowIfHidesWhatIsUnderIt() {
        assertEquals("Navigator element 'System.root' not found", activate(navigator.getController(), "System.root"));
        new GShowIfElementNavigator("System.root").update(navigator, null, null); // its SHOWIF false
        assertEquals("Navigator element 'Test.users' is hidden, as its folder 'System.root' is",
                activate(navigator.getController(), "Test.users"));
        assertEquals("Navigator element 'System.root' not found", activate(navigator.getController(), "System.root"));
        assertTrue(activated.isEmpty());
    }

    // an INPUT asked in the navigator opens InputDialog and sends the entered value (or canceled) back to the server
    public void testAnInputAsksInDialog() {
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup();
        GFormControllerTest.installPageHelpers();
        List<Object> continued = new ArrayList<>();
        GNavigatorActionDispatcher inputDispatcher = new GNavigatorActionDispatcher(null, navigator) {
            @Override
            protected void onServerInvocationResponse(ServerResponseResult response) {}
            @Override
            protected void continueServerInvocation(long requestIndex, Object actionResult, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
                continued.add(actionResult);
            }
        };

        GStringType stringType = new GStringType(new GExtInt(50), false, false);
        inputDispatcher.dispatchServerResponse(new ServerResponseResult(
                new GAction[] { new GRequestUserInputAction(stringType, null, false, false, null, null, null) }, 1, true), null, null);
        assertTrue(enterInDialog("from navigator", ClientMessages.Instance.get().ok()));
        assertEquals(1, continued.size());
        GUserInputResult first = (GUserInputResult) continued.get(0);
        assertFalse(first.isCanceled());
        assertEquals("from navigator", PValue.getStringValue(first.getPValue()));

        inputDispatcher.dispatchServerResponse(new ServerResponseResult(
                new GAction[] { new GRequestUserInputAction(stringType, null, false, false, null, null, null) }, 2, true), null, null);
        assertTrue(enterInDialog("", ClientMessages.Instance.get().cancel()));
        assertEquals(2, continued.size());
        assertSame(GUserInputResult.canceled, continued.get(1));
    }

    // a LIST input asked in the navigator sends GetNavigatorAsyncValues (initial and on typing, with monotonic index)
    // and commits a picked suggestion, including for a strict (object) list
    public void testAnInputListAsksNavigatorAsyncValuesAndCommitsPickedSuggestion() {
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup();
        GFormControllerTest.installPageHelpers();

        List<BaseAction<?>> sent = new ArrayList<>();
        List<AsyncCallback<ListResult>> answers = new ArrayList<>();
        MainFrame.navigatorDispatchAsync = new NavigatorDispatchAsync(null) {
            @Override
            protected <A extends BaseAction<R>, R extends net.customware.gwt.dispatch.shared.Result> void gwtExecute(A action, Supplier<Integer> priority, Object id, AsyncCallback<R> callback) {
                sent.add(action);
                answers.add((AsyncCallback<ListResult>) callback);
            }
        };

        List<Object> continued = new ArrayList<>();
        GNavigatorActionDispatcher inputDispatcher = new GNavigatorActionDispatcher(null, navigator) {
            @Override
            protected void onServerInvocationResponse(ServerResponseResult response) {}
            @Override
            protected void continueServerInvocation(long requestIndex, Object actionResult, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
                continued.add(actionResult);
            }
        };

        GStringType stringType = new GStringType(new GExtInt(50), false, false);
        inputDispatcher.dispatchServerResponse(new ServerResponseResult(
                new GAction[] { new GRequestUserInputAction(stringType, null, false, false, null,
                        new GInputList(GCompletionType.STRICT, null), null) }, 1, true), null, null);

        assertEquals(1, sent.size());
        GetNavigatorAsyncValues first = (GetNavigatorAsyncValues) sent.get(0);
        assertEquals("", first.value);
        assertEquals(0, first.index);
        answers.get(0).onSuccess(new ListResult(new ArrayList<>(Arrays.asList(
                new GAsync("Alpha", "Alpha", null), new GAsync("Beta", "Beta", null)))));

        assertTrue(typeInDialog("Be"));
        assertEquals(2, sent.size());
        GetNavigatorAsyncValues second = (GetNavigatorAsyncValues) sent.get(1);
        assertEquals("Be", second.value);
        assertEquals(1, second.index);
        answers.get(1).onSuccess(new ListResult(new ArrayList<>(Collections.singletonList(
                new GAsync("Beta", "Beta", null)))));

        assertTrue(GFormControllerTest.clickSuggestion("Beta"));

        delayTestFinish(5000);
        JsniTestSupport.later(this::reportUncaughtException, () -> {
            assertEquals(1, continued.size());
            GUserInputResult result = (GUserInputResult) continued.get(0);
            assertFalse(result.isCanceled());
            assertEquals("Beta", PValue.getStringValue(result.getPValue()));
            finishTest();
        });
    }

    private static native boolean enterInDialog(String text, String buttonText) /*-{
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

    private static native boolean typeInDialog(String text) /*-{
        var dialogs = $doc.querySelectorAll('.modal-content');
        for (var i = dialogs.length - 1; i >= 0; i--) {
            var input = dialogs[i].querySelector('input, textarea');
            if (!input)
                continue;
            input.value = text;
            input.dispatchEvent(new $wnd.KeyboardEvent('keyup', { bubbles: true, cancelable: true }));
            return true;
        }
        return false;
    }-*/;

    // INTERNAL CLIENT 'lsfTestResult' TO a DATE, then TO an INTEGER: a function's result is read by the type the action
    // returns - one the type refuses (JSValueConverter.convertFromJSValue) fails the action, as an exception of the
    // function does, and the actions after it run: the refusal left the action executing, so no INTERNAL CLIENT ran
    // after it
    public void testAResultItsTypeRefusesFailsItsActionAndTheNextOneRuns() {
        JsniTestSupport.installDates(); // a date's text is read by moment
        setResult(json("\"december\""));
        assertFails(dispatcher, "\"december\" is not a date");
        setResult(json("5"));
        assertEquals(5, dispatcher.execute(callReturning(GIntegerType.instance)));
    }
    // ... and a synchronous function's failure - its result the type refuses, or its own exception - calls the action's
    // callback once: the dispatcher throws a failure given at once back, and what it throws is no second result
    // (executeAsyncResult)
    public void testASynchronousFunctionsFailureCallsItsCallbackOnce() {
        JsniTestSupport.installDates();
        int[] given = new int[1];
        GNavigatorActionDispatcher dispatcher = new GNavigatorActionDispatcher(null, navigator) {
            @Override public <T> void continueDispatching(Paused pause, T actionResult, Throwable actionThrowable, Result<T> result) {
                given[0]++;
                super.continueDispatching(pause, actionResult, actionThrowable, result);
            }
        };
        setResult(json("\"december\""));
        assertFails(dispatcher, "\"december\" is not a date");
        assertEquals(1, given[0]);

        setFailure("the function failed");
        assertFails(dispatcher, "the function failed");
        assertEquals(2, given[0]);
    }
    // INTERNAL CLIENT 'lsfTestResult' TO a DATE fails with this message
    private static void assertFails(GNavigatorActionDispatcher dispatcher, String message) {
        try {
            dispatcher.execute(callReturning(GDateType.instance));
            fail("the action did not fail");
        } catch (RuntimeException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(message));
        }
    }
    private static GClientWebAction callReturning(GType type) {
        return new GClientWebAction("lsfTestResult", null, null, false, false, new ArrayList<>(), new ArrayList<>(), type,
                true, false);
    }
    private static native JavaScriptObject json(String text) /*-{ return JSON.parse(text); }-*/;
    private static native void setResult(JavaScriptObject result) /*-{
        $wnd.lsfTestResult = function () { return result; };
    }-*/;
    private static native void setFailure(String message) /*-{
        $wnd.lsfTestResult = function () { throw new Error(message); };
    }-*/;
}
