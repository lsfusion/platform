package lsfusion.tests;

import lsfusion.base.file.FileData;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

// a list group or a tree exported to exportedList, as the button of its toolbar asks for it. What the form shows is read
// first, as it is before the client is answered
public class ExportListAction extends RemoteFormAction {

    public ExportListAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    protected void request(RemoteForm<FormInstance> remoteForm, ExecutionContext<ClassPropertyInterface> context) throws Exception {
        FormInstance form = remoteForm.form;
        form.getChanges(context.stack, form.context);
        GroupObjectEntity group = form.entity.getGroupObject((String) getParam(0, context));
        findProperty("exportedList[]").change((FileData) (group.isInTree() ? remoteForm.getTreeGroupReportData(0, -1, group.getID(), null) :
                remoteForm.getGroupReportData(0, -1, group.getID(), null)), context);
    }
}
