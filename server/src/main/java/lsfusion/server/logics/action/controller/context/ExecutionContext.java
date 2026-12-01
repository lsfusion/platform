package lsfusion.server.logics.action.controller.context;

import lsfusion.interop.form.FormActivateType;
import com.google.common.base.Throwables;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.lambda.EConsumer;
import lsfusion.base.lambda.Processor;
import lsfusion.base.lambda.set.FullFunctionSet;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.MessageClientType;
import lsfusion.interop.form.ModalityShowFormType;
import lsfusion.interop.form.ShowFormType;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.server.base.controller.remote.RmiManager;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.QueryEnvironment;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.sql.lambda.SQLCallable;
import lsfusion.server.data.sql.lambda.SQLRunnable;
import lsfusion.server.data.sql.syntax.SQLSyntax;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.action.controller.stack.EvalExecutionStack;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.controller.stack.SameThreadExecutionStack;
import lsfusion.server.logics.action.data.PropertyOrderSet;
import lsfusion.server.logics.action.flow.ScheduledFutureService;
import lsfusion.server.logics.action.implement.ActionValueImplement;
import lsfusion.server.logics.action.interactive.UserInteraction;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.action.session.action.NewSessionBody;
import lsfusion.server.logics.action.session.change.modifier.Modifier;
import lsfusion.server.logics.action.session.classes.change.ClassChange;
import lsfusion.server.logics.action.session.classes.change.UpdateCurrentClasses;
import lsfusion.server.logics.action.session.classes.change.UpdateCurrentClassesSession;
import lsfusion.server.logics.action.session.controller.init.SessionCreator;
import lsfusion.server.logics.action.session.table.SinglePropertyTableUsage;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.ConcreteObjectClass;
import lsfusion.server.logics.controller.manager.RestartManager;
import lsfusion.server.logics.form.interactive.ManageSessionType;
import lsfusion.server.logics.form.interactive.action.FormOptions;
import lsfusion.server.logics.form.interactive.action.async.*;
import lsfusion.server.logics.form.interactive.action.input.*;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.instance.FormEnvironment;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.CustomObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyObjectInterfaceInstance;
import lsfusion.server.logics.form.interactive.listener.CustomClassListener;
import lsfusion.server.logics.form.open.interactive.ContainerShowFormType;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.navigator.controller.manager.NavigatorsManager;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.server.logics.property.implement.PropertyInterfaceImplement;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.admin.authentication.security.controller.manager.SecurityManager;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Stack;

import static lsfusion.server.base.controller.thread.ThreadLocalContext.localize;

public class ExecutionContext<P extends PropertyInterface> implements UserInteraction, SessionCreator {
    private ImMap<P, ? extends ObjectValue> keys;
    private Stack<UpdateCurrentClasses> updateClasses;
    public void pushUpdate(UpdateCurrentClasses push) {
        if(updateClasses == null)
            updateClasses = new Stack<>();
        updateClasses.push(push);
    }
    public void popUpdate() {
        updateClasses.pop();
    }

    public final ExecutionStack stack;

    private class ContextStack extends SameThreadExecutionStack {

        public ContextStack(ExecutionStack upStack) {
            super(upStack);
        }

        @Override
        protected DataSession getSession() {
            return env.getSession();
        }

        public ImMap<String, String> getAllParamsWithClassesInStack() {
            ImMap<String, String> result = MapFact.EMPTY();

            if(paramsToFQN != null) {
                result = paramsToFQN.addExcl(result);
            }

            if(newDebugStack)
                return result;

            return result.addExcl(super.getAllParamsWithClassesInStack());
        }

        public ImMap<String, ObjectValue> getAllParamsWithValuesInStack() {
            ImMap<String, ObjectValue> result = MapFact.EMPTY();

            if(paramsToInterfaces != null) {
                result = paramsToInterfaces.mapValues(ExecutionContext.this::getKeyValue).addExcl(result);
            }

            if(newDebugStack)
                return result;

            return result.addExcl(super.getAllParamsWithValuesInStack());
        }

        public ImSet<Pair<LP, LogicsModule.LocalPropertyData>> getAllLocalsInStack() {
            ImSet<Pair<LP, LogicsModule.LocalPropertyData>> result = SetFact.EMPTY();

            if(locals != null)
                result = result.addExcl(locals);

            if(newDebugStack)
                return result;

            return result.addExcl(super.getAllLocalsInStack());
        }

        public boolean hasNewDebugStack() {
            if(newDebugStack)
                return true;
            return super.hasNewDebugStack();
        }

