package lsfusion.gwt.client.navigator.controller.dispatch;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.action.GConfirmAction;
import lsfusion.gwt.client.action.GControllerResultAction;
import lsfusion.gwt.client.action.GMessageAction;
import lsfusion.gwt.client.action.GMessageType;
import lsfusion.gwt.client.action.GRequestUserInputAction;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GCustomDynamicFormatFileType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.controller.remote.action.BaseAction;
import lsfusion.gwt.client.controller.remote.action.RequestCountingAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.controller.remote.action.navigator.ContinueNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.ExecuteNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorRequestAction;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GFormControllerTest;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.controller.GNavigatorController;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.navigator.window.view.WindowsController;
import lsfusion.gwt.client.view.MainFrame;
import net.customware.gwt.dispatch.shared.Result;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static lsfusion.gwt.client.base.jsni.JsniTestSupport.then;

// the navigator's answers come in any order and are dispatched one at a time: one that comes while the dispatching waits
// for the user is held, and dispatched once the dispatching finishes. The test holds every request and answers it in the
// order it chooses; the question goes to an agent's call (WebMCP), which answers it as a user does
public class NavigatorDispatchAsyncTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    private final List<BaseAction<?>> sent = new ArrayList<>();
    private final List<AsyncCallback<ServerResponseResult>> answers = new ArrayList<>();
    private NavigatorDispatchAsync pageQueue;
    private NavigatorDispatchAsync queue;
    private GNavigatorActionDispatcher dispatcher;
    private JavaScriptObject controller;
    private JavaScriptObject asking; // the agent's call of the exec that asks

    @Override protected void gwtSetUp() {
        JsniTestSupport.installMapDelete();
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup(); // the forms controller's toolbar buttons' images
        GFormControllerTest.installPageHelpers(); // ... and jQuery UI for the question's modal window

        pageQueue = MainFrame.navigatorDispatchAsync;
        queue = new NavigatorDispatchAsync(null) {
            @Override
            protected <A extends BaseAction<R>, R extends Result> void gwtExecute(A action, Supplier<Integer> priority, Object id, AsyncCallback<R> callback) {
                sent.add(action);
                answers.add((AsyncCallback<ServerResponseResult>) callback);
            }
        };
        MainFrame.navigatorDispatchAsync = queue; // a continuation goes through it too (MainFrame.syncDispatch)

        GNavigatorController navigator = navigator();
        dispatcher = new GNavigatorActionDispatcher(formsController(), navigator); // gives the navigator its controller
        controller = navigator.getController();
        asking = operation();
    }
    @Override protected void gwtTearDown() {
        try {
            if (question(asking) != null) // a question a failed test left up, answered: its continuation goes to this queue
                choose(asking, 1);
        } finally {
            MainFrame.navigatorDispatchAsync = pageQueue;
            queue.getBusyDialogDisplayer().stop(true); // a continuation left unanswered shows no busy dialog later
        }
    }

    // an exec resolves with what its action returns, a zero as the value it is - a JS 0 is no missing value
    public void testAnExecResolvesWithAZero() {
        List<Object> settled = settled(exec("Test.zero"));

        answer(0, false, result(0));

        delayTestFinish(5000);
        later(() -> {
            assertSettled(settled, 0.0);
            finishTest();
        });
    }

    // an input an agent's exec asked for was the user's alone to enter: the call ran till its budget was over, and was not
    // told what it waits for. The agent can cancel it, and first it is told what to give - a file, which the state calls
    // a string
    public void testAnAgentsExecCanCancelTheInputItWaitsFor() {
        exec("Test.input", asking);
        answer(0, true, new GRequestUserInputAction(new GCustomDynamicFormatFileType(), null, false, true, null, null, null));
        assertEquals("The navigator continued before the agent answered", 1, sent.size());
        String input = waiting(asking);
        assertNotNull(dispatcher.getWait());
        choose(asking, 0);
        assertNull(waiting(asking));
        assertNull(dispatcher.getWait());
        assertContinuation(1, 0, GUserInputResult.canceled);
        answer(1, false, result(1));
        assertEquals("{\"input\":{\"type\":\"file\",\"multiple\":true},\"answers\":[\"cancel\"]}", input);
    }
    private static native String waiting(JavaScriptObject operation) /*-{
        return operation.waits.length > 0 ? JSON.stringify(operation.waits[0].waiting) : null;
    }-*/;

    // A nested call used to leave the rest of the outer one running for no operation.
    public void testARequestAfterANestedCallIsTheOuterCalls() {
        JavaScriptObject nested = operation();
        run(dispatcher, asking, () -> {
            exec("Test.inner", nested);
            exec("Test.outer");
        });
        assertSame(nested, operationOf(dispatcher, 0));
        assertSame(asking, operationOf(dispatcher, 1));
    }
    private static native void run(GwtActionDispatcher dispatcher, JavaScriptObject operation, Runnable run) /*-{
        dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::runOperation(*)(operation, function () {
            run.@java.lang.Runnable::run()();
        });
    }-*/;

    // an exec asks the user, and the answer of another comes while the question is up: it is dispatched once the user
    // answers - not lost, nor held until the first one's continuation is answered
    public void testAnAnswerWaitsForTheQuestionAsked() {
        List<Object> settled = settled(exec("Test.asks", asking), exec("Test.other"));

        answer(0, true, new GConfirmAction("Go on?", "Test", false, 0, 0)); // the dispatching waits for the user
        assertEquals("Test: Go on?", question(asking));
        answer(1, false, result(2));
        choose(asking, 0); // yes
        assertContinuation(2, 0, 0);

        delayTestFinish(5000);
        later(() -> {
            assertSettled(settled, null, 2.0);
            answer(2, false, result(1));
            later(() -> {
                assertSettled(settled, 1.0, 2.0);
                finishTest();
            });
        });
    }

    // ... and so is one behind a request not answered yet: the dispatching that finished flushes the queue, not that
    // request's answer
    public void testAnAnswerBehindAnotherWaitsForTheQuestionAsked() {
        List<Object> settled = settled(exec("Test.slow"), exec("Test.asks", asking), exec("Test.other"));

        answer(1, true, new GConfirmAction("Go on?", "Test", false, 0, 0)); // the first is not answered yet
        answer(2, false, result(3));
        choose(asking, 0); // yes
        assertContinuation(3, 1, 0);

        delayTestFinish(5000);
        later(() -> {
            assertSettled(settled, null, null, 3.0);
            answer(3, false, result(2));
            answer(0, false, result(1));
            later(() -> {
                assertSettled(settled, 1.0, 2.0, 3.0);
                finishTest();
            });
        });
    }

    // ... and so is a failure: told once the user answers, its error not shown over the question
    public void testAFailureWaitsForTheQuestionAsked() {
        List<Object> settled = settled(exec("Test.asks", asking), exec("Test.fails"));

        answer(0, true, new GConfirmAction("Go on?", "Test", false, 0, 0)); // the dispatching waits for the user
        answers.get(1).onFailure(new RuntimeException("the server failed"));

        delayTestFinish(5000);
        later(() -> {
            assertEquals(Arrays.asList(null, null), settled);
            assertFalse(GFormControllerTest.closeDialog("the server failed"));
            choose(asking, 0); // yes
            later(() -> {
                assertEquals("the server failed", settled.get(1));
                assertTrue(GFormControllerTest.closeDialog("the server failed"));
                finishTest();
            });
        });
    }

    // the server asks the client to go on with an exec, and another exec asks the user before the continuation's answer
    // comes: that answer waits for the question as well, and is dispatched once the user answers
    public void testAContinuationsAnswerWaitsForTheQuestionAsked() {
        List<Object> settled = settled(exec("Test.goesOn"), exec("Test.asks", asking));

        answer(0, true); // the server asks the client to go on with the first exec
        assertContinuation(2, 0, null);
        answer(1, true, new GConfirmAction("Go on?", "Test", false, 0, 0)); // the second asks
        answer(2, false, result(1));
        assertEquals("Test: Go on?", question(asking)); // still up, and nothing sent for it
        assertEquals(3, sent.size());
        choose(asking, 0); // yes
        assertContinuation(3, 1, 0);

        delayTestFinish(5000);
        later(() -> {
            assertSettled(settled, 1.0, null);
            answer(3, false, result(2));
            later(() -> {
                assertSettled(settled, 1.0, 2.0);
                finishTest();
            });
        });
    }

    // the continuation's answer, at the head of the queue, does not tell the server that a request sent before it was
    // received while that one still runs: the server keeps its answer until then, to send it again if it is retried
    public void testAContinuationDoesNotPassARequestStillRunning() {
        settled(exec("Test.slow"), exec("Test.asks", asking));

        answer(1, true, new GConfirmAction("Go on?", "Test", false, 0, 0)); // the first is not answered yet
        choose(asking, 0); // yes
        assertContinuation(2, 1, 0);
        answer(2, false, result(2));

        exec("Test.next"); // sent as the continuation was: its answer moved nothing
        assertEquals(((NavigatorRequestAction<?>) sent.get(2)).lastReceivedRequestIndex, ((NavigatorRequestAction<?>) sent.get(3)).lastReceivedRequestIndex);

        answer(0, false, result(1)); // ... the first one received, past both
        exec("Test.after");
        assertEquals(((NavigatorRequestAction<?>) sent.get(1)).requestIndex, ((NavigatorRequestAction<?>) sent.get(4)).lastReceivedRequestIndex);
    }

    // a message shown NOWAIT - as a constraint an apply broke is - pauses no dispatching: the exec settles with what its
    // action returned, and so does the next request's. But the agent's call the request is made for waits for it till it
    // is closed, here by its answer: the user is shown what the call did, and so is the call
    public void testAMessageShownNoWaitIsWaitedForTillItIsClosed() {
        List<Object> settled = settled(exec("Test.saves", asking), exec("Test.other"));

        answer(0, false, new GMessageAction("Property Kind is not set", "Property Kind is not set", "lsFusion", new ArrayList<>(), new ArrayList<>(), GMessageType.WARN, false), result(1));
        assertEquals("lsFusion: Property Kind is not set", message(asking));
        answer(1, false, result(2));

        delayTestFinish(5000);
        later(() -> {
            assertSettled(settled, 1.0, 2.0);
            assertEquals("lsFusion: Property Kind is not set", message(asking));
            choose(asking, 0); // close
            assertNull(message(asking));
            finishTest();
        });
    }

    // ... and so does a request of the call that fails: the call's answer is the failure, the box saying why is shown to
    // the user, and the call waits for it till it is closed
    public void testAFailedRequestsErrorIsWaitedForTillItIsClosed() {
        List<Object> settled = settled(exec("Test.fails", asking));

        answers.get(0).onFailure(new RuntimeException("the server failed"));
        String shown = message(asking);
        assertTrue(shown, shown != null && shown.contains("the server failed"));

        delayTestFinish(5000);
        later(() -> {
            assertEquals("the server failed", settled.get(0));
            choose(asking, 0); // close
            assertNull(message(asking));
            assertFalse(GFormControllerTest.closeDialog("the server failed"));
            finishTest();
        });
    }

    // a call runs in one place - here, the navigator -: a request made elsewhere while it runs - by a view's code the
    // call runs, through another form's controller - is not the call's, which does not wait for it, so what its action
    // asks the user is not told to the call; a request made here is the call's, and one made after it ran no call's
    public void testARequestMadeElsewhereWhileACallRunsIsNotTheCalls() {
        GNavigatorController elsewhere = navigator();
        GNavigatorActionDispatcher elsewhereDispatcher = new GNavigatorActionDispatcher(formsController(), elsewhere);

        exec(dispatcher, asking, elsewhere.getController(), "Test.other");
        exec(dispatcher, asking, controller, "Test.own");
        exec("Test.after");

        assertNull(operationOf(elsewhereDispatcher, 0));
        assertSame(asking, operationOf(dispatcher, 1));
        assertNull(operationOf(dispatcher, 2));
    }

    private JavaScriptObject exec(String action) {
        return (JavaScriptObject) JsniTestSupport.call(controller, "exec", action);
    }
    // ... made for an agent's call running in the navigator (WebMCP, as a tool of the page makes it), which is told the
    // question asked
    private JavaScriptObject exec(String action, JavaScriptObject operation) {
        return exec(dispatcher, operation, controller, action);
    }
    // ... while the call runs in `running`, through `controller` - that place's, or another's, as a view's code may
    private static native JavaScriptObject exec(GwtActionDispatcher running, JavaScriptObject operation, JavaScriptObject controller, String action) /*-{
        return running.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::runOperation(*)(operation, function () {
            return controller.exec(action);
        });
    }-*/;
    // the agent's call the request sent at that place is made for, if any - its Promise kept by the dispatcher
    private JavaScriptObject operationOf(GwtActionDispatcher dispatcher, int sentIndex) {
        return operationOf(requestPromises(dispatcher).get(((NavigatorRequestAction<?>) sent.get(sentIndex)).requestIndex));
    }
    private static native NativeHashMap<Long, GwtActionDispatcher.RequestPromise> requestPromises(GwtActionDispatcher dispatcher) /*-{
        return dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::requestPromises;
    }-*/;
    private static native JavaScriptObject operationOf(GwtActionDispatcher.RequestPromise promise) /*-{
        return promise.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher.RequestPromise::operation;
    }-*/;
    // an agent's call: what it is told its action waits for the user to do (WebMCP.tell) till that is over (WebMCP.end),
    // each in turn - the first one not over is what it waits for now
    private static native JavaScriptObject operation() /*-{
        var operation = { waits: [] };
        operation.tell = function (wait) { operation.waits.push(wait); };
        operation.end = function (wait) {
            var index = operation.waits.indexOf(wait);
            if (index >= 0)
                operation.waits.splice(index, 1);
        };
        return operation;
    }-*/;
    // the question its action asks now, null when none
    private static native String question(JavaScriptObject operation) /*-{
        return operation.waits.length > 0 ? operation.waits[0].waiting.question : null;
    }-*/;
    // ... the message shown to the user that it waits for now, null when none
    private static native String message(JavaScriptObject operation) /*-{
        return operation.waits.length > 0 ? operation.waits[0].waiting.message : null;
    }-*/;
    // ... answered with the answer of that index, as the user answers it - its button (WebMCP.dialogWait)
    private static native void choose(JavaScriptObject operation, int index) /*-{
        operation.waits[0].choose(index);
    }-*/;
    // what each call settles with, in order, filled as they settle
    private static List<Object> settled(JavaScriptObject... calls) {
        List<Object> settled = new ArrayList<>();
        for (int i = 0; i < calls.length; i++) {
            settled.add(null);
            int index = i;
            then(calls[i], value -> settled.set(index, value), error -> settled.set(index, error));
        }
        return settled;
    }
    private static void assertSettled(List<Object> settled, Double... results) {
        assertEquals(results.length, settled.size());
        for (int i = 0; i < results.length; i++)
            assertEquals("the call " + i + " settled with", results[i], settled.get(i));
    }
    private void later(Runnable run) {
        JsniTestSupport.later(this::reportUncaughtException, run);
    }

    // the server's answer to the request sent the index-th: the actions it brings, and whether it asks the client to
    // go on, sending what the last of them gives
    private void answer(int index, boolean resumeInvocation, GAction... actions) {
        answers.get(index).onSuccess(new ServerResponseResult(actions, ((NavigatorRequestAction<?>) sent.get(index)).requestIndex, resumeInvocation));
    }
    // the request sent the index-th goes on with the one sent the ofIndex-th, sending what its last action gave
    private void assertContinuation(int index, int ofIndex, Serializable actionResult) {
        assertEquals(index + 1, sent.size());
        assertTrue(sent.get(index) instanceof ContinueNavigatorAction);
        assertEquals(((NavigatorRequestAction<?>) sent.get(ofIndex)).requestIndex, ((NavigatorRequestAction<?>) sent.get(index)).requestIndex);
        assertEquals(actionResult, ((ContinueNavigatorAction) sent.get(index)).actionResult);
    }
    // what an exec resolves with
    private static GControllerResultAction result(int value) {
        return new GControllerResultAction(null, new GType[] {GIntegerType.instance}, new Serializable[] {value});
    }

    // nothing the navigator's dispatcher hands it here opens or hides a form; and nothing it sends goes anywhere
    private static GNavigatorController navigator() {
        return new GNavigatorController(null) {
            @Override public Long activate(GNavigatorElement element, NativeEvent event) { return null; }
            @Override public void updateVisibility(Map<GAbstractWindow, Boolean> visibleWindows) { }
        };
    }
    private static FormsController formsController() {
        return new FormsController(new WindowsController() {
            public Widget getWindowView(GAbstractWindow window) { return null; }
        }) {
            public <T extends Result> long syncDispatch(NavigatorRequestAction<T> action, RequestCountingAsyncCallback<T> callback) { return -1; }
            public long asyncDispatch(ExecuteNavigatorAction action, RequestCountingAsyncCallback<ServerResponseResult> callback) { return -1; }
            public GNavigatorActionDispatcher getDispatcher() { return null; }
        };
    }
}
