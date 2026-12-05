package lsfusion.tests;

import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

// where the logics keeps an element as declared, the element by its type and its canonical name, and a failure unless
// it is the point expected
public class DeclaredAction extends ElementAction {

    public DeclaredAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String type = (String) getParam(0, context);
        String name = (String) getParam(1, context);
        String expected = (String) getParam(2, context);

        String actual = String.valueOf(element(context.getBL(), type, name).getDebugPoint());
        if (!expected.equals(actual))
            throw new RuntimeException("the " + type + " " + name + " is declared at " + actual + ", not at " + expected);
    }
}
