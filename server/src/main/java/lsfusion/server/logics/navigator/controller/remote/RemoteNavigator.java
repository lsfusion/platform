package lsfusion.server.logics.navigator.controller.remote;

import lsfusion.server.logics.form.interactive.action.async.AsyncEventExec;
import com.google.common.base.Throwables;
import lsfusion.base.Pair;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.heavy.weak.WeakIdentityHashMap;
import lsfusion.base.col.heavy.weak.WeakIdentityHashSet;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MExclSet;
import lsfusion.base.lambda.set.FullFunctionSet;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.MessageClientAction;
import lsfusion.interop.action.ProcessNavigatorChangesClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.base.exception.RemoteMessageException;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.ClientType;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.form.remote.RemoteFormInterface;
import lsfusion.interop.form.remote.serialization.SerializationUtil;
import lsfusion.interop.navigator.ClientInfo;
import lsfusion.interop.navigator.NavigatorInfo;
import lsfusion.interop.navigator.NavigatorScheduler;
import lsfusion.interop.navigator.remote.RemoteNavigatorInterface;
import lsfusion.server.base.caches.IdentityInstanceLazy;
import lsfusion.server.base.controller.context.Context;
import lsfusion.server.base.controller.remote.context.RemoteContextAspect;
import lsfusion.server.base.controller.stack.StackMessage;
import lsfusion.server.base.controller.stack.ThisMessage;
import lsfusion.server.base.controller.thread.AssertSynchronized;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.query.build.QueryBuilder;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.action.LA;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.flow.LSFStatusException;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.logics.classes.data.time.DateTimeClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.form.interactive.action.async.PushAsyncInput;
import lsfusion.server.logics.form.interactive.action.async.PushAsyncResult;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapEventExec;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapInput;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapInputListAction;
import lsfusion.server.logics.form.interactive.action.input.InputResult;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.listener.CustomClassListener;
import lsfusion.server.logics.form.interactive.listener.FocusListener;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.navigator.*;
import lsfusion.server.logics.navigator.changed.NavigatorChanges;
import lsfusion.server.logics.navigator.controller.context.RemoteNavigatorContext;
import lsfusion.server.logics.navigator.controller.env.*;
import lsfusion.server.logics.navigator.controller.manager.NavigatorsManager;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.navigator.window.FormsWindow;
import lsfusion.server.logics.navigator.window.NavigatorWindow;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.controller.remote.RemoteConnection;
import lsfusion.server.physics.admin.log.RemoteLoggerAspect;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;
import org.apache.log4j.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.rmi.RemoteException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static lsfusion.base.ApiResourceBundle.getString;
import static lsfusion.base.BaseUtils.nvl;
import static lsfusion.base.DateConverter.sqlTimestampToLocalDateTime;

// it would be better if there was NavigatorInstance (just like FormInstance and LogicsInstance), but for now will leave it this way
public class RemoteNavigator extends RemoteConnection implements RemoteNavigatorInterface, FocusListener, CustomClassListener, RemoteFormListener, ChangesObject {
    protected final static Logger logger = ServerLoggers.systemLogger;

    private static NotificationsMap notificationsMap = new NotificationsMap();

    private final NavigatorsManager navigatorManager;

    private String currentForm;

    private boolean useBootstrap;
    private boolean contentWordWrap;
    private boolean highlightDuplicateValue;
    private boolean isNative;
    private boolean isMobile;

    private DataObject connection;

    // what a customization that was not taken failed with, until the user is told : the requests of a navigator run at
    // once, and one of them tells. It is set as the super constructor initializes the connection's context, so it has no
    // initializer, which would run after that
    private AtomicReference<String> customizeError;

    private ClientCallBackController client;
    
    private final WeakIdentityHashSet<RemoteForm> forms = new WeakIdentityHashSet<>();

    private static final List<Pair<DataObject, String>> recentlyOpenForms = Collections.synchronizedList(new ArrayList<>());

    public String sessionId;

    // в настройку надо будет вынести : по группам, способ релевантности групп, какую релевантность отсекать
    public RemoteNavigator(int port, LogicsInstance logicsInstance, AuthenticationToken token, NavigatorInfo navigatorInfo, ExecutionStack stack) throws RemoteException, ClassNotFoundException, SQLException, InstantiationException, IllegalAccessException, SQLHandledException {
        super(port, "navigator", logicsInstance, token, navigatorInfo.session, stack);

        changesSync = new ChangesSync(dbManager, this);

        ServerLoggers.remoteLifeLog("NAVIGATOR OPEN : " + this);

        this.classCache = new ClassCache();

        remoteContext = new ConnectionContext(isUseBootstrap(), isContentWordWrap(), highlightDuplicateValue(), isNative());

        this.client = new ClientCallBackController(port, toString(), this::updateLastUsedTime);

        createPausablesExecutor();

        this.navigatorManager = logicsInstance.getNavigatorsManager();
        navigatorManager.navigatorCreated(stack, this, navigatorInfo);

        sessionId = navigatorInfo.session.externalRequest.sessionId;
    }

    protected Context createContext() {
        return new RemoteNavigatorContext(this);
    }

    private void initNavigatorUserContext(DataSession session) throws SQLException, SQLHandledException {
        useBootstrap = businessLogics.systemEventsLM.useBootstrap.read(session) != null;
        contentWordWrap = businessLogics.systemEventsLM.contentWordWrap.read(session) != null;
        highlightDuplicateValue = businessLogics.systemEventsLM.highlightDuplicateValue.read(session) != null;
    }

