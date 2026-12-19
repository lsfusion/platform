package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.object.table.grid.user.design.GFormUserPreferences;

public class GroupReport extends TableReport {
    public boolean jasperReportsIgnorePageMargins;

    @SuppressWarnings({"UnusedDeclaration"})
    public GroupReport() {
    }

    public GroupReport(int groupObjectID, GFormUserPreferences preferences, boolean jasperReportsIgnorePageMargins) {
        super(groupObjectID, preferences);
        this.jasperReportsIgnorePageMargins = jasperReportsIgnorePageMargins;
    }
}
