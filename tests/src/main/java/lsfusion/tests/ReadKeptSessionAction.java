package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.ReflectionUtils;
import lsfusion.server.base.MutableClosedObject;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

// whether the session KeepSessionAction kept is closed - a private field, read by reflection -, into cvSessionClosed.
// Fails when none was kept
public class ReadKeptSessionAction extends InternalAction {

    public ReadKeptSessionAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        boolean closed = (boolean) ReflectionUtils.getPrivateFieldValue(MutableClosedObject.class, KeepSessionAction.kept, "closed");
        KeepSessionAction.kept = null;
        try {
            findProperty("cvSessionClosed[]").change(closed ? true : null, context);
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}
