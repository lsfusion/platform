package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTableController;
import lsfusion.gwt.client.form.object.table.view.GTableView;

public class GRowSelectReader extends GGroupObjectPropertyReader {

    public GRowSelectReader(){}

    public GRowSelectReader(int readerID) {
        super(readerID, "SELECT");
    }

    public void updatePlatform(GPlatformTableController<?, ?, ?> controller, NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) {
        controller.updateRowSelectValues(values, updateKeys);
    }

    @Override
    public PValue readPlatform(GTableView view, GGroupObjectValue key) {
        return view.getRowSelectValue(key);
    }

    @Override
    public String getAttributeField() { return "selected"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.FLAG; } // present -> true (2-state), NOT get3SBooleanValue
}
