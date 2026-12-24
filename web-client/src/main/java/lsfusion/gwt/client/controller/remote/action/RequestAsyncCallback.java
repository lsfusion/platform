package lsfusion.gwt.client.controller.remote.action;

import lsfusion.gwt.client.form.controller.dispatch.ExceptionResult;

public interface RequestAsyncCallback<T> {

    void onSuccess(T result, Runnable onDispatchFinished);

    void onFailure(ExceptionResult exceptionResult);

    // whether an answer can be proceeded to it now - a queue in order holds the answer until it can (RemoteDispatchAsync)
    default boolean canProceed() {
        return true;
    }
}
