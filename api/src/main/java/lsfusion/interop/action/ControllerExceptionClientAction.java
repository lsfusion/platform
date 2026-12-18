package lsfusion.interop.action;

/**
 * A form-controller exec/eval/change ERROR delivered to the JS callback's onException (see
 * {@link ControllerCallbackClientAction}). {@code cancelled} marks an interactive cancellation vs an error.
 */
public class ControllerExceptionClientAction extends ControllerCallbackClientAction {

    public final String message;
    public final boolean cancelled;
    // the request refused among those of a batch, set as the form delays the action (RemoteForm), null for a request
    // sent apart
    public Integer batchIndex;

    public ControllerExceptionClientAction(String message, boolean cancelled) {
        this.message = message;
        this.cancelled = cancelled;
    }

    // the desktop client makes no call of a controller: a cancellation, which refuses only a call, is nothing there
    @Override
    public Object dispatch(ClientActionDispatcher dispatcher) {
        if (cancelled)
            return null;
        throw new RuntimeException(message);
    }
}
