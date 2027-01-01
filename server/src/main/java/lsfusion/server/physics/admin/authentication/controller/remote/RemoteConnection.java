package lsfusion.server.physics.admin.authentication.controller.remote;

import com.google.common.base.Throwables;
import lsfusion.base.BaseUtils;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.file.FileData;
import lsfusion.base.file.RawFileData;
import lsfusion.interop.action.MessageClientType;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ProcessNavigatorChangesClientAction;
import lsfusion.interop.base.exception.AuthenticationException;
import lsfusion.interop.connection.*;
import lsfusion.interop.session.*;
import lsfusion.server.base.caches.ManualLazy;
import lsfusion.server.base.controller.remote.RemoteRequestObject;
import lsfusion.server.base.controller.thread.SyncType;
import lsfusion.server.base.controller.context.AbstractContext;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.language.action.LA;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.flow.ChangeFlowType;
import lsfusion.server.logics.action.flow.LSFStatusException;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.logics.classes.data.integral.IntegerClass;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.action.async.PushAsyncResult;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.navigator.controller.env.*;
import lsfusion.server.logics.navigator.controller.remote.RemoteNavigator;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.security.controller.manager.SecurityManager;
import lsfusion.server.physics.admin.authentication.security.policy.SecurityPolicy;
import lsfusion.server.physics.admin.log.LogInfo;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.dev.integration.external.to.CallHTTPAction;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;
import org.apache.commons.lang3.StringUtils;
import org.apache.hc.core5.http.NameValuePair;
import org.apache.hc.core5.net.URLEncodedUtils;
import org.apache.log4j.Logger;
import org.postgresql.replication.LogSequenceNumber;

import javax.servlet.http.HttpServletResponse;
import java.lang.ref.WeakReference;
import java.nio.charset.Charset;
import java.rmi.RemoteException;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.UnaryOperator;

import static lsfusion.base.ApiResourceBundle.getString;
import static lsfusion.base.BaseUtils.nvl;

public abstract class RemoteConnection extends RemoteRequestObject implements RemoteConnectionInterface {

    protected SQLSession sql;

    public LogicsInstance logicsInstance;
    protected BusinessLogics businessLogics;
    protected DBManager dbManager;
    public String remoteAddress;

    protected DataObject computer;
    protected SecurityManager securityManager;
    protected AuthenticationToken token;
    protected DataObject user;
    protected String userName;
    protected String computerName;
    protected boolean allowExcessAllocatedBytes;
    protected Locale locale;
    protected LocalePreferences localePreferences;
    public Long userRole;
    protected Integer transactionTimeout;

    protected String userRoles;

    public SecurityPolicy securityPolicy;

    // the module of the code that customizes the application for the connection's user, null when there is no code
    protected EvalScriptingLogicsModule customizeLM;
    // whether the connection takes the code at all : one made with customize=false among the parameters of its request
    // takes none - a client so started is the way back from a code that compiles and still leaves the editor of the code
    // out of reach
    private final boolean customize;

    public RemoteConnection(int port, String sID, LogicsInstance logicsInstance, AuthenticationToken token, SessionInfo sessionInfo, ExecutionStack upStack) throws RemoteException, SQLException, SQLHandledException, ClassNotFoundException, InstantiationException, IllegalAccessException {
        super(port, upStack, sID, SyncType.NOSYNC);

        this.customize = isCustomized(sessionInfo.externalRequest);

        initContext(logicsInstance);

        initConnectionContext(token, sessionInfo.connectionInfo, upStack);
    }

    // the request the connection is made with : the page of a client, a call of the program interface. A session of that
    // interface's pool is taken by the calls that follow as it was made, as with the rest of its context
    private static boolean isCustomized(ExternalRequest request) {
        for (ExternalRequest.Param param : request.params)
            if ("customize".equals(param.name) && "false".equals(param.value))
                return false;
        return true;
    }
    
    protected abstract FormController createFormController();
    protected abstract ChangesController createChangesController();    

    protected DataSession createSession() throws SQLException {
        return dbManager.createSession(sql, new WeakUserController(this), new WeakNavigatorRefreshController(this), createFormController(), new WeakTimeoutController(this), createChangesController(), new WeakLocaleController(this), dbManager.getIsServerRestartingController(), null);
    }
    protected LogInfo logInfo;

    protected void initContext(LogicsInstance logicsInstance) throws SQLException, InstantiationException, IllegalAccessException, ClassNotFoundException, SQLHandledException {
        businessLogics = logicsInstance.getBusinessLogics();
        dbManager = logicsInstance.getDbManager();
        securityManager = logicsInstance.getSecurityManager();
        this.logicsInstance = logicsInstance;

        updateLSN(dbManager.getSyncLsn());
        this.sql = dbManager.createSQL(new WeakSQLSessionContextProvider(this), new WeakSQLSessionLSNProvider(this));
    }