    @Override
    protected void customizeFailed(String error) {
        customizeError = new AtomicReference<>(error);
    }

    @Override
    public void initConnectionContext(AuthenticationToken token, ConnectionInfo connectionInfo, ExecutionStack stack) throws SQLException, SQLHandledException {
        super.initConnectionContext(token, connectionInfo, stack);

        try(DataSession session = createSession()) {
            initNavigatorUserContext(session);
        }
    }

    public void logClientException(String hostname, Throwable t) {
        boolean web = false;
        if (hostname == null) { // считается, что Web
            web = true;
            hostname = ThreadLocalContext.get().getLogInfo().hostnameComputer + " - web";
        }
        
        try {
            businessLogics.systemEventsLM.logException(businessLogics, getStack(), t, this.user, hostname, true, web);
        } catch (SQLException | SQLHandledException e) {
            throw Throwables.propagate(e);
        }
    }

    @Aspect
    public static class RemoteNavigatorUsageAspect {
        @Around(RemoteContextAspect.allRemoteCalls)
        public Object executeRemoteMethod(ProceedingJoinPoint thisJoinPoint, RemoteNavigator target) throws Throwable {
            target.updateLastUsedTime();
            return thisJoinPoint.proceed();
        }
    }

    private volatile long lastUsedTime;

    public void updateLastUsedTime() {
        //забиваем на синхронизацию, потому что для времени использования совсем неактуально
        //пусть потоки меняют как хотят
        lastUsedTime = System.currentTimeMillis();
    }

    public boolean isUseBootstrap() {
        return useBootstrap;
    }

    public boolean isContentWordWrap() {
        return contentWordWrap;
    }

    @Override
    public boolean highlightDuplicateValue() {
        return highlightDuplicateValue;
    }

    public boolean isNative() {
        return isNative;
    }

    public boolean isMobile() {
        return isMobile;
    }

    public void refreshData() {
        refresh = true;
    }

    public long getLastUsedTime() {
        return lastUsedTime;
    }

    public Long getConnectionId() {
        return connection != null ? (Long) connection.object : null;
    }

    private static class WeakFormController implements FormController { // чтобы помочь сборщику мусора и устранить цикл
        WeakReference<RemoteNavigator> weakThis;

        private WeakFormController(RemoteNavigator navigator) {
            this.weakThis = new WeakReference<>(navigator);
        }

        @Override
        public void changeCurrentForm(String form) {
            RemoteNavigator remoteNavigator = weakThis.get();
            if(remoteNavigator !=null)
                remoteNavigator.currentForm = form;
        }

        public String getCurrentForm() {
            RemoteNavigator remoteNavigator = weakThis.get();
            return remoteNavigator == null ? null : remoteNavigator.currentForm;
        }

        @Override
        public String getActiveForm() {
            return null;
        }
    }

    private static class WeakChangesUserProvider extends ChangesController { // чтобы помочь сборщику мусора и устранить цикл
        WeakReference<ChangesSync> weakThis;

        private WeakChangesUserProvider(ChangesSync dbManager) {
            this.weakThis = new WeakReference<>(dbManager);
        }

        @Override
        public DBManager getDbManager() {
            ChangesSync changesSync = weakThis.get();
            if(changesSync != null)
                return changesSync.getDbManager();
            return null;
        }

        @Override
        public <T extends PropertyInterface> ObjectValue readLazyValue(Property<T> property, ImMap<T, ? extends ObjectValue> keys) throws SQLException, SQLHandledException {
            ChangesSync changesSync = weakThis.get();
            if(changesSync != null)
                return changesSync.readLazyValue(property, keys);
            return null;
        }

        public void regLocalChange(ImSet<Property> changes, DataSession session) {
            ChangesSync changesSync = weakThis.get();
            if(changesSync != null)
                changesSync.regLocalChange(changes, session);
        }

        public ImSet<Property> update(DataSession session, ChangesObject form) {
            ChangesSync changesSync = weakThis.get();
            if(changesSync != null)
                return changesSync.update(session, form);
            return SetFact.EMPTY();
        }

        public void registerForm(FormInstance form) {
            ChangesSync changesSync = weakThis.get();
            if(changesSync != null)
                changesSync.registerForm(form);
        }

        public void unregisterForm(FormInstance form) {
            ChangesSync changesSync = weakThis.get();
            if(changesSync != null)
                changesSync.unregisterForm(form);
        }
    }

    @Override
    protected FormController createFormController() {
        return new WeakFormController(this);
    }

    @Override
    protected ChangesController createChangesController() {
        return new WeakChangesUserProvider(changesSync);
    }

    @Override
    public ExecSession getExecSession() throws SQLException {
        return new ExecSession(createSession()) {
            @Override
            public void close() throws SQLException {
                dataSession.close();
            }
        };
    }


    public static void updateOpenFormCount(BusinessLogics businessLogics, DataSession session, ExecutionStack stack) {
        try {
            List<Pair<DataObject, String>> openForms;
            synchronized (recentlyOpenForms) {
                openForms = new ArrayList<>(recentlyOpenForms);
            }
            recentlyOpenForms.clear();

            for (Pair<DataObject, String> entry : openForms) {
                DataObject connection = entry.first;
                String canonicalName = entry.second;
                if (canonicalName == null) {
                    continue;
                }

                Long formId = (Long) businessLogics.reflectionLM.formByCanonicalName.read(
                        session,
                        new DataObject(canonicalName, businessLogics.reflectionLM.formCanonicalNameClass));

                if (formId == null) {
                    continue;
                }

                DataObject formObject = new DataObject(formId, businessLogics.reflectionLM.form);

                int count = 1 + nvl((Integer) businessLogics.systemEventsLM.connectionFormCount.read(session, connection, formObject), 0);
                businessLogics.systemEventsLM.connectionFormCount.change(count, session, connection, formObject);
            }
            session.applyException(businessLogics, stack);
        } catch (Exception e) {
            logger.error("UpdateOpenFormCount error: ", e);
        }
    }

