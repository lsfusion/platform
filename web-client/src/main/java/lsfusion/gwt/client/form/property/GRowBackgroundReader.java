package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTableController;
import lsfusion.gwt.client.form.object.table.view.GTableView;

public class GRowBackgroundReader extends GGroupObjectPropertyReader {

    public GRowBackgroundReader(){}

    public GRowBackgroundReader(int readerID) {
        super(readerID, "BACKGROUND");
    }

    public void updatePlatform(GPlatformTableController<?, ?, ?> controller, NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) {
        controller.updateRowBackgroundValues(values);
    }

    @Override
    public PValue readPlatform(GTableView view, GGroupObjectValue key) {
        return view.getRowBackgroundValue(key);
    }

    @Override
    public String getAttributeField() { return "background"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.COLOR; }
}
