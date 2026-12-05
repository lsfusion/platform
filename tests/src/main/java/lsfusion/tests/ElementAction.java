package lsfusion.tests;

import lsfusion.server.language.ScriptedElement;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.navigator.NavigatorMapping;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// an element of the logics a statement declares, by its type and its canonical name : what the readers of the statement
// it keeps start from. Only the element itself keeps it, so only java can ask
public abstract class ElementAction extends InternalAction {

    public ElementAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    protected ScriptedElement element(BusinessLogics BL, String type, String name) {
        switch (type) {
            case "property":
                return BL.findProperty(name).property;
            case "action":
                return BL.findAction(name).action;
            case "form":
                return BL.findForm(name);
            case "class":
                return BL.findClass(name);
            case "group":
                return BL.findGroup(name);
            case "table":
                return BL.findTable(name);
            case "window":
                return window(BL, name);
            case "window copy":
                return window(BL, name).copy(new NavigatorMapping(LM.getVersion()));
            case "navigator element":
                return BL.findNavigatorElement(name);
            case "metacode":
                return BL.findMetaCodeFragment(name, 1);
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