        public Processor<ImMap<String, ObjectValue>> getWatcher() {
            if(watcher != null)
                return watcher;
            return super.getWatcher();
        }

        public void updateCurrentClasses(UpdateCurrentClassesSession session) throws SQLException, SQLHandledException {
            final ImMap<P, ? extends ObjectValue> prevKeys = keys;
            keys = session.updateCurrentClasses(keys);
            session.addRollbackInfo(() -> keys = prevKeys);

            if(updateClasses!=null) {
                for(UpdateCurrentClasses update : updateClasses)
                    update.updateCurrentClasses(session);
            }
            super.updateCurrentClasses(session);
        }

        @Override
        public void dropPushAsyncResult() {
            pushedAsyncResult = null;
            super.dropPushAsyncResult();
        }
    }

    private PushAsyncResult pushedAsyncResult;

    private PushAsyncResult dropPushedAsyncResult(boolean drop) {
        PushAsyncResult pushedAsyncResult = this.pushedAsyncResult;
        if(drop)
            stack.dropPushAsyncResult();
        return pushedAsyncResult;
    }

    public final boolean hasMoreSessionUsages;
    
    private final ExecutionEnvironment env;

    private final ScheduledFutureService scheduledService;

    private final ConnectionService connectionService;

    private final FormEnvironment<P> form;

    // debug info 
    private ImRevMap<String, P> paramsToInterfaces;
    private ImMap<String, String> paramsToFQN;
    private ImSet<Pair<LP, LogicsModule.LocalPropertyData>> locals;
    private boolean newDebugStack;
    private Processor<ImMap<String, ObjectValue>> watcher;
    
//    public String actionName;
//    public int showStack() {
//        int level = 0;
//        if(stack != null) {
//            if(newDebugStack)
//                System.out.println("new debug");
//            level = stack.showStack();
//        }
//        if(actionName != null)
//            System.out.println((level++) + actionName + (newDebugStack ? " NEWSTACK" : ""));
//        return level;
//    } 
//
    public ExecutionContext(ImMap<P, ? extends ObjectValue> keys, ExecutionEnvironment env, ExecutionStack stack) {
        this(keys, env, stack, null);
    }

    public ExecutionContext(ImMap<P, ? extends ObjectValue> keys, ExecutionEnvironment env, ExecutionStack stack, FormEnvironment formEnv) {
        this(keys, null, env, null, null, formEnv, stack, false);
    }

    public ExecutionContext(ImMap<P, ? extends ObjectValue> keys, PushAsyncResult pushedAsyncResult, ExecutionEnvironment env, ScheduledFutureService scheduledService,
                            ConnectionService connectionService, FormEnvironment<P> form, ExecutionStack stack, boolean hasMoreSessionUsages) {
        this.keys = keys;
        this.pushedAsyncResult = pushedAsyncResult;
        this.env = env;
        this.scheduledService = scheduledService;
        this.connectionService = connectionService;
        this.form = form;
        this.stack = new ContextStack(stack);
        this.hasMoreSessionUsages = hasMoreSessionUsages;
    }
    
    public ExecutionContext<P> override() { // для дебаггера
        return new ExecutionContext<>(keys, pushedAsyncResult, env, scheduledService, connectionService, form, stack, hasMoreSessionUsages);
    }
    
    public ExecutionContext<P> override(boolean hasMoreSessionUsages) {
        return new ExecutionContext<>(keys, pushedAsyncResult, env, scheduledService, connectionService, form, stack, hasMoreSessionUsages);
    }

    public void setParamsToInterfaces(ImRevMap<String, P> paramsToInterfaces) {
        this.paramsToInterfaces = paramsToInterfaces;
    }

    public void setLocals(ImSet<Pair<LP, LogicsModule.LocalPropertyData>> locals) {
        this.locals = locals;
    }
    
    public void setNewDebugStack(boolean newDebugStack) {
        this.newDebugStack = newDebugStack;        
    }

    public boolean isPrevEventScope() { // если не в объявлении действия и не в локальном событии
        return getSession().isInSessionEvent() && !stack.hasNewDebugStack();
    }

    public void setWatcher(Processor<ImMap<String, ObjectValue>> watcher) {
        this.watcher = watcher;
    }

    public ScheduledFutureService getScheduledService() {
        return scheduledService;
    }

    public ConnectionService getConnectionService() {
        return connectionService;
    }

    public ImRevMap<String, P> getParamsToInterfaces() {
        return paramsToInterfaces;
    }

