package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GColumnStatistics;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GStatisticsType;

public class GetStatistics extends FormRequestCountingAction<GColumnStatistics> {
    public int groupObjectID;
    public GStatisticsType type;
    public Integer propertyID;
    public GGroupObjectValue columnKey;

    public GetStatistics() {}

    public GetStatistics(int groupObjectID, GStatisticsType type, Integer propertyID, GGroupObjectValue columnKey) {
        this.groupObjectID = groupObjectID;
        this.type = type;
        this.propertyID = propertyID;
        this.columnKey = columnKey;
    }
}
