package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.controller.GPlatformPropertyController;
import lsfusion.gwt.client.form.object.table.controller.GPropertyController;

public class GShowIfReader extends GExtraPropertyReader {

    public GShowIfReader(){}

    public GShowIfReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "SHOWIF");
    }

    public void updatePlatform(GPlatformPropertyController controller, NativeHashMap<GGroupObjectValue, PValue> values) {
        controller.updateShowIfValues(this, values);
    }

    // which of its columns the form shows, of a property grouped in COLUMNS
    @Override
    public void update(GPropertyController controller, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
        controller.updateShowIf(this, values, partial);
    }
}
