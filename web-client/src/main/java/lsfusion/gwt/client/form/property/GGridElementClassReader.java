package lsfusion.gwt.client.form.property;

public class GGridElementClassReader extends GExtraPropertyReader {

    public GGridElementClassReader() {
    }

    public GGridElementClassReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "GRIDELEMENTCLASS");
    }

    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.CLASS; }
}