    public ImMap<String, String> getAllParamsWithClassesInStack() {
        ImMap<String, String> result = MapFact.EMPTY();
        
        if(paramsToFQN != null) {
            result = paramsToFQN.addExcl(result); // потому 
        }

        if(!newDebugStack && stack != null)
            result = result.addExcl(stack.getAllParamsWithClassesInStack());

        return result;
    }

    public ImMap<String, ObjectValue> getAllParamsWithValuesInStack() {
        ImMap<String, ObjectValue> result = MapFact.EMPTY();

        if(paramsToInterfaces != null) {
            result = paramsToInterfaces.mapValues(this::getKeyValue).addExcl(result);
        }

        if(!newDebugStack && stack != null)
            result = result.addExcl(stack.getAllParamsWithValuesInStack());

        return result;
    }

    public ImSet<Pair<LP, LogicsModule.LocalPropertyData>> getAllLocalsInStack() {
        ImSet<Pair<LP, LogicsModule.LocalPropertyData>> result = SetFact.EMPTY();
        
        if(locals != null)
            result = result.addExcl(locals);

        if(!newDebugStack && stack != null)
            result = result.addExcl(stack.getAllLocalsInStack());
        
        return result;
    }
    
    public Processor<ImMap<String, ObjectValue>> getWatcher() {
        if(watcher != null)
            return watcher;
        if(stack != null)
            return stack.getWatcher();
        return null;
    }

    public void setParamsToFQN(ImMap<String, String> paramsToFQN) {
        this.paramsToFQN = paramsToFQN;
    }

    public ExecutionEnvironment getEnv() {
        return env;
    }

    public ImMap<P, ? extends ObjectValue> getKeys() {
        return keys;
    }

    public ImMap<P, DataObject> getDataKeys() { // предполагается что вызывается из действий у которых !allowNulls
        return DataObject.assertDataObjects(getKeys());
    }

    public ObjectValue getKeyValue(P key) {
        return getKeys().get(key);
    }

    public DataObject getDataKeyValue(P key) {
        return getDataKeys().get(key);
    }

    public Object getKeyObject(P key) {
        return getKeyValue(key).getValue();
    }

    public ObjectValue getSingleKeyValue() {
        return getKeys().singleValue();
    }

    public DataObject getSingleDataKeyValue() {
        return getDataKeys().singleValue();
    }

    public Object getSingleKeyObject() {
        return getSingleKeyValue().getValue();
    }

    public int getKeyCount() {
        return getKeys().size();
    }

    public DataSession getSession() {
        return env.getSession();
    }

    public void delayUserInterfaction(ClientAction action) {
        ThreadLocalContext.delayUserInteraction(action);
    }

    public void messageSuccess(String message, String header) {
        message(message, header, MessageClientType.SUCCESS);
    }

    public void messageWarning(String message, String header) {
        message(message, header, MessageClientType.WARN);
    }

    public void messageError(String message) {
        messageError(message, localize("{logics.error}"));
    }

    public void messageError(String message, String header) {
        message(message, header, MessageClientType.ERROR);
    }

    public void message(String message, String header) {
        message(message, header, MessageClientType.DEFAULT);
    }

    public void message(String message, String header, MessageClientType type) {
        ThreadLocalContext.message(message, header, type);
    }

    public void message(ConnectionContext context, String message, String caption, List<List<String>> data, List<String> titles, MessageClientType type, boolean noWait) {
        ThreadLocalContext.message(context, message, caption, data, titles, type, noWait);
    }

    public ExecutionEnvironment getSessionEventFormEnv() {
        return getFormInstance(true, false);
    }
    
    // for what only the form itself runs - the NEW of one of its objects (formAddObject) -, so the form is there
    public FormInstance getFormFlowInstance() {
        return getFormInstance(true, true);
    }
    
    // использование формы, чисто для того чтобы передать дальше 
    public FormInstance getFormAspectInstance() {
        return getFormInstance(false, false);
    }

    public FormInstance getFormInstance(boolean sameSession, boolean assertExists) {
        FormInstance formInstance = form != null ? form.getInstance() : null;
        FormInstance formExecEnv = env.getFormInstance();
        
        if(formExecEnv != null) { // пока дублирующие механизмы, в будущем надо рефакторить
            // formInstance == null так как в события не всегда formEnv проталкивается
            ServerLoggers.assertLog(formInstance == null || formExecEnv == formInstance, "FORMS SHOULD BE EQUAL : ENV - " + formExecEnv + ", FORM - " + formInstance);
            return formExecEnv;
        }
        
        if(formInstance != null) {
            if (formInstance.getSession() == env) {
                ServerLoggers.assertLog(false, "FORM EXECUTION ENVIRONMENT DROPPED");
            } else {
                if (sameSession)
                    formInstance = null;
            }
        }
        
        if(assertExists && formInstance == null)
            ServerLoggers.assertLog(false, "FORM ALWAYS SHOULD EXIST");
        return formInstance;
    }

