package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.lang.reflect.Proxy;

// requests of the client of the form the action runs in, sent as a client sends them : to a remote object of the form,
// which the form of a test, having no client, is given here
public abstract class RemoteFormAction extends InternalAction {

    private static final RemoteFormListener NO_LISTENER = (RemoteFormListener) Proxy.newProxyInstance(RemoteFormListener.class.getClassLoader(),
            new Class[]{RemoteFormListener.class}, (proxy, method, args) -> null);

    public RemoteFormAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    protected abstract void request(RemoteForm<FormInstance> remoteForm, ExecutionContext<ClassPropertyInterface> context) throws Exception;

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        try {
            RemoteForm<FormInstance> remoteForm = new RemoteForm<>(context.getFormInstance(false, true), context.getRmiManager().getPort(), NO_LISTENER, context.stack);
            try {
                request(remoteForm, context);
            } finally {
                remoteForm.deactivate();
            }
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }
}
