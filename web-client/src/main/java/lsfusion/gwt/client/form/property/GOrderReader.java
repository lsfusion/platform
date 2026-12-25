package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.classes.GType;

public class GOrderReader extends GExtraPropertyReader {

    public GType type; // of the order, not of the property

    public GOrderReader() {
    }

    public GOrderReader(int readerID, String prefix, int index, int groupObjectID, GType type) {
        super(readerID, groupObjectID, prefix + "_" + index); // one of the property's orders: a reader, and a name, of its own
        this.type = type;
    }
}
