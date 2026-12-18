package lsfusion.server.logics.form.interactive.action;

import lsfusion.server.logics.form.struct.FormEntity;

// which open form a statement means - ['label' =] [form] [WINDOW window], at least one part, with the names already
// resolved. ACTIVATE FORM takes the first form it names, CLOSE FORM takes every one.
// An omitted part does not narrow the address: with no form it names that label in any form, with no label it names
// every instance of the form whatever label it was opened with, and with no window it looks in all of them.
// The label '' names the forms opened without one
public class FormAddress {

    public final String formId;
    public final FormEntity form;
    public final String windowCanonicalName;

    public FormAddress(String formId, FormEntity form, String windowCanonicalName) {
        this.formId = formId;
        this.form = form;
        this.windowCanonicalName = windowCanonicalName;
    }

    // read as the action runs : the copy a form's code makes is known by the form's canonical name only once the code is
    // compiled (FormEntity.getCustomizedForm), and the client finds the open form by that name
    public String getFormCanonicalName() {
        return form != null ? form.getCanonicalName() : null;
    }
}
