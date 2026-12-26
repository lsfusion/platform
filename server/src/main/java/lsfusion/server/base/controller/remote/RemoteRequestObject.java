package lsfusion.server.base.controller.remote;

import com.google.common.base.Optional;
import com.google.common.base.Throwables;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.lambda.EFunction;
import lsfusion.interop.action.*;
import lsfusion.interop.base.exception.RemoteMessageException;
import lsfusion.interop.base.remote.RemoteRequestInterface;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.server.base.controller.context.Context;
import lsfusion.server.base.controller.remote.context.ContextAwarePendingRemoteObject;
import lsfusion.server.base.controller.remote.ui.RemotePausableInvocation;
import lsfusion.server.base.controller.stack.ThrowableWithStack;
import lsfusion.server.base.controller.thread.SyncType;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.logics.action.controller.stack.EExecutionStackCallable;
import lsfusion.server.logics.action.controller.stack.EExecutionStackRunnable;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.admin.authentication.controller.remote.RemoteConnection;
import lsfusion.server.physics.admin.authentication.security.policy.SecurityPolicy;
import lsfusion.server.physics.admin.interpreter.EvalUtils;
import lsfusion.server.physics.admin.mcp.MCPEvalTool;
import lsfusion.server.physics.dev.integration.external.to.CallHTTPAction;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.logics.action.controller.stack.NewThreadExecutionStack;
import lsfusion.server.base.controller.stack.ExecutionStackAspect;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.base.controller.thread.ThreadUtils;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.type.TypeSerializer;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.property.LP;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.classes.data.file.FileClass;
import lsfusion.server.logics.classes.data.file.JSONClass;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.property.Async;
import lsfusion.server.logics.navigator.NavigatorElement;
import lsfusion.server.logics.navigator.NavigatorEntity;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.server.physics.dev.id.resolve.ExternalLAPResolver;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.IOException;
import java.rmi.RemoteException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import static com.google.common.base.Optional.fromNullable;

public abstract class RemoteRequestObject extends ContextAwarePendingRemoteObject implements RemoteRequestInterface {

    private final SequentialRequestLock requestLock;

    protected Integer getInvocationsCount() {
        return currentInvocations.size();
    }

    // ... without those that wait for the client
    protected long getRunningInvocationsCount() {
        synchronized (currentInvocations) {
            return currentInvocations.values().stream().filter(invocation -> !invocation.isPaused()).count();
        }
    }

    private final Map<Long, RemotePausableInvocation> currentInvocations = Collections.synchronizedMap(new HashMap<>());

    private RemotePausableInvocation getInvocation(long requestIndex) {
        return currentInvocations.get(requestIndex);
    }

    private void startInvocation(long requestIndex, RemotePausableInvocation invocation) {
        currentInvocations.put(requestIndex, invocation);

        if(requestLock != null)
            requestLock.blockRequestLock(invocation.getSID(), requestIndex, this);
    }
    private void finishInvocation(long requestIndex, RemotePausableInvocation invocation) {
        currentInvocations.remove(requestIndex);

        if(requestLock != null)
            requestLock.releaseRequestLock(invocation.getSID(), requestIndex, this);
    }

    private final Map<Long, Optional<?>> recentResults = Collections.synchronizedMap(new HashMap<>());
    private final Map<Long, Integer> requestsContinueIndices = Collections.synchronizedMap(new HashMap<>());

    private final AtomicLong minReceivedRequestIndex = new AtomicLong();

    protected RemoteRequestObject(int port, ExecutionStack upStack, String sID, SyncType type) throws RemoteException {
        super(port, upStack, sID, type);

        setContext(createContext());

        this.requestLock = synchronizeRequests() ? new SequentialRequestLock() : null;
    }

    protected abstract Context createContext();

    protected boolean synchronizeRequests() { // should be synchronized with the same method / field in RemoteDispatchAsync, RmiQueue
        return true;
    }

    protected <T> T processRMIRequest(long requestIndex, long lastReceivedRequestIndex, final EExecutionStackCallable<T> request) throws RemoteException {
        Optional<?> optionalResult = recentResults.get(requestIndex);
        if (optionalResult != null) {
            assert requestIndex >= minReceivedRequestIndex.get();
            return optionalResult(optionalResult);
        }

        if(requestIndex < minReceivedRequestIndex.get()) // request can be lost and reach server only after retried and even next request already received, proceeded
            return null; // this check is important, because otherwise acquireRequestLock will never stop

        String invocationSID = generateInvocationSid(requestIndex);

        if(requestLock != null)
            requestLock.blockRequestLock(invocationSID, requestIndex, this);
        try {
            return callAndCacheResult(requestIndex, lastReceivedRequestIndex, () -> request.call(getStack()));
        } catch (Exception e) {
            throw Throwables.propagate(e);
        } finally {
            if(requestLock != null)
                requestLock.releaseRequestLock(invocationSID, requestIndex, this);
        }
    }