    //todo: закэшировать, если скорость доступа к ThreadLocal станет критичной
    //todo: сейчас по идее не актуально, т.к. большая часть времени в ActionProperty уходит на основную работу
    public LogicsInstance getLogicsInstance() {
        return ThreadLocalContext.getLogicsInstance();
    }
    
    private CustomClassListener getClassListener() {
        return ThreadLocalContext.getClassListener();
    }

    public BusinessLogics getBL() {
        return getLogicsInstance().getBusinessLogics();
    }

    public DBManager getDbManager() {
        return getLogicsInstance().getDbManager();
    }

    public NavigatorsManager getNavigatorsManager() {
        return getLogicsInstance().getNavigatorsManager();
    }

    public RestartManager getRestartManager() {
        return getLogicsInstance().getRestartManager();
    }

    public SecurityManager getSecurityManager() {
        return getLogicsInstance().getSecurityManager();
    }

    public RmiManager getRmiManager() {
        return getLogicsInstance().getRmiManager();
    }

    public static class NewSession<P extends PropertyInterface> extends ExecutionContext<P> implements AutoCloseable {

        public NewSession(ImMap<P, ? extends ObjectValue> keys, PushAsyncResult pushedAsyncResult, DataSession session, ScheduledFutureService scheduledService,
                          ConnectionService connectionService, FormEnvironment<P> form, ExecutionStack stack) {
            super(keys, pushedAsyncResult, session, scheduledService, connectionService, form, stack, false);
        }

        @Override
        public void close() throws SQLException {
            ((DataSession)getEnv()).close();
        }
    }

    public static class ManagedConnection implements AutoCloseable {
        private final Connection connection;
        private final boolean shouldClose;

        public ManagedConnection(Connection connection, boolean shouldClose) {
            this.connection = connection;
            this.shouldClose = shouldClose;
        }

        public Connection getConnection() {
            return connection;
        }

        @Override
        public void close() throws SQLException {
            if (shouldClose)
                connection.close();
        }
    }

    // the imperative forms work out of a transaction only - prefer the newSession(body) forms below when possible, they also handle the in-transaction case (by deferring the body)
    public NewSession<P> newSession() throws SQLException {
        return newSession((ImSet<FormEntity>) null);
    }
    public NewSession<P> newSession(ImSet<FormEntity> fixedForms) throws SQLException { // the same as override, bu
        return newSession(getSession().sql, fixedForms);
    }
    public NewSession<P> newSession(SQLSession sql, ImSet<FormEntity> fixedForms) throws SQLException { // the same as override, bu
        // a new session on an sql that is in a transaction OF THIS EXECUTION would nest the sql transaction on apply - the
        // deferring form has to be used there. a transaction of another user of that sql session (another form of the same
        // navigator - they share it) is not that : it holds the connection's write lock for its whole length, so the new
        // session waits for it on that lock like every other operation of every other form, instead of nesting anything.
        // failing here on it would also be a race - the transaction can start right after the check - and the message
        // would advise a deferring form that has nothing to defer to, this execution being in no transaction of its own
        // an explicitly created sql (the NEW SESSION NEWSQL path) is not in a transaction, so it passes
        if(sql.isInTransaction() && ThreadLocalContext.isInTransaction())
            throw new IllegalStateException("NEW SESSION IN TRANSACTION, USE newSession(body) INSTEAD (IN A TRANSACTION IT DEFERS THE BODY TO THE APPLY RECURSION)");

        return new NewSession<>(keys, pushedAsyncResult, getSession().createSession(sql, fixedForms), scheduledService, connectionService, form, stack);
    }

