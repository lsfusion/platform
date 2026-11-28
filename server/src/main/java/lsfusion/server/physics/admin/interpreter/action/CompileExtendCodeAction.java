package lsfusion.server.physics.admin.interpreter.action;

import com.google.common.base.Throwables;
import lsfusion.base.ExceptionUtils;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.admin.monitor.SystemEventsLogicsModule;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

import static lsfusion.base.BaseUtils.nvl;

// compiles a customization code as it is compiled where it is used, running nothing of it, and writes why the code is
// refused to extendCodeError[] (NULL if it is not): a code that does not compile is not saved - where it is used, such
// a code is skipped, and the logics' stops the start. Whatever the compilation throws is what it failed with, but an
// interrupt, which stops the action : an error of the code, or a check of what the code makes (the objects of a form,
// the copy of the navigator). A code runs as a script does, so a change of a code by a user who may not evaluate a
// script (UserController.canEvaluate) is refused, nothing of it compiled : a code written, and a code dropped, which
// changes what runs as well. A code given as NULL - nothing left of it after a drop - is not compiled
public abstract class CompileExtendCodeAction extends InternalAction {
    protected CompileExtendCodeAction(SystemEventsLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        String code = (String) context.getKeyObject(getOrderInterfaces().last());
        String error = null;
        if (!context.getSession().user.canEvaluate())
            error = ThreadLocalContext.localize("{action.form.customize.forbidden}");
        else if (code != null) {
            String failed;
            try {
                failed = compile(context, code);
            } catch (RuntimeException e) {
                if (ExceptionUtils.getRootCause(e) instanceof InterruptedException) // no failure of the compilation : it stops the action, as in TryAction
                    throw e;
                failed = nvl(e.getMessage(), e.toString());
            }
            if (failed != null)
                error = ThreadLocalContext.localize("{action.form.customize.not.saved}") + "\n" + failed;
        }
        try {
            findProperty("extendCodeError[]").change(error, context);
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }

    // what the compilation failed with, unless it throws it
    protected abstract String compile(ExecutionContext<ClassPropertyInterface> context, String code) throws SQLException, SQLHandledException;
}
