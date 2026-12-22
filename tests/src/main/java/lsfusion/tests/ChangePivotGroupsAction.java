package lsfusion.tests;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.interop.form.UpdateMode;
import lsfusion.interop.form.property.PropertyGroupType;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupMode;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.PropertyColumn;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

// a list group of the form the action runs in, shown as its pivot, by its name, given the property its rows are grouped by
// and the one summed, by their names in the form, either of them none, as the pivot asks the server for them
// (GPlatformGridController.changeGroups -> RemoteForm.changeMode): the pivot has its config then, and the group is updated
// automatically again
public class ChangePivotGroupsAction extends InternalAction {

    public ChangePivotGroupsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance form = context.getFormInstance(false, true);
        GroupObjectInstance group = form.getGroupObjectInstance((String) getParam(0, context));
        group.changeGroupMode(GroupMode.create(getColumn(form, (String) getParam(1, context)), getColumn(form, (String) getParam(2, context)),
                PropertyGroupType.SUM, form.instanceFactory));
        group.setUpdateMode(UpdateMode.AUTO);
    }

    private static ImSet<PropertyColumn> getColumn(FormInstance form, String property) {
        return property == null ? SetFact.EMPTY() : SetFact.singleton(new PropertyColumn(form.getPropertyDraw(property), MapFact.EMPTY()));
    }
}