    // the java analog of the lsf NEW SESSION operator with the same in-transaction scheme (see NewSessionAction.beforeAspect) : out of a transaction
    // the body runs against a new session, inside a transaction it is deferred to the apply recursion and executes on the CURRENT session, atomically
    // with the outer transaction (a new session's apply would otherwise start a nested sql transaction with no atomicity of its own - see #1716)
    // hence the deferred body contract, the same as for the lsf NEW SESSION body : database writes only (out-of-database side effects will not roll back
    // with the outer transaction and will repeat on the apply retry), no user interaction, no cancel, no immediate results, objects through the context keys
    public void newSession(EConsumer<ExecutionContext<P>, Exception> body) throws SQLException, SQLHandledException {
        newSession(true, true, body);
    }
    public void newSession(boolean deferInTransaction, EConsumer<ExecutionContext<P>, Exception> body) throws SQLException, SQLHandledException {
        newSession(deferInTransaction, true, body);
    }

    // deferInTransaction = false : the body can not be deferred (out-of-database side effects, immediately consumed results), so in a transaction it fails fast
    // autoApply = false : the body manages its applies itself (an intermediate apply, applyMessage); in the deferred mode the recursion round saves the changes anyway
    public void newSession(boolean deferInTransaction, boolean autoApply, EConsumer<ExecutionContext<P>, Exception> body) throws SQLException, SQLHandledException {
        DataSession session = getSession();
        if(session.isInTransaction()) {
            if(!deferInTransaction)
                throw new IllegalStateException("NEW SESSION IN TRANSACTION (THE BODY CAN NOT BE DEFERRED)");

            // FullFunctionSet : the session locals have to survive to the recursion round the body runs in (a java body, unlike the lsf one, can not declare which locals it uses)
            session.addRecursion(new NewSessionBody(getKeys(), getObjectInstances(), getFormAspectInstance(), body), FullFunctionSet.instance(), false);
            return;
        }

        // this session is in no transaction of its own, but the sql session may still be in one :
        // - of THIS execution - another session's, on this thread or on the submitter waiting for it : there is nothing to defer to
        //   and the new session would nest, so newSession below throws;
        // - of another thread - another form of the same navigator applying : nothing nests there, the new session waits for that
        //   transaction on the connection's lock like every other operation, so newSession below lets it through
        try (NewSession<P> newContext = newSession()) {
            NewSessionBody.run(newContext, body);
            if(autoApply)
                newContext.apply();
        }
    }

    public ActionOrProperty getSecurityProperty() {
        PropertyDrawInstance<?> changingDrawInstance = form != null ? form.getChangingDrawInstance() : null;
        return changingDrawInstance != null ? changingDrawInstance.entity.getSecurityProperty() : null;
    }

    public GroupObjectInstance getChangingPropertyToDraw() {
        PropertyDrawInstance drawInstance = form.getChangingDrawInstance();
        if(drawInstance==null)
            return null;
        return drawInstance.toDraw;
    }

    public ImMap<P, PropertyObjectInterfaceInstance> getObjectInstances() {
        return form!=null ? form.getMapObjects() : null;
    }

    public PropertyObjectInterfaceInstance getSingleObjectInstance() {
        ImMap<P, PropertyObjectInterfaceInstance> mapObjects = getObjectInstances();
        return mapObjects != null && mapObjects.size() == 1 ? mapObjects.singleValue() : null;
    }

    public Modifier getModifier() {
        return getEnv().getModifier();
    }

    private DataObject getPushedAddObject() {
        if (pushedAsyncResult instanceof PushAsyncAdd)
            return ((PushAsyncAdd) dropPushedAsyncResult(true)).value;
        return null;
    }

    public boolean isPushedActivatedForm(String canonicalName, String formId, String window, FormActivateType activateType) {
        if (pushedAsyncResult instanceof PushAsyncActivate
                && ((PushAsyncActivate) pushedAsyncResult).matches(canonicalName, formId, window, activateType)) {
            dropPushedAsyncResult(true);
            return true;
        }
        return false;
    }

    public boolean isPushedConfirmedClose() {
        if(pushedAsyncResult instanceof PushAsyncClose) {
            dropPushedAsyncResult(true);
            return true;
        }
        return false;
    }
    
    public DataObject addObject(ConcreteCustomClass cls) throws SQLException, SQLHandledException {
        return getSession().addObject(cls, getPushedAddObject());
    }

    public DataObject addObject(ConcreteCustomClass cls, boolean autoSet) throws SQLException, SQLHandledException {
        if(autoSet)
            return addObjectAutoSet(cls);
        else
            return addObject(cls);
    }

    public DataObject addObjectAutoSet(ConcreteCustomClass cls) throws SQLException, SQLHandledException {
        FormInstance form = getFormAspectInstance();
        return getSession().addObjectAutoSet(cls, getPushedAddObject(), getBL(), getClassListener(), form != null ? form.entity : null);
    }

