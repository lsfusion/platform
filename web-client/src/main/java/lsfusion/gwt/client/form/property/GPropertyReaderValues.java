package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;

import static lsfusion.gwt.client.base.GwtSharedUtils.getFromDoubleMap;

// WHAT A VIEW'S PROPERTIES ARE DRAWN WITH, as the form last sent it: the values of each property's readers - its
// caption, its colours, its classes ... -, kept by the view that draws from them and asked by the reader, which the
// property names (GPropertyDraw.backgroundReader ...). A reader the form sent nothing of has none - null, which is not
// what a reader sent with no values has
public class GPropertyReaderValues {
    private final NativeSIDMap<GPropertyReader, NativeHashMap<GGroupObjectValue, PValue>> values = new NativeSIDMap<>();

    public void put(GPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> readerValues) {
        values.put(reader, readerValues);
    }
    public NativeHashMap<GGroupObjectValue, PValue> get(GPropertyReader reader) {
        return values.get(reader);
    }
    // ... a reader's value for a key, null for one it has none for
    public PValue get(GPropertyReader reader, GGroupObjectValue key) {
        return getFromDoubleMap(values, reader, key);
    }
    // ... and all the readers of a property a table no longer shows
    public void removeExtraReaders(GPropertyDraw property) {
        values.foreachKey(reader -> {
            if (reader instanceof GExtraPropertyReader && ((GExtraPropertyReader) reader).propertyID == property.ID)
                values.remove(reader);
        });
    }
}
