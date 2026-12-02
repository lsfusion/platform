package lsfusion.gwt.client.form.controller.dispatch;

import lsfusion.gwt.client.controller.remote.action.RequestAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import net.customware.gwt.dispatch.shared.Result;

public abstract class QueuedAction<R extends Result> {
    public RequestAsyncCallback<R> callback;

    public long requestIndex;

    public boolean succeeded = false;
    public boolean finished = false;
    public boolean proceeded = false;
    private R result;
    private Throwable throwable;

    public QueuedAction(long requestIndex, RequestAsyncCallback<R> callback) {
        this.requestIndex = requestIndex;
        this.callback = callback;
    }

    // proceeded now, before the answers to the requests sent before it
    public abstract boolean canProceedEarly();

    // ... and at the queue's head: removed now, proceeded then if it has not been
    public abstract boolean canLeaveQueue();

    public void succeeded(R result) {
        finished = true;
        succeeded = true;
        this.result = result;
    }

    public void failed(Throwable t) {
        finished = true;
        succeeded = false;
        this.throwable = t;
    }

    public void proceed(Runnable onDispatchFinished) {
        assert finished && !proceeded;
        proceeded = true; // before the callback: a flush inside it must not proceed it once again

        if (succeeded) {
            callback.onSuccess(result, onDispatchFinished);
        } else {
            callback.onFailure(new ExceptionResult(requestIndex, throwable));
            if(onDispatchFinished != null)
                onDispatchFinished.run();
        }
    }

    public boolean isContinueInvocation() {
        return result instanceof ServerResponseResult && ((ServerResponseResult) result).resumeInvocation;
    }
}
