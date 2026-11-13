package lsfusion.gwt.client.form.property;

public class GValueElementClassReader extends GExtraPropertyReader {

    public GValueElementClassReader() {
    }

    public GValueElementClassReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "VALUEELEMENTCLASS");
    }

    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.CLASS; }
}