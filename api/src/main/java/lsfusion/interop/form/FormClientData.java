package lsfusion.interop.form;

import lsfusion.interop.action.ClientAction;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;

import java.io.Serializable;
import java.util.Set;

public class FormClientData implements Serializable {

    public String formSID;
    public String canonicalName;

    public FormUserPreferences userPreferences;
    public byte[] richDesign;
    public Set<Integer> inputGroupObjects;

    // the actions the form's client runs first, as those of an answer of the form: its first changes
    // (ProcessFormChangesClientAction); null - the client asks the form for its changes itself
    public ClientAction[] firstActions;

    public FormClientData(String formSID, String canonicalName, FormUserPreferences userPreferences, byte[] richDesign, Set<Integer> inputGroupObjects, ClientAction[] firstActions) {
        this.formSID = formSID;
        this.canonicalName = canonicalName;
        this.userPreferences = userPreferences;
        this.richDesign = richDesign;
        this.inputGroupObjects = inputGroupObjects;
        this.firstActions = firstActions;
    }
}