    public <T extends PropertyInterface> SinglePropertyTableUsage<T> addObjects(String debugInfo, ConcreteCustomClass cls, PropertyOrderSet<T> set) throws SQLException, SQLHandledException {
        return getSession().addObjects(debugInfo, cls, set);
    }

    public DataObject formAddObject(ObjectEntity object, ConcreteCustomClass cls) throws SQLException, SQLHandledException {
        FormInstance form = getFormFlowInstance();
        return form.addFormObject((CustomObjectInstance) form.instanceFactory.getExInstance(object), cls, getPushedAddObject(), stack);
    }

    public void changeClass(PropertyObjectInterfaceInstance objectInstance, DataObject object, ConcreteObjectClass changeClass) throws SQLException, SQLHandledException {
        getEnv().changeClass(objectInstance, object, changeClass);
    }

    public void changeClass(ClassChange change) throws SQLException, SQLHandledException {
        getSession().changeClass(change);
    }

    public boolean checkApply(BusinessLogics BL) throws SQLException, SQLHandledException {
        return getSession().check(BL, getSessionEventFormEnv(), stack, this);
    }

    public boolean checkApply() throws SQLException, SQLHandledException {
        return checkApply(getBL());
    }

    // action calls
    public String applyMessage() throws SQLException, SQLHandledException {
        return getEnv().applyMessage(getBL(), stack, this, getSessionEventFormEnv());
    }

    // action calls
    public boolean apply() throws SQLException, SQLHandledException {
        return apply(SetFact.EMPTYORDER());
    }

    // action calls
    public void applyException() throws SQLException, SQLHandledException {
        getEnv().applyException(getBL(), stack, this, getSessionEventFormEnv());
    }

    // action calls

    // action calls

    // action calls
    public boolean apply(ImOrderSet<ActionValueImplement> applyActions) throws SQLException, SQLHandledException {
        return getEnv().apply(getBL(), stack, this, applyActions, getSessionEventFormEnv());
    }

    // action calls
    public boolean apply(ImOrderSet<ActionValueImplement> applyActions, boolean forceSerializable, FunctionSet<SessionDataProperty> keepProperties, Result<String> applyMessage) throws SQLException, SQLHandledException {
        return getEnv().apply(getBL(), stack, this, applyActions, keepProperties, getSessionEventFormEnv(), applyMessage, forceSerializable);
    }

    public void cancel(FunctionSet<SessionDataProperty> keep) throws SQLException, SQLHandledException {
        getEnv().cancel(stack, keep);
    }

    public ExecutionContext<P> override(ScheduledFutureService newScheduledService) {
        return new ExecutionContext<>(keys, pushedAsyncResult, env, newScheduledService, connectionService, form, stack, hasMoreSessionUsages);
    }

    public ExecutionContext<P> override(ConnectionService newConnectionService) {
        return new ExecutionContext<>(keys, pushedAsyncResult, env, scheduledService, newConnectionService, form, stack, hasMoreSessionUsages);
    }

    public ExecutionContext<P> override(ExecutionEnvironment newEnv, ExecutionStack stack, PushAsyncResult pushedAsyncResult) {
        return new ExecutionContext<>(keys, pushedAsyncResult, newEnv, scheduledService, connectionService, new FormEnvironment<>(null, null, newEnv.getFormInstance()), stack, hasMoreSessionUsages);
    }

    public ExecutionContext<P> override(ExecutionStack stack) {
        return new ExecutionContext<>(keys, pushedAsyncResult, env, scheduledService, connectionService, form, stack, hasMoreSessionUsages);
    }

    public ExecutionContext<P> override(EvalScriptingLogicsModule evalLM) {
        return override(new EvalExecutionStack(evalLM, stack));
    }

    public <T extends PropertyInterface> ExecutionContext<T> override(ImMap<T, ? extends ObjectValue> keys, ImMap<T, ? extends PropertyInterfaceImplement<P>> mapInterfaces) {
        return override(keys, form!=null ? form.mapJoin(mapInterfaces) : null);
    }

    public <T extends PropertyInterface> ExecutionContext<T> map(ImRevMap<T, P> mapping) {
        return override(mapping.join(keys), form!=null ? form.map(mapping) : null);
    }

    public ExecutionContext<P> override(ImMap<P, ? extends ObjectValue> keys) {
        return override(keys, form);
    }