    // it's important to have all props lazy to make RemoteSession be initialized faster
    public void initConnectionContext(AuthenticationToken token, ConnectionInfo connectionInfo, ExecutionStack stack) throws SQLException, SQLHandledException {
        try(ExecSession session = getExecSession()) {
            initUser(token, connectionInfo.userInfo, session.dataSession, stack);

            initComputer(stack, connectionInfo.computerInfo, session.dataSession);

            initCustomize(session.dataSession);
        }
    }

    protected void initCustomize(DataSession session) throws SQLException, SQLHandledException {
        String code = customize ? readCustomizeCode(session) : null;
        EvalScriptingLogicsModule customizeLM = null;
        if (code != null) {
            try {
                customizeLM = evaluateCustomizeCode(businessLogics, code);
            } catch (RuntimeException e) {
                // the code is written by the users, and a client that cannot get its navigator cannot start : there would
                // be no way back to the code from it. Whatever the code fails with - its own errors, a check of the
                // navigator it made - the connection goes on without the code
                ServerLoggers.systemLogger.error("Application customization code is broken and was ignored", e);
                customizeFailed(nvl(e.getMessage(), e.toString()));
            }
        }
        this.customizeLM = customizeLM;
    }

    // the code that customizes the application, compiled as a connection of its user is made: its NAVIGATOR statements over
    // a copy of the navigator, which is checked. What it fails with is thrown - a connection goes on without the code, a
    // save of the code refuses it
    public static EvalScriptingLogicsModule evaluateCustomizeCode(BusinessLogics businessLogics, String code) {
        return businessLogics.LM.evaluateCustomize(null, code, null, true);
    }

    private String readCustomizeCode(DataSession session) throws SQLException, SQLHandledException {
        return (String) businessLogics.systemEventsLM.connectionExtendCode.read(session, user);
    }

    // a client tells its user what the code failed with, a call of the program interface has only the log
    protected void customizeFailed(String error) {
    }

    // what that code declares is seen by what looks a name up in the connection, and by a form opened there
    // (ExecutionContext.getEvalLM)
    @Override
    public EvalScriptingLogicsModule getCustomizeLM() {
        return customizeLM;
    }

    @Override
    protected SecurityPolicy getSecurityPolicy() {
        return securityPolicy;
    }

    private void initUser(AuthenticationToken token, UserInfo userInfo, DataSession session, ExecutionStack stack) throws SQLException, SQLHandledException {
        this.token = token;
        user = securityManager.getUser(securityManager.parseToken(token), session);

        initUserContext(userInfo, session, stack);
    }

    private void initComputer(ExecutionStack stack, ComputerInfo computerInfo, DataSession session) {
        String hostName = computerInfo.hostName;

        remoteAddress = computerInfo.hostAddress;
        computerName = hostName;
        computer = dbManager.getComputer(hostName, session, stack); // can apply session

        logInfo = null;
    }

    // persists the client context and reads the user context (with the persisted client context in mind)
    protected void initUserContext(UserInfo userInfo, DataSession session, ExecutionStack stack) throws SQLException, SQLHandledException {
        changeUserContext(userInfo, session);
        session.applyException(businessLogics, stack);

        initUserContext(session);
    }

    protected void changeUserContext(UserInfo userInfo, DataSession session) throws SQLException, SQLHandledException {
        TimeZone timeZone = userInfo.timeZone;
        businessLogics.authenticationLM.clientTimeZone.change(timeZone != null ? timeZone.getID() : null, session, user);
        businessLogics.authenticationLM.clientLanguage.change(userInfo.language, session, user);
        businessLogics.authenticationLM.clientCountry.change(userInfo.country, session, user);
        businessLogics.authenticationLM.clientDateFormat.change(userInfo.dateFormat, session, user);
        businessLogics.authenticationLM.clientTimeFormat.change(userInfo.timeFormat, session, user);
    }

    protected void initUserContext(DataSession session) throws SQLException, SQLHandledException {
        userName = (String) businessLogics.authenticationLM.logNameCustomUser.read(session, user);
        allowExcessAllocatedBytes = businessLogics.serviceLM.allowExcessAllocatedBytes.read(session, user) != null;
        userRoles = (String) businessLogics.securityLM.userRolesUser.read(session, user);

        locale = LocalePreferences.getLocale(
                    (String) businessLogics.authenticationLM.language.read(session, user),
                    (String) businessLogics.authenticationLM.country.read(session, user));
        localePreferences = new LocalePreferences(locale,
                (String) businessLogics.authenticationLM.timeZone.read(session, user),
                (Integer) businessLogics.authenticationLM.twoDigitYearStart.read(session, user),
                (String) businessLogics.authenticationLM.dateFormat.read(session, user),
                (String) businessLogics.authenticationLM.timeFormat.read(session, user));

        userRole = (Long) businessLogics.securityLM.firstRoleUser.read(session, user);
        transactionTimeout = (Integer) businessLogics.serviceLM.transactTimeoutUser.read(session, user);

        securityPolicy = securityManager.getSecurityPolicy(session, user);

        logInfo = null;
    }

    protected static class WeakUserController implements UserController { // чтобы помочь сборщику мусора и устранить цикл
        WeakReference<RemoteConnection> weakThis;

