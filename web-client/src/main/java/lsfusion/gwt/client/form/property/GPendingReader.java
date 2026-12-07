package lsfusion.gwt.client.form.property;

// whether the server holds the property's values back (PropertyReadType.PENDING, the server's
// PropertyDrawInstance.pendingReader) - not read while what draws them is hidden, or while their group waits for its
// update -: TRUE under the empty key from the delta that holds a read of them back to the one that reads them. The values
// the client has stay meanwhile, and may not be current
public class GPendingReader extends GExtraAttributeReader {

    public GPendingReader(){}

    public GPendingReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "PENDING");
    }

    @Override
    public String getAttributeField() { return "pending"; }
}
