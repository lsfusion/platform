package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.col.MapFact;
import lsfusion.interop.action.ServerResponse;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.property.Async;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

// What a custom view's getValues reads from the open form, one value per line or CANCELED for no list.
public class ReadChangeValuesAction extends InternalAction {

    public ReadChangeValuesAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance form = context.getFormInstance(false, true);
        String mode = (String) getParam(2, context);
        Async[] asyncs = form.getAsyncValues(form.getPropertyDraw((String) getParam(0, context)),
                MapFact.EMPTY(), mode, (String) getParam(1, context), 20, false, () -> true, form.context, context.stack);

        StringBuilder values = new StringBuilder();
        for (Async async : asyncs) {
            if (ServerResponse.OBJECTS.equals(mode) && !MapFact.EMPTY().equals(async.key))
                throw new RuntimeException("Expected an empty row key, got " + async.key);
            values.append(values.length() > 0 ? "\n" : "").append(async == Async.CANCELED ? "CANCELED" : async.displayString);
        }
        try {
            findProperty("cvValues[]").change(values.toString(), context);
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}
