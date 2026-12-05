package lsfusion.tests;

import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

// the whole code of an element - the statement that declares it and those that extend it, each from a new line, as the
// customization of a form shows the form's -, the element by its type and its canonical name, and a failure unless it is
// the code expected, its lines ending as the test writes them
public class ScriptsAction extends ElementAction {

    public ScriptsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String type = (String) getParam(0, context);
        String name = (String) getParam(1, context);
        String expected = (String) getParam(2, context);

        BusinessLogics BL = context.getBL();
        String actual = ScriptingLogicsModule.removeCarriageReturn(BL.getScripts(element(BL, type, name)).toString("\n"));
        if (!expected.equals(actual))
            throw new RuntimeException("the scripts of the " + type + " " + name + " are kept as " + actual + ", not as " + expected);
    }
}
