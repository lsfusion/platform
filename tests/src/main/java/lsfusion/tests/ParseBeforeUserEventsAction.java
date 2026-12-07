package lsfusion.tests;

import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.admin.activity.UserEventsLogicsModule;
import lsfusion.server.physics.admin.interpreter.EvalUtils;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// parses a script while the module UserEvents has not initialized its main logic - what a module that does not require
// UserEvents meets when the server starts and its parse thread comes first. The logics' UserEvents is swapped for a new
// one, initialized by nothing, for the time of the parse; the script is a module that requires the given one alone, and
// nothing of it is run
public class ParseBeforeUserEventsAction extends InternalAction {

    public ParseBeforeUserEventsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        BusinessLogics BL = context.getBL();
        UserEventsLogicsModule initialized = BL.userEventsLM;
        BL.userEventsLM = new UserEventsLogicsModule(BL, BL.LM);
        try {
            EvalUtils.evaluate(BL, null, null, (String) getParam(0, context), null, null, null, false, (String) getParam(1, context), false);
        } finally {
            BL.userEventsLM = initialized;
        }
    }
}
