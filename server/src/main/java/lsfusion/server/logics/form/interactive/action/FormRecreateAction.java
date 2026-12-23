package lsfusion.server.logics.form.interactive.action;

import lsfusion.base.Pair;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.ImRevMap;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.admin.monitor.SystemEventsLogicsModule;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

import static lsfusion.base.BaseUtils.nvl;

public class FormRecreateAction extends InternalAction {

    public FormRecreateAction(SystemEventsLogicsModule lm) {
        super(lm);
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {

        FormInstance form = context.getFormInstance(true, false);
        if(form == null)
            throw new RuntimeException("formRecreate must be called in a form");
        form.formClose(context, true);

        // opened again as what opened it opens a form : in a context with its module - a copy where its code was compiled,
        // so it takes the code as it is now and runs there, not under a script that opened it inside that code
        ExecutionContext<ClassPropertyInterface> openerContext = context.override(form.entity.getRecreateLM(form.openerLM));
        Pair<FormEntity, ImRevMap<ObjectEntity, ObjectEntity>> resolvedForm = form.entity.getCustomizeForm().getForm(openerContext, MapFact.EMPTY());
        // the objects are the base form's, and a form customized already is a copy with objects of its own : what the form
        // was opened with - its filters, the objects a dialog returns - is on the objects of the copy closed
        ImRevMap<ObjectEntity, ObjectEntity> newToClosed = resolvedForm.second.mapRevValues((ObjectEntity object) -> form.entity.getExEntity(object));
        ImRevMap<ObjectEntity, ObjectEntity> closedToNew = newToClosed.reverse();
        form.recreatedForm = openerContext.createAndRequestFormInstance(resolvedForm.first, newToClosed.mapValues(object -> form.instanceFactory.getInstance(object).getObjectValue()),
                form.options.mapObjects(object -> nvl(closedToNew.get(object), object))); // an object only the code has stays as it is
    }
}