package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.interop.form.remote.BatchRequest;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.rmi.RemoteException;
import java.sql.SQLException;
import java.util.Collections;

// a request of the client of the open form the action runs in, sent as a client sends it: to a remote object of the form, which
// the form of a test, having no client, is given here. The requests are told at crRequest (CopyRows.lsf). An error the client
// takes for a lost connection (MainDispatchServlet.fromWebServerToWebClient) is told as one
public class CopyRowsAction extends InternalAction {

    private static final RemoteFormListener NO_LISTENER = (RemoteFormListener) Proxy.newProxyInstance(RemoteFormListener.class.getClassLoader(),
            new Class[]{RemoteFormListener.class}, (proxy, method, args) -> null);

    public CopyRowsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance form = context.getFormInstance(false, true);
        PropertyDrawInstance<?> property = form.getPropertyDraw((String) getParam(1, context));
        try {
            RemoteForm<FormInstance> remoteForm = new RemoteForm<>(form, context.getRmiManager().getPort(), NO_LISTENER, context.stack);
            try {
                if (getParam(0, context).equals("mark"))
                    remoteForm.executeBatch(0, -1, Collections.singletonList(new BatchRequest.SelectAll(property.toDraw.getID(), new int[0], new byte[0][], new boolean[0])));
                else {
                    try {
                        copy(remoteForm, property);
                    } catch (RuntimeException e) { // lost, as an answer is
                    }
                    findProperty("crCopied[]").change(copy(remoteForm, property), context);
                }
            } finally {
                remoteForm.deactivate();
            }
        } catch (RemoteException e) {
            throw new RuntimeException("a lost connection: " + e.getMessage());
        } catch (IOException | ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }

    private static String copy(RemoteForm<FormInstance> remoteForm, PropertyDrawInstance<?> property) throws RemoteException {
        byte[] noColumn = new byte[4]; // the key of no objects: their number
        return remoteForm.copyExternalTable(0, -1, Collections.singletonList(property.getID()), Collections.singletonList(noColumn)).second.toString();
    }
}