        public WeakUserController(RemoteConnection connection) {
            this.weakThis = new WeakReference<>(connection);
        }

        public boolean changeCurrentUser(DataObject user, ExecutionStack stack) throws SQLException, SQLHandledException {
            RemoteConnection remoteConnection = weakThis.get();
            return remoteConnection != null && remoteConnection.changeCurrentUser(user, stack);
        }

        public Long getCurrentUserRole() {
            RemoteConnection remoteConnection = weakThis.get();
            return remoteConnection == null ? null : remoteConnection.userRole;
        }

        // whether the connection may evaluate a script, by the API gate as /eval
        public boolean canEvaluate() {
            RemoteConnection remoteConnection = weakThis.get();
            if(remoteConnection == null || remoteConnection.securityPolicy == null) // the first session of a connection is made before its user is known
                return false;
            try {
                remoteConnection.checkAPIAccess(false, false);
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        public EvalScriptingLogicsModule getCustomizeLM() {
            RemoteConnection remoteConnection = weakThis.get();
            return remoteConnection == null ? null : remoteConnection.getCustomizeLM();
        }
    }

    protected static class WeakNavigatorRefreshController implements NavigatorRefreshController {
        WeakReference<RemoteConnection> weakThis;

        public WeakNavigatorRefreshController(RemoteConnection connection) {
            this.weakThis = new WeakReference<>(connection);
        }

        @Override
        public void refresh() {
            RemoteConnection remoteConnection = weakThis.get();
            if(remoteConnection instanceof RemoteNavigator) {
                ((RemoteNavigator) remoteConnection).refreshData();
            }
        }

        @Override
        public ProcessNavigatorChangesClientAction getNavigatorChangesAction() {
            RemoteConnection remoteConnection = weakThis.get();
            if(remoteConnection instanceof RemoteNavigator) {
                return ((RemoteNavigator) remoteConnection).getNavigatorChangesAction();
            }
            return null;
        }
    }


    protected static class WeakLocaleController implements LocaleController { // чтобы помочь сборщику мусора и устранить цикл
        WeakReference<RemoteConnection> weakThis;

        public WeakLocaleController(RemoteConnection connection) {
            this.weakThis = new WeakReference<>(connection);
        }

        @Override
        public Locale getLocale() {
            RemoteConnection remoteConnection = weakThis.get();
            if(remoteConnection != null)
                return remoteConnection.getLocale();
            return Locale.getDefault();
        }
    }

    protected static class WeakTimeoutController implements TimeoutController { // чтобы помочь сборщику мусора и устранить цикл
        WeakReference<RemoteConnection> weakThis;

        public WeakTimeoutController(RemoteConnection connection) {
            this.weakThis = new WeakReference<>(connection);
        }

        public int getTransactionTimeout() {
            RemoteConnection remoteConnection = weakThis.get();
            if(remoteConnection == null)
                return 0;
            return remoteConnection.getTransactionTimeout();
        }
    }

    protected static class WeakSQLSessionLSNProvider implements SQLSessionLSNProvider {

        private final WeakReference<RemoteConnection> weakThis;

        public WeakSQLSessionLSNProvider(RemoteConnection remoteConnection) {
            this.weakThis = new WeakReference<>(remoteConnection);
        }

        @Override
        public void updateLSN(LogSequenceNumber lsn) {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null)
                return;
            wThis.updateLSN(lsn);
        }

        @Override
        public LogSequenceNumber getLSN() {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null)
                return null;
            return wThis.getLSN();
        }
    }

    // read by the connection balancing and restart too (SQLSession.balanceConnection / restartConnection), from threads
    // of their own beside the connection's requests - so volatile, and not @AssertSynchronized, which took such a read
    // for a second thread inside the connection (and under -ea failed the request, after its commit). Written at a
    // commit, under the write lock of the connection's SQL session, which orders the commits of all its sessions - and
    // not @AssertSynchronized either: the navigator runs its requests at once, and the check took the commit of one for
    // a second thread beside the getChanges of another
    private volatile LogSequenceNumber lsn;
    public void updateLSN(LogSequenceNumber lsn) {
        this.lsn = lsn;
    }

    public LogSequenceNumber getLSN() {
        return lsn;
    }

    protected static class WeakSQLSessionContextProvider implements SQLSessionContextProvider {
        private final WeakReference<RemoteConnection> weakThis;

        public WeakSQLSessionContextProvider(RemoteConnection remoteConnection) {
            this.weakThis = new WeakReference<>(remoteConnection);
        }

        @Override
        public Long getCurrentUser() {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null) // используется в мониторе процессов
                return null;
            return wThis.getCurrentUser();
        }

