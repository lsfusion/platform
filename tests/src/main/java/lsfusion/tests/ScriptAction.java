package lsfusion.tests;

import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

// the script the logics keeps of an element, the element by its type and its canonical name, and a failure unless it
// is the script expected, its lines ending as the test writes them : a module's text is read with the line ends of the
// system the server runs on
public class ScriptAction extends ElementAction {

    public ScriptAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String type = (String) getParam(0, context);
        String name = (String) getParam(1, context);
        String expected = (String) getParam(2, context);

        String actual = element(context.getBL(), type, name).getScript();
        if (actual != null) // an element no statement declares keeps none
            actual = ScriptingLogicsModule.removeCarriageReturn(actual);
        if (!expected.equals(actual))
            throw new RuntimeException("the script of the " + type + " " + name + " is kept as " + actual + ", not as " + expected);
    }
}
