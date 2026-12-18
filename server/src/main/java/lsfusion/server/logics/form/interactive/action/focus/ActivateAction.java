package lsfusion.server.logics.form.interactive.action.focus;

import lsfusion.interop.action.ActivateFormClientAction;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.action.SystemExplicitAction;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.action.FormAddress;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import java.sql.SQLException;

public class ActivateAction extends SystemExplicitAction {

    // ACTIVATE TAB: the tab
    public final ComponentView requestedTab;
    // ACTIVATE FORM: the address, of which the form is one part and may itself be absent
    public final FormAddress address;

    public ActivateAction(LocalizedString caption, ComponentView requestedTab) {
        super(caption);
        this.requestedTab = requestedTab;
        this.address = null;
    }

    public ActivateAction(LocalizedString caption, FormAddress address) {
        super(caption);
        this.requestedTab = null;
        this.address = address;
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        if(address != null) {
            context.delayUserInteraction(new ActivateFormClientAction(address.getFormCanonicalName(), address.formId, address.windowCanonicalName));
            return;
        }

        // the tab of the form that runs the action - a customized copy's own -, none when it is another form's or there
        // is no form: a tab of a form the user is not in is not something to select
        FormInstance formInstance = context.getFormInstance(false, false);
        ComponentView tab = formInstance != null ? formInstance.entity.getExEntity(requestedTab) : null;
        if(tab != null)
            formInstance.activateTab(tab);
    }
}