package lsfusion.gwt.client.form.property;

public class GReadOnlyReader extends GExtraAttributeReader {

    public GReadOnlyReader(){}

    public GReadOnlyReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "READONLY");
    }

    @Override
    public String getAttributeField() { return "readOnly"; }
    @Override
    public String getAttributeField(PValue value) { return getEditabilityField(PValue.get3SBooleanValue(value)); }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.FLAG; }

    private static native String getEditabilityField(Object value) /*-{
        return value === true ? "disabled" : value === false ? "readOnly" : null;
    }-*/;
}
