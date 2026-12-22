package lsfusion.gwt.client;

import com.allen_sauer.gwt.log.client.Log;
import com.google.gwt.core.client.Duration;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import lsfusion.gwt.client.base.AsyncCallbackEx;
import lsfusion.gwt.client.base.busy.GBusyDialogDisplayer;
import lsfusion.gwt.client.base.result.ListResult;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.controller.dispatch.GWTDispatch;
import lsfusion.gwt.client.controller.remote.action.*;
import lsfusion.gwt.client.controller.remote.action.form.GetAsyncValues;
import lsfusion.gwt.client.form.controller.AsyncLookup;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.controller.dispatch.FormClosedException;
import lsfusion.gwt.client.form.controller.dispatch.QueuedAction;
import lsfusion.gwt.client.view.ServerMessageProvider;
import net.customware.gwt.dispatch.shared.Result;

import java.util.LinkedList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public abstract class RemoteDispatchAsync implements ServerMessageProvider {
    private final GWTDispatch gwtDispatch = GWTDispatch.instance;

    protected long nextRequestIndex = 0;
    protected long lastReceivedRequestIndex = -1;

    private final LinkedList<QueuedAction> q = new LinkedList<>();

    public final AsyncLookup asyncLookup = new AsyncLookup(); // the lookups of suggestions, in the order the remote is asked for them

    private GBusyDialogDisplayer busyDialogDisplayer;

    public GBusyDialogDisplayer getBusyDialogDisplayer() {
        if (busyDialogDisplayer == null)
            busyDialogDisplayer = new GBusyDialogDisplayer(this);

        return busyDialogDisplayer;
    }

    protected abstract <A extends BaseAction<R>, R extends Result> void fillAction(A action);
    protected abstract <A extends RequestAction<R>, R extends Result> long fillQueuedAction(A action);

    public <A extends RequestCountingAction<R>, R extends Result> long asyncExecute(A action, RequestCountingAsyncCallback<R> callback) {
        return executeQueue(action, callback, false, false);
    }

    public <A extends RequestAction<R>, R extends Result> long syncExecute(A action, RequestAsyncCallback<R> callback, boolean continueInvocation) {
        return executeQueue(action, callback, true, continueInvocation);
    }

    public <A extends PriorityAction<R>, R extends Result> void executePriority(final A action, final PriorityAsyncCallback<R> callback) {
        gwtExecute((BaseAction<R>) action, () -> priorityExec, new Object(), callback);
    }

    // suggestions for the INPUT the remote waits for, asked past the queue: the invocation that waits holds it
    public void getInputAsyncValues(IntFunction<PriorityAction<ListResult>> createAction, AsyncCallback<GFormController.GAsyncResult> callback) {
        asyncLookup.request(callback, (index, fCallback) -> executePriority(createAction.apply(index), new PriorityAsyncCallback<ListResult>() {
            @Override
            public void onFailure(Throwable caught) {
                fCallback.onFailure(caught);
            }

            @Override
            public void onSuccess(ListResult result) {
                fCallback.onSuccess(AsyncLookup.convertResult(result));
            }
        }));
    }

    public int syncCount;
    public int flushCount;
    public int asyncCount;

    private static final int ASYNC_TIME_OUT = 20;

    private Timer asyncTimer = new Timer() {
        @Override
        public void run() {
            showAsync(true);
        }
    };

    protected abstract void showAsync(boolean set);

    public void onAsyncStarted() {
        if(asyncCount == 0)
            asyncTimer.schedule(ASYNC_TIME_OUT);
        asyncCount++;
    }

    public void onAsyncFinished() {
        asyncCount--;
        if (asyncCount == 0) {
            asyncTimer.cancel();
            showAsync(false);
        }
    }

    protected boolean synchronizeRequests() { // should be synchronized with the same method in RemoteRequestObject
        return true;
    }

    // a lookup's answer goes before the others', and so does any answer of a queue whose requests are not synchronized
    private <A extends RequestAction<R>, R extends Result> QueuedAction<R> createQueuedAction(long requestIndex, A action, RequestAsyncCallback<R> callback) {
        if(action instanceof GetAsyncValues || !synchronizeRequests())
            return new AnyOrderQueuedAction<>(requestIndex, callback);
        return new InOrderQueuedAction<>(requestIndex, callback);
    }

    private static final class InOrderQueuedAction<R extends Result> extends QueuedAction<R> {
        InOrderQueuedAction(long requestIndex, RequestAsyncCallback<R> callback) {
            super(requestIndex, callback);
        }

        @Override
        public boolean canProceedEarly() {
            return false;
        }

        @Override
        public boolean canLeaveQueue() { // a failure whatever the callback does
            return !succeeded || callback.canProceed();
        }
    }

    private static final class AnyOrderQueuedAction<R extends Result> extends QueuedAction<R> {
        AnyOrderQueuedAction(long requestIndex, RequestAsyncCallback<R> callback) {
            super(requestIndex, callback);
        }

        @Override
        public boolean canProceedEarly() { // a failure too: its error is not shown over what a paused dispatching asks
            return finished && !proceeded && callback.canProceed();
        }

        @Override
        public boolean canLeaveQueue() {
            return proceeded;
        }
    }

    public <A extends RequestAction<R>, R extends Result> long executeQueue(A action, RequestAsyncCallback<R> callback, boolean sync, boolean continueInvocation) {
        // in desktop there is direct query mechanism (for continuing single invocating), which blocks EDT, and guarantee synchronization
        // in web there is no such mechanism, so we'll put the queued action to the very beginning of the queue
        // otherwise there might be deadlock, when, for example, between ExecuteEventAction and continueServerInvocation there was changePageSize
        long requestIndex = fillQueuedAction(action);
        final QueuedAction queuedAction = createQueuedAction(requestIndex, action, callback);
        if (continueInvocation) {
            q.add(0, queuedAction);
            waitingForContinueInvocation = false;
        } else {
            q.add(queuedAction);
        }

        if(sync) {
            // actually we want the rule :
            //      started = syncCount > 0 && flushCount == 0
            // so all the checks is an incremental when set(started) do start; when dropped(start) do stop
            if (syncCount == 0 && flushCount == 0)
                startBusyDialog();
            syncCount++;
        } else
            onAsyncStarted();

        // we will not prioritize queued calls if we're waiting for the continueInvocation to come (not to cancel this calls when the continue call comes)
        // should be "synchronized" with the params (q, waitingForContinueInvocation) changes, see usages / gwtOnPriorirtyIncreased calls
        gwtExecute((BaseAction<R>) action,
            () -> - ((waitingForContinueInvocation ? 1 : 0) + q.indexOf(queuedAction)) * queueIndexStep,
            queuedAction, new AsyncCallbackEx<R>() {
            @Override
            public void preProcess() {
                if(sync) {
                    syncCount--;
                    if (syncCount == 0 && flushCount == 0)
                        stopBusyDialog(true);
                } else
                    onAsyncFinished();
            }

            @Override
            public void failure(Throwable caught) {
                queuedAction.failed(caught);
            }

            @Override
            public void success(R result) {
                queuedAction.succeeded(result);
            }

            @Override
            public void postProcess() {
                flushCompletedRequests();
            }
        });

        return requestIndex;
    }

    protected abstract PopupOwner getPopupOwner(); // busy dialog owner

    private void startBusyDialog() {
        getBusyDialogDisplayer().start(getPopupOwner());
    }

    private void stopBusyDialog(boolean immediate) {
        getBusyDialogDisplayer().stop(immediate);
    }

    public void onEditingFinished() {
        if(pendingFlushCompletedRequests) {
            flushCompletedRequests();
            pendingFlushCompletedRequests = false;
        }
    }

    private void proceed(QueuedAction action) {
        if(syncCount > 0 && flushCount == 0)
            stopBusyDialog(false);
        flushCount++;
        action.proceed(this::onDispatchFinished);
    }

    // an answer held while it was dispatched goes now, not with the next answer, which may never come - deferred, as the
    // dispatching may still queue its continuation
    private void onDispatchFinished() {
        flushCount--;
        if(syncCount > 0 && flushCount == 0)
            startBusyDialog();

        if(!q.isEmpty())
            Scheduler.get().scheduleDeferred(this::flushCompletedRequests);
    }

    protected boolean isEditing() {
        return false;
    }
    protected long getEditingRequestIndex() {
        return -1;
    }

    // at first we want "zero" requests, than modal windows / lower indices requests
    public static int queueIndexStep = 1000000;
    public static int windowDeepStep = 10000;
    public static int requestIndexDeepStep = 1;

    // to be less important than zero requests, but more than the others
    public static int priorityExec = - queueIndexStep / 2;

    private boolean waitingForContinueInvocation;

    private boolean pendingFlushCompletedRequests;
    private void flushCompletedRequests() {
        q.forEach(queuedAction -> {
            if (queuedAction.canProceedEarly())
                proceed(queuedAction);
        });

        // the head is removed before it is proceeded, so that its continuation goes before the rest
        QueuedAction action;
        while (!q.isEmpty() && (action = q.peek()).finished) {
            long requestIndex = action.requestIndex;

            // when editing suspending all requests (except some actions that are marked for editing)
            if (isEditing() && requestIndex > getEditingRequestIndex()) {
                pendingFlushCompletedRequests = true;
                break;
            }

            if (!action.canLeaveQueue())
                break;

            q.remove();
            waitingForContinueInvocation = action.isContinueInvocation();
            if(!waitingForContinueInvocation) // see priority function (should be synchronized with it)
                gwtOnPriorityExecuted(q);

            // the server drops the answers it keeps for a retry below this index - so it does not go past a request still
            // in the queue: a continuation goes to the head with its request's index, and in a queue of any order that
            // request may have been sent after one not answered yet
            if (q.stream().noneMatch(queued -> queued.requestIndex < requestIndex))
                lastReceivedRequestIndex = requestIndex;

            if (!action.proceeded)
                proceed(action);
        }
    }

    protected boolean isClosed() {
        return false;
    }

    protected int getDispatchPriority() {
        return 0;
    }

    protected <A extends BaseAction<R>, R extends Result> void gwtOnPriorityExecuted(List<?> ids) {
        if(!isClosed())
            gwtDispatch.onPriorityIncreased(ids);
    }

    protected <A extends BaseAction<R>, R extends Result> void gwtExecute(final A action, Supplier<Integer> priority, Object id, final AsyncCallback<R> callback) {
        if (!isClosed()) {
            fillAction(action);
            Log.debug("Executing action: " + action.toString());

            final double startExecTime = Duration.currentTimeMillis();
            gwtDispatch.execute(action, () -> priority.get() + getDispatchPriority(), id, new AsyncCallbackEx<R>() {
                @Override
                public void preProcess() {
                    double execTime = Duration.currentTimeMillis() - startExecTime;
                    Log.debug("Executed action: " + action.toString() + " in " + (int) (execTime / 1000) + " ms.");
                }

                @Override
                public void success(R result) {
                    callback.onSuccess(result);
                }

                @Override
                public void failure(Throwable caught) {
                    callback.onFailure(caught);
                }
            });
        } else // a closed dispatcher sends nothing: the request fails, refused as a call on a closed form is - after its
               // caller has taken it, as an answer comes -, so that whoever waits for it is told (FormClosedException)
            Scheduler.get().scheduleDeferred(() -> callback.onFailure(new FormClosedException()));
    }
}