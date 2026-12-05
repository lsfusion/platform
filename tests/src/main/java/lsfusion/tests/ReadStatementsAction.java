package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

// the statements the action's module keeps - those of its code that declare no element by a name -, written into
// ksKept by their order in the code, from 0 : each as its kind, where it starts and what it is made of - a property or
// an action by its name, one of no name as that word
public class ReadStatementsAction extends InternalAction {

    public ReadStatementsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        try {
            LP<?> kept = findProperty("ksKept[INTEGER]");
            int index = 0;
            for (ScriptedStatement statement : LM.getStatements()) {
                String uses = statement.uses.toString(use -> use.isNamed() ? use.getCanonicalName() : use instanceof Action ? "action" : "property", ", ");
                kept.change(statement.type + " " + statement.debugPoint + " of " + uses, context, new DataObject(index++));
            }
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}
