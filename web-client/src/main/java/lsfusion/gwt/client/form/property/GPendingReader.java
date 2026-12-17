package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.form.object.GGroupObjectValue;

// whether the server holds the property's values back (PropertyReadType.PENDING, the server's
// PropertyDrawInstance.pendingReader) - not read while what draws them is hidden, or while their group waits for its
// update -: TRUE under the empty key from the delta that holds a read of them back to the one that reads them. The values
// the client has stay meanwhile, and may not be current. It is the property's, read once for all its cells, and every
// cell shows it: where the platform draws the property, each cell says so (UpdateContext.isPendingRead); where React
// does, its entry - `pending`, on the column's or the panel property's entry, not in a row's cell
public class GPendingReader extends GExtraAttributeReader {

    public GPendingReader(){}

    public GPendingReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "PENDING");
    }

    @Override
    public String getAttributeField() { return "pending"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.FLAG; }

    @Override
    public boolean isColumnAttribute(GPropertyDraw draw) { return true; }
    // ... read at the empty key, of a property grouped in COLUMNS too: the server sends it once for all its columns
    @Override
    public GGroupObjectValue getColumnKey(GPropertyDraw property, GGroupObjectValue fullCurrentKey) { return GGroupObjectValue.EMPTY; }
    @Override
    public boolean isCellAttribute(GPropertyDraw property) { return true; }
}
