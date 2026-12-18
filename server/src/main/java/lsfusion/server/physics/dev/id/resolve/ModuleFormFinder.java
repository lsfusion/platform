package lsfusion.server.physics.dev.id.resolve;

import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.form.struct.FormEntity;

public class ModuleFormFinder extends ModuleSingleElementFinder<FormEntity, Object> {
    // the module that reads the name, if any : a form a code customizes is the code's copy there (LogicsModule.getCopyForm)
    private final LogicsModule startModule;

    public ModuleFormFinder() {
        this(null);
    }

    public ModuleFormFinder(LogicsModule startModule) {
        this.startModule = startModule;
    }

    // a copy a code made is found by the names of the form it customizes, as the form is ; by its code's module only in
    // that code
    @Override
    protected FormEntity getElement(LogicsModule module, String simpleName, Object param) {
        FormEntity form = module.getForm(simpleName);
        if (form == null || startModule == null)
            return form;
        if (module != startModule && form.getCustomizeForm() != form)
            return null;
        return startModule.getCopyForm(form);
    }
}
