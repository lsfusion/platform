package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.object.table.grid.user.design.GFormUserPreferences;

public class TreeGroupReport extends TableReport {

    @SuppressWarnings({"UnusedDeclaration"})
    public TreeGroupReport() {
    }

    public TreeGroupReport(int groupObjectID, GFormUserPreferences preferences) {
        super(groupObjectID, preferences);
    }
}