    protected ServerResponse executeServerInvocation(long requestIndex, long lastReceivedRequestIndex, RemotePausableInvocation invocation) throws RemoteException {
        Optional<?> optionalResult = recentResults.get(requestIndex);
        if (optionalResult != null) {
            ServerLoggers.pausableLog("Return cachedResult for: " + requestIndex);
            return optionalResult(optionalResult);
        }

        if(requestIndex < minReceivedRequestIndex.get()) // request can be lost and reach server only after retried and even next request already received, proceeded
            return null; // this check is important, because otherwise acquireRequestLock will never stop and numberOfFormChangesRequests will be always > 0

        startInvocation(requestIndex, invocation);

        return callAndCacheResult(requestIndex, lastReceivedRequestIndex, invocation);
    }

    protected <T> T callAndCacheResult(long requestIndex, long lastReceivedRequestIndex, Callable<T> request) throws RemoteException {
        clearRecentResults(lastReceivedRequestIndex);

        Object result;
        try {
            result = request.call();
        } catch (Throwable t) {
            result = new ThrowableWithStack(t);
        }

        recentResults.put(requestIndex, fromNullable(result));

        return cachedResult(result);
    }

    protected <T> T optionalResult(Optional<?> optionalResult) throws RemoteException {
        if (!optionalResult.isPresent()) {
            return null;
        }

        return cachedResult(optionalResult.get());
    }

    /**
     * Если result instanceof Throwable, выбрасывает Exception, иначе кастит к T
     */
    private <T> T cachedResult(Object result) throws RemoteException {
        if (result instanceof ThrowableWithStack) {
            throw ((ThrowableWithStack) result).propagateRemote();
        } else {
            return (T) result;
        }
    }

    // here there is a problem: this minReceivedRequestIndex should be used only when requests are synchronized
    // however it's not clear what to do in the opposite case (because in that, case requests are not synchronized on the client, so we should send all request indexes to understand which one we can dispose)
    // as a temporary solution, something like simple timer logics can be used (i.e dispose sent requests after some timeout), but for now we'll leave it this way
    private void clearRecentResults(long lastReceivedRequestIndex) {
        //assert: current thread holds the request lock, if requests are synchronized
        if(lastReceivedRequestIndex == -1)
            return;
        // if request is already received, there is no need for recentResults for that request (we'll assume that there cannot be retryableRequest after that)
        // however it is < (and not <=) because the same requestIndex is used for continueServerInvocation (so it would be possible to clear result that might be needed for retryable request)
        // the cleaner solution is to lookahead if there will be continueServerInvocation and don't set lastReceivedRequestIndex in RmiQueue in that case, but now using < is a lot easier
        // in unsynchronized mode lastReceivedRequestIndex can advance past ongoing paused invocations, so their entries are
        // preserved until they complete. The last response is preserved too: an invocation that goes on, and every request
        // sent till its answer is received, has an index below it, less than one sent before may be, so it is this index
        // that is compared with, and not minReceivedRequestIndex (RemoteDispatchAsync.getLastReceivedRequestIndex)
        recentResults.keySet().removeIf(requestIndex -> requestIndex < lastReceivedRequestIndex && !currentInvocations.containsKey(requestIndex));
        requestsContinueIndices.keySet().retainAll(recentResults.keySet());
        minReceivedRequestIndex.accumulateAndGet(lastReceivedRequestIndex, Math::max);
    }

    public void waitRecentResults(long waitRequestIndex) {
        try {
            if(waitRequestIndex != -1) { //see FormsController.executeNotificationAction
                while (!recentResults.containsKey(waitRequestIndex)) {
                    Thread.sleep(100);
                }
            }
        } catch (InterruptedException e) {
            throw Throwables.propagate(e);
        }
    }

    protected abstract ServerResponse prepareResponse(long requestIndex, List<ClientAction> pendingActions, ExecutionStack stack, boolean forceLocalEvents, boolean paused);

