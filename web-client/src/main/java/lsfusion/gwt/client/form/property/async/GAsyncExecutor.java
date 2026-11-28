package lsfusion.gwt.client.form.property.async;

import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.navigator.controller.GAsyncFormController;

import java.util.function.Function;

public class GAsyncExecutor {

    public GwtActionDispatcher dispatcher;
    public Function<GPushAsyncResult, Long> asyncExec;
    public final boolean sync;
    private final Runnable onCancel;

    public GAsyncExecutor(GwtActionDispatcher dispatcher, Function<GPushAsyncResult, Long> asyncExec, Runnable onCancel) {
        this(dispatcher, asyncExec, false, onCancel);
    }

    public GAsyncExecutor(GwtActionDispatcher dispatcher, Function<GPushAsyncResult, Long> asyncExec, boolean sync) {
        this(dispatcher, asyncExec, sync, () -> {});
    }

    private GAsyncExecutor(GwtActionDispatcher dispatcher, Function<GPushAsyncResult, Long> asyncExec, boolean sync, Runnable onCancel) {
        this.dispatcher = dispatcher;
        this.asyncExec = asyncExec;
        this.sync = sync;
        this.onCancel = onCancel;
    }

    public GAsyncFormController execute() {
        return execute(null);
    }

    public GAsyncFormController execute(GPushAsyncResult pushAsyncResult) {
        return dispatcher.getAsyncFormController(asyncExec.apply(pushAsyncResult));
    }

    // ... or not, cancelled before its request is sent: the user said no to closing a form with unsaved changes
    // (GFormController.asyncCloseFormConfirmed)
    public void cancel() {
        onCancel.run();
    }
}
