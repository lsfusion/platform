package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.language.ScriptedElement;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

// the statements the action's module keeps - those of its code that declare no element by a name -, written into
// ksKept in the order the module keeps them, from 0 : each as its kind, what it extends if it extends an element, where it
// starts, what it is made of - a property or an action by its name, one of no name as that word - and its text, its
// lines ending as the test writes them : a module's text is read with the line ends of the system the server runs on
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
                String element = statement.element != null ? " " + name(statement.element) : "";
                kept.change(statement.type + element + " " + statement.debugPoint + " of " + uses + ": " + ScriptingLogicsModule.removeCarriageReturn(statement.script), context, new DataObject(index++));
            }
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }

    private static String name(ScriptedElement element) {
        if (element instanceof FormEntity)
            return ((FormEntity) element).getCanonicalName();
        if (element instanceof CustomClass)
            return ((CustomClass) element).getCanonicalName();
        if (element instanceof AbstractWindow)
            return ((AbstractWindow) element).getCanonicalName();
        return ((ActionOrProperty<?>) element).getCanonicalName();
    }
}
