package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GColumnStatistics;

public class CalculateStatistics extends FormRequestCountingAction<GColumnStatistics> {
    public int propertyID;
    public GGroupObjectValue columnKey;

    public CalculateStatistics() {}

    public CalculateStatistics(int propertyID, GGroupObjectValue columnKey) {
        this.propertyID = propertyID;
        this.columnKey = columnKey;
    }
}
