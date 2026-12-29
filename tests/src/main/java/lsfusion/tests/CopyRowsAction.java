package lsfusion.tests;

import lsfusion.interop.form.remote.BatchRequest;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

import java.rmi.RemoteException;
import java.util.Collections;

// the requests are told at crRequest (CopyRows.lsf). An error the client takes for a lost connection
// (MainDispatchServlet.fromWebServerToWebClient) is told as one
public class CopyRowsAction extends RemoteFormAction {

    public CopyRowsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    protected void request(RemoteForm<FormInstance> remoteForm, ExecutionContext<ClassPropertyInterface> context) throws Exception {
        PropertyDrawInstance<?> property = remoteForm.form.getPropertyDraw((String) getParam(1, context));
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
        } catch (RemoteException e) {
            throw new RuntimeException("a lost connection: " + e.getMessage());
        }
    }

    private static String copy(RemoteForm<FormInstance> remoteForm, PropertyDrawInstance<?> property) throws RemoteException {
        byte[] noColumn = new byte[4]; // the key of no objects: their number
        return remoteForm.copyExternalTable(0, -1, Collections.singletonList(property.getID()), Collections.singletonList(noColumn)).second.toString();
    }
}