    public ExecutionContext<P> override(ImMap<P, ? extends ObjectValue> keys, boolean hasMoreSessionUsages) {
        return new ExecutionContext<>(keys, pushedAsyncResult, env, scheduledService, connectionService, form, stack, hasMoreSessionUsages);
    }

    public <T extends PropertyInterface> ExecutionContext<T> override(ImMap<T, ? extends ObjectValue> keys, FormEnvironment<T> form) {
        return new ExecutionContext<>(keys, pushedAsyncResult, env, scheduledService, connectionService, form, stack, hasMoreSessionUsages);
    }

    public QueryEnvironment getQueryEnv() {
        return env.getQueryEnv();
    }

    public void executeSessionEvents() throws SQLException, SQLHandledException {
        getSession().executeSessionEvents(getBL(), getSessionEventFormEnv(), stack);
    }

    public void delayUserInteraction(ClientAction action) {
        ThreadLocalContext.delayUserInteraction(action);
    }

    public ConnectionContext getRemoteContext() {
        return ThreadLocalContext.getRemoteContext();
    }

    public boolean isWeb() {
        return !getRemoteContext().isNative;
    }

    public Object requestUserInteraction(ClientAction action) {
        return ThreadLocalContext.requestUserInteraction(action);
    }

    public void requestFormUserInteraction(FormInstance remoteForm, FormOptions options) throws SQLException, SQLHandledException {
        ThreadLocalContext.requestFormUserInteraction(remoteForm, options, stack);
    }

    public void writeRequested(ImList<RequestResult> requestResults) throws SQLException, SQLHandledException { // have to be used with getRequestChangeExtProps
        getBL().LM.writeRequested(requestResults, getEnv());
    }

    public void dropRequestCanceled() throws SQLException, SQLHandledException {
        getBL().LM.dropRequestCanceled(getEnv());
    }

    public <R> R pushRequest(SQLCallable<R> callable) throws SQLException, SQLHandledException {
        return getBL().LM.pushRequest(getEnv(), callable);
    }

    public <R> R popRequest(SQLCallable<R> callable) throws SQLException, SQLHandledException {
        return getBL().LM.popRequest(getEnv(), callable);
    }

    // cannot use because of backward compatibility
//    public ObjectValue requestUserData(FileClass dataClass, Object oldValue) {
//        assertNotUserInteractionInTransaction();
//        ObjectValue userInput = pushedUserInput != null ? pushedUserInput : ThreadLocalContext.requestUserData(dataClass, oldValue);
//        setLastUserInput(userInput);
//        return userInput;
//    }


    public boolean isRequestPushed() throws SQLException, SQLHandledException {
        return getBL().LM.isRequestPushed(getEnv());
    }

    public boolean isRequestCanceled() throws SQLException, SQLHandledException {
        return getBL().LM.isRequestCanceled(getEnv());
    }

    @Deprecated //deprecated since 5.0, will be removed in 8.0
    public ObjectValue requestUser(Type type, SQLCallable<ObjectValue> request) throws SQLException, SQLHandledException {
        return getBL().LM.getRequestedValue(type, getEnv(), request);
    }

    @Deprecated //deprecated since 5.0, will be removed in 8.0
    public ObjectValue requestUserData(final DataClass dataClass, final Object oldValue) {
        try {
            return requestUser(dataClass, () -> {
                InputResult inputResult = inputUserData(dataClass, oldValue, true, false, null, null, null, null);
                return inputResult != null ? inputResult.getSingleValue() : null;
            });
        } catch (SQLException | SQLHandledException e) {
            throw Throwables.propagate(e);
        }
    }

    public InputResult getPushedInput(DataClass dataClass, boolean drop) {
        if(pushedAsyncResult instanceof PushAsyncInput)
            return ((PushAsyncInput) dropPushedAsyncResult(drop)).value;
        if(pushedAsyncResult instanceof PushExternalInput)
            return ((PushExternalInput) dropPushedAsyncResult(drop)).value.apply(dataClass);
        return null;
    }

    public <T extends PropertyInterface> InputResult inputUserData(DataClass dataClass, Object oldValue, boolean hasOldValue, boolean multipleInput, InputContextListEntity<T, P> list, String customChangeFunction, InputList inputList, InputListAction[] actions) {
        InputResult pushedInput = getPushedInput(dataClass, true);
        if(pushedInput != null) // the input was pushed optimistically, there is no round trip to the user
            return pushedInput;

        InputContext<T> inputContext = null;
        if(list != null)
            inputContext = new InputContext<>(list.map(this), list.isNewSession(), this, inputList.strict);
        return ThreadLocalContext.inputUserData(getSecurityProperty(), dataClass, oldValue, hasOldValue, multipleInput, inputContext, customChangeFunction, inputList, actions);
    }

