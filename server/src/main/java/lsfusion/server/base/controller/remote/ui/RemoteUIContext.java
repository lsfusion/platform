package lsfusion.server.base.controller.remote.ui;

import com.google.common.base.Throwables;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.interop.action.FormClientAction;
import lsfusion.interop.action.RequestUserInputClientAction;
import lsfusion.interop.form.ShowFormType;
import lsfusion.interop.form.property.cell.UserInputResult;
import lsfusion.server.base.controller.context.AbstractContext;
import lsfusion.server.base.controller.thread.ThreadUtils;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.form.interactive.action.FormOptions;
import lsfusion.server.logics.form.interactive.action.async.AsyncSerializer;
import lsfusion.server.logics.form.interactive.action.async.InputList;
import lsfusion.server.logics.form.interactive.action.async.InputListAction;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapInput;
import lsfusion.server.logics.form.interactive.action.input.InputContext;
import lsfusion.server.logics.form.interactive.action.input.InputResult;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.listener.FocusListener;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.form.open.interactive.ContainerShowFormType;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.admin.authentication.security.policy.SecurityPolicy;
import lsfusion.server.physics.admin.log.ServerLoggers;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.locks.ReentrantLock;

import static lsfusion.server.data.type.TypeSerializer.serializeType;

public abstract class RemoteUIContext extends AbstractContext {

    @Override
    public void requestFormUserInteraction(FormInstance formInstance, FormOptions formOptions, ExecutionStack stack) throws SQLException, SQLHandledException {
        requestFormUserInteraction(createRemoteForm(formInstance, stack), formOptions, stack);
    }

    protected void requestFormUserInteraction(RemoteForm remoteForm, FormOptions options, ExecutionStack stack) throws SQLException, SQLHandledException {
        // IN a container: the client gets the container's id
        ShowFormType clientType = options.type instanceof ContainerShowFormType ? ((ContainerShowFormType) options.type).getClientType() : options.type;
        FormClientAction action = new FormClientAction(options.activateType, options.syncType, remoteForm, remoteForm.initClientData(stack), clientType, options.formId);
        if(options.type.isModal() && options.syncType)
            requestUserInteraction(action);
        else
            delayUserInteraction(action);
    }

    private InputContext inputContext;
    private final ReentrantLock inputContextLock = new ReentrantLock();
    private Thread inputContextLockThread;

    @Override
    public InputContext lockInputContext() {
        inputContextLock.lock();
        this.inputContextLockThread = Thread.currentThread();
        return this.inputContext;
    }

    public void unlockInputContext() {
        this.inputContextLockThread = null;
        inputContextLock.unlock();
    }

    public abstract ConnectionContext getConnectionContext();

    @Override
    public InputResult inputUserData(ActionOrProperty securityProperty, DataClass dataClass, Object oldValue, boolean hasOldValue, boolean multipleInput, InputContext inputContext, String customChangeFunction, InputList inputList, InputListAction[] actions) {
        this.inputContext = inputContext; // we don't have to lock here since thread-safety will be ok anyway
        try {
            UserInputResult result = (UserInputResult) requestUserInteraction(new RequestUserInputClientAction(serializeType(dataClass), FormChanges.serializeConvertFileValue(oldValue, getConnectionContext()), hasOldValue, multipleInput,
                    customChangeFunction,
                    inputContext != null ? AsyncSerializer.serializeInputList(inputList, getConnectionContext()) : null,
                    inputContext != null && actions != null ? AsyncSerializer.serializeInputListActions(AsyncMapInput.filter(getSecurityPolicy(), securityProperty, actions), getConnectionContext()) : null));
            if (result.isCanceled()) {
                return null;
            }
            return InputResult.get(result, dataClass);
        } catch (IOException e) {
            throw Throwables.propagate(e);
        } finally {
            boolean locked = inputContextLock.tryLock();
            if(!locked) {
                // canceling locking thread and lock after all
                Thread interruptThread = this.inputContextLockThread;
                if(interruptThread != null) { // it can be already unlocked but it doesn't matter, since the input is already finished
                    try {
                        ThreadUtils.interruptThread(this, interruptThread);
                    } catch (Throwable t) {
                        ServerLoggers.sqlSuppLog(t);
                    }
                }

                inputContextLock.lock();
            }
            try {
                this.inputContext = null;
            } finally {
                inputContextLock.unlock();
            }
        }
    }

    public abstract FocusListener getFocusListener();
    protected abstract SecurityPolicy getSecurityPolicy();
    protected boolean isExternal() {
        return false;
    }

    @Override
    public FormInstance createFormInstance(FormEntity formEntity, ImMap<ObjectEntity, ? extends ObjectValue> mapObjects,
                                           DataSession session, ExecutionStack stack, boolean interactive,
                                           FormOptions options) throws SQLException, SQLHandledException {
        return new FormInstance(formEntity, getLogicsInstance(), session, getSecurityPolicy(), getFocusListener(),
                getClassListener(), mapObjects, stack, interactive, isExternal(), getLocale(), options);
    }

    protected abstract int getExportPort();
    protected abstract RemoteFormListener getFormListener();

    @Override
    public RemoteForm createRemoteForm(FormInstance formInstance, ExecutionStack stack) {
        try {
            return new RemoteForm<>(formInstance, getExportPort(), getFormListener(), stack);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
