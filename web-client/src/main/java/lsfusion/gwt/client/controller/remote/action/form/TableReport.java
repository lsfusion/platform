package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.object.table.grid.user.design.GFormUserPreferences;

public abstract class TableReport extends FormRequestCountingAction<GroupReportResult> {
    public int groupObjectID;
    public GFormUserPreferences preferences;
    // made for an agent's call, whose answer the file is, not opened for the user
    public boolean returnFile;

    protected TableReport() {
    }

    protected TableReport(int groupObjectID, GFormUserPreferences preferences) {
        this.groupObjectID = groupObjectID;
        this.preferences = preferences;
    }
}