    public static void updateUserLastActivity(BusinessLogics businessLogics, DataSession session, ExecutionStack stack) {
        try {

            Map<Long, LocalDateTime> connectionActivityMap = new HashMap<>(RemoteLoggerAspect.connectionActivityMap);
            RemoteLoggerAspect.connectionActivityMap.clear();

            for (Map.Entry<Long, LocalDateTime> connectionActivity : connectionActivityMap.entrySet()) {
                DataObject connection = session.getDataObject(businessLogics.systemEventsLM.connection, connectionActivity.getKey());
                businessLogics.systemEventsLM.lastActivity.change(connectionActivity.getValue(), session, connection);
            }
            session.applyException(businessLogics, stack);
        } catch (Exception e) {
            logger.error("UpdateUserLastActivity error: ", e);
        }
    }

    public static void updatePingInfo(BusinessLogics businessLogics, DataSession session, ExecutionStack stack) {
        try {
            Map<String, Map<Long, List<Long>>> pingInfoMap = new HashMap<>(RemoteLoggerAspect.pingInfoMap);
            RemoteLoggerAspect.pingInfoMap.clear();
            
            for (Map.Entry<String, Map<Long, List<Long>>> entry : pingInfoMap.entrySet()) {
                ObjectValue computerValue = businessLogics.authenticationLM.computerHostname.readClasses(session, new DataObject(entry.getKey()));
                if(computerValue instanceof DataObject) {
                    DataObject computerObject = (DataObject)computerValue;
                    for (Map.Entry<Long, List<Long>> pingEntry : entry.getValue().entrySet()) {
                        DataObject dateFrom = new DataObject(sqlTimestampToLocalDateTime(new Timestamp(pingEntry.getKey())), DateTimeClass.instance);
                        DataObject dateTo = new DataObject(sqlTimestampToLocalDateTime(new Timestamp(pingEntry.getValue().get(0))), DateTimeClass.instance);
                        businessLogics.systemEventsLM.pingComputerDateTimeFromDateTimeTo.change(pingEntry.getValue().get(1).intValue(), session, computerObject, dateFrom, dateTo);
                        if (pingEntry.getValue().size() >= 6) {
                            businessLogics.systemEventsLM.minTotalMemoryComputerDateTimeFromDateTimeTo.change(pingEntry.getValue().get(2).intValue(), session, computerObject, dateFrom, dateTo);
                            businessLogics.systemEventsLM.maxTotalMemoryComputerDateTimeFromDateTimeTo.change(pingEntry.getValue().get(3).intValue(), session, computerObject, dateFrom, dateTo);
                            businessLogics.systemEventsLM.minUsedMemoryComputerDateTimeFromDateTimeTo.change(pingEntry.getValue().get(4).intValue(), session, computerObject, dateFrom, dateTo);
                            businessLogics.systemEventsLM.maxUsedMemoryComputerDateTimeFromDateTimeTo.change(pingEntry.getValue().get(5).intValue(), session, computerObject, dateFrom, dateTo);
                        }
                    }
                }
            }
            session.applyException(businessLogics, stack);
        } catch (Exception e) {
            logger.error("UpdatePingInfo error: ", e);
        }
    }

