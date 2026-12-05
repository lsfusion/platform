package lsfusion.tests;

import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.navigator.NavigatorMapping;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// where the logics keeps an element as declared, the element by its type and its canonical name, and a failure unless
// it is the point expected. Only the element itself keeps it, so only java can ask
public class DeclaredAction extends InternalAction {

    public DeclaredAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String type = (String) getParam(0, context);
        String name = (String) getParam(1, context);
        String expected = (String) getParam(2, context);

        String actual = String.valueOf(point(context.getBL(), type, name));
        if (!expected.equals(actual))
            throw new RuntimeException("the " + type + " " + name + " is declared at " + actual + ", not at " + expected);
    }

    private Object point(BusinessLogics BL, String type, String name) {
        switch (type) {
            case "property":
                return BL.findProperty(name).property.getCreationPath();
            case "class":
                return BL.findClass(name).getDebugPoint();
            case "table":
                return BL.findTable(name).getDebugPoint();
            case "window":
                return window(BL, name).getDebugPoint();
            case "window copy":
                return window(BL, name).copy(new NavigatorMapping(LM.getVersion())).getDebugPoint();
            case "metacode":
                return BL.findMetaCodeFragment(name, 1).getDebugPoint();
        }
        throw new IllegalArgumentException(type);
    }

    private static AbstractWindow window(BusinessLogics BL, String name) {
        for (AbstractWindow window : BL.getWindows())
            if (window.getCanonicalName().equals(name))
                return window;
        throw new IllegalArgumentException(name);
    }
}