    // when we want to expose value outside but with file access on the web server
    public Object convertFileValue(Object value) {
        // todo: here ExternalRequest of the Context (used for its creation) should be + maybe "overriden" in exec / eval
        return getRmiManager().convertFileValue(ExternalRequest.EMPTY, FormChanges.convertFileValue(value, getRemoteContext()));
    }
    public Object convertFileValue(String value) {
        // todo: here ExternalRequest of the Context (used for its creation) should be + maybe "overriden" in exec / eval
        return getRmiManager().convertFileValue(ExternalRequest.EMPTY, FormChanges.convertFileValue(value, getRemoteContext()));
    }

    public FormInstance createFormInstance(FormEntity formEntity, ImMap<ObjectEntity, ? extends ObjectValue> mapObjects, DataSession session, boolean interactive, FormOptions options) throws SQLException, SQLHandledException {
        return ThreadLocalContext.createFormInstance(formEntity, mapObjects, stack, session, interactive, options);
    }

    @Deprecated //deprecated since 2.0, will be removed in 8.0
    public FormInstance createFormInstance(FormEntity formEntity) throws SQLException, SQLHandledException {
        return createFormInstance(formEntity, MapFact.EMPTY(), getSession(), false, new FormOptions(FormEntity.DEFAULT_NOCANCEL, ManageSessionType.AUTO, ModalityShowFormType.DIALOG_MODAL, null, null, false, null, false, false, false, null, null));
    }

    // the module the code here runs with - what it evaluates is compiled under it, a form it opens continues it : the
    // one the stack sets (ExecutionStack.getEvalLM), else the code of the session's user
    public EvalScriptingLogicsModule getEvalLM() {
        EvalScriptingLogicsModule evalLM = stack.getEvalLM();
        return evalLM != null ? evalLM : getSession().user.getCustomizeLM();
    }

    public FormInstance createAndRequestFormInstance(FormEntity form, ImMap<ObjectEntity, ? extends ObjectValue> mapObjects,
                                                     FormOptions options) throws SQLException, SQLHandledException {
        EvalScriptingLogicsModule openerLM = getEvalLM(); // the form is opened under the module of the code opening it
        // the form's code - its ON INIT, the events of its first reading, the requests of its client (whose stack
        // starts from this one) - runs with the form's module
        ExecutionContext<P> formContext = override(form.getCustomizeLM(openerLM));
        FormInstance newFormInstance = formContext.createFormInstance(form, mapObjects, getSession(), true, options);
        newFormInstance.openerLM = openerLM;
        if (newFormInstance.closedOnInit) // its own ON INIT closed it: it is not opened on the client
            newFormInstance.readOnceAndClose(formContext.stack);
        else {
            SQLRunnable request = () -> formContext.requestFormUserInteraction(newFormInstance, options);
            // IN a container, the open is an interaction with the client of the form in context: SHOW and DIALOG resolve
            // IN against that form (FormInteractiveAction), and a form recreated IN a container (FormRecreateAction) is
            // that form itself - its init over, the new form is requested at once and replaces it in this answer.
            // Sacrificed: a form that recreates itself in its own ON INIT (behind a guard, else it recreates endlessly) is
            // closed then, so never sent, and keeps the new form unopened
            if (options.type instanceof ContainerShowFormType)
                getFormInstance(false, false).interact(request);
            else
                request.run();
        }

        FormInstance recreatedForm = newFormInstance.recreatedForm;
        return recreatedForm != null ? recreatedForm : newFormInstance;
    }

    public SQLSyntax getDbSyntax() {
        return getDbManager().getSyntax();
    }

    public ManagedConnection getSQLConnection(String connectionString, boolean clearReadonly) throws SQLException {
        Connection conn = null;
        ConnectionService connectionService = getConnectionService();
        if (connectionService != null)
            conn = connectionService.getSQLConnection(connectionString);
        else if (connectionString.isEmpty())
            throw new UnsupportedOperationException("Empty connection string is supported only inside of NEWCONNECTION operator");

        if (conn == null) {
            conn = DriverManager.getConnection(connectionString);
            if (connectionService != null)
                connectionService.putSQLConnection(connectionString, conn);
            if (clearReadonly)
                conn.setReadOnly(false);
        }
        return new ManagedConnection(conn, connectionService == null);
    }
}
