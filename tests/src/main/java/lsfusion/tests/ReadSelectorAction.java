package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.interop.action.ServerResponse;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

// whether the property of the form the action runs in, its name given, changes by its SELECTOR in that form - a dialog
// built for the objects of that form, not of another one -, written into cfSelector
public class ReadSelectorAction extends InternalAction {
    private final ClassPropertyInterface propertyInterface;

    public ReadSelectorAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
        propertyInterface = getOrderInterfaces().single();
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance form = context.getFormInstance(false, true);
        PropertyDrawEntity<?, ?> property = form.getPropertyDraw((String) context.getKeyValue(propertyInterface).getValue()).getEntity();
        ActionObjectEntity<?> change = property.isSelector() ? property.getExplicitEventAction(ServerResponse.CHANGE).getAction(form.context) : null;
        boolean selector = change != null && form.entity.getObjects().containsAll(change.mapping.valuesSet());
        try {
            findProperty("cfSelector[]").change(selector ? true : null, context);
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}