    protected ServerResponse processPausableRMIRequest(final long requestIndex, long lastReceivedRequestIndex, final EExecutionStackRunnable runnable) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, runnable, false);
    }

    protected ServerResponse processPausableRMIRequest(final long requestIndex, long lastReceivedRequestIndex, final EExecutionStackRunnable runnable, boolean forceLocalEvents) throws RemoteException {

        return executeServerInvocation(requestIndex, lastReceivedRequestIndex, new RemotePausableInvocation(requestIndex, generateInvocationSid(requestIndex), pausablesExecutor, this) {
            @Override
            protected ServerResponse callInvocation() throws Throwable {
                ExecutionStack stack = getStack();
                runnable.run(stack);
                return prepareResponse(requestIndex, delayedActions, stack, forceLocalEvents, false);
            }

            @Override
            protected ServerResponse handlePaused() {
                delayedMessageAction = null;
                return prepareResponse(requestIndex, delayedActions, null, false, true);
            }

            @Override
            protected ServerResponse handleFinished() {
                unlockNextRmiRequest();
                return super.handleFinished();
            }

            @Override
            protected ServerResponse handleThrows(ThrowableWithStack t) throws RemoteException {
                unlockNextRmiRequest();
                return super.handleThrows(t);
            }

            private void unlockNextRmiRequest() {
                finishInvocation(requestIndex, this);
            }
        });
    }

    private String generateInvocationSid(long requestIndex) {
        String invocationSID;
        if (ServerLoggers.isPausableLogEnabled()) {
            StackTraceElement[] st = new Throwable().getStackTrace();
            int i = 2;
            String methodName;
            while(true) {
                methodName = st[i].getMethodName();
                if(methodName.startsWith("process"))
                    i++;
                else
                    break;
            }

            int aspectPostfixInd = methodName.indexOf("_aroundBody");
            if (aspectPostfixInd != -1) {
                methodName = methodName.substring(0, aspectPostfixInd);
            }

            invocationSID = "[f: " + getSID() + ", m: " + methodName + ", rq: " + requestIndex + "]";
        } else {
            invocationSID = "";
        }
        return invocationSID;
    }

    public ServerResponse continueServerInvocation(long requestIndex, long lastReceivedRequestIndex, int continueIndex, final Object actionResult) throws RemoteException {
        return continueInvocation(requestIndex, lastReceivedRequestIndex, continueIndex, currentInvocation -> currentInvocation.resumeAfterUserInteraction(actionResult));
    }

    public ServerResponse throwInServerInvocation(long requestIndex, long lastReceivedRequestIndex, int continueIndex, final Throwable clientThrowable) throws RemoteException {
        return continueInvocation(requestIndex, lastReceivedRequestIndex, continueIndex, currentInvocation -> currentInvocation.resumeWithThrowable(clientThrowable));
    }

    public byte[] readFileChunk(String fileId, long offset, int length) throws RemoteException {
        try {
            return RemoteFiles.read(fileId, offset, length);
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
    }

    public boolean isInServerInvocation(long requestIndex) throws RemoteException {
        boolean isInServerInvocation = getInvocation(requestIndex) != null;
        Object recentResult = recentResults.get(requestIndex).get();
        assert recentResult instanceof ServerResponse && isInServerInvocation == ((ServerResponse) recentResult).resumeInvocation;
        return isInServerInvocation;
    }

    private ServerResponse continueInvocation(long requestIndex, long lastReceivedRequestIndex, int continueIndex, EFunction<RemotePausableInvocation, ServerResponse, RemoteException> continueRequest) throws RemoteException {
        Integer cachedContinueIndex = requestsContinueIndices.get(requestIndex);
        if (cachedContinueIndex != null && cachedContinueIndex == continueIndex) {
            Optional<?> result = recentResults.get(requestIndex);
            ServerLoggers.pausableLog("Return cachedResult for continue: rq#" + requestIndex + "; cont#" + continueIndex);
            return optionalResult(result);
        }
        if (cachedContinueIndex == null) {
            cachedContinueIndex = -1;
        }

        //следующий continue может прийти только, если был получен предыдущий
        assert continueIndex == cachedContinueIndex + 1;

        requestsContinueIndices.put(requestIndex, continueIndex);

        return callAndCacheResult(requestIndex, lastReceivedRequestIndex, () -> continueRequest.apply(getInvocation(requestIndex)));
    }

    public void delayUserInteraction(ClientAction action) {
        RemotePausableInvocation.runUserInteraction(currentInvocation -> { currentInvocation.delayUserInteraction(action); return null;});
    }

    // the user interaction holds the transaction (and its locks) for the user think time, and the transaction can be rolled back and retried under it
    // being requested (rather than delayed) already means the server waits for the answer, and being HERE means it waits for a client - the server contexts
    // answer the interaction themselves (see AbstractContext.aspectRequestUserInteraction), so the only question left is whether a human is on the other side
    public Object requestUserInteraction(ClientAction action) {
        if(action.isUserInteraction() && isInTransaction()) {
            if(!Settings.get().isAllowUserInteractionInTransaction())
                throw new IllegalStateException("USER INTERACTION IN TRANSACTION");

            // logged rather than asserted : the interaction is explicitly allowed, so it should not fail with assertions enabled either
            ServerLoggers.assertLogger.info("USER INTERACTION IN TRANSACTION" + '\n' + ExecutionStackAspect.getExStackTrace());
        }

        return RemotePausableInvocation.runUserInteraction(currentInvocation -> currentInvocation.pauseForUserInteraction(action));
    }

    private static boolean isInTransaction() {
        return ThreadLocalContext.isInTransaction();
    }

    private Thread asyncLastThread;
    private final Set<Thread> asyncInterruptingThreads = SetFact.mAddRemoveSet();
    private int asyncLastIndex = 0;
    private final Object asyncLock = new Object();

    @FunctionalInterface
    protected interface AsyncValuesCall {
        Async[] run(String value, boolean optimistic, Supplier<Boolean> optimisticRun) throws SQLException, SQLHandledException, IOException;
    }

    // a request a later one has replaced (its value nulled) is cancelled
    private static Async[] runAsyncValues(AsyncValuesCall call, String value, boolean optimistic, Supplier<Boolean> optimisticRun) throws SQLException, SQLHandledException, IOException {
        return value == null ? new Async[] {Async.CANCELED} : call.run(value, optimistic, optimisticRun);
    }

    protected byte[] executeAsyncValues(long requestIndex, long lastReceivedRequestIndex, String value, int asyncIndex, AsyncValuesCall call) throws RemoteException {
        ServerLoggers.remoteLogger.info("getAsyncValues started: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + "), value : " + value);

        ConnectionContext context = getContext().getConnectionContext();
        boolean wasInterrupted = false;
        try {
            // we're setting cancelable thread when we're sure that global branch is used and it can be canceled without consequences
            // however in some cases we might wanna cancel pessimistic requests too (when statement supports that), but it may cause some troubles because there is no transaction, so the consequences are unpredictable (plus it's pretty rare case)
            Supplier<Boolean> setCancelableThread = () -> {
                synchronized (asyncLock) {
                    ServerLoggers.assertLog(asyncIndex <= asyncLastIndex, "ASYNC INDEX SHOULD BE LESS THAN ASYNC LAST INDEX");
                    if (asyncIndex == asyncLastIndex) {
                        asyncLastThread = Thread.currentThread();
                        return true;
                    }

                    return false;
                }
            };

            Result<String> actualValue = new Result<>(value);
            synchronized (asyncLock) { // we check asyncLastIndex even for pessimistic requests since we don't want useless requests
                if (asyncIndex >= asyncLastIndex) {
                    Thread interruptThread = asyncLastThread;
                    asyncLastIndex = asyncIndex;
                    asyncLastThread = null; // the overtaken lookup's, not to be interrupted again: it may serve another request by then
                    if (interruptThread != null && !Settings.get().isDisableAsyncValuesInterrupt()) {
                        asyncInterruptingThreads.add(interruptThread);
                        ThreadUtils.interruptThread(getContext(), interruptThread);
                    }
                } else
                    actualValue.set(null); // canceling async values query, but we still need to register that request (in processRMIRequest)
            }

            Async[] result;
            if (requestIndex >= 0)
                result = processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
                    // we need to recheck since asyncLastIndex can be updated and we don't need this query anymore (actualValue will be set to null)
                    synchronized (asyncLock) {
                        ServerLoggers.assertLog(asyncIndex <= asyncLastIndex, "ASYNC INDEX SHOULD BE LESS THAN ASYNC LAST INDEX");
                        if (asyncIndex != asyncLastIndex)
                            actualValue.set(null);
                    }

                    return runAsyncValues(call, actualValue.result, false, setCancelableThread);
                });
            else
                result = runAsyncValues(call, actualValue.result, true, setCancelableThread);

            if (result == null)
                return null;
            return Async.serialize(context, result);
        } catch (RemoteMessageException e) { // the lookup's refusal
            throw e;
        } catch (Throwable t) { // interrupted for example
//            if(ExceptionUtils.getRootCause(t) instanceof InterruptedException)
            wasInterrupted = Thread.interrupted(); // we want to reset interrupted state, otherwise RemoteExceptionsAspect will rethrow InterruptedException to the client, where it is not always ignored (for example getPessimisticValues)

            ServerLoggers.sqlSuppLog(t);
//            throw Throwables.propagate(e);
        } finally {
            ServerLoggers.remoteLogger.info("getAsyncValues ended: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");

            synchronized (asyncLock) {
                ServerLoggers.assertLog(asyncIndex <= asyncLastIndex, "ASYNC INDEX SHOULD BE LESS THAN ASYNC LAST INDEX");
                if (asyncLastIndex == asyncIndex)
                    asyncLastThread = null;

                // the problem is that thread.interrupt and Thread.interrupted are not synchronized
                // so if we see that thread was forced to be interrupted, but has not been interrupted yet, we do the sleep to "catch" it
                if (asyncInterruptingThreads.remove(Thread.currentThread()) && !wasInterrupted) {
                    try {
                        ServerLoggers.remoteLogger.info("getAsyncValues before 1 sleep: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");
                        Thread.sleep(1000);
                        ServerLoggers.remoteLogger.info("getAsyncValues before 2 sleep: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");
                        Thread.sleep(1000); // it seems that even if interrupt is done a tiny time before the first sleep, it's still not interrupted
                        ServerLoggers.remoteLogger.info("getAsyncValues after 2 sleep: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");
                    } catch (InterruptedException e) {
                    }
                }
            }
        }
        return Async.serialize(context, new Async[] {Async.CANCELED});
    }

    // ---- form/navigator JS controller: exec(action) / eval(script) / change(property) over the pausable channel ----
    // Shared orchestration (resolve by name -> bind params -> run -> read & serialize result -> deliver to the JS
    // callback). The execution context differs by remote and is supplied via the 3 hooks below: form runs in its
    // PERSISTENT session with a FormInstanceContext; navigator opens a FRESH session per call with the connection
    // context. See GFORM-CONTROLLER-EXEC-EVAL-PLAN.

    public ServerResponse exec(long requestIndex, long lastReceivedRequestIndex, String action, Object[] params, String options) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            ClientAction terminal;
            try {
                ControllerResolved resolved = resolveController(action, true); // form API allow-list first (RemoteForm), then global
                if(resolved.lap == null) // a name of a navigator element - a form's, taken for the action that opens it - is said to be one
                    throw new RuntimeException("Action was not found: " + action + (isNavigatorElement(action)
                            ? "; it names a navigator element, which the navigator's controller activates (activate)" : ""));
                if(!resolved.formAuthorized) // an allow-listed form API entry skips the @api/enableAPI gate
                    controllerGate(resolved.lap.getActionOrProperty().hasAnnotation("api"));
                terminal = runControllerAction((LA<?>) resolved.lap, params, options, stack);
            } catch (Exception e) { // business/property/parse/gate -> onException; non-Exception throwables propagate to the normal request-failure path
                terminal = new ControllerExceptionClientAction(controllerMessage(e), false);
            }
            delayUserInteraction(terminal);
        });
    }

    public ServerResponse eval(long requestIndex, long lastReceivedRequestIndex, String script, boolean evalAction, Object[] params, String options) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            ClientAction terminal;
            try {
                controllerGate(false); // gate BEFORE evaluateRun, no @api for a dynamic script
                Pair<LA, ExecutionStack> run = getControllerBL().LM.evaluateRun(script, getCustomizeLM(), evalAction, stack); // evalAction: true -> wrap body into run(); false -> script defines its own run (typed params)
                if(run.first == null)
                    throw new RuntimeException("Eval 'run' action was not found");
                terminal = runControllerAction(run.first, params, options, run.second);
            } catch (Exception e) {
                terminal = new ControllerExceptionClientAction(controllerMessage(e), false);
            }
            delayUserInteraction(terminal);
        });
    }

    public ServerResponse change(long requestIndex, long lastReceivedRequestIndex, String property, Object[] params, Object value) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            ClientAction terminal;
            try {
                ControllerResolved resolved = resolveController(property, false); // form API allow-list first (RemoteForm), then global
                if(resolved.lap == null)
                    throw new RuntimeException("Property was not found: " + property);
                if(!resolved.formAuthorized) // an allow-listed form API entry skips the @api/enableAPI gate
                    controllerGate(resolved.lap.getActionOrProperty().hasAnnotation("api"));
                terminal = runControllerChange((LP<?>) resolved.lap, params, value, stack);
            } catch (Exception e) {
                terminal = new ControllerExceptionClientAction(controllerMessage(e), false);
            }
            delayUserInteraction(terminal);
        });
    }

    // hooks: form -> persistent form.session + FormInstanceContext; navigator -> fresh createSession() + connection context
    protected abstract BusinessLogics getControllerBL();
    // the module of the code that customized what a request to this object is about : a form's
    // (FormEntity.getCustomizeLM : its code's, else what opened it), else the connection's
    // (RemoteConnection.getCustomizeLM : its user's code); null with none
    protected abstract EvalScriptingLogicsModule getCustomizeLM();
    // the security policy of the user a request is made for : the connection's, the form's
    protected abstract SecurityPolicy getSecurityPolicy();
    protected abstract void controllerGate(boolean apiAnnotation);
    protected abstract ClientAction runControllerRequest(ExecutionStack stack, ControllerBody body) throws SQLException, SQLHandledException, ParseException, IOException;

    protected interface ControllerBody {
        ClientAction run(ExecutionEnvironment env, ConnectionContext context) throws SQLException, SQLHandledException, ParseException, IOException;
    }

    // controller exec/change resolution: by default a plain global resolve (by compound name, else external id, via
    // getExternalLAPResolver), gated by @api/enableAPI (formAuthorized false). RemoteForm overrides this to consult the form
    // API allow-list first and skip the gate when matched. action selects the kind (exec -> action, change ->
    // property); lap is the resolved LA (action) or LP (property), narrowed at the run boundary in exec/change.
    protected static class ControllerResolved {
        public final LAP<?,?> lap; // null if unresolved; an LA when action, an LP otherwise
        public final boolean formAuthorized;
        public ControllerResolved(LAP<?,?> lap, boolean formAuthorized) { this.lap = lap; this.formAuthorized = formAuthorized; }
    }
    protected ControllerResolved resolveController(String name, boolean action) {
        ExternalLAPResolver resolver = getExternalLAPResolver();
        return new ControllerResolved(action ? resolver.findActionByName(name) : resolver.findPropertyByName(name), false);
    }

    // what a name a caller gives is looked for in : on a form, or in a connection, that a code customized, the code's
    // module - what the code declares as well -, else the logics
    protected ExternalLAPResolver getExternalLAPResolver() {
        EvalScriptingLogicsModule customizeLM = getCustomizeLM();
        return customizeLM != null ? customizeLM : getControllerBL();
    }
    // ... and the navigator there : that of the code's module, else the logics'. The code of a connection's customization
    // is read once for a client, as it starts, so what the client clicks is found in what it was sent
    protected NavigatorEntity getNavigator() {
        EvalScriptingLogicsModule customizeLM = getCustomizeLM();
        return (customizeLM != null ? customizeLM : getControllerBL().LM).getNavigator();
    }
    // ... and what of it the user's client is sent : the elements the user may open, and the folders above them
    protected ImOrderMap<NavigatorElement, List<String>> getNavigatorTreeObjects() {
        return getNavigator().getRoot().getChildrenMap(getSecurityPolicy());
    }
    // ... and whether a name is of one of them that runs something - a form, an action -, which a name given for an
    // action can be taken for: not of a folder, the root among them
    private boolean isNavigatorElement(String canonicalName) {
        NavigatorElement element = getNavigator().getElement(canonicalName);
        return element != null && element.isLeafElement() && getNavigatorTreeObjects().containsKey(element);
    }

    private ClientAction runControllerAction(LA<?> la, Object[] params, String options, ExecutionStack stack) throws SQLException, SQLHandledException, ParseException, IOException {
        // the call made as the MCP eval tool's - controller.mcp in JS -, by the tool's own code: the arguments are the
        // tool's params, bound as an http request's are, and the call resolves with what the tool answers
        boolean mcp = isMCP(options);
        return runControllerRequest(stack, (env, context) -> {
            dropResult(la.action, env, getControllerBL().LM); // persistent (form) session may carry a stale result; harmless no-op on a fresh (navigator) session
            if (mcp) {
                ExternalRequest.Param[] toolParams = readMCPParams(params);
                la.execute(env, stack, CallHTTPAction.getParams(env.getSession(), la, toolParams));
                return readMCPResult(env, la.action, context, getNote(la, toolParams.length, env));
            } else {
                la.execute(env, stack, bindParams(env, la, params));
                return readControllerResult(env, la.action, context);
            }
        });
    }

    // The options of a call, a JSON object's text, null for none. There is one: mcp: true - the call is made as the MCP
    // eval tool's
    private static boolean isMCP(String options) {
        JSONObject json = options != null ? new JSONObject(options) : new JSONObject();
        for(String option : json.keySet())
            if(!option.equals("mcp"))
                throw new RuntimeException("Unknown option of a call: " + option);
        return json.optBoolean("mcp");
    }

    private ClientAction runControllerChange(LP<?> lp, Object[] params, Object value, ExecutionStack stack) throws SQLException, SQLHandledException, ParseException, IOException {
        return runControllerRequest(stack, (env, context) -> {
            DataObject[] keys = bindKeys(env, lp, params);
            lp.change(bindObjectValue(env, lp.property.getValueClass(ClassType.editValuePolicy), value, lp, -1), env, keys);
            return new ControllerResultClientAction(null, new byte[1][], new byte[1][]); // change is a pure mutation, no value -> resolve(undefined)
        });
    }

    // The MCP eval tool's params, as the tool binds them: as the params of an http request (CallHTTPAction.getParams). The
    // page sends them as one argument, the JSON text of them all (GController) - a string, which comes as its own JSON
    // text, as every string argument does (JSValueConverter.convertFromUnknownJSValue) -, so that a number is read here
    // as the tool reads one of its own, and not as the double the page has it as
    private static ExternalRequest.Param[] readMCPParams(Object[] params) {
        return MCPEvalTool.getParams(new JSONArray((String) new JSONTokener((String) params[0]).nextValue()));
    }
    // ... and the action's parameters past them - each takes the next one in its order -, which they give no value, NULL
    // in the action: what the tool's answer says of them, by their names as the caller wrote them (EvalUtils.getParamName)
    // - one declared by its class alone by its place -, null where there are none. A NULL is a value a parameter may take,
    // and one given as null is given, so this is no failure; but an agent that took a parameter for what the form shows -
    // its current object - is told it has none
    private static String getUnboundNote(LAP<?, ?> property, int given) {
        ImOrderSet<String> names = property.getInterfaceNames();
        if (given >= names.size())
            return null;
        StringBuilder unbound = new StringBuilder();
        for (int i = given; i < names.size(); i++) {
            String name = EvalUtils.getParamName(names.get(i));
            unbound.append(i > given ? ", " : "").append(name != null ? "`" + name + "`" : "parameter " + (i + 1));
        }
        return "`params` has no value for " + unbound + " - NULL in the action, which takes `params` in the order of its parameters";
    }

    // What the tool's answer says of the call beside its results, null for nothing: the parameters given no value, and that
    // the changes the action left unapplied are lost - where nothing is left in their session to apply them: no open form,
    // the one it ran in or one it showed, and no action that waited for the form the call closed and goes on after it. An
    // empty result, as of a call that changed nothing, would let the agent take them for saved
    private String getNote(LA<?> la, int given, ExecutionEnvironment env) throws SQLException, SQLHandledException {
        String unbound = getUnboundNote(la, given);
        DataSession session = env.getSession();
        FormInstance form = env.getFormInstance();
        if (!session.isStoredDataChanged() || getControllerBL().LM.sessionOwners.read(session) != null || (form != null && form.isSync()))
            return unbound;
        return (unbound != null ? unbound + "; " : "") + "the changes are not saved: the action ended without applying them";
    }

    // canonical values (Double/Boolean/null, the JSON text of anything else; one per positional interface) -> typed
    // values; binding (incl. offset-ISO dates) handled inside Type.parseJSON, see bindObjectValue
    private ObjectValue[] bindParams(ExecutionEnvironment env, LAP<?, ?> property, Object[] params) throws SQLException, SQLHandledException, ParseException {
        ValueClass[] classes = property.getInterfaceClasses(ClassType.parsePolicy);
        ObjectValue[] values = new ObjectValue[classes.length];
        for(int i = 0; i < classes.length; i++)
            values[i] = bindObjectValue(env, classes[i], (params != null && i < params.length) ? params[i] : null, property, i);
        return values;
    }

    private DataObject[] bindKeys(ExecutionEnvironment env, LAP<?, ?> property, Object[] params) throws SQLException, SQLHandledException, ParseException {
        DataObject[] keys = DataObject.onlyDataObjects(bindParams(env, property, params)); // change keys must be non-null object values
        if(keys == null)
            throw new RuntimeException("change requires non-null object values for keys");
        return keys;
    }

    // names the bound position (parameter N of the action, the value for change), built only when a bind fails: the
    // caller sees just its own JS argument list, and the type's message alone ("Number is required") does not say
    // which of the arguments was rejected
    private static String bindContext(LAP<?, ?> property, int index) {
        return (index < 0 ? "value" : "parameter " + (index + 1)) + " of " + property.getActionOrProperty().getSID();
    }

    private ObjectValue bindObjectValue(ExecutionEnvironment env, ValueClass valueClass, Object raw, LAP<?, ?> property, int index) throws SQLException, SQLHandledException, ParseException {
        if(valueClass == null) // unconstrained interface -- getInterfaceClasses can return null entries
            throw new RuntimeException("Unconstrained parameter type is not supported by the controller (" + bindContext(property, index) + ")");
        try {
            // raw == null -> parseJSON returns null -> getObjectValue returns NullValue; dates handled inside Type.parseJSON.
            // A string, an object and an array come as their JSON text (JSValueConverter.convertFromUnknownJSValue),
            // so that one is told from another: an object or an array is JSON data - the text itself -, a string is
            // what is in its quotes. A file is given as an MCP tool is given one: an object is the file's description
            // (FileClass.parseJSON), a string the file's text - not its bytes in base64, which it is for a JSON import
            if(raw instanceof String) {
                String text = (String) raw;
                boolean file = valueClass.getType() instanceof FileClass;
                raw = text.startsWith("[") || text.startsWith("{") && !file ? text : new JSONTokener(text).nextValue();
                if(file && raw instanceof String)
                    raw = new JSONObject().put("text", raw);
            }
            return env.getSession().getObjectValue(valueClass, valueClass.getType().parseJSON(raw));
        } catch (ParseException e) {
            throw ParseException.propagateWithMessage("(" + bindContext(property, index) + ")", e);
        }
    }

    private ClientAction readControllerResult(ExecutionEnvironment env, Action<?> action, ConnectionContext context) throws SQLException, SQLHandledException, IOException {
        Result<SessionDataProperty> resultProp = new Result<>();
        Pair<String[], ObjectValue[]> result = readResult(action, env, getControllerBL().LM, resultProp);
        if(resultProp.result.interfaces.isEmpty())
            return controllerResultAction(context, null, result.second);
        // a result with parameters (RETURN f(a), a left free): every value with its name; nothing returned is one null without a name
        boolean none = result.first.length == 1 && result.first[0] == null;
        return controllerResultAction(context, none ? new String[0] : result.first, none ? new ObjectValue[0] : result.second);
    }

    // What the MCP eval tool answers for what the action returned - every result as an external call has it, and the
    // status, and the note (getNote). It is one structure, so it goes as a value of the JSON class, which the page parses
    // into the object
    private ClientAction readMCPResult(ExecutionEnvironment env, Action<?> action, ConnectionContext context, String note) throws SQLException, SQLHandledException, IOException {
        Object answer = MCPEvalTool.render(RemoteConnection.readResult(getControllerBL(), context, null, action, env, null), note);
        return new ControllerResultClientAction(null, new byte[][] {FormChanges.serializeConvertFileValue(answer, context)}, new byte[][] {TypeSerializer.serializeType(JSONClass.instance)});
    }

    private ClientAction controllerResultAction(ConnectionContext context, String[] names, ObjectValue[] results) throws IOException {
        byte[][] values = new byte[results.length][];
        byte[][] types = new byte[results.length][];
        for(int i = 0; i < results.length; i++) {
            Object value = results[i].getValue();
            if(value == null) // no export value / null value -> JS undefined
                continue;
            Type<?> type = results[i].getType();
            // a FILE result -> a download URL (NeedFile registers the file; the client maps the GFileType subtype to
            // getAppDownloadURL, image -> src). Structured/native data is returned via VALUE classes (JSON/JSONTEXT/XML,
            // string, number, ...) which aren't FileClass and serialize natively (e.g. GJSONType -> JSON.parse'd object).
            FormChanges.ConvertData convertData = type instanceof FileClass ? new FormChanges.NeedFile(type) : null;
            // the web reader ClientActionToGwtConverter.deserializeServerValue + convertToJSValue turn (serialized, type) into the JS value
            values[i] = FormChanges.serializeConvertFileValue(convertData, value, context);
            types[i] = TypeSerializer.serializeType(type);
        }
        return new ControllerResultClientAction(names, values, types);
    }

    private static String controllerMessage(Throwable t) {
        return t.getMessage() != null ? t.getMessage() : String.valueOf(t);
    }

    // symmetric readResult/dropResult (the shared base owns them; the /exec /eval HTTP path and InternalAction
    // reach them via inheritance through RemoteConnection):
    public static Pair<String[], ObjectValue[]> readResult(Action<?> action, ExecutionEnvironment env, BaseLogicsModule lm, Result<SessionDataProperty> resultProp) throws SQLException, SQLHandledException {
        return lm.getExportValueProperty().readFirstNotNull(env, resultProp, action);
    }
    // symmetric with readResult: drop the session changes of the SAME properties readResult would read (the action's
    // RETURN result props, else the "export" holder) - and of the response's status and headers, which the answer of a
    // call made as the MCP eval tool's is read from too (RemoteConnection.readResult; a Content-Type sets the charset a
    // result is written in). A fresh session (navigator, /exec /eval) starts with these null; a persistent session (the
    // form controller) must drop them first or a call answers with what a previous call left.
    public static void dropResult(Action<?> action, ExecutionEnvironment env, BaseLogicsModule lm) throws SQLException, SQLHandledException {
        ImOrderSet<SessionDataProperty> resultProps = action.getResultProps();
        env.getSession().dropSessionChanges((!resultProps.isEmpty() ? resultProps : lm.getExportValueProperty().getProps()).getSet()
                .merge(SetFact.toSet((SessionDataProperty) lm.statusHttpTo.property, (SessionDataProperty) lm.headersTo.property)));
    }

    private Map<Long, SyncExecution> syncExecuteServerInvocationMap = MapFact.mAddRemoveMap();
    private Map<Long, SyncExecution> syncContinueServerInvocationMap = MapFact.mAddRemoveMap();
    private Map<Long, SyncExecution> syncThrowInServerInvocationMap = MapFact.mAddRemoveMap();
    private Map<Long, SyncExecution> syncProcessRMIRequestMap = MapFact.mAddRemoveMap();

    private static class SyncExecution {
        private boolean executed;
    }

    @Aspect
    public static class RemoteFormExecutionAspect {
        private Object syncExecute(Map<Long, SyncExecution> syncMap, long requestIndex, ProceedingJoinPoint joinPoint) throws Throwable {
            boolean needToWait = true;
            SyncExecution obj;
            Object result;

            synchronized (syncMap) {
                obj = syncMap.get(requestIndex);
                if (obj == null) { // this thread will do the calculation
                    obj = new SyncExecution();
                    syncMap.put(requestIndex, obj);
                    needToWait = false;
                }
            }

            if(needToWait) {
                synchronized (obj) {
                    while(!obj.executed)
                        obj.wait();
                }
            }

            try {
                result = joinPoint.proceed();
            } finally {
                if(!needToWait) {
                    synchronized (obj) {
                        obj.executed = true;
                        obj.notifyAll();
                    }
                    synchronized (syncMap) {
                        syncMap.remove(requestIndex);
                    }
                }
            }

            return result;
        }

        // syncing executions with the same index to avoid simultaneous executing retryable requests
        @Around("execution(* lsfusion.server.base.controller.remote.RemoteRequestObject.executeServerInvocation(long, long, lsfusion.server.base.controller.remote.ui.RemotePausableInvocation)) && target(object) && args(requestIndex, lastReceivedRequestIndex, invocation)")
        public Object execute(ProceedingJoinPoint joinPoint, RemoteRequestObject object, long requestIndex, long lastReceivedRequestIndex, RemotePausableInvocation invocation) throws Throwable {
            return syncExecute(object.syncExecuteServerInvocationMap, requestIndex, joinPoint);
        }

        @Around("execution(* lsfusion.server.base.controller.remote.RemoteRequestObject.continueServerInvocation(long, long, int, Object)) && target(object) && args(requestIndex, lastReceivedRequestIndex, continueIndex, actionResult)")
        public Object execute(ProceedingJoinPoint joinPoint, RemoteRequestObject object, long requestIndex, long lastReceivedRequestIndex, int continueIndex, final Object actionResult) throws Throwable {
            return syncExecute(object.syncContinueServerInvocationMap, requestIndex, joinPoint);
        }
        @Around("execution(* lsfusion.server.base.controller.remote.RemoteRequestObject.throwInServerInvocation(long, long, int, Throwable)) && target(object) && args(requestIndex, lastReceivedRequestIndex, continueIndex, throwable)")
        public Object execute(ProceedingJoinPoint joinPoint, RemoteRequestObject object, long requestIndex, long lastReceivedRequestIndex, int continueIndex, Throwable throwable) throws Throwable {
            return syncExecute(object.syncThrowInServerInvocationMap, requestIndex, joinPoint);
        }

        @Around("execution(* lsfusion.server.base.controller.remote.RemoteRequestObject.processRMIRequest(long, long, lsfusion.server.logics.action.controller.stack.EExecutionStackCallable)) && target(object) && args(requestIndex, lastReceivedRequestIndex, request)")
        public Object execute(ProceedingJoinPoint joinPoint, RemoteRequestObject object, long requestIndex, long lastReceivedRequestIndex, EExecutionStackCallable request) throws Throwable {
            return syncExecute(object.syncProcessRMIRequestMap, requestIndex, joinPoint);
        }
    }
}