        @Override
        public String getCurrentAuthToken() {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null)
                return null;
            return wThis.getCurrentAuthToken();
        }

        public LogInfo getLogInfo() {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null) // используется в мониторе процессов
                return null;
            return wThis.getLogInfo();
        }

        @Override
        public Long getCurrentComputer() {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null)
                return null;
            return wThis.getCurrentComputer();
        }

        @Override
        public Long getCurrentConnection() {
            final RemoteConnection wThis = weakThis.get();
            if(wThis == null)
                return null;
            return wThis.getConnectionId();
        }

        @Override
        public LocalePreferences getLocalePreferences() {
            final RemoteConnection wThis = weakThis.get();
            return wThis == null ? null : wThis.getLocalePreferences();
        }
    }

    public boolean changeCurrentUser(DataObject user, ExecutionStack stack) throws SQLException, SQLHandledException {
        this.user = user;
        try(DataSession session = createSession()) {
            initUserContext(session);
        }
        return true;
    }

    @ManualLazy
    public LogInfo getLogInfo() {
        if(logInfo == null)
            logInfo = new LogInfo(allowExcessAllocatedBytes, userName, userRoles, computerName, remoteAddress);
        return logInfo;
    }

    public int getTransactionTimeout() {
        return transactionTimeout != null ? transactionTimeout : 0;
    }

    public Locale getLocale() {
        return locale;
    }

    public Long getCurrentUser() {
        return user != null ? (Long)user.object : null;
    }

    protected String getCurrentAuthToken() {
        return token != null ? token.string : null;
    }

    public Long getCurrentComputer() {
        return computer != null ? (Long)computer.object : null;
    }

    protected abstract Long getConnectionId();

    public LocalePreferences getLocalePreferences() {
        return localePreferences;
    }

    @Override
    protected void onClose() {
        super.onClose();

        try {
            if(!isLocal()) // localClose are not done through remote calls
                ThreadLocalContext.assureRmi(RemoteConnection.this);

            sql.close();
        } catch (Throwable t) {
            ServerLoggers.sqlSuppLog(t);
        }
    }

    @Override
    public ExternalResponse exec(String actionName, ExternalRequest request) {
            return logFromExternalSystemRequest(() -> {
                if(actionName != null) {
                    LA action;
                    String findActionName = actionName;
                    String actionPathInfo = "";
                    while (true) { // we're doing greedy search for all subpathes to find appropriate "endpoint" action
                        if ((action = getExternalLAPResolver().findActionByName(findActionName)) != null)
                            break;

                        int lastSlash = findActionName.lastIndexOf('/'); // if it is url
                        if (lastSlash < 0)
                            break;
                        findActionName = findActionName.substring(0, lastSlash);
                        actionPathInfo = actionName.substring(lastSlash + 1);
                    }
                    if (action != null) {
                        checkEnableApi("/exec", actionName, action, request);
                        return executeExternal(action, actionPathInfo, UnaryOperator.identity(), request);
                    } else {
                        throw new LSFStatusException(String.format("Action %s was not found", actionName), 404);
                    }
                } else {
                    throw new RuntimeException("Action was not specified");
                }
            }, true, actionName, request);
    }

    @Override
    public ExternalResponse eval(boolean action, ExternalRequest.Param paramScript, ExternalRequest request) {
        String script = parseScript(paramScript);

        return logFromExternalSystemRequest(() -> {
            if (script != null) {
                Pair<LA, UnaryOperator<ExecutionStack>> run = businessLogics.LM.evaluateRun(script, getCustomizeLM(), action,
                        () -> checkEnableApi(action ? "/eval/action" : "/eval", script, null, request));
                if(run.first != null) {
                    return executeExternal(run.first, null, run.second, request);
                } else {
                    throw new RuntimeException("Action with name 'run' was not found");
                }
            } else {
                throw new RuntimeException("Eval script was not found");
            }
        }, false, script, request);
    }

    private String parseScript(ExternalRequest.Param paramScript) {
        try {
            return paramScript != null ? StringClass.text.parseHTTP(paramScript) : null;
        } catch (ParseException e) {
            return null;
        }
    }

    private void executeExternal(LA<?> property, ExternalRequest request, String actionPathInfo, ExecutionEnvironment env, ExecutionStack stack) throws SQLException, SQLHandledException, ParseException {
        writeRequestInfo(env, property.action, request, actionPathInfo);

        property.execute(env, stack, CallHTTPAction.getParams(env.getSession(), property, request.params));
    }

    protected AuthenticationException authException;

    public static void checkAnonymous(boolean redirect, AuthenticationToken token, byte enableApi) {
        if(token.isAnonymous() && enableApi != 2)
            throw new AuthenticationException(getString("exceptions.user.must.be.authenticated"), redirect);
    }

    /**
     * Shared core of the API access gate. Reads {@link Settings#getEnableAPI}; defers to
     * {@link #checkAnonymous} for the anonymous-token rejection unless {@code enableAPI=2}. Then
     * throws at {@code enableAPI=0}, unless {@code apiAnnotation} is true or the user can already
     * execute arbitrary lsf via the interpreter UI ({@link SecurityPolicy#canDeriveAPIAccess}).
     *
     * <p>Callers still own everything that comes <em>before</em> this gate:
     * {@code @noauth} bypass, signed-payload bypass, postponed {@code authException}, etc.
     *
     * @param apiAnnotation whether {@code @@api} opens the called action or property to the user
     *                      ({@link SecurityPolicy#checkAPIAnnotationPermission}).
     * @param redirect      whether to embed a login redirect on the resulting
     *                      {@link AuthenticationException}.
     */
    public void checkAPIAccess(boolean apiAnnotation, boolean redirect) {
        checkAPIAccess(securityPolicy, token, businessLogics, apiAnnotation, redirect);
    }

    // JS controller (exec/eval/change in the shared base RemoteRequestObject) connection-context hooks, inherited by
    // RemoteNavigator and RemoteSession: a FRESH session per call (like /exec /eval -> no stale result, the base's
    // dropResult is a harmless no-op), the connection API gate, and the connection result context. RemoteForm
    // overrides these to run in the form's persistent session with the form context.
    @Override
    protected BusinessLogics getControllerBL() {
        return businessLogics;
    }
    @Override
    protected void controllerGate(boolean apiAnnotation) {
        checkAPIAccess(apiAnnotation, false);
    }
    @Override
    protected ClientAction runControllerRequest(ExecutionStack stack, ControllerBody body) throws SQLException, SQLHandledException, ParseException, IOException {
        try (DataSession session = createSession()) {
            return body.run(session, getContext().getConnectionContext());
        }
    }

    // Parameterized form of the gate so other request contexts (e.g. RemoteForm's controller
    // exec/eval/change) enforce the SAME policy as /exec /eval instead of duplicating it (avoids
    // security drift). The form passes its own securityPolicy (RemoteFormContext.getSecurityPolicy)
    // and token. Logic identical to the original instance method.
    public static void checkAPIAccess(SecurityPolicy securityPolicy, AuthenticationToken token, BusinessLogics businessLogics, boolean apiAnnotation, boolean redirect) {
        byte enableApi = Settings.get().getEnableAPI();
        checkAnonymous(redirect, token, enableApi); // first : whether the API is open to a call depends on its user
        if(enableApi == 0 && !apiAnnotation && !securityPolicy.canDeriveAPIAccess(businessLogics))
            // closed for the user's role alone, where the server has it open
            throw new LSFStatusException((ThreadLocalContext.getLogicsInstance().getSettings().getEnableAPI() > 0
                    ? "Api is disabled for the role of this user. It can be enabled by the setting enableAPI > 0 of the role."
                    : "Api is disabled. It can be enabled by using setting enableAPI > 0.")
                    + " An action annotated @@api is open at 0 as well, unless the user's roles forbid it.", 403);
    }

    /** Aspect-wrapped entry point for {@code RemoteLogics.access(...)}: the call triggers
     *  {@code RemoteContextAspect}, which binds the caller's role-clone Settings before
     *  {@code checkAPIAccess} reads {@code enableAPI}. Returns null — only the side effect
     *  (throw if denied) matters; the {@code ExternalResponse} return type is just for
     *  signature symmetry with {@code exec} / {@code eval}. */
    public ExternalResponse access() {
        checkAPIAccess(false, false);
        return null;
    }

    private boolean checkInteractive(LA<?> property, ExternalRequest request) {
        boolean isInteractive = !property.action.hasAnnotation("noui")
                && (property.action.hasAnnotation("ui")
                || request.isInteractiveClient && property.action.hasFlow(ChangeFlowType.INTERACTIVEAPI));

        if(isInteractive)
            RemoteNavigator.checkEnableUI(token);

        return isInteractive;
    }

    // wrapStack : wraps the stack the action is run in - a script's code runs in a stack of its module over it
    private ExternalResponse executeExternal(LA<?> property, String actionPathInfo, UnaryOperator<ExecutionStack> wrapStack, ExternalRequest request) {
        boolean isInteractive = checkInteractive(property, request);

        if(request.needNotificationId || isInteractive) {
            int notificationId = RemoteNavigator.pushGlobalNotification(new RemoteNavigator.Notification() {
                // read at the call: this session goes back to the pool
                private final Long user = getCurrentUser();

                @Override
                protected boolean isFor(RemoteNavigator navigator) {
                    return user.equals(navigator.getCurrentUser());
                }

                @Override
                public void run(ExecutionEnvironment env, ExecutionStack stack, PushAsyncResult asyncResult) {
                    try {
                        RemoteConnection.this.executeExternal(property, request, actionPathInfo, env, wrapStack.apply(stack));
                    } catch (Throwable t) {
                        throw Throwables.propagate(t);
                    }
                }

                @Override
                protected Action<?> getAction() {
                    return property.action;
                }
            });

            if(request.needNotificationId)
                return new ResultExternalResponse(new ExternalRequest.Result[]{formatReturnValue(notificationId, IntegerClass.instance, null, null, getContext().getConnectionContext())}, new String[0], new String[0], new String[0], new String[0], HttpServletResponse.SC_OK);

            int mode = Settings.get().getExternalUINotificationMode();

            boolean pendNotification = false;
            boolean redirectPushNotification = true;
            if(mode >= 1) { // server notificatio
                pendNotification = mode == 2;

                boolean foundNavigator = true;
                if (this instanceof RemoteNavigator)
                    ((RemoteNavigator) this).deliverNotification(notificationId, 0L, null);
                else
                    foundNavigator = logicsInstance.getNavigatorsManager().deliverNotificationSession(request.sessionId, notificationId, pendNotification);

                if (foundNavigator)
                    pendNotification = true;
                else
                    redirectPushNotification = false;
            }
            return new RedirectExternalResponse(redirectPushNotification ? "push-notification" : "", pendNotification ? null : notificationId, CallHTTPAction.getExplicitParams(property, request.params));
        } else {
            AbstractContext.ListLogMessageProcessor logProcessor = new AbstractContext.ListLogMessageProcessor();
            ThreadLocalContext.pushLogMessage(logProcessor);
            try {
                try (ExecSession execSession = getExecSession()) {
                    DataSession dataSession = execSession.dataSession;

                    executeExternal(property, request, actionPathInfo, dataSession, wrapStack.apply(getStack()));

                    return readResult(businessLogics, getContext().getConnectionContext(), request.returnMultiType, property.action, dataSession, formatLogMessages(logProcessor.messages));
                }
            } catch (Exception e) {
                // Wrap with collected partial messages so callers (currently MCP) can include
                // MESSAGE output emitted before the throw on their error response. The cause
                // chain stays intact, so /eval / /exec error formatting (which uses
                // RemoteInternalException.toString → ExceptionUtils.getRootCause) is unaffected.
                if (!logProcessor.messages.isEmpty()) {
                    throw new MessagesException(formatLogMessages(logProcessor.messages), e);
                }
                throw Throwables.propagate(e);
            } finally {
                ThreadLocalContext.popLogMessage();
            }
        }
    }

    /**
     * Carries the partially-collected MESSAGE / PRINT MESSAGE output of an action that failed
     * before completing, so the caller (e.g. {@code MCPDispatcher}) can include it on the
     * error response. Plain rethrow would discard the buffer that {@code executeExternal}
     * accumulated up to the failure point.
     */
    public static class MessagesException extends RuntimeException {
        public final String[] logMessages;
        public MessagesException(String[] logMessages, Throwable cause) {
            super(cause);
            this.logMessages = logMessages;
        }
    }

    /**
     * Render captured messages for the wire. Plain {@code MESSAGE 'text'} parses with
     * {@code MessageClientType.DEFAULT} per {@code LsfLogics.g} — that's the common case,
     * so we emit the raw message text without any prefix (the {@code messages} key in the
     * envelope already says "this is a message"). Explicit non-default forms keep their
     * literal name as a {@code "TYPE: text"} prefix so an AI client can distinguish a
     * surfaced WARN / ERROR / INFO / LOG / SUCCESS from informational chatter.
     */
    private static String[] formatLogMessages(List<AbstractContext.LogMessage> messages) {
        String[] out = new String[messages.size()];
        for (int i = 0; i < messages.size(); i++) {
            AbstractContext.LogMessage m = messages.get(i);
            String text = m.message == null ? "" : m.message;
            out[i] = (m.type == null || m.type == MessageClientType.DEFAULT)
                    ? text
                    : m.type.name() + ": " + text;
        }
        return out;
    }

    // the platform signs an address as it is, up to the signature (ExternalLSFAction) : a request with it is let in only for the action
    // or the script of that address, and is run with its parameters only
    private boolean checkSignature(String path, String actionParam, ExternalRequest request) {
        int signatureStart = request.signature != null ? request.query.indexOf("&" + ExternalUtils.SIGNATURE_PARAM + "=") : -1;
        if(signatureStart < 0)
            return false;

        // encoded again, since a client or a proxy may encode the same parameters in another way (~ for %7E)
        List<NameValuePair> signedParams = URLEncodedUtils.parse(request.query.substring(0, signatureStart), ExternalUtils.defaultUrlCharset);
        if(!securityManager.verifyData(path + "?" + URLEncodedUtils.format(signedParams, ExternalUtils.defaultUrlCharset), request.signature))
            return false;

        if(!signedParams.get(0).getValue().equals(actionParam)) // the action or the script goes first
            return false;

        request.params = signedParams.stream().skip(1).map(param -> ExternalRequest.getUrlParam(param.getValue(), ExternalUtils.defaultUrlCharset.toString(), param.getName())).toArray(ExternalRequest.Param[]::new);
        return true;
    }

    // a request runs by the cookie of the web client's session, which the browser adds to any address, unless it has a login of its
    // own, Basic or Bearer. Only a request of the web server has the id of the session, and where the request comes from is checked
    // there (LSFCrossSiteRequestFilter) : what it runs is known here only
    private boolean isSessionLogin(ExternalRequest request) {
        if(request.sessionId == null || token.isAnonymous())
            return false;

        String authorization = ExternalUtils.getHeaderValue(request.headerNames, request.headerValues, "Authorization");
        return !StringUtils.startsWithIgnoreCase(authorization, "Basic ") && !StringUtils.startsWithIgnoreCase(authorization, "Bearer ");
    }

    // namedAction : null for a script, whose annotations are written by the caller, not by the developer
    private void checkEnableApi(String path, String actionParam, LA<?> namedAction, ExternalRequest request) {
        boolean signed = checkSignature(path, actionParam, request); // for a @@noauth action too : it leaves only the signed parameters
        if(namedAction != null && namedAction.action.hasAnnotation("noauth"))
            return;

        if(signed)
            return;

        // of the rest the login of the web client's session runs only an action annotated @@api : the UI refuses it first, and it alone
        // is led to the login page. The annotation itself is asked : the roles that may forbid it are not known before the login
        boolean redirect = namedAction != null && namedAction.action.hasAnnotation("api") && checkInteractive(namedAction, request);

        if(authException != null)
            throw authException;

        boolean api = namedAction != null && securityPolicy.checkAPIAnnotationPermission(namedAction.action);
        // a page may show an address another user wrote, so the login of its session opens no more than the developer did
        if(!api && isSessionLogin(request))
            throw new LSFStatusException("The login of the web client's session runs only a signed address or an action annotated @@api, unless the user's roles forbid it, or @@noauth", 403);

        checkAPIAccess(api, redirect);
    }

    public void writeRequestInfo(ExecutionEnvironment env, Action<?> action, ExternalRequest request, String actionPathInfo) throws SQLException, SQLHandledException {
        DataSession session = env.getSession();
        if (action.uses(businessLogics.LM.headers.property)) {
            CallHTTPAction.writePropertyValues(session, env, businessLogics.LM.headers, request.headerNames, request.headerValues);
        }
        if (action.uses(businessLogics.LM.cookies.property)) {
            CallHTTPAction.writePropertyValues(session, env, businessLogics.LM.cookies, request.cookieNames, request.cookieValues);
        }
        if (action.uses(businessLogics.LM.query.property)) {
            businessLogics.LM.query.change(request.query, session);
        }
        if (action.uses(businessLogics.LM.params.property)) {
            CallHTTPAction.writePropertyValues(session, env, businessLogics.LM.params, CallHTTPAction.getParamsMap(request.params,
                    paramValue -> paramValue instanceof String,
                    (paramName, paramIndex) -> ListFact.toList(paramName, (Object) paramIndex),
                    param -> param.value));
        }
        if (action.uses(businessLogics.LM.fileParams.property)) {
            CallHTTPAction.writePropertyValues(session, env, businessLogics.LM.fileParams, CallHTTPAction.getParamsMap(request.params,
                    paramValue -> paramValue instanceof FileData,
                    (paramName, paramIndex) -> ListFact.toList(paramName, (Object) paramIndex),
                    param -> ExternalRequest.getNamedFile((FileData) param.value, param.fileName)));
        }
        if (action.uses(businessLogics.LM.actionPathInfo.property)) {
            businessLogics.LM.actionPathInfo.change(actionPathInfo, session);
        }
        if (action.uses(businessLogics.LM.contentType.property)) {
            businessLogics.LM.contentType.change(request.contentType, session);
        }
        if (action.uses(businessLogics.LM.body.property)) {
            byte[] body = request.body;
            businessLogics.LM.body.change(body != null ? new RawFileData(body) : null, session);
        }
        if (action.uses(businessLogics.LM.appHost.property)) {
            businessLogics.LM.appHost.change(request.appHost, session);
        }
        if (action.uses(businessLogics.LM.appPort.property)) {
            businessLogics.LM.appPort.change(request.appPort, session);
        }
        if (action.uses(businessLogics.LM.exportName.property)) {
            businessLogics.LM.exportName.change(request.exportName, session);
        }
        if (action.uses(businessLogics.LM.scheme.property)) {
            businessLogics.LM.scheme.change(request.scheme, session);
        }
        if (action.uses(businessLogics.LM.method.property)) {
            businessLogics.LM.method.change(request.method, session);
        }
        if (action.uses(businessLogics.LM.webHost.property)) {
            businessLogics.LM.webHost.change(request.webHost, session);
        }
        if (action.uses(businessLogics.LM.webPort.property)) {
            businessLogics.LM.webPort.change(request.webPort, session);
        }
        if (action.uses(businessLogics.LM.contextPath.property)) {
            businessLogics.LM.contextPath.change(request.contextPath, session);
        }
        if (action.uses(businessLogics.LM.servletPath.property)) {
            businessLogics.LM.servletPath.change(request.servletPath, session);
        }
        if (action.uses(businessLogics.LM.pathInfo.property)) {
            businessLogics.LM.pathInfo.change(request.pathInfo, session);
        }
    }

    // Parameterized, as the gate is (checkAPIAccess), so that another request context - a form, for a controller's call
    // that answers as an MCP tool does - answers as /exec /eval do instead of duplicating it: env is the session the
    // action ran in
    public static ExternalResponse readResult(BusinessLogics businessLogics, ConnectionContext context, String returnMultiType, Action<?> action, ExecutionEnvironment env, String[] logMessages) throws SQLException, SQLHandledException {

        ImOrderMap<String, String> headers = CallHTTPAction.readPropertyValues(env, businessLogics.LM.headersTo).toOrderMap();
        String[] headerNames = headers.keyOrderSet().toArray(new String[headers.size()]);
        String[] headerValues = headers.valuesList().toArray(new String[headers.size()]);
        ImOrderMap<String, String> cookies = CallHTTPAction.readPropertyValues(env, businessLogics.LM.cookiesTo).toOrderMap();
        String[] cookieNames = cookies.keyOrderSet().toArray(new String[cookies.size()]);
        String[] cookieValues = cookies.valuesList().toArray(new String[cookies.size()]);

        Integer statusHttp = (Integer) businessLogics.LM.statusHttpTo.read(env);

        ExternalUtils.ResponseType responseType = ExternalUtils.getResponseType(returnMultiType, headerNames, headerValues);
        Charset charset = responseType.charset;

        List<ExternalRequest.Result> returns = new ArrayList<>();

        Result<SessionDataProperty> resultProp = new Result<>();
        Pair<String[], ObjectValue[]> result = readResult(action, env, businessLogics.LM, resultProp);
        for (int i = 0; i < result.second.length; i++)
            returns.add(formatReturnValue(result.second[i].getValue(), resultProp.result.getType(), charset, result.first[i], context));

        return new ResultExternalResponse(returns.toArray(new ExternalRequest.Result[0]), headerNames, headerValues, cookieNames, cookieValues, nvl(statusHttp, HttpServletResponse.SC_OK), logMessages);
    }

    private static ExternalRequest.Result formatReturnValue(Object returnValue, Type type, Charset charset, String paramName, ConnectionContext context) {
        // response requires filename if the file is returned
        return type.formatHTTP(returnValue, charset, true).convertFileValue(paramName, value -> FormChanges.convertFileValue(value, context));
    }

    protected abstract ExecSession getExecSession() throws SQLException, SQLHandledException;

    private ExternalResponse logFromExternalSystemRequest(Callable<ExternalResponse> responseCallable, boolean exec, String action, ExternalRequest request) {
        RequestLog.Builder logBuilder = null;

        if (Settings.get().isLogFromExternalSystemRequests())
            logBuilder = new RequestLog.Builder().requestQuery(request.getRequestQuery()).method(request.method);

        boolean detailLog = Settings.get().isLogFromExternalSystemRequestsDetail();
        if (detailLog && logBuilder != null)
            logBuilder.logInfo(logInfo)
                    .extraValue("\t" + (exec ? "ACTION" : "SCRIPT") + ":\n\t\t " + action)
                    .requestHeaders(BaseUtils.toStringMap(request.headerNames, request.headerValues))
                    .requestCookies(BaseUtils.toStringMap(request.cookieNames, request.cookieValues))
                    .requestBody(request.body != null ? new String(request.body, ExternalUtils.getLoggingCharsetFromContentType(request.contentType)) : null);

        boolean successfulResponse = false;
        try {
            ExternalResponse execResult = responseCallable.call();

            successfulResponse = successfulResponse(execResult.getStatusHttp());

            if (logBuilder != null) {
                ExternalUtils.ExternalResponse externalResponse = ExternalUtils.getExternalResponse(execResult, request.returnMultiType, value -> logicsInstance.getRmiManager().convertFileValue(request, value));

                if(externalResponse instanceof ExternalUtils.ResultExternalResponse) {
                    ExternalUtils.ResultExternalResponse result = (ExternalUtils.ResultExternalResponse) externalResponse;

                    logBuilder.responseStatus(String.valueOf(result.statusHttp));
                    if (detailLog)
                        logBuilder.responseHeaders(BaseUtils.toStringMap(result.headerNames, result.headerValues))
                                .responseCookies(BaseUtils.toStringMap(result.cookieNames, result.cookieValues))
                                .responseExtraValue("\tOBJECTS:\n\t\t" + result.response);
                }
            }
            return execResult;
        } catch (Throwable t) {
            if (logBuilder != null)
                logBuilder.errorMessage(t.getMessage());

            throw Throwables.propagate(t);
        } finally {
            logExternalSystemRequest(ServerLoggers.httpFromExternalSystemRequestsLogger, logBuilder, successfulResponse);
        }
    }

    public class ExecSession implements AutoCloseable {

        public DataSession dataSession;

        public ExecSession(DataSession dataSession) {
           this.dataSession = dataSession;
        }

        public void close() throws SQLException {
        }
    }

    public static boolean successfulResponse(int responseStatusCode) {
        return responseStatusCode >= 200 && responseStatusCode < 300;
    }

    public static void logExternalSystemRequest (Logger logger, RequestLog.Builder logBuilder, boolean successfulResponse) {
        if (logBuilder != null) {
            String message = logBuilder.build().toString();
            if (successfulResponse)
                logger.info(message);
            else
                logger.error(message);
        }
    }

}
