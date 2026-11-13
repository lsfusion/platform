package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.classes.GType;

public class GLastReader extends GExtraPropertyReader {

    public GType type; // of the order, not of the property

    public GLastReader() {
    }

    public GLastReader(int readerID, int index, int groupObjectID, GType type) {
        super(readerID, groupObjectID, "LAST_" + index); // one of the property's orders: a reader, and a name, of its own
        this.type = type;
    }
}