    public void updateClientInfo(ClientInfo clientInfo) {
        try (DataSession session = createSession()) {
            businessLogics.systemEventsLM.screenWidthConnection.change(clientInfo.screenWidth, session, getConnection());
            businessLogics.systemEventsLM.screenHeightConnection.change(clientInfo.screenHeight, session, getConnection());
            businessLogics.systemEventsLM.scaleConnection.change(clientInfo.scale, session, getConnection());

            // the system color theme of the design environment: a client reports it as it starts, before it reads its
            // settings; the request for a web client's page gives only the one of the browser's load before, if any
            if(clientInfo.colorTheme != null) {
                DataObject designEnv = businessLogics.authenticationLM.storeNavigatorSettingsForComputer.read(session) != null ? computer : user;
                businessLogics.authenticationLM.clientColorTheme.change(businessLogics.authenticationLM.colorTheme.getDataObject(clientInfo.colorTheme.getSid()), session, designEnv);
            }

            if(clientInfo.initial) {
                businessLogics.systemEventsLM.initCurrentSize.execute(session, getStack());
            }

            ClientType clientType = clientInfo.clientType;
            assert clientType != ClientType.WEB_MOBILE;
            if (clientType == ClientType.WEB_DESKTOP) {
                if (businessLogics.systemEventsLM.isMobileModeConnection.read(session, getConnection()) != null)
                    clientType = ClientType.WEB_MOBILE;
            }
            businessLogics.systemEventsLM.clientTypeConnection.change(businessLogics.systemEventsLM.clientType.getObjectID(clientType.toString()), session, getConnection());
            this.isNative = clientType == ClientType.NATIVE_DESKTOP || clientType == ClientType.NATIVE_MOBILE;
            this.isMobile = clientType == ClientType.NATIVE_MOBILE || clientType == ClientType.WEB_MOBILE;
            // the connection context is created in the constructor, before the client reports its type
            if (remoteContext.isNative != isNative)
                remoteContext = new ConnectionContext(remoteContext.useBootstrap, remoteContext.contentWordWrap, remoteContext.highlightDuplicateValue, isNative);

            String result = session.applyMessage(businessLogics, getStack());
            if (result != null)
                throw new RemoteMessageException(result);
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    @Override
    public void updateServiceClientInfo(String subscription, String clientId) throws RemoteException {
        try (DataSession session = createSession()) {
            DataObject connection = getConnection();
            businessLogics.systemEventsLM.subscription.change(subscription, session, connection);
            businessLogics.systemEventsLM.clientId.change(clientId, session, connection);
            session.applyException(businessLogics, getStack());
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    @Override
    public Long getObject(CustomClass cls, FormEntity form, GroupObjectEntity groupObject) {
        return getCacheObject(cls, form, groupObject);
    }

    public void objectChanged(ConcreteCustomClass cls, FormEntity form, GroupObjectEntity groupObject, long objectID) {
        addCacheObject(cls, form, groupObject, objectID);
    }

    private ClassCache classCache;

    private Long getCacheObject(CustomClass cls, FormEntity form, GroupObjectEntity groupObject) {
        return classCache.getObject(cls, form, groupObject);
    }

    public void addCacheObject(ConcreteCustomClass cls, FormEntity form, GroupObjectEntity groupObject, long value) {
        classCache.put(cls, form, groupObject, value);
    }

    public DataObject getUser() {
        return user;
    }

    public DataObject getComputer() {
        return computer;
    }

    public DataObject getConnection() {
        return connection;
    }

    public void setConnection(DataObject connection) {
        this.connection = connection;
    }

    public ClientCallBackController getClientCallBack() throws RemoteException {
        return client;
    }

    /** Delivers an already-registered notification to this navigator's client with optional
     *  client-side scheduling: the client fires the notification after {@code delay} ms
     *  (and re-fires every {@code period} ms when non-null). Timing accuracy is best-effort —
     *  server has no scheduler involvement, the client's own scheduler drives the cadence.
     *  Silently no-ops when the navigator is closed — caller relies on the per-notification
     *  retention timeout (for one-shots) or accepts the bounded leak (for periodic, which is
     *  fire-and-forget by design) to drive cleanup if delivery never happens. */
    public void deliverNotification(int id, long delay, Long period) {
        if (isClosed())
            return;
        client.pushMessage(id, delay, period);
    }

    public static int pushGlobalNotification(Notification run) {
        return notificationsMap.putNotification(run);
    }

    public static <X extends PropertyInterface> ImList<AsyncMapInputListAction<X>> getGlobalNotificationInputActions(int idNotification) {
        Notification notification = notificationsMap.getNotification(idNotification);
        if(notification != null)
            return notification.getInputActions();
        return null;
    }

    // Drops every pending notification whose deadline elapsed and fires the
    // onExpire hook. Hook runs outside the lock — exact ordering doesn't
    // matter, treat it as a best-effort GC.
    public static void sweepStaleNotifications() {
        List<Notification> stale = notificationsMap.removeStale(System.currentTimeMillis());
        for (Notification n : stale) {
            try {
                n.onExpire();
            } catch (Throwable t) {
                logger.error("Notification onExpire error", t);
            }
        }
    }

    public boolean active = false;
    @Override
    public byte[] getNavigatorTree() {

        active = true;
        navigatorManager.navigatorInitialized(this);

        ImOrderMap<NavigatorElement, List<String>> elements = getNavigatorTreeObjects();

        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        DataOutputStream dataStream = new DataOutputStream(outStream);

        try {
            ImOrderSet<AbstractWindow> windows = getWindows().filterOrder(w -> w instanceof NavigatorWindow);
            dataStream.writeInt(windows.size());
            for(AbstractWindow window : windows) {
                window.serialize(dataStream);
            }

            dataStream.writeInt(elements.size());
            for (NavigatorElement element : elements.keyIt()) {
                element.serialize(getRemoteContext(), dataStream);
            }
            
            for (List<String> children : elements.valueIt()) {
                dataStream.writeInt(children.size());
                for (String child : children) {
                    dataStream.writeUTF(child);
                }
            }

            refreshData();
            dataStream.write(getNavigatorChangesByteArray());

            getNavigator().getEx(businessLogics.LM.baseWindows.log).serialize(dataStream);

            // every window that holds forms, System.forms among them rather than beside them - it is one of the kind,
            // and which one it is the clients read off its name, the way they already do for the navigator's own
            // windows. In declaration order, which is the order a client searches them in
            ImOrderSet<AbstractWindow> formsWindows = getWindows().filterOrder(w -> w instanceof FormsWindow);
            dataStream.writeInt(formsWindows.size());
            for (AbstractWindow window : formsWindows)
                window.serialize(dataStream);

            SerializationUtil.writeString(dataStream, getNavigator().getCustom());

            ImSet<NavigatorScheduler> navigatorSchedulers = getNavigator().getSchedulers().keys();
            dataStream.writeInt(navigatorSchedulers.size());
            for(NavigatorScheduler navigatorScheduler : navigatorSchedulers) {
                navigatorScheduler.serialize(dataStream);
            }

        } catch (IOException e) {
            Throwables.propagate(e);
        }

        return outStream.toByteArray();
    }

    @Override
    public void deactivateAndCloseLater(boolean confirmedClient) {
        active = false;
        super.deactivateAndCloseLater(confirmedClient);
    }

    private ImOrderSet<AbstractWindow> getWindows() {
        return getNavigator().getWindows();
    }

    @Override
    protected boolean synchronizeRequests() {
        return false;
    }

    @Override
    public ServerResponse voidNavigatorAction(long requestIndex, long lastReceivedRequestIndex, final long waitRequestIndex) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> waitRecentResults(waitRequestIndex));
    }

    private void evaluateRun(String script) throws SQLException, SQLHandledException {
        try (DataSession session = createSession()) {
            Pair<LA, ExecutionStack> run = businessLogics.LM.evaluateRun(script, getCustomizeLM(), false, RemoteNavigator::refuseFormAPI, getStack());
            if (run.first != null) {
                run.first.execute(session, run.second);
            }
        }
    }

    @Override
    public ServerResponse executeNavigatorAction(long requestIndex, long lastReceivedRequestIndex, final String actionSID, final int type, byte[] pushAsyncResult) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            if (type == 2) {
                //временно, так как иначе все контроллеры идут от верхней сессии, в частности, currentUser получается чужой
                try(DataSession session = createSession()) {
                    runNotification(session, stack, actionSID);
                }
            } else {
                try (DataSession session = createSession()) {
                    runAction(session, actionSID, pushAsyncResult, stack);
                }
            }
        });
    }

    @Override
    public ServerResponse executeNavigatorSchedulerAction(long requestIndex, long lastReceivedRequestIndex, NavigatorScheduler navigatorScheduler) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            // every action scheduled with this period, in a session of its own, as a period of its own would run it
            for (LA action : getNavigator().getSchedulers().get(navigatorScheduler)) {
                try (DataSession session = createSession()) {
                    action.execute(session, getStack());
                }
            }
        });
    }

    @Override
    public byte[] getAsyncValues(String value, int asyncIndex) throws RemoteException {
        return executeAsyncValues(-1, 0, value, asyncIndex,
                (actualValue, optimistic, optimisticRun) -> FormInstance.getInputAsyncValues(actualValue, Settings.get().getAsyncValuesNeededCount(), optimisticRun, getStack(), null));
    }

    @Override
    protected ServerResponse prepareResponse(long requestIndex, List<ClientAction> pendingActions, ExecutionStack stack, boolean forceLocalEvents, boolean paused) {
        // the last of those running at once brings the changes: one that waits for the user may do so for as long as a form
        // it opened is open, and brings what is changed by then once it goes on
        if (!paused && getRunningInvocationsCount() <= 1)
            pendingActions.add(0, getNavigatorChangesAction());

        // the code is read as the connection is initialized, when there is no answer to put a message into yet. An answer
        // that pauses ends with the action the server waits for the result of - the client sends back only the last
        // action's -, so the message waits for one that does not, as the navigator's changes do
        String error = !paused && customizeError != null ? customizeError.getAndSet(null) : null;
        if (error != null)
            pendingActions.add(new MessageClientAction(ThreadLocalContext.localize("{logics.customize.error}") + "\n" + error, ThreadLocalContext.localize("{logics.customize}")));

        ServerResponse result = new ServerResponse(requestIndex, pendingActions.toArray(new ClientAction[pendingActions.size()]), paused);
        pendingActions.clear();
        return result;
    }

    @NotNull
    public ProcessNavigatorChangesClientAction getNavigatorChangesAction() {
        byte[] navigatorChanges = getNavigatorChangesByteArray();
        return new ProcessNavigatorChangesClientAction(navigatorChanges);
    }

    public byte[] getNavigatorChangesByteArray() {
        try {
            NavigatorChanges navigatorChanges = getChanges();
            return navigatorChanges.serialize(getRemoteContext());
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    @IdentityInstanceLazy
    private ImSet<PropertyNavigator> getPropertyNavigators() {
        MExclSet<PropertyNavigator> mResult = SetFact.mExclSet();
        for(NavigatorElement navigatorElement : getNavigatorTreeObjects().keyIt()) {
            if(navigatorElement.getPropertyImage() != null)
                mResult.exclAdd(new ImageElementNavigator(navigatorElement.getPropertyImage(), navigatorElement));
            if(navigatorElement.getHeaderProperty() != null)
                mResult.exclAdd(new CaptionElementNavigator(navigatorElement.getHeaderProperty(), navigatorElement));
            if(navigatorElement.getShowIfProperty() != null)
                mResult.exclAdd(new ShowIfElementNavigator(navigatorElement.getShowIfProperty(), navigatorElement));
            if(navigatorElement.getPropertyElementClass() != null)
                mResult.exclAdd(new ClassElementNavigator(navigatorElement.getPropertyElementClass(), navigatorElement));
        }
        for(AbstractWindow window : getWindows()) {
            if(window.propertyElementClass != null)
                mResult.exclAdd(new ClassWindowNavigator(window.propertyElementClass, window));
            if(window.getPropertyCustom() != null)
                mResult.exclAdd(new CustomWindowNavigator(window.getPropertyCustom(), window));
        }
        return mResult.immutable();
    }

    public boolean refresh;
    @StackMessage("{message.form.end.apply}")
    @ThisMessage
    @AssertSynchronized
    public NavigatorChanges getChanges() throws SQLException, SQLHandledException {

        ImMap<PropertyNavigator, Object> changes = MapFact.EMPTY();

        FunctionSet<Property> changedProps = refresh ? FullFunctionSet.instance() : changesSync.update(null, this);
        if (!changedProps.isEmpty()) { // optimization
            DataSession session = null;
            try {
                // iterating through all used "dynamic" props - check changes (depends on)
                // propertyCaption / propertyImage just like in ContainerView

                // abstract / interop classes : just like PropertyReaderInstance
                // PropertyNavigator, ClientPropertyNavigator, GPropertyNavigator

                // concrete classes
                // (abs ElementPropertyNavigator - with element id) ElementCaptionNavigator (+ string), ElementImageNavigator ( + AppImage ???, or the same that is used in ActionRenderer), later WindowCustomNavigator (window id + string source)
                // on client update caption, image, window custom


                QueryBuilder<Object, PropertyNavigator> query = new QueryBuilder<Object, PropertyNavigator>(MapFact.EMPTYREV());
                for (PropertyNavigator propertyNavigator : getPropertyNavigators()) {
                    Property property = propertyNavigator.getProperty();
                    if (Property.depends(property, changedProps)) {
                        if (session == null)
                            session = createSession();
                        query.addProperty(propertyNavigator, property.getExpr(MapFact.EMPTY(), session.getModifier()));
                    }
                }

                if (session != null)
                    changes = query.execute(session).singleValue();

            } finally {
                if(session != null)
                    session.close();
            }
        }
        refresh = false;
        return new NavigatorChanges(changes);
    }

    private volatile ConnectionContext remoteContext;
    public ConnectionContext getRemoteContext() {
        return remoteContext;
    }

    @Override
    public Pair<RemoteFormInterface, String> createFormExternal(String json) {
        refuseFormAPI();

        JSONObject jsonObject = new JSONObject(json);
        String name = jsonObject.optString("name");
        String script = "";
        if (name.isEmpty()) {
            name = "external";
            script += "FORM " + name + " " + jsonObject.optString("script") + ";" + '\n';
        }
        script += "run() { SHOW " + name + "; }";

        RemoteForm<?> remoteForm;

        RemoteNavigatorContext navigatorContext = (RemoteNavigatorContext) this.context;
        navigatorContext.pushGetForm();
        try {
            evaluateRun(script);
        } catch (Throwable t) {
            navigatorContext.popGetForm();
            throw Throwables.propagate(t);
        } finally {
            remoteForm = navigatorContext.popGetForm();
        }

        return remoteForm.getFormExternal(getStack());
    }

    private void runNotification(ExecutionEnvironment env, ExecutionStack stack, String actionSID) {
        int idNotification;
        String result = null;
        try {
            int resultIndex = actionSID.indexOf(";");
            if(resultIndex >= 0) { // should match FormsController.executeNotificationAction
                result = actionSID.substring(resultIndex + 1);
                actionSID = actionSID.substring(0, resultIndex);
            }
            idNotification = Integer.parseInt(actionSID);
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
        try {
            // Atomic claim BEFORE side effects: one-shot removed from map, periodic kept with
            // refreshed lease. Single synchronized call so concurrent sweep can't snatch the
            // entry mid-claim. Null → entry already gone (swept / duplicate fire), or for a client
            // of another user → silent skip.
            Notification notification = notificationsMap.claimNotification(idNotification, this);
            if (notification == null) {
                return;
            }
            try {
                try(DataSession session = createSession()) {
                    businessLogics.authenticationLM.deliveredNotificationAction.execute(session, stack, user);
                    session.applyException(businessLogics, stack);
                }
            } finally {
                // Always fire the claimed notification — even if delivery
                // logging threw — so the source future settles, threadStack
                // releases, and any WAIT joiner unblocks. Without this finally
                // the SQLException catch below would swallow the error and
                // leave done unsettled forever.
                Integer contextAction = null;
                if(result != null) {
                    ImList<AsyncMapInputListAction<PropertyInterface>> inputActions = notification.getInputActions();
                    if (inputActions != null)
                        for (int i = 0, size = inputActions.size(); i < size; i++)
                            if(inputActions.get(i).id.equals(result)) {
                                contextAction = i;
                                break;
                            }
                }
                notification.run(env, stack, new PushAsyncInput(InputResult.singleValue(result, StringClass.text, contextAction)));
            }
        } catch (SQLException | SQLHandledException e) {
            ServerLoggers.systemLogger.error("DeliveredNotificationAction failed: ", e);
        }
    }

    private void runAction(DataSession session, String canonicalName, byte[] pushAsyncResult, ExecutionStack stack) throws SQLException, SQLHandledException {
        final NavigatorElement element = getNavigator().getElement(canonicalName);

        if (!(element instanceof NavigatorAction)) {
            throw new RuntimeException(ThreadLocalContext.localize("{form.navigator.action.not.found}"));
        }

        if (!securityPolicy.checkNavigatorPermission(element)) {
            throw new RuntimeException(ThreadLocalContext.localize("{form.navigator.not.enough.permissions}"));
        }

        final Action<?> action = ((NavigatorAction) element).getAction();
        PushAsyncResult asyncResult = AsyncEventExec.deserializePush(pushAsyncResult,
                () -> Action.getAsyncExec(action.getAsyncEventExec(false), getRemoteContext()));
        action.execute(MapFact.EMPTY(), session, stack, null, asyncResult);
    }

    @Override
    public void formCreated(RemoteForm form) {
        DataObject connection = getConnection();
        if (connection != null) {
            recentlyOpenForms.add(new Pair<>(connection, form.getCanonicalName()));
        }
        synchronized (forms) {
            forms.add(form);
        }
    }

    @Override
    public void formClosed(RemoteForm form) {
        synchronized (forms) {
            forms.remove(form);
        }
    }

    @Override
    public void executeNotificationAction(ExecutionEnvironment env, ExecutionStack stack, String notification) {
        try {
            runNotification(env, stack, notification);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // обмен изменениями между сессиями в рамках одного подключения
    private static class LastChanges {
        private long timeStamp;
        private WeakReference<DataSession> wLastSession;
        private long lastSessionTimeStamp; // assert < timeStamp

        private void regChange(long newStamp, DataSession newSession) {
            DataSession lastSession;
            if(wLastSession == null || (lastSession = wLastSession.get()) == null || newSession != lastSession) { // другая сессия
                wLastSession = new WeakReference<>(newSession);
                lastSessionTimeStamp = timeStamp;
            }
            timeStamp = newStamp;

            assert lastSessionTimeStamp < timeStamp;
        }

        public boolean isChanged(long prevStamp, DataSession session) {
            DataSession lastSession = wLastSession.get();
            if(lastSession != null && session == lastSession) { // эта сессия
                return lastSessionTimeStamp > prevStamp;
            }
            return timeStamp > prevStamp;
        }

    }

    @Override
    public DataSession getChangesSession() {
        return null;
    }

    // обмен изменениями между сессиями в рамках одного подключения
    private static class ChangesSync extends ChangesController {

        private DBManager dbManager;

        private final Map<Property, LastChanges> changes = MapFact.mAddRemoveMap();
        private final WeakIdentityHashMap<ChangesObject, Long> objectStamps = new WeakIdentityHashMap<>();
        private long minPrevUpdatedStamp = 0;
        private long currentStamp = 0;

        public ChangesSync(DBManager dbManager, RemoteNavigator navigator) {
            this.dbManager = dbManager;
            objectStamps.put(navigator, currentStamp);
        }

        public DBManager getDbManager() {
            return dbManager;
        }

        private void updateLastStamp(long prevStamp) {
            assert !objectStamps.isEmpty();
            if(minPrevUpdatedStamp >= prevStamp) {
                minPrevUpdatedStamp = currentStamp; // ищем новый stamp
                for(Pair<ChangesObject, Long> entry : objectStamps.entryIt())
                    if(entry.second < minPrevUpdatedStamp)
                        minPrevUpdatedStamp = entry.second;

                // удаляем все меньше minStamp
                changes.entrySet().removeIf(entry -> entry.getValue().timeStamp <= minPrevUpdatedStamp);
            }
        }

        public synchronized void regLocalChange(ImSet<Property> updateChanges, DataSession session) {
            currentStamp++;

            for(Property change : updateChanges) {
                LastChanges last = changes.get(change);
                if(last == null) {
                    last = new LastChanges();
                    changes.put(change, last);
                }
                last.regChange(currentStamp, session);
            }
        }

        public synchronized ImSet<Property> update(DataSession session, ChangesObject object) {
            assert session == object.getChangesSession();

            Long lPrevStamp = objectStamps.get(object);
            assert lPrevStamp != null;
            if(lPrevStamp == null) // just in case
                return SetFact.EMPTY();
            long prevStamp = lPrevStamp;

            if(prevStamp == currentStamp) // если не было никаких изменений
                return SetFact.EMPTY();

            MExclSet<Property> mProps = SetFact.mExclSet();
            for(Map.Entry<Property, LastChanges> change : changes.entrySet()) {
                if(change.getValue().isChanged(prevStamp, session))
                    mProps.exclAdd(change.getKey());
            }
            objectStamps.put(object, currentStamp);
            updateLastStamp(prevStamp);
            return mProps.immutable();
        }

        public synchronized void registerForm(FormInstance form) {
            objectStamps.put(form, currentStamp);
        }

        public synchronized void unregisterForm(FormInstance form) {
            objectStamps.remove(form);
        }
    }

    public static abstract class Notification {
        /** Sliding retention deadline; once it elapses sweepStaleNotifications drops the entry
         *  and calls onExpire. For one-shot dispatches it's fixed at construction; for periodic
         *  it's refreshed on each fire via {@link #refreshLease()} so an actively-firing schedule
         *  isn't swept, while a stalled client (tab closed / crash / network drop) lets it expire
         *  within {@code retention + extraRetentionMs} of the last fire — no per-navigator /
         *  per-form ownership tracking needed. Every notification is bounded by construction. */
        private volatile long deadline;
        /** When true, the entry stays in the notification map after each fire so the
         *  client-driven periodic scheduler can fire it repeatedly. */
        final boolean periodic;
        private final long extraRetentionMs;

        public Notification() {
            this(false, 0L);
        }

        /** {@code periodic} keeps the entry in the map across fires (callers should call
         *  {@link #refreshLease()} on each fire to extend the deadline). {@code extraRetentionMs}
         *  is added to the standard retention — callers pass the expected client-side cadence
         *  ({@code DELAY} for one-shot; {@code PERIOD} for periodic) so the entry isn't swept
         *  before the next expected fire. */
        public Notification(boolean periodic, long extraRetentionMs) {
            this.periodic = periodic;
            this.extraRetentionMs = extraRetentionMs;
            this.deadline = computeDeadline();
        }

        private long computeDeadline() {
            return System.currentTimeMillis() + Settings.get().getNotificationCleanupPeriod() * 1000L + extraRetentionMs;
        }

        /** Slide the retention deadline forward — call on each periodic fire so an
         *  actively-firing schedule isn't expired by the sweep. */
        void refreshLease() {
            deadline = computeDeadline();
        }

        /** Hook fired by sweep when retention elapses without delivery.
         *  Default is no-op (entry just disappears from the map); subclasses
         *  override when they need to settle a completion future, log, etc. */
        protected void onExpire() {
        }

        public <X extends PropertyInterface> ImList<AsyncMapInputListAction<X>> getInputActions() {
            AsyncMapEventExec<X> asyncEventExec = (AsyncMapEventExec<X>) getAction().getAsyncEventExec(true);
            if(asyncEventExec instanceof AsyncMapInput)
                return ((AsyncMapInput<X>) asyncEventExec).actions;
            return null;
        }

        /** Whether the client of the navigator, given the id, can claim the notification. */
        protected boolean isFor(RemoteNavigator navigator) {
            return true;
        }

        public abstract void run(ExecutionEnvironment env, ExecutionStack stack, PushAsyncResult result);

        protected abstract Action<?> getAction();
    }
    private static class NotificationsMap {
        private Map<Integer, Notification> notificationsMap = new HashMap<>();
        private final SecureRandom random = new SecureRandom();

        // an id may be all a client needs to claim a notification, so it tells nothing about the others. It stays positive,
        // and the service worker takes 0 for no id
        private synchronized int putNotification(Notification value) {
            int id;
            do {
                id = random.nextInt(Integer.MAX_VALUE) + 1;
            } while (notificationsMap.putIfAbsent(id, value) != null);
            return id;
        }

        private synchronized Notification getNotification(int key) {
            return notificationsMap.get(key);
        }

        // Atomic claim for one-shot, sliding-lease refresh for periodic. Single synchronized
        // call so a concurrent sweep can't snatch the entry between get and remove.
        private synchronized Notification claimNotification(int key, RemoteNavigator navigator) {
            Notification n = notificationsMap.get(key);
            if (n == null) return null;
            if (!n.isFor(navigator)) {
                logger.info("Notification " + key + " is not run: the client is not of the user of the API call it is made by");
                return null;
            }
            if (n.periodic) {
                n.refreshLease();
            } else {
                notificationsMap.remove(key);
            }
            return n;
        }

        private synchronized List<Notification> removeStale(long nowMs) {
            List<Notification> stale = new ArrayList<>();
            Iterator<Map.Entry<Integer, Notification>> it = notificationsMap.entrySet().iterator();
            while (it.hasNext()) {
                Notification n = it.next().getValue();
                if (n.deadline <= nowMs) {
                    stale.add(n);
                    it.remove();
                }
            }
            return stale;
        }
    }

    private final ChangesSync changesSync;

    @Override
    protected String notSafeToString() {
        return "RN[clientAddress: " + logInfo.remoteAddress + "," + user + "," + System.identityHashCode(this) + "," + sql + "]";
    }

    @Override
    public Set<Thread> getAllContextThreads() {
        synchronized (forms) {
            Set<Thread> threads = new HashSet<>();
            for(RemoteForm form : forms)
                threads.addAll(form.getContextThreads());
            return threads;
        }
    }

    // the Form API is deprecated and closed for now, its code kept : the web server answers /form itself, and the calls
    // it made are refused here, for any rmi client
    public static void refuseFormAPI() {
        throw new LSFStatusException("The Form API is disabled", 403);
    }

    public static void checkEnableUI(AuthenticationToken token) {
        byte enableUI = Settings.get().getEnableUI();
        if(enableUI == 0)
            throw new RuntimeException("Ui is disabled. It can be enabled by using setting enableUI.");

        RemoteConnection.checkAnonymous(true, token, enableUI);
    }

    // the navigator is the UI's, so an action of the API is let in to whom the UI lets in : the UI's guest (anonymous at
    // enableUI = 2) runs it - the clients' own calls, its start first - as a logged-in user does; the rest as the API lets it
    @Override
    protected void controllerGate(boolean apiAnnotation) {
        if(!(apiAnnotation && token.isAnonymous() && Settings.get().getEnableUI() == 2))
            super.controllerGate(apiAnnotation);
    }

    @Override
    protected void onDeactivate() {
        super.onDeactivate(); // сначала очищаем свои процессы, потом процессы форм (так как свои процессы могут создавать формы)

        Set<RemoteForm> proceededForms = new HashSet<>();
        while(true) { // нужны в том числе закрывающиеся формы, чтобы гарантировать, что все формы закроются до закрытия соединения
            Set<RemoteForm> formsSnap = new HashSet<>();
            synchronized (forms) {
                for(RemoteForm form : forms)
                    if(form != null && proceededForms.add(form))
                        formsSnap.add(form);
                if(formsSnap.isEmpty())
                    break; // считаем что когда навигатор закрывается новые создаваться не могут
            }
            for(RemoteForm form : formsSnap)
                form.deactivate();
        }
    }

    @Override
    protected void onClose() {
        while(true) { // нужны в том числе закрывающиеся формы, чтобы гарантировать, что все формы закроются до закрытия соединения
            Set<RemoteForm> formsSnap;
            synchronized (forms) {
                formsSnap = forms.copy();
                if(formsSnap.isEmpty())
                    break; // считаем что когда навигатор закрывается новые создаваться не могут
            }
            for(RemoteForm form : formsSnap)
                if(form != null)
                    form.explicitClose();
        }

        navigatorManager.navigatorClosed(this, getStack(), getConnection());

        super.onClose();
    }

    @Override
    public Object getProfiledObject() {
        return "n";
    }
}
